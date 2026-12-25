"""Local qualification tests. Every signer, receipt and class is a fixture."""

import base64
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timezone
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import time
import unittest
from zipfile import ZipFile
from unittest.mock import patch

import production_qualification as production
import qualification_capture as capture
import qualification_guard as guard
from qualification_plan import PREFIX, SUFFIX, WORKSPACE
from api24_gate import compiled_gate
import test_api24_gate as audit_fixtures
from test_api24_gate import FOO, class_file, policy

ROOT = Path(guard.__file__).resolve().parents[3]
FIXTURE_ROOT = Path(WORKSPACE) / "tmp"
FIXTURE_SIGNER = r"""
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Security
$inputObject = [Console]::In.ReadToEnd() | ConvertFrom-Json
$rsa = [Security.Cryptography.RSACng]::new(3072)
try {
    $request = [Security.Cryptography.X509Certificates.CertificateRequest]::new(
        'CN=B1 ephemeral host fixture', $rsa, [Security.Cryptography.HashAlgorithmName]::SHA256,
        [Security.Cryptography.RSASignaturePadding]::Pkcs1)
    $cert = $request.CreateSelfSigned([DateTimeOffset]::UtcNow.AddMinutes(-5), [DateTimeOffset]::UtcNow.AddHours(1))
    try {
        $data = [Convert]::FromBase64String($inputObject.payload)
        $cms = [Security.Cryptography.Pkcs.SignedCms]::new(
            [Security.Cryptography.Pkcs.ContentInfo]::new($data), -not $inputObject.attached)
        $signer = [Security.Cryptography.Pkcs.CmsSigner]::new($cert)
        $signer.DigestAlgorithm = [Security.Cryptography.Oid]::new('2.16.840.1.101.3.4.2.1')
        $signer.IncludeOption = [Security.Cryptography.X509Certificates.X509IncludeOption]::EndCertOnly
        $cms.ComputeSignature($signer)
        @{ DER = [Convert]::ToBase64String($cert.RawData); Signature = [Convert]::ToBase64String($cms.Encode()) } |
            ConvertTo-Json -Compress
    } finally {
        $cert.Dispose()
    }
} finally {
    $rsa.Dispose()
}
"""


def signed_fixture(raw, attached=False):
    encoded_script = base64.b64encode(FIXTURE_SIGNER.encode("utf-16-le")).decode("ascii")
    request = guard.encoded({"payload": base64.b64encode(raw).decode("ascii"), "attached": attached})
    result = subprocess.run([str(production.POWERSHELL), "-NoProfile", "-NonInteractive", "-EncodedCommand",
                             encoded_script], input=request, capture_output=True, timeout=25, check=False)
    if result.returncode:
        raise AssertionError(result.stderr.decode(errors="replace"))
    data = json.loads(result.stdout)
    return base64.b64decode(data["Signature"]), guard.sha(base64.b64decode(data["DER"]))


def order_fixture(stage=4):
    return {**dict.fromkeys(production.IDENTITIES, "0" * 64), "schema": 1, "kind": "DIRECTOR",
            "mission": production.MISSION, "stage": stage, "workspace": WORKSPACE,
            "launchCommit": "a" * 40, "launchTree": "b" * 40,
            "executor": r"FIXTURE\host", "executorSid": "S-1-5-21-1-2-3-1000",
            "authorizationId": "677f65e2-330f-43d8-aaf7-e0f96a030767", "validFromUtc": "2026-12-25T12:00:00Z",
            "validUntilUtc": "2026-12-25T20:00:00Z",
            "receipt": f"tmp/p05-b1-qualification/stage-{stage}/invocation.receipt",
            "riskDisposition": {"decision": "BOUNDED_OFFLINE_ACCEPT", "subject": "CVE-2026-53914",
                                "decisionId": "fixture-risk-only"},
            "distributionDisposition": {"decision": "APPROVED_EXTRACTED_INVENTORY", "subject": "Gradle-8.9",
                                        "decisionId": "fixture-cache-only"}}


class DirectorAuthorityTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.raw = guard.encoded(order_fixture())
        cls.signature, cls.pin = signed_fixture(cls.raw)

    def verify(self, raw, signature, pin):
        production.verify_cms(raw, signature, pin, ROOT / production.VERIFIER)

    def test_real_detached_verification_with_ephemeral_fixture_signer(self):
        self.verify(self.raw, self.signature, self.pin)

    def test_wrong_signer_pin_and_missing_anchor(self):
        with self.assertRaisesRegex(ValueError, "trust anchor"):
            self.verify(self.raw, self.signature, "b" * 64)
        with self.assertRaisesRegex(ValueError, "not provisioned"):
            self.verify(self.raw, self.signature, None)

    def test_modified_payload_empty_signature_and_attached_cms(self):
        with self.assertRaisesRegex(ValueError, "signature"):
            self.verify(self.raw + b"\n", self.signature, self.pin)
        with self.assertRaisesRegex(ValueError, "size"):
            self.verify(self.raw, b"", self.pin)
        attached, pin = signed_fixture(self.raw, attached=True)
        with self.assertRaisesRegex(ValueError, "verification failed"):
            self.verify(self.raw, attached, pin)

    def test_scope_stage_actor_time_risk_workspace_and_digest(self):
        expected = order_fixture()
        observed = datetime(2026, 12, 25, 15, tzinfo=timezone.utc)
        principal = (r"fixture\host", expected["executorSid"])
        self.assertEqual(expected, production.validate_order(self.raw, 4, principal, observed))
        for field, value in (("stage", 5), ("executor", "second"), ("executorSid", "S-1-5-22"),
                             ("validUntilUtc", "2026-12-25T14:00:00Z"), ("kind", "MOCK_ONLY"),
                             ("workspace", "D:\\unapproved"), ("commandSha256", "bad"),
                             ("riskDisposition", {}), ("distributionDisposition", {}),
                             ("receipt", "../invocation.receipt"), ("authorizationId", "duplicate")):
            with self.subTest(field=field), self.assertRaises(ValueError):
                production.validate_order(guard.encoded({**expected, field: value}), 4, principal, observed)
        with self.assertRaisesRegex(ValueError, "duplicate"):
            production.validate_order(self.raw[:-1] + b',"stage":4}', 4, principal, observed)

    def test_production_entry_stays_closed_without_separately_provisioned_trust(self):
        with self.assertRaisesRegex(ValueError, "activation is blocked"):
            production.production(4)
        result = subprocess.run([str(production.POWERSHELL), "-NoProfile", "-NonInteractive", "-File",
                                 str(ROOT / guard.GUARD), "-Mode", "Production", "-Stage", "4"],
                                text=True, capture_output=True, timeout=15)
        self.assertNotEqual(0, result.returncode)
        self.assertIn("production activation is blocked", result.stderr)


class ProductionPathTest(unittest.TestCase):
    def test_entry_script_junction_and_alternate_case_are_rejected(self):
        with tempfile.TemporaryDirectory(prefix="pg-path-", dir=guard.safe_path(FIXTURE_ROOT)) as folder:
            root = Path(folder)
            script_parent = root / "actual" / "gradle" / "qualification"
            script_parent.mkdir(parents=True)
            target = script_parent / "p05-b1-guard.ps1"
            shutil.copyfile(ROOT / guard.GUARD, target)
            junction = root / "alias"
            env = {**os.environ, "P05_PG_PATH_LINK": str(junction), "P05_PG_PATH_TARGET": str(root / "actual")}
            cmd = ("$null = New-Item -ItemType Junction -Path $env:P05_PG_PATH_LINK "
                   "-Value $env:P05_PG_PATH_TARGET -ErrorAction Stop")
            created = subprocess.run([str(production.POWERSHELL), "-NoProfile", "-NonInteractive", "-Command", cmd],
                                     env=env, capture_output=True, text=True, timeout=15)
            self.assertEqual(0, created.returncode, created.stderr)
            for path, message in ((junction / "gradle/qualification/p05-b1-guard.ps1", "reparse point"),
                                  (target.with_name("P05-B1-GUARD.ps1"), "entry location")):
                result = subprocess.run([str(production.POWERSHELL), "-NoProfile", "-NonInteractive", "-File",
                                         str(path), "-Mode", "Production", "-Stage", "4"], text=True,
                                        capture_output=True, timeout=15)
                with self.subTest(path=path.name):
                    self.assertNotEqual(0, result.returncode)
                    self.assertIn(message, result.stderr)

    def test_native_command_has_no_shell_and_rejects_injected_arguments(self):
        argv = PREFIX + SUFFIX[4]
        command = production.native_command(argv)
        self.assertEqual(str(production.JDK / "bin/java.exe"), command[0])
        self.assertEqual("org.gradle.launcher.GradleMain", command[7])
        self.assertEqual(argv, command[8:])
        self.assertFalse(any(part.lower().endswith((".bat", "cmd.exe")) for part in command))
        for arg in ("--offline&echo", ":app:test|echo", "--flag=%TEMP%", '--flag="foo"'):
            with self.subTest(arg=arg), self.assertRaisesRegex(ValueError, "argument characters"):
                production.native_command((*argv, arg))

    def test_unexpected_environment_and_processes(self):
        rows = [["fixture.exe", "1", "Console", "1", "1 K"]]
        production.require_no_competing_processes(rows)
        with self.assertRaisesRegex(ValueError, "competing"):
            production.require_no_competing_processes([["Java.EXE", *rows[0][1:]]])
        with self.assertRaisesRegex(ValueError, "inventory"):
            production.require_no_competing_processes([])
        with patch.object(production, "exact_path", lambda value: value):
            for injected in ({"CLASSPATH": "fixture"}, {"GIT_CONFIG_COUNT": "1"},
                             {"PYTHONPATH": "fixture"}, {"JAVA_HOME": r"D:\Other"},
                             {"ORG_GRADLE_PROJECT_fixture": "true"}, {"GRADLE_OPTS": "fixture"}):
                with self.subTest(injected=injected), self.assertRaises(ValueError):
                    production.production_environment(injected)
        inherited = {"PATH": "unapproved", "UNEXPECTED_OPTION": "hidden"}
        with patch.object(production, "ROOT", FIXTURE_ROOT), patch.object(
                production, "exact_path", lambda value: value):
            # The approved tool and SDK directories remain real. Temp is not
            # passed to a real process by this control test.
            result = production.production_environment(inherited)
        self.assertNotIn("UNEXPECTED_OPTION", result)
        self.assertNotIn("unapproved", result["PATH"])

    def test_local_git_configuration_rejects_include_filter_and_alternates(self):
        with tempfile.TemporaryDirectory(prefix="pg-git-config-", dir=guard.safe_path(FIXTURE_ROOT)) as folder:
            root = Path(folder)
            dotgit = root / ".git"
            (dotgit / "info").mkdir(parents=True)
            config = dotgit / "config"
            valid = "[core]\n\tbare = false\n"
            config.write_text(valid, encoding="utf-8")
            self.assertEqual(guard.file_digest(config), production.inspect_git_configuration(root))
            for extra in ('[include]\n\tpath = ignored\n', '[filter "fixture"]\n\trequired = true\n'):
                with self.subTest(extra=extra):
                    config.write_text(valid + extra, encoding="utf-8")
                    with self.assertRaisesRegex(ValueError, "unapproved Git configuration"):
                        production.inspect_git_configuration(root)
            config.write_text(valid, encoding="utf-8")
            (dotgit / "info/attributes").write_text("# fixture\n", encoding="utf-8")
            with self.assertRaisesRegex(ValueError, "Git config or object indirection"):
                production.inspect_git_configuration(root)

    def test_cache_pin_classification_keeps_historical_bytes_out_of_pinned_set(self):
        with tempfile.TemporaryDirectory(prefix="pg-cache-", dir=guard.safe_path(FIXTURE_ROOT)) as folder:
            jar = Path(folder) / "inert.jar"
            with ZipFile(jar, "w") as archive:
                archive.writestr("META-INF/", b"")
                archive.writestr("META-INF/MANIFEST.MF", b"Manifest-Version: 1.0\r\n\r\n")
            pin = "a" * 64
            excluded = production.HISTORICAL_ALTERNATE_SHA256
            coordinate = production.HISTORICAL_ALTERNATE
            self.assertEqual([excluded], production.classify_cache_candidates(
                coordinate, {pin}, {pin: jar, excluded: jar}))
            with self.assertRaisesRegex(ValueError, "missing cached"):
                production.classify_cache_candidates(coordinate, {pin}, {excluded: jar})
            with self.assertRaisesRegex(ValueError, "unreviewed cached alternate"):
                production.classify_cache_candidates("other/fixture.jar", {pin}, {pin: jar, excluded: jar})
            with ZipFile(jar, "a") as archive:
                archive.writestr("notes.txt", b"foreign fixture data")
            with self.assertRaisesRegex(ValueError, "not inert"):
                production.classify_cache_candidates(coordinate, {pin}, {pin: jar, excluded: jar})

    def test_signed_preflight_rejects_changed_wrapper_observer_cleanup_and_distribution(self):
        installed = dict.fromkeys(("apiSha256", "sdkSha256", "runtimeSha256", "annotationsSha256"), "9"*64)
        approved = {guard.GUARD: "1"*64, production.OBSERVER: "2"*64, guard.WRAPPER: "3"*64,
                    production.CLEANUP: production.CLEANUP_PIN, guard.WRAPPER_JAR: production.WRAPPER_JAR_PIN,
                    "distribution": "4"*64}
        command = production.native_command(PREFIX + SUFFIX[4])
        env, binaries = {"PATH": "fixture"}, {"java": "8"*64}
        order = {**order_fixture(), "guardSha256": approved[guard.GUARD],
                 "observerSha256": approved[production.OBSERVER], "wrapperSha256": approved[guard.WRAPPER],
                 "cleanupSha256": approved[production.CLEANUP], "distributionSha256": approved["distribution"],
                 "environmentSha256": guard.sha(guard.encoded(env)), "commandSha256": guard.sha(guard.encoded(command)),
                 "executablesSha256": guard.sha(guard.encoded(binaries))}
        preflight = {"schema": 1, "status": "PASS", "workspace": WORKSPACE, "stage": 4,
                     "launchCommit": order["launchCommit"], "launchTree": order["launchTree"],
                     "inputSha256": guard.sha(guard.encoded(approved)), "executables": binaries,
                     "artifactInputs": installed, "gitConfigSha256": "fixture-git",
                     "cachedPinsSha256": guard.sha(guard.encoded({"approved": {}, "excluded": {}})),
                     "excludedCachedAlternates": {}}
        with patch.object(production, "require_stage_files"), patch.object(production,
                "inspect_git_configuration", return_value="fixture-git"), patch.object(
                production, "require_build_configuration"), patch.object(
                production, "cached_pin_inventory", return_value={"approved": {}, "excluded": {}}), patch.object(production, "artifact_inputs",
                return_value=(installed, {}, {})), patch.object(production, "windows_query",
                return_value=[["fixture.exe", "1", "Console", "1", "1 K"]]), patch.object(
                production, "executable_inventory", return_value=binaries), patch.object(
                production.shutil, "disk_usage", return_value=shutil._ntuple_diskusage(10**12, 0, 10**12)):
            for changed in (None, *approved):
                snapshot = approved if changed is None else {**approved, changed: "a"*64}
                with patch.object(production, "snapshot",
                                  return_value=(order["launchCommit"], order["launchTree"], snapshot)):
                    if changed is None:
                        self.assertEqual(installed, production.verify_integrity(order, preflight, command, env)[0])
                    else:
                        with self.subTest(changed=changed), self.assertRaisesRegex(ValueError, "differs"):
                            production.verify_integrity(order, preflight, command, env)


class ProductionReceiptTest(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory(prefix="pg-stage-", dir=guard.safe_path(FIXTURE_ROOT))
        self.addCleanup(temporary.cleanup)
        self.root = Path(temporary.name)
        self.folder = self.root / "stage-4"
        self.folder.mkdir()
        for name in production.CONTROL_FILES:
            (self.folder / name).write_bytes(b"fixture")
        self.order = order_fixture()
        self.command = (str(Path(sys.executable)), "-I", "-S", "-B", guard.__file__,
                        "--substitute-probe", "partial-failure", "argument with spaces")

    def execute(self, complete=lambda *_: None):
        return production.execute_once(self.folder, self.order, self.command, os.environ, self.root, complete)

    def test_receipt_race_and_nonzero_keeps_separate_raw_streams(self):
        def attempt():
            try:
                return self.execute()
            except ValueError as error:
                return str(error)
        with ThreadPoolExecutor(max_workers=2) as group:
            results = list(group.map(lambda _: attempt(), range(2)))
        self.assertCountEqual(results, [7, "stage receipt already consumed"])
        stdout = (self.folder / "stdout.log").read_bytes()
        stderr = (self.folder / "stderr.log").read_bytes()
        self.assertIn(b"substitute partial output", stdout)
        self.assertIn(b"substitute stderr output", stderr)
        self.assertEqual(["argument with spaces"], json.loads(stdout.splitlines()[0]))
        outcome = json.loads((self.folder / "outcome.json").read_bytes())
        self.assertEqual((7, "CHILD_FAILED"), (outcome["exitCode"], outcome["status"]))
        inventory = json.loads((self.folder / "evidence-inventory.json").read_bytes())
        self.assertEqual(guard.sha(stderr), inventory["stderr.log"]["sha256"])
        with self.assertRaisesRegex(ValueError, "already consumed"):
            self.execute()

    def test_spawn_failure_consumes_authority_and_retains_outcome(self):
        def fail(*_, **__):
            self.assertTrue((self.folder / "invocation.receipt").is_file())
            raise OSError("inert launch fixture")
        with patch.object(production.subprocess, "run", side_effect=fail), self.assertRaises(OSError):
            self.execute()
        outcome = json.loads((self.folder / "outcome.json").read_bytes())
        self.assertEqual("OSError", outcome["errorType"])
        self.assertTrue((self.folder / "stdout.log").is_file())

    def test_evidence_directory_collision_and_cross_stage_replay(self):
        production.require_unused(self.folder, self.order)
        (self.folder / "stdout.log").touch()
        with self.assertRaisesRegex(ValueError, "directory collision"):
            production.require_unused(self.folder, self.order)
        (self.folder / "stdout.log").unlink()
        other_stage = self.root / "stage-3"
        other_stage.mkdir()
        (other_stage / "invocation.receipt").write_bytes(guard.encoded(self.order))
        with self.assertRaisesRegex(ValueError, "replayed"):
            production.require_unused(self.folder, self.order)

    def test_cooperative_workspace_writer_lock_excludes_second_writer(self):
        with production.workspace_writer_lock(self.root):
            with self.assertRaisesRegex(ValueError, "another qualification writer"):
                with production.workspace_writer_lock(self.root):
                    self.fail("second writer acquired the lock")
        with production.workspace_writer_lock(self.root):
            self.assertTrue((self.root / "workspace.lock").is_file())

    def test_capture_failure_leaves_consumed_receipt_and_logs(self):
        self.command = (*self.command[:-2], "pass", "fixture argument")
        self.assertEqual("pass", self.command[-2])

        def missing(*args):
            raise ValueError("no fresh output")

        with self.assertRaisesRegex(ValueError, "no fresh output"):
            self.execute(missing)
        outcome = json.loads((self.folder / "outcome.json").read_bytes())
        self.assertEqual((0, "INCOMPLETE"), (outcome["exitCode"], outcome["status"]))
        self.assertTrue((self.folder / "evidence-inventory.json").is_file())


class OutputCaptureTest(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory(prefix="pg-output-", dir=guard.safe_path(FIXTURE_ROOT))
        self.addCleanup(temporary.cleanup)
        self.folder = Path(temporary.name)
        self.directory = self.folder / "classes"
        capture.require_absent_output(self.directory)
        self.begin = time.time_ns() - 1_000_000_000
        self.klass = self.directory / (FOO + ".class")
        self.klass.parent.mkdir(parents=True)
        self.klass.write_bytes(class_file())
        self.metadata = self.directory / "META-INF/engine-numeric.kotlin_module"
        self.metadata.parent.mkdir()
        part = capture.PACKAGE.rstrip("/").replace("/", ".").encode()  # one package and one facade
        payload = bytes((10, len(part))) + part + bytes((18, 3)) + b"Foo"
        self.metadata.write_bytes(bytes.fromhex("0000000300000002000000010000000000000000")
                                  + bytes((10, len(payload))) + payload)
        (self.folder / "stdout.log").write_bytes(b"inert compile stdout")
        (self.folder / "stderr.log").write_bytes(b"inert compile stderr")
        (self.folder / "invocation.receipt").write_bytes(b"inert receipt")
        self.artifacts = dict.fromkeys(("apiSha256", "sdkSha256", "runtimeSha256", "annotationsSha256"), "c"*64)
        self.identities = {"buildFile": "d"*40, "files": {"Foo.kt": "e"*40}}

    def take(self, begin=None, stage=4):
        return capture.capture_classes(self.directory, {"Foo": "class Foo"}, self.identities, self.artifacts,
                                       order_fixture(stage), self.folder, begin or self.begin, time.time_ns())

    def test_complete_capture_seals_schema_metadata_stats_and_raw_log(self):
        result = self.take()
        self.assertEqual({"schema", "sourceIdentities", "buildFile", "apiSha256", "sdkSha256", "runtimeSha256",
                          "annotationsSha256", "launchCommit", "launchTree", "compileLogSha256",
                          "compileReceiptSha256", "outputs"}, set(result))
        self.assertEqual(self.identities["files"], result["sourceIdentities"])
        sidecar = json.loads((self.folder / "output-measurements.json").read_bytes())
        self.assertEqual(4, sidecar["stage"])
        self.assertEqual(guard.file_digest(self.folder / "output-capture.json"), sidecar["captureSha256"])
        self.assertEqual(guard.file_digest(self.klass), result["outputs"][FOO + ".class"])
        self.assertEqual(self.klass.stat().st_size, sidecar["files"][FOO + ".class"]["bytes"])

    def test_capture_inventory_round_trips_to_existing_compiled_reader(self):
        outputs = self.take()["outputs"]
        read = {"sources": {"Foo": "class Foo"}, "policy": policy(), "runtime": {},
                "platform": audit_fixtures.CompiledGateTest.PLATFORM}
        observed, _ = compiled_gate(self.directory, **read, expected_output=outputs)
        self.assertEqual(outputs, observed)
        tampered = {**outputs, FOO + ".class": "9" * 64}
        with self.assertRaisesRegex(ValueError, "differs from captured inventory"):
            compiled_gate(self.directory, **read, expected_output=tampered)

    def test_stage_five_creates_own_capture(self):
        self.take(stage=5)
        sidecar = json.loads((self.folder / "output-measurements.json").read_bytes())
        self.assertEqual(5, sidecar["stage"])
        with self.assertRaises(FileExistsError):
            self.take(stage=4)

    def test_missing_and_invalid_metadata_fail(self):
        self.metadata.write_bytes(b"not a kotlin module map")
        with self.assertRaisesRegex(ValueError, "metadata"):
            self.take()
        self.metadata.unlink()
        self.metadata.parent.rmdir()
        with self.assertRaisesRegex(ValueError, "one Kotlin module"):
            self.take()

    def test_missing_class_and_stale_output_fail(self):
        with self.assertRaisesRegex(ValueError, "stale"):
            self.take(begin=time.time_ns())
        with self.assertRaisesRegex(ValueError, "already present"):
            capture.require_absent_output(self.directory)
        self.klass.unlink()
        for parent in self.klass.parents:
            if parent == self.directory:
                break
            parent.rmdir()
        with self.assertRaisesRegex(ValueError, "incomplete"):
            self.take()

    def test_foreign_and_duplicate_hardlinked_outputs_fail(self):
        foreign = self.klass.with_name("Foreign.class")
        foreign.write_bytes(class_file(FOO + "$Foreign", source="Untracked.kt"))
        with self.assertRaisesRegex(ValueError, "foreign class"):
            self.take()
        foreign.unlink()
        os.link(self.klass, foreign)
        with self.assertRaisesRegex(ValueError, "aliased"):
            self.take()

    def test_changed_output_between_scan_and_capture_fails(self):
        actual = capture.read_classes

        def mutate(*args):
            result = actual(*args)
            self.klass.write_bytes(b"substituted fixture")
            return result

        with patch.object(capture, "read_classes", side_effect=mutate):
            with self.assertRaisesRegex(ValueError, "changed|stale"):
                self.take()
        self.assertFalse((self.folder / "output-capture.json").exists())

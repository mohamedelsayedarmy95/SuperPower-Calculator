"""Local qualification tests. Every signer, receipt and class is a fixture."""

import base64
from concurrent.futures import ThreadPoolExecutor
from contextlib import contextmanager
from datetime import datetime, timedelta, timezone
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

import director_records
import production_qualification as production
import qualification_capture as capture
import qualification_guard as guard
from qualification_plan import PREFIX, SUFFIX, WORKSPACE
from api24_gate import blob_id, compiled_gate
import test_api24_gate as audit_fixtures
from test_api24_gate import FOO, class_file, policy
from test_qualification_guard import fixture_git

ROOT = Path(guard.__file__).resolve().parents[3]
FIXTURE_ROOT = Path(WORKSPACE) / "tmp"
FIXTURE_SIGNER = r"""
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Security
$inputObject = [Console]::In.ReadToEnd() | ConvertFrom-Json
$data = [Convert]::FromBase64String($inputObject.payload)
$sha256 = '2.16.840.1.101.3.4.2.1'
# Keys exist only in this process. No certificate store or key container is written.
$main = [Security.Cryptography.RSACng]::new(3072)
$other = [Security.Cryptography.RSACng]::new(3072)
$small = [Security.Cryptography.RSACng]::new(2048)
$curve = [Security.Cryptography.ECDsaCng]::new(384)
$fixtures = @{}

function New-Fixture-Cert($key, [int]$fromMinutes = -5, [int]$toMinutes = 60) {
    $type = [Security.Cryptography.X509Certificates.CertificateRequest]
    $hash = [Security.Cryptography.HashAlgorithmName]::SHA256
    if ($key -is [Security.Cryptography.ECDsa]) {
        $request = $type::new('CN=B1 ephemeral host fixture', $key, $hash)
    } else {
        $request = $type::new('CN=B1 ephemeral host fixture', $key, $hash,
            [Security.Cryptography.RSASignaturePadding]::Pkcs1)
    }
    $now = [DateTimeOffset]::UtcNow
    $request.CreateSelfSigned($now.AddMinutes($fromMinutes), $now.AddMinutes($toMinutes))
}
function New-Fixture-Signer($cert, [string]$digest = $sha256) {
    $signer = [Security.Cryptography.Pkcs.CmsSigner]::new($cert)
    $signer.DigestAlgorithm = [Security.Cryptography.Oid]::new($digest)
    $signer.IncludeOption = [Security.Cryptography.X509Certificates.X509IncludeOption]::EndCertOnly
    $signer
}
function New-Fixture-Message($signer, [bool]$attached = $false, [string]$type = '1.2.840.113549.1.7.1') {
    $content = [Security.Cryptography.Pkcs.ContentInfo]::new([Security.Cryptography.Oid]::new($type), $data)
    $cms = [Security.Cryptography.Pkcs.SignedCms]::new($content, -not $attached)
    $cms.ComputeSignature($signer)
    $cms
}
function Add-Fixture($name, $cms, $cert) {
    $fixtures[$name] = @{ DER = [Convert]::ToBase64String($cert.RawData)
                          Signature = [Convert]::ToBase64String($cms.Encode()) }
}
function Get-Der-Children([byte[]]$bytes) {
    function Get-Der-Header([byte[]]$value, [int]$offset) {
        $length = [int]$value[$offset + 1]; $size = 2
        if ($length -band 0x80) {
            $count = $length -band 0x7f; $length = 0
            for ($i = 0; $i -lt $count; $i++) { $length = ($length * 256) + $value[$offset + 2 + $i] }
            $size += $count
        }
        @($size, $length)
    }
    $top = Get-Der-Header $bytes 0
    $at = $top[0]
    while ($at -lt $top[0] + $top[1]) {
        $child = Get-Der-Header $bytes $at
        $total = $child[0] + $child[1]
        , ([byte[]]$bytes[$at..($at + $total - 1)])
        $at += $total
    }
}

$cert = New-Fixture-Cert $main
Add-Fixture 'good' (New-Fixture-Message (New-Fixture-Signer $cert)) $cert
Add-Fixture 'attached' (New-Fixture-Message (New-Fixture-Signer $cert) $true) $cert
Add-Fixture 'contentType' (New-Fixture-Message (New-Fixture-Signer $cert) $false '1.2.840.113549.1.9.16.1.4') $cert
Add-Fixture 'sha1' (New-Fixture-Message (New-Fixture-Signer $cert '1.3.14.3.2.26')) $cert
foreach ($case in @(@('expired', $main, -120, -60), @('notYetValid', $main, 60, 120),
                    @('smallKey', $small, -5, 60), @('ecdsa', $curve, -5, 60))) {
    $special = New-Fixture-Cert $case[1] $case[2] $case[3]
    Add-Fixture $case[0] (New-Fixture-Message (New-Fixture-Signer $special)) $special
}
$signer = New-Fixture-Signer $cert
[void]$signer.Certificates.Add((New-Fixture-Cert $other))
Add-Fixture 'extraCertificate' (New-Fixture-Message $signer) $cert
$signer = New-Fixture-Signer $cert
[void]$signer.UnsignedAttributes.Add([Security.Cryptography.Pkcs.Pkcs9SigningTime]::new())
Add-Fixture 'unsignedAttribute' (New-Fixture-Message $signer) $cert
$two = New-Fixture-Message (New-Fixture-Signer $cert)
$two.ComputeSignature((New-Fixture-Signer (New-Fixture-Cert $other)))
Add-Fixture 'twoSigners' $two $cert
# .NET cannot counter-sign with an in-memory key. Attach a real SignerInfo as the
# counter-signature attribute so the decoder reports one counter-signer.
$plain = (New-Fixture-Message (New-Fixture-Signer $cert)).Encode()
$signedData = @(Get-Der-Children (@(Get-Der-Children $plain)[1]))[0]
$signerInfo = @(Get-Der-Children (@(Get-Der-Children $signedData)[-1]))[0]
$signer = New-Fixture-Signer $cert
[void]$signer.UnsignedAttributes.Add([Security.Cryptography.AsnEncodedData]::new(
    [Security.Cryptography.Oid]::new('1.2.840.113549.1.9.6'), [byte[]]$signerInfo))
$counter = New-Fixture-Message $signer
$check = [Security.Cryptography.Pkcs.SignedCms]::new()
$check.Decode($counter.Encode())
if ($check.SignerInfos[0].CounterSignerInfos.Count -ne 1) { throw 'Counter-signature fixture was not built.' }
Add-Fixture 'counterSignature' $counter $cert
$fixtures | ConvertTo-Json -Compress -Depth 3
"""


def signed_fixtures(raw):
    """Sign `raw` with ephemeral fixture-only signers: name -> (signature, certificate pin)."""
    encoded_script = base64.b64encode(FIXTURE_SIGNER.encode("utf-16-le")).decode("ascii")
    request = guard.encoded({"payload": base64.b64encode(raw).decode("ascii")})
    result = subprocess.run([str(production.POWERSHELL), "-NoProfile", "-NonInteractive", "-EncodedCommand",
                             encoded_script], input=request, capture_output=True, timeout=120, check=False)
    if result.returncode:
        raise AssertionError(result.stderr.decode(errors="replace"))
    return {name: (base64.b64decode(item["Signature"]), guard.sha(base64.b64decode(item["DER"])))
            for name, item in json.loads(result.stdout).items()}


def record_fixtures(order, **changes):
    """Fixture decision records for one order. None of these is an approval."""
    register = (ROOT / director_records.REGISTER).read_bytes()
    built = {}
    for field, (name, decision, subject) in director_records.DECISIONS.items():
        about = order["distributionSha256"] if field == "distributionDisposition" else guard.sha(register)
        record = {"schema": 1, "kind": "DIRECTOR_DECISION", "mission": order["mission"], "decision": decision,
                  "subject": subject, "decisionId": f"fixture-{name.split('-')[0]}", "subjectSha256": about,
                  "toolchain": director_records.TOOLCHAIN, "stages": [3, 4, 5]}
        built[name] = guard.encoded({**record, **changes})
    return built


def with_records(order, records=None):
    """The order naming the given records, or fixture records made for it."""
    records = records or record_fixtures(order)
    return {**order, **{field: {"decision": decision, "subject": subject,
                                "decisionId": json.loads(records[name])["decisionId"],
                                "recordSha256": guard.sha(records[name])}
                        for field, (name, decision, subject) in director_records.DECISIONS.items()}}


def order_fixture(stage=4):
    return with_records({
        **dict.fromkeys(production.IDENTITIES, "0" * 64), "schema": 1, "kind": "DIRECTOR",
        "mission": production.MISSION, "stage": stage, "workspace": WORKSPACE,
        "launchCommit": "a" * 40, "launchTree": "b" * 40,
        "executor": r"FIXTURE\host", "executorSid": "S-1-5-21-1-2-3-1000",
        "authorizationId": "677f65e2-330f-43d8-aaf7-e0f96a030767", "validFromUtc": "2026-12-25T12:00:00Z",
        "validUntilUtc": "2026-12-25T20:00:00Z",
        "receipt": f"tmp/p05-b1-qualification/stage-{stage}/invocation.receipt"})


class DirectorAuthorityTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.raw = guard.encoded(order_fixture())
        cls.fixtures = signed_fixtures(cls.raw)
        cls.signature, cls.pin = cls.fixtures["good"]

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

    def rejected(self, name):
        signature, pin = self.fixtures[name]
        with self.subTest(fixture=name), self.assertRaisesRegex(ValueError, "verification failed"):
            self.verify(self.raw, signature, pin)

    # Regression for PG09-NB02.
    def test_attached_content_and_foreign_content_type_are_rejected(self):
        self.rejected("attached")
        self.rejected("contentType")

    def test_certificate_outside_validity_is_rejected(self):
        self.rejected("expired")
        self.rejected("notYetValid")

    # Regression for PG09-NB02.
    def test_small_key_weak_digest_and_non_rsa_signer_are_rejected(self):
        self.rejected("smallKey")
        self.rejected("sha1")
        self.rejected("ecdsa")

    # Regression for PG09-NB02.
    def test_extra_certificate_unsigned_attribute_and_second_signer_are_rejected(self):
        self.rejected("extraCertificate")
        self.rejected("unsignedAttribute")
        self.rejected("counterSignature")
        self.rejected("twoSigners")

    # Regression for PG09-NB02.
    def test_malformed_padded_and_truncated_envelopes_are_rejected(self):
        indefinite = b"\x30\x80" + self.signature[4:] + b"\x00\x00"
        for label, envelope in (("padded", self.signature + b"\x00\x00"), ("truncated", self.signature[:-9]),
                                ("garbage", b"not a CMS envelope"), ("indefinite", indefinite)):
            with self.subTest(label=label), self.assertRaisesRegex(ValueError, "verification failed"):
                self.verify(self.raw, envelope, self.pin)

    # Regression for PG09-NB01.
    def test_only_the_canonical_order_bytes_are_accepted(self):
        order = order_fixture()
        principal = (order["executor"], order["executorSid"])
        observed = datetime(2026, 12, 25, 15, tzinfo=timezone.utc)
        variants = {
            "pretty": json.dumps(order, sort_keys=True, indent=2).encode(),
            "unsorted": json.dumps(dict(sorted(order.items(), reverse=True)), separators=(",", ":")).encode(),
            "unicode escape": self.raw.replace(b'"DIRECTOR"', b'"\\u0044IRECTOR"'),
            "slash escape": self.raw.replace(b"tmp/", b"tmp\\/"),
            "trailing newline": self.raw + b"\n",
            "byte order mark": b"\xef\xbb\xbf" + self.raw,
            "utf-16": self.raw.decode().encode("utf-16"),
        }
        for label, raw in variants.items():
            with self.subTest(label=label):
                self.assertNotEqual(self.raw, raw)
                self.assertEqual(order, json.loads(raw))  # same meaning, different bytes
                with self.assertRaisesRegex(ValueError, "canonical"):
                    production.validate_order(raw, 4, principal, observed)
        nested = self.raw.replace(b'"subject":"Gradle-8.9"', b'"subject":"Gradle-8.9","subject":"Gradle-8.9"')
        with self.assertRaisesRegex(ValueError, "duplicate"):
            production.validate_order(nested, 4, principal, observed)

    # Regression for PG09-NB01.
    def test_ambiguous_field_types_are_rejected(self):
        order = order_fixture()
        principal = (order["executor"], order["executorSid"])
        observed = datetime(2026, 12, 25, 15, tzinfo=timezone.utc)
        risk = order["riskDisposition"]
        for field, value in (("schema", True), ("schema", 1.0), ("stage", "4"), ("stage", 4.0),
                             ("authorizationId", 7), ("executor", None), ("launchTree", 0),
                             ("validFromUtc", 0), ("riskDisposition", ["BOUNDED_OFFLINE_ACCEPT"]),
                             ("riskDisposition", {**risk, "decisionId": 7}),
                             ("riskDisposition", {**risk, "recordSha256": "A" * 64}),
                             ("advisoryDisposition", {k: v for k, v in risk.items() if k != "recordSha256"})):
            with self.subTest(field=field, value=value), self.assertRaises(ValueError):
                production.validate_order(guard.encoded({**order, field: value}), 4, principal, observed)

    def test_scope_stage_actor_time_risk_workspace_and_digest(self):
        expected = order_fixture()
        observed = datetime(2026, 12, 25, 15, tzinfo=timezone.utc)
        principal = (r"fixture\host", expected["executorSid"])
        self.assertEqual(expected, production.validate_order(self.raw, 4, principal, observed))
        for field, value in (("stage", 5), ("executor", "second"), ("executorSid", "S-1-5-22"),
                             ("validUntilUtc", "2026-12-25T14:00:00Z"), ("kind", "MOCK_ONLY"),
                             ("workspace", "D:\\unapproved"), ("commandSha256", "bad"),
                             ("riskDisposition", {}), ("distributionDisposition", {}),
                             ("advisoryDisposition", expected["riskDisposition"]),
                             ("receipt", "../invocation.receipt"), ("authorizationId", "duplicate")):
            with self.subTest(field=field), self.assertRaises(ValueError):
                production.validate_order(guard.encoded({**expected, field: value}), 4, principal, observed)
        with self.assertRaisesRegex(ValueError, "duplicate"):
            production.validate_order(self.raw[:-1] + b',"stage":4}', 4, principal, observed)

    def test_validity_window_longer_than_one_day_is_rejected(self):
        point = datetime(2026, 12, 25, 13, tzinfo=timezone.utc)
        principal = (r"FIXTURE\host", "S-1-5-21-1-2-3-1000")
        day = guard.encoded({**order_fixture(), "validUntilUtc": "2026-12-26T12:00:00Z"})
        production.validate_order(day, 4, principal, point)
        longer = guard.encoded({**order_fixture(), "validUntilUtc": "2026-12-26T12:00:01Z"})
        with self.assertRaisesRegex(ValueError, "validity window exceeds"):
            production.validate_order(longer, 4, principal, point)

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
        with self.measured_host() as (order, preflight, command, env, approved, installed):
            for changed in (None, *approved):
                snapshot = approved if changed is None else {**approved, changed: "a"*64}
                with patch.object(production, "snapshot",
                                  return_value=(order["launchCommit"], order["launchTree"], snapshot)):
                    if changed is None:
                        self.assertEqual(installed, production.verify_integrity(order, preflight, command, env)[0])
                    else:
                        with self.subTest(changed=changed), self.assertRaisesRegex(ValueError, "differs"):
                            production.verify_integrity(order, preflight, command, env)

    # Regression for CAP11-F09.
    def test_preflight_values_must_keep_their_exact_types(self):
        with self.measured_host() as (order, preflight, command, env, approved, _):
            with patch.object(production, "snapshot",
                              return_value=(order["launchCommit"], order["launchTree"], approved)):
                production.verify_integrity(order, preflight, command, env)
                for label, changes in (("boolean schema", {"schema": True}), ("float schema", {"schema": 1.0}),
                                       ("float stage", {"stage": 4.0}), ("null status", {"status": None})):
                    with self.subTest(label), self.assertRaises(ValueError):
                        production.verify_integrity(order, {**preflight, **changes}, command, env)

    # Regression for CAP11-F09.
    def test_control_files_refuse_non_finite_and_fractional_numbers(self):
        for raw in (b'{"a":NaN}', b'{"a":Infinity}', b'{"a":-Infinity}', b'{"a":1.0}', b'{"a":1e999}',
                    b'{"a":[{"b":2.5}]}'):
            for parse in (guard.parse_object, lambda value: guard.parse_canonical(value, "fixture")):
                with self.subTest(raw=raw), self.assertRaisesRegex(ValueError, "whole numbers"):
                    parse(raw)
        self.assertEqual({"a": 1, "b": True}, guard.parse_canonical(b'{"a":1,"b":true}', "fixture"))

    @contextmanager
    def measured_host(self):
        """A signed order and preflight over a substitute host measurement."""
        installed = dict.fromkeys(("apiSha256", "sdkSha256", "runtimeSha256", "annotationsSha256"), "9"*64)
        approved = {guard.GUARD: "1"*64, production.OBSERVER: "2"*64, guard.WRAPPER: "3"*64,
                    production.CLEANUP: production.CLEANUP_PIN, guard.WRAPPER_JAR: production.WRAPPER_JAR_PIN,
                    "distribution": "4"*64, "workspaceState": "5"*64}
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
                     "workspaceStateSha256": approved["workspaceState"],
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
            yield order, preflight, command, env, approved, installed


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

    def test_wall_clock_step_during_execution_is_not_captured(self):
        self.command = (*self.command[:-2], "pass", "fixture argument")
        base = time.time_ns()
        captured = []
        with patch.object(production.time, "time_ns", side_effect=[base, base + 3600 * 10**9]):
            with self.assertRaisesRegex(ValueError, "clock"):
                self.execute(lambda *args: captured.append(args))
        self.assertEqual([], captured)
        outcome = json.loads((self.folder / "outcome.json").read_bytes())
        self.assertEqual("INCOMPLETE", outcome["status"])
        self.assertIn("elapsedMonotonicNs", outcome)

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


# Regressions for PG09-NB03 (checks repeated before the receipt).
class LaunchStateTest(unittest.TestCase):
    """The last checks before the receipt, against a real fixture repository."""

    def setUp(self):
        temporary = tempfile.TemporaryDirectory(prefix="pg-launch-", dir=guard.safe_path(FIXTURE_ROOT))
        self.addCleanup(temporary.cleanup)
        root = Path(temporary.name)
        self.project, self.home, sdk = root / "project", root / "gradle-home", root / "sdk"
        self.folder = root / "stage-4"
        for path in (self.project, sdk, self.folder):
            path.mkdir()
        for relative in (guard.GUARD, guard.WORKER, guard.CONTRACT, production.OBSERVER, production.CLEANUP,
                         guard.WRAPPER, guard.WRAPPER_SETTINGS, guard.WRAPPER_JAR, "gradle.properties"):
            destination = self.project / relative
            destination.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(ROOT / relative, destination)
        lock = self.project / "math/engine-numeric/gradle.lockfile"
        lock.parent.mkdir(parents=True, exist_ok=True)
        lock.write_bytes(b"inert reviewed lock\n")
        (self.project / ".gitignore").write_text("local.properties\nrogue.gradle\nbuild/\n",
                                                 encoding="utf-8", newline="\n")
        self.distribution = self.home / guard.CACHE_ENTRY / guard.DISTRIBUTION
        launcher = self.distribution / "lib/gradle-launcher-8.9.jar"
        launcher.parent.mkdir(parents=True)
        launcher.write_bytes(b"inert distribution identity fixture")
        (self.home / guard.CACHE_ENTRY / "gradle-8.9-bin.zip.ok").touch()
        fixture_git(self.project, "init", "--initial-branch=fixture")
        fixture_git(self.project, "add", "--all")
        fixture_git(self.project, "commit", "-m", "fixture")

        self.processes = [["fixture.exe", "1", "Console", "1", "1 K"]]
        self.binaries = {"java": "8" * 64}
        replacements = {"ROOT": self.project, "GRADLE_USER_HOME": self.home, "SDK": sdk,
                        "GRADLE_DISTRIBUTION": self.distribution, "LOCK_BLOB": blob_id(lock.read_bytes()),
                        "executable_inventory": lambda command: dict(self.binaries),
                        "windows_query": lambda *args: list(self.processes)}
        for name, value in replacements.items():
            patcher = patch.object(production, name, value)
            patcher.start()
            self.addCleanup(patcher.stop)

        self.command = ("fixture-java", "--offline")
        self.env = {"PATH": "fixture"}
        head, tree = fixture_git(self.project, "rev-parse", "HEAD", "HEAD^{tree}").stdout.split()
        now = datetime.now(timezone.utc)
        stamp = "%Y-%m-%dT%H:%M:%SZ"
        self.order = {**order_fixture(), "launchCommit": head, "launchTree": tree,
                      "validFromUtc": (now - timedelta(minutes=5)).strftime(stamp),
                      "validUntilUtc": (now + timedelta(hours=1)).strftime(stamp),
                      "distributionSha256": guard.distribution_digest(self.project, self.home),
                      "commandSha256": guard.sha(guard.encoded(self.command)),
                      "environmentSha256": guard.sha(guard.encoded(self.env))}
        for path, key in ((guard.GUARD, "guardSha256"), (production.OBSERVER, "observerSha256"),
                          (production.CLEANUP, "cleanupSha256"), (guard.WRAPPER, "wrapperSha256")):
            self.order[key] = guard.file_digest(self.project / path)
        self.preflight = {"executables": dict(self.binaries),
                          "gitConfigSha256": production.inspect_git_configuration(self.project),
                          "workspaceStateSha256": guard.workspace_state(self.project)}
        self.order = with_records(self.order)
        self.controls = (("director.json", guard.encoded(self.order)), ("director.p7s", b"fixture signature"),
                         ("plan.json", b"fixture plan"), ("preflight.json", b"fixture preflight"),
                         *record_fixtures(self.order).items())
        for name, content in self.controls:
            (self.folder / name).write_bytes(content)

    def check(self):
        production.require_launch_state(self.folder, ("FIXTURE\\host", "S-1-5-21-1-2-3-1000"), self.controls,
                                        self.order, self.preflight, self.command, self.env)

    def refused(self, message):
        with self.assertRaisesRegex(ValueError, message):
            self.check()

    def write(self, path, content="fixture"):
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(content, encoding="utf-8", newline="\n")

    def test_unchanged_launch_state_passes(self):
        self.check()

    def test_tampered_repository_build_settings(self):
        self.write(self.project / "gradle.properties", "org.gradle.jvmargs=-javaagent:rogue.jar\n")
        self.refused("Gradle JVM settings differ")

    def test_unexpected_user_gradle_properties(self):
        self.write(self.home / "gradle.properties", "org.gradle.caching=true\n")
        self.refused("user Gradle properties")

    def test_unauthorized_local_properties(self):
        self.write(self.project / "local.properties", "org.gradle.jvmargs=-Xmx1g\n")
        self.refused("local Gradle properties")

    def test_rogue_user_home_init_script(self):
        self.write(self.home / "init.d/rogue.gradle")
        self.refused("unauthorized Gradle init input")

    def test_rogue_distribution_init_script(self):
        self.write(self.distribution / "init.d/rogue.gradle")
        self.refused("unauthorized Gradle init input")

    def test_changed_distribution_file(self):
        self.write(self.distribution / "lib/gradle-launcher-8.9.jar", "substituted")
        self.refused("distribution changed")

    def test_ignored_build_script_appearing_late(self):
        self.write(self.project / "rogue.gradle")
        self.refused("ignored build configuration")

    # Regression for CAP11-F04.
    def test_concealed_source_and_changed_build_state_appearing_late(self):
        with (self.project / ".git/info/exclude").open("a", encoding="utf-8") as exclude:
            exclude.write("\nHidden.kt\n")
        hidden = self.project / "app/src/main/java/Hidden.kt"
        self.write(hidden)
        self.refused("concealed input")
        hidden.unlink()
        self.refused("workspace inputs changed")  # the exclude file itself changed

    # Regression for CAP11-F04.
    def test_build_state_changed_after_preflight(self):
        self.write(self.project / "app/build/state.bin")
        self.refused("workspace inputs changed")

    def test_launch_commit_moved(self):
        fixture_git(self.project, "commit", "--allow-empty", "-m", "moved")
        self.refused("worktree or launch identity")

    def test_untracked_file_and_changed_tracked_input(self):
        self.write(self.project / "untracked.txt")
        self.refused("worktree or launch identity")
        (self.project / "untracked.txt").unlink()
        self.write(self.project / guard.WRAPPER, "substituted")
        self.refused("tracked launch input changed")

    def test_changed_environment_executable_and_authorization_bytes(self):
        self.env["JAVA_HOME"] = "D:\\Other"
        self.refused("command or environment")
        self.env.pop("JAVA_HOME")
        self.binaries["java"] = "9" * 64
        self.refused("executable changed")
        self.binaries["java"] = "8" * 64
        (self.folder / "plan.json").write_bytes(b"substituted plan")
        self.refused("authorization inputs changed")

    def test_consumed_receipt_competing_process_and_expiry(self):
        receipt = self.folder / "invocation.receipt"
        receipt.write_bytes(b"consumed")
        self.refused("collision or consumed")
        receipt.unlink()
        self.processes.append(["java.exe", "2", "Console", "1", "1 K"])
        self.refused("competing")
        self.processes.pop()
        later = datetime.now(timezone.utc) + timedelta(hours=2)
        with patch.object(production, "datetime", wraps=datetime) as clock:
            clock.now.return_value = later
            self.refused("outside its validity window")

    # Regression for PG09-NB04.
    def test_any_compiled_class_tree_blocks_compile_stages(self):
        self.write(self.project / "math/engine-numeric/build/classes/kotlin/test/Stale.class")
        self.refused("output tree is already present")


class StageLogTest(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory(prefix="pg-log-", dir=guard.safe_path(FIXTURE_ROOT))
        self.addCleanup(temporary.cleanup)
        self.folder = Path(temporary.name)

    def logs(self, stdout, stderr=""):
        (self.folder / "stdout.log").write_text(stdout, encoding="utf-8")
        (self.folder / "stderr.log").write_text(stderr, encoding="utf-8")

    def test_all_guard_markers_are_required(self):
        self.logs("\n".join(production.GUARD_MARKERS) + "\n")
        production.require_stage_log(self.folder)
        for marker in production.GUARD_MARKERS:
            self.logs("\n".join(m for m in production.GUARD_MARKERS if m != marker) + "\n")
            with self.subTest(marker=marker), self.assertRaisesRegex(ValueError, "markers missing"):
                production.require_stage_log(self.folder)

    def test_download_indication_on_either_stream_fails(self):
        markers = "\n".join(production.GUARD_MARKERS) + "\n"
        for stdout, stderr in ((markers + "Downloading https://repo.invalid/a.jar\n", ""),
                               (markers, "  Download https://repo.invalid/a.pom, took 1 s\n")):
            self.logs(stdout, stderr)
            with self.subTest(stderr=bool(stderr)), self.assertRaisesRegex(ValueError, "reported a download"):
                production.require_stage_log(self.folder)


# Regression for PG09-NB04.
class ClockTest(unittest.TestCase):
    SECOND = 1_000_000_000

    def test_wall_and_monotonic_durations_must_agree(self):
        start, mono = 1_790_000_000 * self.SECOND, 5 * self.SECOND
        production.require_consistent_clocks(start, start + 60 * self.SECOND, mono, mono + 60 * self.SECOND)
        for label, finish in (("stepped back", start - self.SECOND), ("jumped ahead", start + 3660 * self.SECOND),
                              ("fell behind", start + 57 * self.SECOND)):
            with self.subTest(label=label), self.assertRaisesRegex(ValueError, "clock"):
                production.require_consistent_clocks(start, finish, mono, mono + 60 * self.SECOND)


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

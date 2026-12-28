"""Unsigned control packages, checked with the launcher's own validators and fixture data."""
import json
import re
import shutil
import subprocess
import sys
import tempfile
import unittest
from datetime import datetime, timedelta, timezone
from pathlib import Path
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parent))

import control_package as builder
import production_qualification as production
import qualification_guard as guard
from qualification_plan import PREFIX, SUFFIX, validate_plan
from test_production_qualification import order_fixture, record_fixtures, signed_fixtures

ROOT = Path(__file__).resolve().parents[3]
PRINCIPAL = (r"FIXTURE\host", "S-1-5-21-1-2-3-1000")
START = datetime(2026, 12, 25, 12, tzinfo=timezone.utc)
AUTHORIZATION = "677f65e2-330f-43d8-aaf7-e0f96a030767"
REGISTER = (ROOT / "gradle/qualification/p05-b1-advisory-register.json").read_bytes()
RECORDS = ("risk.json", "advisory.json", "distribution.json")
VALUES = {key: character * 64 for key, character in zip(
    ("guardSha256", "observerSha256", "cleanupSha256", "wrapperSha256", "distributionSha256",
     "environmentSha256", "commandSha256", "executablesSha256"), "12345678")}


def preflight_fixture(stage):
    return {"schema": 1, "status": "PASS", "workspace": production.WORKSPACE, "stage": stage,
            "launchCommit": "a" * 40, "launchTree": "b" * 40, "inputSha256": "c" * 64,
            "executables": {}, "artifactInputs": {}, "gitConfigSha256": "d" * 64,
            "cachedPinsSha256": "e" * 64, "excludedCachedAlternates": {}}


def fixture_records(distribution=VALUES["distributionSha256"], **changes):
    order = {**order_fixture(), "distributionSha256": distribution}
    return record_fixtures(order, **changes)


def compose(stage, **changes):
    arguments = {"stage": stage, "principal": PRINCIPAL, "values": VALUES, "preflight": preflight_fixture(stage),
                 "graph": builder.approved_graph(ROOT, stage), "records": fixture_records(), "register": REGISTER,
                 "valid_from": START, "hours": 8, "authorization_id": AUTHORIZATION}
    arguments.update(changes)
    return builder.compose_package(**arguments)


# Loads the observer's helper class without running the init script or Gradle.
READ_PLANS = """
def loader = new GroovyClassLoader()
loader.parseClass(new File(args[0]))
def policy = loader.loadClass('B1ObserverPolicy')
args.drop(1).each { name ->
    def path = new File(name).toPath()
    def digest = java.security.MessageDigest.getInstance('SHA-256').digest(path.toFile().bytes).encodeHex().toString()
    try {
        println('ACCEPTED ' + policy.readPlan(path, digest).taskGraph.size())
    } catch (org.gradle.api.GradleException refused) {
        println('REFUSED ' + refused.message)
    }
}
"""


class ControlPackageTest(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.root = guard.safe_path(Path(temporary.name).resolve())
        (self.root / "tmp/p05-b1-qualification").mkdir(parents=True)

    def test_signed_package_passes_every_launcher_check_for_each_stage(self):
        for stage in (3, 4, 5):
            with self.subTest(stage=stage):
                files = compose(stage)
                folder = builder.write_package(self.root, stage, files, "summary")
                signature, pin = signed_fixtures(files["director.json"])["good"]
                (folder / "director.p7s").write_bytes(signature)
                signed = (folder / "director.json").read_bytes()
                production.verify_cms(signed, signature, pin, ROOT / production.VERIFIER)
                order = production.validate_order(signed, stage, PRINCIPAL, START + timedelta(hours=1))
                production.require_unused(folder, order)
                argv, graph = validate_plan((folder / "plan.json").read_bytes(), order)
                self.assertEqual(PREFIX + SUFFIX[stage], argv)
                self.assertEqual(set(builder.approved_graph(ROOT, stage)["tasks"]), graph)
                self.assertEqual(order["preflightSha256"], guard.sha((folder / "preflight.json").read_bytes()))
                shutil.rmtree(folder)

    def test_unsigned_package_cannot_be_launched(self):
        folder = builder.write_package(self.root, 3, compose(3), "summary")
        self.assertFalse((folder / "director.p7s").exists())
        with self.assertRaisesRegex(ValueError, "stage evidence directory collision"):
            production.require_unused(folder, json.loads((folder / "director.json").read_bytes()))

    def test_placeholders_and_out_of_range_windows_are_refused(self):
        for name, changes in (("placeholder id", {"records": fixture_records(decisionId="<DIRECTOR-DECISION-ID>")}),
                              ("no records", {"records": {}}),
                              ("another toolchain", {"records": fixture_records(toolchain={"gradle": "9.0"})}),
                              ("stage not covered", {"records": fixture_records(stages=[3, 5])}),
                              ("too long", {"hours": 25}), ("empty window", {"hours": 0}),
                              ("negative window", {"hours": -1})):
            with self.subTest(name), self.assertRaises(ValueError):
                compose(4, **changes)

    def test_existing_stage_folder_is_never_overwritten(self):
        folder = builder.write_package(self.root, 4, compose(4), "first")
        before = {child.name: child.read_bytes() for child in folder.iterdir()}
        with self.assertRaisesRegex(ValueError, "already exists"):
            builder.write_package(self.root, 4, compose(4, hours=1), "second")
        self.assertEqual(before, {child.name: child.read_bytes() for child in folder.iterdir()})

    def test_summary_is_marked_unsigned_and_shows_what_will_be_approved(self):
        files = compose(5)
        text = builder.summary(files, builder.approved_graph(ROOT, 5), REGISTER)
        for expected in ("UNSIGNED PREPARATION - NOT AN AUTHORIZATION", guard.sha(files["director.json"]),
                         AUTHORIZATION, PRINCIPAL[1], "a" * 40, "fixture-risk", "fixture-advisory",
                         "fixture-distribution", "GHSA-r937-wjx7-w2jp", "PREDICTED_NOT_OBSERVED",
                         "216 tasks", ":math:engine-numeric:test", VALUES["distributionSha256"]):
            with self.subTest(expected=expected):
                self.assertIn(expected, text)

    # PG09-NB05.
    def test_task_graph_record_must_match_its_own_digest(self):
        record = self.root / builder.GRAPHS
        record.parent.mkdir(parents=True)
        data = json.loads((ROOT / builder.GRAPHS).read_bytes())
        data["stages"]["3"]["tasks"].append(":math:engine-numeric:test")
        record.write_text(json.dumps(data), encoding="utf-8")
        with self.assertRaisesRegex(ValueError, "task graph record"):
            builder.approved_graph(self.root, 3)

    # Regression for CAP11-F02: a downstream compile reads each upstream project's JAR.
    def test_stage_four_packages_every_project_the_numeric_compiles_read(self):
        def projects(module, configurations):
            script = (ROOT / "math" / module / "build.gradle.kts").read_text(encoding="utf-8")
            pattern = r'add\("(?:%s)", project\(":math:([a-z-]+)"\)\)' % configurations
            return set(re.findall(pattern, script))

        upstream = set()
        pending = projects("engine-numeric", "implementation|testImplementation")
        while pending:
            module = pending.pop()
            upstream.add(module)
            pending |= projects(module, "implementation") - upstream
        packaging = ("checkKotlinGradlePluginConfigurationErrors", "compileKotlin", "compileJava",
                     "processResources", "classes", "jar")
        expected = {f":math:{module}:{task}" for module in upstream | {"engine-numeric"} for task in packaging}
        expected.add(":math:engine-numeric:compileTestKotlin")
        self.assertEqual({"contracts", "parser", "engine-exact"}, upstream)
        self.assertEqual(sorted(expected), builder.approved_graph(ROOT, 4)["tasks"])

    def graph_record(self, change):
        record = self.root / builder.GRAPHS
        record.parent.mkdir(parents=True, exist_ok=True)
        data = json.loads((ROOT / builder.GRAPHS).read_bytes())
        change(data)
        record.write_text(json.dumps(data), encoding="utf-8")

    # Regression for CAP11-F06.
    def test_task_graph_record_must_be_sorted_bounded_and_of_the_known_schema(self):
        def unsorted(data):
            entry = data["stages"]["4"]
            entry["tasks"] = entry["tasks"][::-1]
            entry["sha256"] = guard.sha(json.dumps(entry["tasks"], separators=(",", ":")).encode())

        for message, change in (("not sorted", unsorted),
                                ("schema", lambda data: data.update(schema=True)),
                                ("size", lambda data: data.update(note="x" * 262144))):
            with self.subTest(message):
                self.graph_record(change)
                with self.assertRaisesRegex(ValueError, message):
                    builder.approved_graph(self.root, 4)

    def test_measured_inputs_satisfy_the_launcher_integrity_check(self):
        inputs = {guard.GUARD: "1" * 64, production.OBSERVER: "2" * 64, guard.WRAPPER: "3" * 64,
                  production.CLEANUP: production.CLEANUP_PIN, guard.WRAPPER_JAR: production.WRAPPER_JAR_PIN,
                  "distribution": "4" * 64, "workspaceState": "6" * 64}
        command = production.native_command(PREFIX + SUFFIX[4])
        environment = {"PATH": "fixture"}
        with patch.object(production, "require_stage_files"), patch.object(
                production, "inspect_git_configuration", return_value="f" * 64), patch.object(
                production, "require_build_configuration"), patch.object(
                production, "snapshot", return_value=("a" * 40, "b" * 40, inputs)), patch.object(
                production, "cached_pin_inventory", return_value={"approved": {}, "excluded": {}}), patch.object(
                production, "artifact_inputs", return_value=({}, {}, {})), patch.object(
                production, "windows_query", return_value=[["fixture.exe", "1", "Console", "1", "1 K"]]), patch.object(
                production, "executable_inventory", return_value={"java": "8" * 64}), patch.object(
                production.shutil, "disk_usage", return_value=shutil._ntuple_diskusage(10**12, 0, 10**12)):
            values, preflight = production.measure_inputs(4, command, environment)[:2]
            files = compose(4, values=values, preflight=preflight,
                            records=fixture_records(values["distributionSha256"]))
            order = production.validate_order(files["director.json"], 4, PRINCIPAL, START)
            production.verify_integrity(order, json.loads(files["preflight.json"]), command, environment)

    def test_observer_accepts_exactly_the_composed_plan_bytes(self):
        plans = []
        for stage in (3, 4, 5):
            plans.append(self.root / f"plan-{stage}.json")
            plans[-1].write_bytes(compose(stage)["plan.json"])
        plans.append(self.root / "plan-reformatted.json")
        plans[-1].write_text(json.dumps(json.loads(plans[0].read_bytes()), indent=1), encoding="utf-8")
        script = self.root / "read-plans.groovy"
        script.write_text(READ_PLANS, encoding="utf-8")
        result = subprocess.run([str(production.JDK / "bin/java.exe"), "-Dgroovy.grape.enable=false", "-cp",
                                 str(production.GRADLE_DISTRIBUTION / "lib") + "\\*", "groovy.ui.GroovyMain",
                                 str(script), str(ROOT / production.OBSERVER), *map(str, plans)],
                                capture_output=True, text=True, timeout=180, check=False)
        self.assertEqual(0, result.returncode, result.stderr)
        self.assertEqual(["ACCEPTED 1", "ACCEPTED 25", "ACCEPTED 216", "REFUSED B1: noncanonical plan or duplicate key"],
                         result.stdout.splitlines())

    def test_command_line_refuses_to_run_outside_the_canonical_workspace(self):
        result = subprocess.run([sys.executable, "-I", "-S", "-B", str(Path(builder.__file__)), "3", *RECORDS, "8"],
                                cwd=ROOT, capture_output=True, timeout=60, check=False)
        self.assertEqual(2, result.returncode)
        self.assertIn(b"canonical", result.stderr)


if __name__ == "__main__":
    unittest.main()

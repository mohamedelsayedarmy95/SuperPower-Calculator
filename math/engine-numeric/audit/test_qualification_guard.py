"""Host-only guard and synchronization cases. No executable build inputs."""

from concurrent.futures import ThreadPoolExecutor
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import unittest
from unittest.mock import patch

import qualification_guard as guard
from qualification_plan import CLEANUP, OBSERVER, PREFIX, SUFFIX, WORKSPACE, validate_graph

PS5 = r"C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe"
CANDIDATE = Path(guard.__file__).resolve().parents[3]


def fixture_git(root, *args, check=True):
    return subprocess.run([str(guard.GIT), "-c", "user.name=B1 Host Fixture",
                           "-c", "user.email=b1-fixture@example.invalid",
                           "-c", "commit.gpgSign=false", "-c", "core.fsmonitor=false", "-c", "core.autocrlf=false",
                           "-c", f"core.hooksPath={root / 'no-hooks'}", "-C", str(root), *args],
                          check=check, capture_output=True, text=True, timeout=12)


class QualificationGuardTest(unittest.TestCase):
    def setUp(self):
        self.tempdir = tempfile.TemporaryDirectory(prefix="b1-host-fixture-", dir=Path(WORKSPACE) / "tmp")
        self.addCleanup(self.tempdir.cleanup)
        self.fixture = Path(self.tempdir.name)
        self.project = self.fixture / "project"
        self.home = self.fixture / "gradle-home"
        self.scratch = self.fixture / "scratch"
        self.folder = self.fixture / "stage-4"
        for path in (self.project, self.scratch, self.folder):
            path.mkdir()
        for relative in (guard.GUARD, guard.WORKER, guard.CONTRACT, OBSERVER, CLEANUP, guard.WRAPPER_SETTINGS):
            dest = self.project / relative
            dest.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(CANDIDATE / relative, dest)
        (self.project / guard.WRAPPER).write_text("inert wrapper identity fixture", encoding="utf-8")
        (self.project / guard.WRAPPER_JAR).write_bytes(b"inert wrapper jar identity fixture")
        (self.project / ".gitignore").write_text("local.properties\nrogue.gradle\n", encoding="utf-8", newline="\n")
        entry = self.home / guard.CACHE_ENTRY
        launcher = entry / guard.DISTRIBUTION / "lib/gradle-launcher-8.9.jar"
        launcher.parent.mkdir(parents=True)
        launcher.write_bytes(b"inert distribution identity fixture")
        (entry / "gradle-8.9-bin.zip.ok").touch()
        fixture_git(self.project, "init", "--initial-branch=fixture")
        fixture_git(self.project, "add", "--all")
        fixture_git(self.project, "commit", "-m", "fixture")
        head, tree, inputs = guard.snapshot(self.project, self.home)
        self.argv = PREFIX + SUFFIX[4]
        self.tasks = [arg for arg in self.argv if arg.startswith(":")]
        self.preflight = guard.encoded({"status": "PASS", "launchCommit": head, "launchTree": tree,
                                        "inputSha256": guard.sha(guard.encoded(inputs))})
        self.plan = {"schema": 1, "stage": 4, "executor": guard.MOCK_EXECUTOR, "workspace": WORKSPACE,
                     "launchCommit": head, "launchTree": tree, "wrapperSha256": inputs[guard.WRAPPER],
                     "guardSha256": inputs[guard.GUARD], "observerSha256": inputs[OBSERVER],
                     "environmentSha256": guard.sha(guard.encoded(
                         guard.child_environment(self.home, self.scratch, os.environ))),
                     "preflightSha256": guard.sha(self.preflight),
                     "receipt": "tmp/p05-b1-qualification/stage-4/invocation.receipt",
                     "arguments": list(self.argv), "taskGraph": self.tasks}
        self.extra = {"mode": "MOCK_ONLY", "fixture": str(self.fixture), "probe": "pass"}
        (self.folder / "preflight.json").write_bytes(self.preflight)
        self.bind()

    def bind(self, plan_changes=None, authority_changes=None):
        plan = {**self.plan, **(plan_changes or {})}
        raw = guard.encoded(plan)
        authority = {**self.extra, **plan, "planSha256": guard.sha(raw), **(authority_changes or {})}
        (self.folder / "plan.json").write_bytes(raw)
        (self.folder / "mock-authority.json").write_bytes(guard.encoded(authority))

    def rejected(self, expected, inherited=None):
        with self.assertRaisesRegex(ValueError, expected):
            guard.substitute(4, self.fixture, inherited)
        self.assertFalse((self.folder / "mock-invocation.receipt").exists())

    def powershell(self, mode):
        return subprocess.run([PS5, "-NoLogo", "-NoProfile", "-NonInteractive", "-File",
                               str(CANDIDATE / guard.GUARD), "-Mode", mode, "-Stage", "4",
                               "-Fixture", str(self.fixture)], capture_output=True, text=True, timeout=40)

    # Regression for CAP10-F01 (inherited PATHEXT).
    def test_environment_identity_is_independent_of_the_launch_shell(self):
        # Windows PowerShell 5.1 appends .CPL to PATHEXT; other shells do not.
        inherited = {"SystemRoot": r"C:\Windows", "PATHEXT": ".COM;.EXE;.BAT;.CMD"}
        shell = guard.child_environment(self.home, self.scratch, inherited)
        powershell = guard.child_environment(self.home, self.scratch,
                                             {**inherited, "PATHEXT": ".COM;.EXE;.BAT;.CMD;.CPL"})
        self.assertEqual(shell, powershell)
        self.assertEqual(".COM;.EXE;.BAT;.CMD", shell["PATHEXT"])

    def test_exact_vector_through_windows_powershell_51(self):
        result = self.powershell("Substitute")
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertEqual(list(self.argv), json.loads((self.folder / "substitute.log").read_bytes()))
        receipt = json.loads((self.folder / "mock-invocation.receipt").read_bytes())
        self.assertEqual(self.plan["launchTree"], receipt["launchTree"])
        self.assertEqual("SUBSTITUTE", receipt["mode"])
        self.assertFalse((self.project / self.plan["receipt"]).exists())

    def test_changed_missing_reordered_and_appended_arguments(self):
        for changed in (["--online", *self.argv[1:]], list(self.argv[1:]),
                        list(reversed(self.argv)), [*self.argv, "--refresh-dependencies"]):
            with self.subTest(changed=changed):
                self.bind({"arguments": changed})
                self.rejected("argument vector differs")

    def test_wrong_stage(self):
        self.bind({"stage": 5})
        self.rejected("wrong mock stage")

    def test_wrong_executor(self):
        self.bind({"executor": "other executor"})
        self.rejected("executor")

    def test_wrong_launch_identity(self):
        self.bind({"launchTree": "b" * 40})
        self.rejected("actual launch identity differs")

    def test_incorrect_plan_digest(self):
        self.bind(authority_changes={"planSha256": "b" * 64})
        self.rejected("plan digest differs")

    def test_incorrect_wrapper_or_observer_identity(self):
        for key in ("wrapperSha256", "observerSha256", "guardSha256"):
            with self.subTest(key=key):
                self.bind({key: "b" * 64})
                self.rejected("actual .* identity differs")

    def test_modified_environment_and_injected_options(self):
        self.rejected("approved environment differs", {**os.environ, "JAVA_HOME": "changed"})
        for name in ("JAVA_OPTS", "GRADLE_OPTS", "JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS",
                     "_JAVA_OPTIONS", "ORG_GRADLE_PROJECT_test", "CALCULATOR_B1_PLAN"):
            with self.subTest(name=name):
                self.rejected("unauthorized option", {**os.environ, name: "fixture-option"})

    def test_unauthorized_init_input(self):
        (self.home / "init.gradle.kts").write_text("// unapproved fixture", encoding="utf-8")
        self.rejected("unauthorized Gradle init")

    def test_ignored_build_input_and_modified_distribution(self):
        rogue = self.project / "rogue.gradle"
        rogue.write_text("// unapproved fixture", encoding="utf-8")
        self.rejected("unauthorized ignored build configuration")
        rogue.unlink()
        launcher = self.home / guard.CACHE_ENTRY / guard.DISTRIBUTION / "lib/gradle-launcher-8.9.jar"
        launcher.write_bytes(b"changed inert fixture")
        self.rejected("bound preflight inputs differ")

    def add_file(self, relative, content="fixture"):
        path = self.project / relative
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(content, encoding="utf-8", newline="\n")
        return path

    def inputs(self):
        return guard.snapshot(self.project, self.home)[2]

    # Regression for CAP11-F04.
    def test_inputs_concealed_by_a_local_exclude_are_rejected(self):
        with (self.project / ".git/info/exclude").open("a", encoding="utf-8") as exclude:
            exclude.write("\nHidden*\nhidden*\n*-hidden.xml\n__pycache__/\n*.pro\nlibs/\n")
        for relative in ("app/src/main/java/Hidden.kt", "math/parser/src/test/kotlin/Hidden.kt",
                         "math/engine-numeric/src/main/java/Hidden.java", "app/src/main/res/values/hidden.xml",
                         "app/src/debug/AndroidManifest-hidden.xml", "core/designsystem/src/main/resources/hidden",
                         "app/hidden-rules.pro", "app/libs/hidden.jar", "buildSrc/Hidden.kt",
                         "math/engine-numeric/audit/__pycache__/qualification_plan.cpython-315.pyc"):
            path = self.add_file(relative)
            with self.subTest(relative), self.assertRaisesRegex(ValueError, "concealed input"):
                self.inputs()
            path.unlink()
        self.inputs()

    # Regression for CAP11-F04.
    def test_inputs_concealed_by_a_user_level_ignore_file_are_rejected(self):
        profile = self.fixture / "profile"
        (profile / "git").mkdir(parents=True)
        (profile / "git/ignore").write_text("Hidden.kt\n", encoding="utf-8", newline="\n")
        self.add_file("app/src/main/java/Hidden.kt")
        with patch.dict(os.environ, {"XDG_CONFIG_HOME": str(profile)}):
            with self.assertRaisesRegex(ValueError, "dirty|concealed input"):
                self.inputs()

    # Regression for CAP11-F04.
    def test_an_index_flag_cannot_hide_a_changed_tracked_file(self):
        for flag in ("--assume-unchanged", "--skip-worktree"):
            wrapper = self.project / guard.WRAPPER
            original = wrapper.read_bytes()
            fixture_git(self.project, "update-index", flag, guard.WRAPPER)
            wrapper.write_text("changed behind the index", encoding="utf-8")
            with self.subTest(flag), self.assertRaisesRegex(ValueError, "index flag"):
                self.inputs()
            wrapper.write_bytes(original)
            fixture_git(self.project, "update-index", flag.replace("--", "--no-"), guard.WRAPPER)
        self.inputs()

    # Regression for CAP11-F04.
    def test_known_local_state_is_preserved_and_bound_into_the_inputs(self):
        with (self.project / ".git/info/exclude").open("a", encoding="utf-8") as exclude:
            exclude.write("\nbuild/\n.gradle/\n.kotlin/\n.idea/\ntmp/\n")
        before = self.inputs()
        for relative in ("tmp/evidence.log", ".idea/workspace.xml"):
            self.add_file(relative)
        self.assertEqual(before, self.inputs())
        for relative in ("app/build/state.bin", ".gradle/8.9/state.bin", ".kotlin/sessions/state"):
            earlier = self.inputs()
            path = self.add_file(relative)
            with self.subTest(relative):
                self.assertNotEqual(earlier, self.inputs())
            self.assertTrue(path.is_file())
        earlier = self.inputs()
        self.add_file(".git/info/exclude", "tmp/\nbuild/\n.gradle/\n.kotlin/\n.idea/\n")
        self.assertNotEqual(earlier, self.inputs())

    # Regression for CAP11-F04.
    def test_every_included_module_has_its_build_folder_listed(self):
        settings = (CANDIDATE / "settings.gradle.kts").read_text(encoding="utf-8")
        modules = re.findall(r'^include\("(:[^"]+)"\)', settings, re.MULTILINE)
        self.assertEqual({"build", ".gradle", ".kotlin", *(m[1:].replace(":", "/") + "/build" for m in modules)},
                         set(guard.BUILD_STATE_ROOTS))

    def test_missing_wrapper_cache_marker(self):
        (self.home / guard.CACHE_ENTRY / "gradle-8.9-bin.zip.ok").unlink()
        with self.assertRaises(FileNotFoundError):
            guard.substitute(4, self.fixture)
        self.assertFalse((self.folder / "mock-invocation.receipt").exists())

    def test_missing_additional_and_processing_tasks(self):
        expected = frozenset(self.tasks)
        for tasks in (self.tasks[:-1], [*self.tasks, ":app:lint"], [*self.tasks, ":app:kaptDebug"],
                      [*self.tasks, ":app:kspDebug"], [*self.tasks, self.tasks[0]], [":bad path"]):
            with self.subTest(tasks=tasks), self.assertRaises(ValueError):
                validate_graph(expected, tasks)
        validate_graph(expected, list(reversed(self.tasks)))
        self.bind({"taskGraph": self.tasks[:-1]})
        self.rejected("missing entry task")
        self.bind({"taskGraph": [*self.tasks, ":app:kspDebug"]})
        self.rejected("annotation processing")

    def test_reparse_directory_is_rejected(self):
        link = self.home / "init.d"
        action = ("$null = New-Item -ItemType Junction -Path $env:P05_B1_FIXTURE_LINK "
                  "-Value $env:P05_B1_FIXTURE_TARGET -ErrorAction Stop")
        env = {**os.environ, "P05_B1_FIXTURE_LINK": str(link), "P05_B1_FIXTURE_TARGET": str(self.scratch)}
        result = subprocess.run([PS5, "-NoProfile", "-NonInteractive", "-Command", action],
                                env=env, capture_output=True, text=True, timeout=15)
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        self.rejected("unsafe reparse path")

    def test_replayed_receipt_is_rejected(self):
        self.assertEqual(0, guard.substitute(4, self.fixture))
        before = guard.file_digest(self.folder / "mock-invocation.receipt")
        with self.assertRaisesRegex(ValueError, "already consumed"):
            guard.substitute(4, self.fixture)
        self.assertEqual(before, guard.file_digest(self.folder / "mock-invocation.receipt"))

    def test_concurrent_receipt_has_one_winner(self):
        def attempt():
            try:
                return guard.substitute(4, self.fixture)
            except ValueError as error:
                return str(error)
        with ThreadPoolExecutor(max_workers=2) as pool:
            outcomes = list(pool.map(lambda _: attempt(), range(2)))
        self.assertCountEqual([0, "mock receipt already consumed"], outcomes)

    def test_spawn_error_after_receipt_is_recorded(self):
        actual_run = subprocess.run

        def fail_probe(command, *args, **kwargs):
            if "--substitute-probe" in command:
                self.assertTrue((self.folder / "mock-invocation.receipt").is_file())
                raise OSError("simulated local spawn failure")
            return actual_run(command, *args, **kwargs)

        with patch.object(guard.subprocess, "run", side_effect=fail_probe):
            with self.assertRaisesRegex(OSError, "simulated local spawn"):
                guard.substitute(4, self.fixture)
        result = json.loads((self.folder / "substitute-outcome.json").read_bytes())
        self.assertEqual("OSError", result["error"])
        self.assertTrue((self.folder / "substitute.log").exists())
        with self.assertRaisesRegex(ValueError, "consumed"):
            guard.substitute(4, self.fixture)

    def test_partial_output_survives_nonzero_substitute(self):
        self.bind(authority_changes={"probe": "partial-failure"})
        self.assertEqual(7, guard.substitute(4, self.fixture))
        self.assertIn(b"substitute partial output", (self.folder / "substitute.log").read_bytes())
        result = json.loads((self.folder / "substitute-outcome.json").read_bytes())
        self.assertEqual(7, result["exitCode"])
        self.assertEqual(guard.file_digest(self.folder / "substitute.log"), result["logSha256"])

    def test_real_entry_refuses_even_with_mock_authority(self):
        result = self.powershell("Production")
        self.assertNotEqual(0, result.returncode)
        self.assertIn("production activation is blocked", result.stderr)
        self.assertFalse((self.folder / "mock-invocation.receipt").exists())

    def test_substitute_rejects_untrusted_production_mode(self):
        self.bind(authority_changes={"mode": "DIRECTOR"})
        self.rejected("wrong mock stage, executor or authority")


class SyntheticSyncTest(unittest.TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory(prefix="b1-sync-fixture-", dir=Path(WORKSPACE) / "tmp")
        self.addCleanup(directory.cleanup)
        self.root = Path(directory.name)
        fixture_git(self.root, "init", "--initial-branch=base")
        self.put(".gitignore", "*.ignored\n")
        self.put("seed", "local baseline")
        self.commit("baseline")
        self.base = self.head()
        fixture_git(self.root, "switch", "-c", "incoming")

    def put(self, name, text):
        path = self.root / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text, encoding="utf-8")

    def commit(self, message):
        fixture_git(self.root, "add", "--all")
        fixture_git(self.root, "commit", "-m", message)

    def head(self):
        return fixture_git(self.root, "rev-parse", "HEAD").stdout.strip()

    def incoming(self, name):
        self.put(name, "reviewed incoming bytes")
        fixture_git(self.root, "add", "-f", "--", name)
        self.commit("incoming")
        tip = self.head()
        fixture_git(self.root, "switch", "base")
        return tip

    def integrate(self, tip):
        return fixture_git(self.root, "merge", "--ff-only", "--no-overwrite-ignore", tip, check=False)

    def assert_collision(self, tip, user_path):
        self.put(user_path, "local bytes")
        self.put("keep", "unrelated local bytes")
        result = self.integrate(tip)
        self.assertNotEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertEqual(self.base, self.head())
        self.assertEqual("local bytes", (self.root / user_path).read_text(encoding="utf-8"))
        self.assertEqual("unrelated local bytes", (self.root / "keep").read_text(encoding="utf-8"))

    def test_ignored_collision(self):
        self.assert_collision(self.incoming("collision.ignored"), "collision.ignored")

    def test_untracked_collision(self):
        self.assert_collision(self.incoming("collision.txt"), "collision.txt")

    def test_file_collides_with_incoming_directory(self):
        self.assert_collision(self.incoming("shape/nested"), "shape")

    def test_directory_collides_with_incoming_file(self):
        self.assert_collision(self.incoming("shape"), "shape/nested")

    def test_unrelated_files_survive_safe_fast_forward(self):
        tip = self.incoming("approved.txt")
        self.put("unrelated", "untracked bytes")
        self.put("other.ignored", "ignored bytes")
        result = self.integrate(tip)
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertEqual(tip, self.head())
        self.assertEqual("untracked bytes", (self.root / "unrelated").read_text(encoding="utf-8"))
        self.assertEqual("ignored bytes", (self.root / "other.ignored").read_text(encoding="utf-8"))

    def test_divergence_refuses_fast_forward(self):
        tip = self.incoming("approved.txt")
        self.put("local.txt", "local commit")
        self.commit("local")
        before = self.head()
        result = self.integrate(tip)
        self.assertNotEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertEqual(before, self.head())
        self.assertEqual("local commit", (self.root / "local.txt").read_text(encoding="utf-8"))

"""Stage four class output is preserved by a verified move. Fixtures only."""

from datetime import datetime, timedelta, timezone
import json
import os
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch

import production_qualification as production
import qualification_guard as guard
import stage_transition as transition
from qualification_plan import WORKSPACE
from test_production_qualification import order_fixture, record_fixtures, signed_fixtures

PRINCIPAL = (r"FIXTURE\host", "S-1-5-21-1-2-3-1000")
STAMP = "%Y-%m-%dT%H:%M:%SZ"
PLAN, PREFLIGHT = b"fixture plan", b"fixture preflight"
CANDIDATE = Path(__file__).resolve().parents[3]
CHILD = (sys.executable, "-I", "-S", "-B", "-c", "print('fixture compile')")


# PG09-NB04: stage five needs an absent class tree without losing stage four output.
class StageTransitionTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        now = datetime.now(timezone.utc)
        cls.order = {**order_fixture(4), "planSha256": guard.sha(PLAN), "preflightSha256": guard.sha(PREFLIGHT),
                     "validFromUtc": (now - timedelta(minutes=5)).strftime(STAMP),
                     "validUntilUtc": (now + timedelta(hours=1)).strftime(STAMP)}
        cls.signed = guard.encoded(cls.order)
        cls.signature, cls.pin = signed_fixtures(cls.signed)["good"]

    def setUp(self):
        redirect = patch.object(transition, "ROOT", CANDIDATE)  # the reviewed verifier under test
        redirect.start()
        self.addCleanup(redirect.stop)
        temporary = tempfile.TemporaryDirectory(prefix="pg-move-", dir=Path(WORKSPACE) / "tmp")
        self.addCleanup(temporary.cleanup)
        self.workspace = Path(temporary.name)
        self.classes = self.workspace / "math/engine-numeric/build/classes"
        self.evidence = self.workspace / "tmp/p05-b1-qualification"
        self.archive = self.evidence / "stage-4-classes-archive"
        self.stage = self.evidence / "stage-4"
        self.main = self.write(self.classes / "kotlin/main/pkg/Value.class", b"main bytes")
        self.test = self.write(self.classes / "kotlin/test/pkg/ValueTest.class", b"test bytes")
        for name, content in (("director.json", self.signed), ("director.p7s", self.signature),
                              ("plan.json", PLAN), ("preflight.json", PREFLIGHT),
                              *record_fixtures(self.order).items()):
            self.write(self.stage / name, content)
        production.execute_once(self.stage, self.order, CHILD, dict(os.environ), self.workspace, self.capture)

    def capture(self, start_ns, finish_ns):
        """The two records a successful stage four leaves, in the launcher's own shape."""
        outputs = {"pkg/Value.class": guard.file_digest(self.main)}
        guard.save_json(self.stage / "output-capture.json",
                        {"schema": 1, "launchCommit": self.order["launchCommit"],
                         "launchTree": self.order["launchTree"], "outputs": outputs,
                         "compileLogSha256": guard.file_digest(self.stage / "stdout.log"),
                         "compileReceiptSha256": guard.file_digest(self.stage / "invocation.receipt")})
        guard.save_json(self.stage / "output-measurements.json",
                        {"schema": 1, "authorizationId": self.order["authorizationId"], "stage": 4,
                         "spawnStartNs": start_ns, "childExitNs": finish_ns,
                         "files": {"pkg/Value.class": {"bytes": 10, "sha256": outputs["pkg/Value.class"]}},
                         "captureSha256": guard.file_digest(self.stage / "output-capture.json"),
                         "stderrSha256": guard.file_digest(self.stage / "stderr.log")})

    def write(self, path, content):
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(content)
        return path

    def alter(self, name, **changes):
        record = json.loads((self.stage / name).read_bytes())
        (self.stage / name).write_bytes(guard.encoded({**record, **changes}))

    def reseal(self):
        """Recompute the inventory, so a test reaches the check behind it."""
        inventory = {path.name: {"bytes": path.stat().st_size, "sha256": guard.file_digest(path)}
                     for path in self.stage.iterdir() if path.name != "evidence-inventory.json"}
        (self.stage / "evidence-inventory.json").write_bytes(guard.encoded(inventory))

    def move(self, pin=None):
        return transition.archive_stage_four_classes(self.workspace, PRINCIPAL, pin or self.pin)

    def refused(self, message, pin=None):
        with self.assertRaisesRegex(ValueError, message):
            self.move(pin)
        self.assertTrue(self.main.is_file(), "a refused transition must leave the outputs in place")
        self.assertFalse(os.path.lexists(self.evidence / "stage-4-classes-archive.json"))

    def test_moves_the_whole_class_tree_and_records_its_lineage(self):
        digests = {"kotlin/main/pkg/Value.class": guard.file_digest(self.main),
                   "kotlin/test/pkg/ValueTest.class": guard.file_digest(self.test)}
        manifest = self.move()
        self.assertFalse(self.classes.exists())
        self.assertEqual(b"main bytes", (self.archive / "kotlin/main/pkg/Value.class").read_bytes())
        self.assertEqual(digests, {name: item["sha256"] for name, item in manifest["files"].items()})
        self.assertEqual(manifest, json.loads(self.evidence.joinpath("stage-4-classes-archive.json").read_bytes()))
        self.assertEqual(self.order["authorizationId"], manifest["authorizationId"])
        self.assertEqual(guard.file_digest(self.stage / "evidence-inventory.json"),
                         manifest["evidenceInventorySha256"])

    # Regression for CAP11-F07 and for everything below that starts with a reseal.
    def test_an_unsigned_or_differently_signed_lineage_is_not_archived(self):
        self.refused("signature or trust anchor", pin="f" * 64)
        with self.assertRaisesRegex(ValueError, "trust anchor is not provisioned"):
            transition.archive_stage_four_classes(self.workspace, PRINCIPAL, None)
        (self.stage / "director.p7s").write_bytes(b"not a signature")
        self.reseal()
        self.refused("signature or trust anchor")

    def test_a_replaced_decision_record_is_refused_even_when_resealed(self):
        record = json.loads((self.stage / "risk-record.json").read_bytes())
        (self.stage / "risk-record.json").write_bytes(guard.encoded({**record, "stages": [4]}))
        self.reseal()
        self.refused("differs from the signed digest")

    def test_the_stage_folder_must_hold_exactly_the_sealed_files(self):
        self.write(self.stage / "extra.json", b"{}")
        self.refused("stage four evidence files differ")
        (self.stage / "extra.json").unlink()
        (self.stage / "outcome.json").rename(self.stage / "Outcome.json")
        self.refused("stage four evidence files differ")
        (self.stage / "Outcome.json").rename(self.stage / "outcome.json")
        (self.stage / "evidence-inventory.json").unlink()
        self.refused("stage four evidence files differ")

    def test_a_changed_file_that_the_inventory_does_not_match_is_refused(self):
        (self.stage / "stdout.log").write_bytes(b"rewritten log")
        self.refused("differs from the sealed inventory")

    def test_a_resealed_but_inconsistent_chain_is_refused(self):
        other = "0f0e0d0c-330f-43d8-aaf7-e0f96a030767"
        for name, changes, message in (
                ("invocation.receipt", {"authorizationId": other}, "receipt"),
                ("invocation.receipt", {"directorOrderSha256": "0" * 64}, "receipt"),
                ("invocation.receipt", {"startedUtc": "2020-01-01T00:00:00+00:00"}, "validity window"),
                ("outcome.json", {"exitCode": 1}, "not captured"),
                ("outcome.json", {"status": "CHILD_FAILED"}, "not captured"),
                ("outcome.json", {"authorizationId": other}, "not captured"),
                ("output-capture.json", {"compileReceiptSha256": "0" * 64}, "capture"),
                ("output-capture.json", {"launchCommit": "c" * 40}, "capture"),
                ("output-measurements.json", {"captureSha256": "0" * 64}, "measurements"),
                ("output-measurements.json", {"childExitNs": 1}, "measurements"),
                ("output-measurements.json", {"files": {}}, "measurements")):
            with self.subTest(name=name, changes=changes):
                original = (self.stage / name).read_bytes()
                self.alter(name, **changes)
                self.reseal()
                self.refused(message)
                (self.stage / name).write_bytes(original)
        self.reseal()
        self.move()

    def test_a_replaced_compile_log_is_refused_even_when_resealed(self):
        (self.stage / "stdout.log").write_bytes(b"rewritten log")
        self.reseal()
        self.refused("capture")

    def test_changed_or_extra_main_output_is_not_archived(self):
        self.main.write_bytes(b"substituted")
        self.refused("differ from the stage four capture")
        self.main.write_bytes(b"main bytes")
        self.write(self.classes / "kotlin/main/pkg/Added.class", b"later")
        self.refused("differ from the stage four capture")

    def test_existing_archive_or_manifest_is_never_replaced(self):
        self.archive.mkdir()
        with self.assertRaisesRegex(ValueError, "already exists"):
            self.move()
        self.archive.rmdir()
        self.write(self.evidence / "stage-4-classes-archive.json", b"{}")
        with self.assertRaisesRegex(ValueError, "already exists"):
            self.move()
        self.assertTrue(self.main.is_file())

    def test_move_that_changes_bytes_is_reported_and_keeps_both_names_auditable(self):
        real = transition.os.rename

        def corrupt(source, destination):
            real(source, destination)
            (Path(destination) / "kotlin/test/pkg/ValueTest.class").write_bytes(b"altered in flight")

        with patch.object(transition.os, "rename", side_effect=corrupt):
            with self.assertRaisesRegex(ValueError, "changed during the move"):
                self.move()
        self.assertTrue(self.archive.is_dir())
        self.assertFalse(self.evidence.joinpath("stage-4-classes-archive.json").exists())


if __name__ == "__main__":
    unittest.main()

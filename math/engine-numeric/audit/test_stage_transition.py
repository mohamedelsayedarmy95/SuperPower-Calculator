"""Stage four class output is preserved by a verified move. Fixtures only."""

import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

import qualification_guard as guard
import stage_transition as transition
from qualification_plan import WORKSPACE


# PG09-NB04: stage five needs an absent class tree without losing stage four output.
class StageTransitionTest(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory(prefix="pg-move-", dir=Path(WORKSPACE) / "tmp")
        self.addCleanup(temporary.cleanup)
        self.workspace = Path(temporary.name)
        self.classes = self.workspace / "math/engine-numeric/build/classes"
        self.evidence = self.workspace / "tmp/p05-b1-qualification"
        self.archive = self.evidence / "stage-4-classes-archive"
        self.main = self.write(self.classes / "kotlin/main/pkg/Value.class", b"main bytes")
        self.test = self.write(self.classes / "kotlin/test/pkg/ValueTest.class", b"test bytes")
        stage = self.evidence / "stage-4"
        stage.mkdir(parents=True)
        self.write(stage / "outcome.json", guard.encoded({"stage": 4, "status": "CAPTURED"}))
        self.write(stage / "output-capture.json",
                   guard.encoded({"outputs": {"pkg/Value.class": guard.file_digest(self.main)}}))

    def write(self, path, content):
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(content)
        return path

    def refused(self, message):
        with self.assertRaisesRegex(ValueError, message):
            transition.archive_stage_four_classes(self.workspace)
        self.assertTrue(self.main.is_file(), "a refused transition must leave the outputs in place")

    def test_moves_the_whole_class_tree_and_seals_its_inventory(self):
        digests = {"kotlin/main/pkg/Value.class": guard.file_digest(self.main),
                   "kotlin/test/pkg/ValueTest.class": guard.file_digest(self.test)}
        manifest = transition.archive_stage_four_classes(self.workspace)
        self.assertFalse(self.classes.exists())
        self.assertEqual(b"main bytes", (self.archive / "kotlin/main/pkg/Value.class").read_bytes())
        self.assertEqual(digests, {name: item["sha256"] for name, item in manifest["files"].items()})
        self.assertEqual(manifest, json.loads(self.evidence.joinpath("stage-4-classes-archive.json").read_bytes()))

    def test_requires_a_captured_stage_four(self):
        self.write(self.evidence / "stage-4/outcome.json", guard.encoded({"stage": 4, "status": "CHILD_FAILED"}))
        self.refused("not captured")

    def test_changed_or_extra_main_output_is_not_archived(self):
        self.main.write_bytes(b"substituted")
        self.refused("differ from the stage four capture")
        self.main.write_bytes(b"main bytes")
        self.write(self.classes / "kotlin/main/pkg/Added.class", b"later")
        self.refused("differ from the stage four capture")

    def test_existing_archive_or_manifest_is_never_replaced(self):
        self.archive.mkdir()
        self.refused("already exists")
        self.archive.rmdir()
        self.write(self.evidence / "stage-4-classes-archive.json", b"{}")
        self.refused("already exists")

    def test_move_that_changes_bytes_is_reported_and_keeps_both_names_auditable(self):
        real = transition.os.rename

        def corrupt(source, destination):
            real(source, destination)
            (Path(destination) / "kotlin/test/pkg/ValueTest.class").write_bytes(b"altered in flight")

        with patch.object(transition.os, "rename", side_effect=corrupt):
            with self.assertRaisesRegex(ValueError, "changed during the move"):
                transition.archive_stage_four_classes(self.workspace)
        self.assertTrue(self.archive.is_dir())
        self.assertFalse(self.evidence.joinpath("stage-4-classes-archive.json").exists())


if __name__ == "__main__":
    unittest.main()

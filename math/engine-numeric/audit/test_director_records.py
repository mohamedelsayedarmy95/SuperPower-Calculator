"""Decision records are checked for bytes and content. Every record is a fixture."""

from datetime import datetime, timezone
import json
from pathlib import Path
import unittest
from unittest.mock import patch

import director_records
import production_qualification as production
import qualification_guard as guard
from qualification_plan import WORKSPACE
from test_production_qualification import order_fixture, record_fixtures, with_records

ROOT = Path(__file__).resolve().parents[3]
REGISTER = (ROOT / director_records.REGISTER).read_bytes()


# Regression for CAP11-F06.
class DirectorRecordTest(unittest.TestCase):
    def check(self, records, order=None, register=REGISTER):
        order = order or with_records(order_fixture(), records)
        director_records.require_records(order, records, register)

    def altered(self, name, **changes):
        records = record_fixtures(order_fixture())
        record = json.loads(records[name])
        return {**records, name: guard.encoded({**record, **changes})}

    def test_records_matching_the_order_are_accepted(self):
        self.check(record_fixtures(order_fixture()))

    def test_bytes_that_the_order_did_not_name_are_refused(self):
        records = record_fixtures(order_fixture())
        for name in records:
            with self.subTest(name), self.assertRaisesRegex(ValueError, "signed digest"):
                self.check({**records, name: records[name] + b" "}, order_fixture())

    def test_content_outside_the_signed_scope_is_refused(self):
        for name in director_records.RECORD_FILES:
            for label, changes in (("schema", {"schema": True}), ("kind", {"kind": "DIRECTOR"}),
                                   ("mission", {"mission": "other"}), ("decision", {"decision": "ACCEPT"}),
                                   ("subject", {"subject": "everything"}), ("digest", {"subjectSha256": "0" * 63}),
                                   ("toolchain", {"toolchain": {**director_records.TOOLCHAIN, "jdk": "21"}}),
                                   ("extra field", {"note": "x"}), ("no stages", {"stages": []}),
                                   ("unknown stage", {"stages": [4, 6]}), ("repeated stage", {"stages": [4, 4]}),
                                   ("other stage", {"stages": [3]})):
                with self.subTest(name=name, label=label), self.assertRaisesRegex(ValueError, name):
                    self.check(self.altered(name, **changes))

    def test_a_duplicate_key_is_refused(self):
        records = record_fixtures(order_fixture())
        name = "risk-record.json"
        records[name] = records[name][:-1] + b',"schema":1}'
        with self.assertRaisesRegex(ValueError, "duplicate"):
            self.check(records)

    def test_a_record_covers_the_register_and_distribution_it_was_written_for(self):
        records = record_fixtures(order_fixture())
        changed = json.loads(REGISTER)
        changed["advisories"].pop()
        with self.assertRaisesRegex(ValueError, "outside the signed scope"):
            self.check(records, register=guard.encoded(changed))
        order = {**with_records(order_fixture(), records), "distributionSha256": "1" * 64}
        with self.assertRaisesRegex(ValueError, "distribution-record"):
            self.check(records, order)

    def test_the_register_is_sorted_unique_and_names_the_known_advisories(self):
        names = director_records.advisory_identifiers(REGISTER)
        for known in ("CVE-2026-53914", "GHSA-35pj-rg5r-8rpv", "GHSA-pcp8-98xm-c6pr",
                      "GHSA-xwqc-3h47-hg64", "GHSA-mvvg-497x-hmj8"):
            self.assertIn(known, names)
        data = json.loads(REGISTER)
        data["advisories"].reverse()
        with self.assertRaisesRegex(ValueError, "sorted and unique"):
            director_records.advisory_identifiers(guard.encoded(data))


class CanonicalWorkspaceTest(unittest.TestCase):
    def test_a_workspace_path_in_another_case_is_refused(self):
        script = WORKSPACE + r"\math\engine-numeric\audit\production_qualification.py"
        with patch.object(production.Path, "cwd", return_value=Path(WORKSPACE)):
            production.require_canonical_workspace(script)
        with patch.object(production.Path, "cwd", return_value=Path(WORKSPACE.lower())):
            with self.assertRaisesRegex(ValueError, "canonical"):
                production.require_canonical_workspace(script)


if __name__ == "__main__":
    unittest.main()

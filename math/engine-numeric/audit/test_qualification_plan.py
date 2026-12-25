"""Authored host tests of the pure stage contract; not a guard launch."""
import hashlib
import json
import unittest
from qualification_plan import PREFIX, SUFFIX, WORKSPACE, validate_plan, validate_graph


def fixture(stage=4):
    args = list(PREFIX + SUFFIX[stage])
    return {"schema": 1, "stage": stage, "executor": "qualified executor",
            "launchCommit": "a"*40, "launchTree": "b"*40, "workspace": WORKSPACE,
            "wrapperSha256": "1"*64, "environmentSha256": "2"*64,
            "guardSha256": "3"*64, "observerSha256": "4"*64, "preflightSha256": "5"*64,
            "receipt": f"tmp/p05-b1-qualification/stage-{stage}/invocation.receipt",
            "arguments": args, "taskGraph": [x for x in args if x.startswith(":")]}


def bind(plan):
    raw = json.dumps(plan).encode()
    return raw, {**plan, "planSha256": hashlib.sha256(raw).hexdigest()}


class QualificationPlanTest(unittest.TestCase):
    def test_all_three_exact_vectors(self):
        for stage in SUFFIX:
            plan = fixture(stage)
            argv, graph = validate_plan(*bind(plan))
            self.assertEqual(PREFIX + SUFFIX[stage], argv)
            validate_graph(graph, list(reversed(plan["taskGraph"])))

    def test_changed_resealed_arguments_are_not_admitted(self):
        for stage in SUFFIX:
            for mutation in (lambda a: a + ["--refresh-dependencies"],
                             lambda a: a[1:], lambda a: a[:-1] + [":app:assembleRelease"],
                             lambda a: list(reversed(a))):
                plan = fixture(stage)
                plan["arguments"] = mutation(plan["arguments"])
                with self.assertRaises(ValueError):
                    validate_plan(*bind(plan))

    def test_wrong_authority_or_digest_is_refused(self):
        raw, authority = bind(fixture())
        for key, wrong in (("stage", 5), ("launchTree", "c"*40),
                           ("executor", "other"), ("planSha256", "0"*64)):
            with self.assertRaises(ValueError):
                validate_plan(raw, {**authority, key: wrong})

    def test_task_graph_is_exact_and_disallows_processing(self):
        plan = fixture()
        _, graph = validate_plan(*bind(plan))
        for observed in (plan["taskGraph"][:-1], plan["taskGraph"] + [":app:test"],
                         plan["taskGraph"] + [plan["taskGraph"][0]]):
            with self.assertRaises(ValueError):
                validate_graph(graph, observed)
        plan["taskGraph"].append(":math:engine-numeric:kaptKotlin")
        with self.assertRaises(ValueError):
            validate_plan(*bind(plan))

    def test_unknown_duplicate_key_and_wrong_receipt_are_refused(self):
        for key, value in (("extra", True), ("receipt", "outside.receipt")):
            plan = {**fixture(), key: value}
            with self.assertRaises(ValueError):
                validate_plan(*bind(plan))
        raw, authority = bind(fixture())
        raw = raw[:-1] + b', "schema": 1}'
        with self.assertRaises(ValueError):
            validate_plan(raw, {**authority, "planSha256": hashlib.sha256(raw).hexdigest()})


if __name__ == "__main__":
    unittest.main()

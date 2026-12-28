"""Structured Director decisions, each bound by digest into the signed order.

A record states what was decided and about exactly which bytes. Nothing here
creates a record or supplies a default: without the Director's own files no
package can be composed and nothing can launch.
"""
from qualification_guard import encoded, parse_object, require, sha
from qualification_plan import SUFFIX

REGISTER = "gradle/qualification/p05-b1-advisory-register.json"
TOOLCHAIN = {"agp": "8.7.3", "gradle": "8.9", "jdk": "17", "kotlin": "2.1.0"}
# Order field: (record file, decision, subject).
DECISIONS = {
    "riskDisposition": ("risk-record.json", "BOUNDED_OFFLINE_ACCEPT", "CVE-2026-53914"),
    "advisoryDisposition": ("advisory-record.json", "BOUNDED_OFFLINE_ACCEPT", "TOOLCHAIN_ADVISORY_REGISTER"),
    "distributionDisposition": ("distribution-record.json", "APPROVED_EXTRACTED_INVENTORY", "Gradle-8.9"),
}
RECORD_FILES = frozenset(name for name, _, _ in DECISIONS.values())


def advisory_identifiers(register):
    """Every identifier and alias the register names, in a checked order."""
    data = parse_object(register)
    entries = data.get("advisories")
    require(type(data.get("schema")) is int and data["schema"] == 1 and isinstance(entries, list) and entries,
            "advisory register schema differs")
    primary = [entry["id"] for entry in entries]
    require(primary == sorted(set(primary)), "advisory register entries are not sorted and unique")
    names = frozenset(name for entry in entries for name in (entry["id"], *entry["aliases"]))
    require("CVE-2026-53914" in names, "advisory register omits the Kotlin build tool advisory")
    return names


def require_records(order, records, register):
    """Check each record's bytes, then its content, against the order it is named in."""
    require(set(records) == RECORD_FILES, "decision records differ from the expected set")
    advisory_identifiers(register)
    for field, (name, decision, subject) in DECISIONS.items():
        raw = records[name]
        require(sha(raw) == order[field]["recordSha256"], f"{name} differs from the signed digest")
        record = parse_object(raw)
        # The distribution decision is about the measured files, the others about the register.
        about = order["distributionSha256"] if field == "distributionDisposition" else sha(register)
        expected = {"schema": 1, "kind": "DIRECTOR_DECISION", "mission": order["mission"], "decision": decision,
                    "subject": subject, "decisionId": order[field]["decisionId"], "subjectSha256": about,
                    "toolchain": TOOLCHAIN}
        stages = record.get("stages")
        require(isinstance(stages, list) and all(type(stage) is int and stage in SUFFIX for stage in stages)
                and stages == sorted(set(stages)) and order["stage"] in stages,
                f"{name} does not cover this stage")
        require(set(record) == {*expected, "stages"}
                and encoded({key: record[key] for key in expected}) == encoded(expected),
                f"{name} is outside the signed scope")

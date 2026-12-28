"""Build the unsigned control files for one stage from this host's measured state.

Writes plan.json, preflight.json, an unsigned director.json and an approval
summary. It signs nothing, activates nothing, writes no receipt and starts no
build. A package cannot be launched until the Director signs it.

The three decision records are written by the Director; this module copies
them and never drafts one. Usage, from the canonical workspace:
    python -I -S -B control_package.py <stage> <risk record> <advisory record> <distribution record> <hours>
"""
import json
import os
import sys
import uuid
from datetime import datetime, timedelta, timezone
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import production_qualification as production
from director_records import DECISIONS, RECORD_FILES, REGISTER, advisory_identifiers, require_records
from qualification_guard import encoded, parse_object, read_control, require, safe_path, sha
from qualification_plan import PREFIX, SUFFIX, WORKSPACE, task_set, validate_plan

GRAPHS = "gradle/qualification/p05-b1-task-graphs.json"
QUALIFICATION = "tmp/p05-b1-qualification"
MAX_HOURS = production.MAX_ORDER_VALIDITY // timedelta(hours=1)


def approved_graph(root, stage):
    """Return the recorded task graph for one stage, checked against its own digest."""
    record = parse_object(read_control(root / GRAPHS))
    require(type(record.get("schema")) is int and record["schema"] == 1 and isinstance(record.get("stages"), dict),
            "task graph record schema differs")
    entry = record["stages"][str(stage)]
    tasks = entry["tasks"]
    task_set(tasks)
    require(tasks == sorted(tasks), "task graph is not sorted")
    digest = sha(json.dumps(tasks, separators=(",", ":")).encode())
    require(digest == entry["sha256"] and len(tasks) == entry["count"], "task graph record does not match its digest")
    return {**entry, "status": record["status"]}


def compose_package(stage, principal, values, preflight, graph, records, register, valid_from, hours,
                    authorization_id):
    """Return the control files as bytes, accepted by the launcher's validators."""
    require(stage in SUFFIX, "unknown stage")
    require(type(hours) is int and 0 < hours <= MAX_HOURS, f"validity must be 1 to {MAX_HOURS} whole hours")
    require(set(records) == RECORD_FILES, "all three Director decision records are required")
    dispositions = {field: {"decision": decision, "subject": subject,
                            "decisionId": parse_object(records[name]).get("decisionId"),
                            "recordSha256": sha(records[name])}
                    for field, (name, decision, subject) in DECISIONS.items()}
    preflight_bytes = encoded(preflight)
    shared = {"schema": 1, "stage": stage, "workspace": WORKSPACE, "executor": principal[0],
              "launchCommit": preflight["launchCommit"], "launchTree": preflight["launchTree"],
              "receipt": f"{QUALIFICATION}/stage-{stage}/invocation.receipt", "preflightSha256": sha(preflight_bytes)}
    plan_bytes = encoded({**shared, **{key: values[key] for key in
                                       ("wrapperSha256", "environmentSha256", "guardSha256", "observerSha256")},
                          "arguments": [*PREFIX, *SUFFIX[stage]], "taskGraph": graph["tasks"]})
    stamp = "%Y-%m-%dT%H:%M:%SZ"
    order = {**shared, **values, "kind": "DIRECTOR", "mission": production.MISSION, "executorSid": principal[1],
             "authorizationId": authorization_id, "planSha256": sha(plan_bytes),
             "validFromUtc": valid_from.strftime(stamp),
             "validUntilUtc": (valid_from + timedelta(hours=hours)).strftime(stamp), **dispositions}
    order_bytes = encoded(order)
    production.validate_order(order_bytes, stage, principal, valid_from)
    validate_plan(plan_bytes, order)
    require_records(order, records, register)
    return {"plan.json": plan_bytes, "preflight.json": preflight_bytes, "director.json": order_bytes, **records}


def summary(files, graph, register):
    """Human-readable statement of exactly what a signature would approve."""
    order = json.loads(files["director.json"])
    plan = json.loads(files["plan.json"])
    lines = ["UNSIGNED PREPARATION - NOT AN AUTHORIZATION", "",
             f"Order SHA-256 (compare before signing): {sha(files['director.json'])}", ""]
    lines += [f"{key}: {value}" for key, value in sorted(order.items()) if not isinstance(value, dict)]
    lines += [f"{key}: {value['decision']} {value['subject']} under decision {value['decisionId']}"
              for key, value in sorted(order.items()) if isinstance(value, dict)]
    for name, _, _ in DECISIONS.values():
        lines += ["", f"{name}:", files[name].decode("utf-8").rstrip()]
    lines += ["", f"advisory register sha256 {sha(register)}:",
              *(f"  {identifier}" for identifier in sorted(advisory_identifiers(register)))]
    lines += ["", "arguments:", *(f"  {argument}" for argument in plan["arguments"]), "",
              f"task graph: {graph['count']} tasks, {graph['status']}, sha256 {graph['sha256']}",
              f"confidence: {graph['confidence']}",
              "The build stops before executing anything if the real graph differs; the order is then spent.",
              *(f"  {task}" for task in graph["tasks"])]
    return "\n".join(lines) + "\n"


def write_package(root, stage, files, text):
    """Create the stage folder once; an existing one is never reused or overwritten."""
    qualification = safe_path(root / QUALIFICATION)
    folder = qualification / f"stage-{stage}"
    require(not os.path.lexists(folder), "stage folder already exists; nothing is overwritten")
    folder.mkdir()
    for name, data in files.items():
        with (folder / name).open("xb") as handle:
            handle.write(data)
    authorization = json.loads(files["director.json"])["authorizationId"]
    with (qualification / f"stage-{stage}-{authorization}-summary.txt").open("x", encoding="utf-8", newline="\n") as handle:
        handle.write(text)
    return folder


def build(arguments):
    require(len(arguments) == 5 and arguments[0] in ("3", "4", "5") and arguments[4].isdigit(),
            "usage: <stage 3|4|5> <risk record> <advisory record> <distribution record> <validity hours>")
    production.require_canonical_workspace(__file__)
    root = production.ROOT
    stage = int(arguments[0])
    records = {name: read_control(Path(argument).absolute())
               for (name, _, _), argument in zip(DECISIONS.values(), arguments[1:4])}
    register = read_control(production.exact_path(root / REGISTER))
    qualification = root / QUALIFICATION
    qualification.mkdir(parents=True, exist_ok=True)
    with production.workspace_writer_lock(qualification):
        graph = approved_graph(root, stage)
        principal = production.windows_principal()
        environment = production.production_environment(os.environ)
        command = production.native_command(PREFIX + SUFFIX[stage])
        values, preflight = production.measure_inputs(stage, command, environment)[:2]
        files = compose_package(stage, principal, values, preflight, graph, records, register,
                                datetime.now(timezone.utc).replace(microsecond=0), int(arguments[4]),
                                str(uuid.uuid4()))
        text = summary(files, graph, register)
        folder = write_package(root, stage, files, text)
    print(text)
    print(f"Unsigned package written to {folder}")


def main(arguments):
    try:
        build(arguments)
    except (ValueError, OSError) as error:
        print(f"No package written: {error}", file=sys.stderr)
        return 2
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))

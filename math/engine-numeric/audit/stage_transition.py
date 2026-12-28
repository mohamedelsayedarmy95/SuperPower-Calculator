"""Preserve stage four class output before stage five.

The move happens only when stage four's records form one consistent chain from
a Director signature to the captured class digests. The signature authenticates
the order alone. The receipt, outcome, logs and capture are written by the
harness under the operator's account: agreement between them detects damage and
substitution, but does not prove that an authorized build produced them.

The whole class tree is moved, on one volume, into the qualification evidence
folder and re-inventoried. Nothing is deleted or overwritten. A failure after
the move leaves the files under the archive name for inspection.
"""

from datetime import datetime
import os
from pathlib import Path
import subprocess
import sys

sys.path.insert(0, str(Path(__file__).resolve().parent))
import production_qualification as production
from director_records import RECORD_FILES, REGISTER, require_records
from production_qualification import (CLASSES_PATH, CLASSES_ROOT, CONTROL_FILES, ROOT,
                                      require_no_competing_processes, windows_query, workspace_writer_lock)
from qualification_guard import (file_digest, parse_object, read_control, require, safe_path, save_json, sha)

QUALIFICATION = Path("tmp/p05-b1-qualification")
ARCHIVE = "stage-4-classes-archive"
INVENTORY = "evidence-inventory.json"
# Everything a captured stage four leaves in its folder, besides the inventory.
SEALED_FILES = CONTROL_FILES | {"invocation.receipt", "stdout.log", "stderr.log", "output-capture.json",
                                "output-measurements.json", "outcome.json"}


def class_inventory(directory):
    files, folders = {}, []
    for folder, children, names in os.walk(directory, followlinks=False):
        parent = Path(folder)
        folders.extend(safe_path(parent / child).relative_to(directory).as_posix() for child in children)
        for name in names:
            path = safe_path(parent / name)
            info = path.stat()
            require(info.st_nlink == 1, "aliased class output")
            files[path.relative_to(directory).as_posix()] = {"bytes": info.st_size, "sha256": file_digest(path)}
    return {"files": files, "directories": sorted(folders)}


def require_sealed_files(stage):
    """Exact names, one regular file each, matching the inventory written at exit."""
    require(set(os.listdir(safe_path(stage))) == SEALED_FILES | {INVENTORY},
            "stage four evidence files differ from the expected set")
    for name in (*SEALED_FILES, INVENTORY):
        info = safe_path(stage / name).lstat()
        require((stage / name).is_file() and info.st_nlink == 1, "stage four evidence is not a single regular file")
    inventory = parse_object(read_control(stage / INVENTORY))
    require(inventory == {name: {"bytes": (stage / name).stat().st_size, "sha256": file_digest(stage / name)}
                          for name in SEALED_FILES}, "stage four evidence differs from the sealed inventory")


def signed_stage_four_order(stage, principal, pin):
    signed = read_control(stage / "director.json")
    production.verify_cms(signed, read_control(stage / "director.p7s"), pin, ROOT / production.VERIFIER)
    receipt = parse_object(read_control(stage / "invocation.receipt"))
    # The order may have expired since; it must have been valid when the run began.
    order = production.validate_order(signed, 4, principal, datetime.fromisoformat(receipt["startedUtc"]))
    require(order["planSha256"] == sha(read_control(stage / "plan.json"))
            and order["preflightSha256"] == sha(read_control(stage / "preflight.json")),
            "stage four plan or preflight is not the signed one")
    require_records(order, {name: read_control(stage / name) for name in RECORD_FILES},
                    read_control(safe_path(ROOT / REGISTER)))
    expected = {"schema": 1, "stage": 4, "directorOrderSha256": sha(signed),
                "directorSignatureSha256": file_digest(stage / "director.p7s"),
                **{key: order[key] for key in ("authorizationId", "launchCommit", "launchTree", "planSha256",
                                               "preflightSha256", "commandSha256")}}
    require(receipt == {**expected, "startedUtc": receipt["startedUtc"]}, "stage four receipt differs from the order")
    return order


def captured_outputs(stage, order):
    """Tie the captured class digests back to this order's run."""
    outcome = parse_object(read_control(stage / "outcome.json"))
    require((outcome.get("stage"), outcome.get("status"), outcome.get("exitCode"), outcome.get("authorizationId"))
            == (4, "CAPTURED", 0, order["authorizationId"]), "stage four was not captured")
    capture = parse_object(read_control(stage / "output-capture.json"))
    require(capture["compileLogSha256"] == file_digest(stage / "stdout.log")
            and capture["compileReceiptSha256"] == file_digest(stage / "invocation.receipt")
            and (capture["launchCommit"], capture["launchTree"]) == (order["launchCommit"], order["launchTree"]),
            "stage four capture does not belong to this run")
    measured = parse_object(read_control(stage / "output-measurements.json"))
    require(measured["authorizationId"] == order["authorizationId"] and measured["stage"] == 4
            and measured["captureSha256"] == file_digest(stage / "output-capture.json")
            and measured["stderrSha256"] == file_digest(stage / "stderr.log")
            and (measured["spawnStartNs"], measured["childExitNs"]) == (outcome["spawnStartNs"], outcome["childExitNs"])
            and {name: item["sha256"] for name, item in measured["files"].items() if name.endswith(".class")}
            == {name: digest for name, digest in capture["outputs"].items() if name.endswith(".class")}
            and set(capture["outputs"]) <= set(measured["files"]),
            "stage four measurements do not match the capture and outcome")
    return capture["outputs"]


def archive_stage_four_classes(workspace, principal, pin):
    source = safe_path(workspace / CLASSES_ROOT)
    evidence = safe_path(workspace / QUALIFICATION)
    destination = evidence / ARCHIVE
    manifest = evidence / f"{ARCHIVE}.json"
    require(not os.path.lexists(destination) and not os.path.lexists(manifest), "stage four archive already exists")
    require(source.stat().st_dev == evidence.stat().st_dev, "archive must stay on the same volume")
    stage = evidence / "stage-4"
    require_sealed_files(stage)
    order = signed_stage_four_order(stage, principal, pin)
    captured = captured_outputs(stage, order)
    before = class_inventory(source)
    main = CLASSES_PATH.relative_to(CLASSES_ROOT).as_posix() + "/"
    require({name[len(main):]: item["sha256"] for name, item in before["files"].items()
             if name.startswith(main)} == captured, "main class outputs differ from the stage four capture")
    os.rename(source, destination)
    require(not os.path.lexists(source) and class_inventory(destination) == before,
            "class outputs changed during the move")
    record = {"schema": 1, "source": CLASSES_ROOT.as_posix(), "destination": (QUALIFICATION / ARCHIVE).as_posix(),
              "authorizationId": order["authorizationId"],
              "evidenceInventorySha256": file_digest(stage / INVENTORY),
              "captureSha256": file_digest(stage / "output-capture.json"), **before}
    save_json(manifest, record)
    return record


def main(args):
    try:
        require(not args, "the stage transition takes no arguments")
        production.require_canonical_workspace(__file__)
        with workspace_writer_lock(ROOT / QUALIFICATION):
            require_no_competing_processes(windows_query("tasklist.exe", "/fo", "csv", "/nh"))
            record = archive_stage_four_classes(ROOT, production.windows_principal(),
                                                production.DIRECTOR_CERT_SHA256)
    except (OSError, ValueError, KeyError, TypeError, subprocess.SubprocessError) as error:
        print(f"B1 stage transition: {error}", file=sys.stderr)
        return 2
    print(f"STAGE4_CLASSES_ARCHIVED files={len(record['files'])}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))

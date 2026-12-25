"""Preserve stage four class output before stage five.

The whole class tree is moved, on one volume, into the qualification evidence
folder and re-inventoried. Nothing is deleted or overwritten. A failure after
the move leaves the files under the archive name for inspection.
"""

import os
from pathlib import Path
import sys

sys.path.insert(0, str(Path(__file__).resolve().parent))
from production_qualification import (CLASSES_PATH, CLASSES_ROOT, ROOT, require_no_competing_processes,
                                      windows_query, workspace_writer_lock)
from qualification_guard import file_digest, parse_object, read_control, require, safe_path, save_json

QUALIFICATION = Path("tmp/p05-b1-qualification")
ARCHIVE = "stage-4-classes-archive"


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


def archive_stage_four_classes(workspace):
    source = safe_path(workspace / CLASSES_ROOT)
    evidence = safe_path(workspace / QUALIFICATION)
    destination = evidence / ARCHIVE
    manifest = evidence / f"{ARCHIVE}.json"
    require(not os.path.lexists(destination) and not os.path.lexists(manifest), "stage four archive already exists")
    require(source.stat().st_dev == evidence.stat().st_dev, "archive must stay on the same volume")
    stage = evidence / "stage-4"
    outcome = parse_object(read_control(stage / "outcome.json"))
    require(outcome.get("stage") == 4 and outcome.get("status") == "CAPTURED", "stage four was not captured")
    captured = parse_object(read_control(stage / "output-capture.json"))["outputs"]
    before = class_inventory(source)
    main = CLASSES_PATH.relative_to(CLASSES_ROOT).as_posix() + "/"
    require({name[len(main):]: item["sha256"] for name, item in before["files"].items()
             if name.startswith(main)} == captured, "main class outputs differ from the stage four capture")
    os.rename(source, destination)
    require(not os.path.lexists(source) and class_inventory(destination) == before,
            "class outputs changed during the move")
    record = {"schema": 1, "source": CLASSES_ROOT.as_posix(), "destination": (QUALIFICATION / ARCHIVE).as_posix(),
              "captureSha256": file_digest(stage / "output-capture.json"), **before}
    save_json(manifest, record)
    return record


def main(args):
    try:
        require(not args, "the stage transition takes no arguments")
        require(safe_path(ROOT) == Path.cwd() and Path(__file__).resolve().parents[3] == ROOT,
                "wrong canonical production workspace")
        with workspace_writer_lock(ROOT / QUALIFICATION):
            require_no_competing_processes(windows_query("tasklist.exe", "/fo", "csv", "/nh"))
            record = archive_stage_four_classes(ROOT)
    except (OSError, ValueError, KeyError) as error:
        print(f"B1 stage transition: {error}", file=sys.stderr)
        return 2
    print(f"STAGE4_CLASSES_ARCHIVED files={len(record['files'])}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))

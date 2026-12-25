"""Fresh, bounded output capture for B1 qualification stages four and five."""

import os
from pathlib import Path
import stat
import struct

from api24_gate import PACKAGE, read_classes
from qualification_guard import file_digest, safe_path, save_json, require

MAX_OUTPUT_BYTES = 64 * 1024 * 1024
MAX_FILE_BYTES = 8 * 1024 * 1024
MAX_METADATA_BYTES = 262144


def require_absent_output(directory):
    """The launch adapter never deletes or moves an existing output tree."""
    require(not os.path.lexists(directory), "production output tree is already present")
    for parent in directory.parents:
        if os.path.lexists(parent):
            safe_path(parent)
            require(parent.is_dir(), "output ancestor is not a directory")
            break


def wire_fields(data):
    """Inspect the bounded envelope of Kotlin's protobuf package-part mapping."""
    index = 0

    def unsigned():
        nonlocal index
        value = 0
        for shift in range(0, 64, 7):
            require(index < len(data), "truncated Kotlin module metadata")
            byte = data[index]
            index += 1
            require(shift < 63 or byte <= 1, "oversized Kotlin module varint")
            value |= (byte & 127) << shift
            if byte < 128:
                return value
        raise ValueError("oversized Kotlin module varint")

    while index < len(data):
        tag = unsigned()
        field, kind = tag >> 3, tag & 7
        require(0 < field < 1 << 29, "invalid Kotlin module field number")
        if kind == 0:
            yield field, kind, unsigned()
            continue
        require(kind in (1, 2, 5), "unsupported Kotlin module wire type")
        size = unsigned() if kind == 2 else (8 if kind == 1 else 4)
        require(size <= len(data) - index, "truncated Kotlin module field")
        yield field, kind, data[index:index + size]
        index += size


def verify_module_metadata(data):
    require(20 < len(data) <= MAX_METADATA_BYTES, "invalid Kotlin module metadata size")
    version = struct.unpack(">4I", data[:16])
    require(version == (3, 2, 1, 0), "unexpected Kotlin module metadata version")
    require(int.from_bytes(data[16:20], "big") in (0, 1), "unknown Kotlin module metadata flags")
    b1_package = PACKAGE.rstrip("/").replace("/", ".").encode("ascii")
    found = False
    for field, kind, value in wire_fields(data[20:]):
        if field == 1:
            require(kind == 2, "invalid Kotlin module package-part field")
            parts = list(wire_fields(value))
            names = [v for f, k, v in parts if f == 1 and k == 2]
            require(len(names) == 1 and bool(names[0]), "invalid Kotlin module package name")
            if names[0] == b1_package:
                require(any(f == 2 and k == 2 and v for f, k, v in parts),
                        "empty B1 package-part mapping")
                found = True
    require(found, "missing B1 Kotlin module package metadata")


def file_identity(info):
    return (info.st_dev, info.st_ino, info.st_size, info.st_birthtime_ns,
            info.st_mtime_ns, info.st_nlink)


def output_inventory(directory, start_ns, finish_ns):
    require(safe_path(directory).is_dir(), "missing production classes directory")
    outputs, dirs, aliases = {}, set(), set()
    total = 0
    for folder, children, files in os.walk(directory, followlinks=False):
        parent = Path(folder)
        dirs.update(safe_path(parent / child) for child in children)
        for name in files:
            path = safe_path(parent / name)
            info = path.stat()
            rel = path.relative_to(directory).as_posix()
            key = rel.casefold()
            require(key not in aliases and stat.S_ISREG(info.st_mode) and info.st_nlink == 1,
                    "duplicate or aliased class output")
            aliases.add(key)
            require(0 < info.st_size <= MAX_FILE_BYTES, "class output size exceeds bound")
            total += info.st_size
            require(total <= MAX_OUTPUT_BYTES, "total class output size exceeds bound")
            created = info.st_birthtime_ns
            require(start_ns <= created <= finish_ns and start_ns <= info.st_mtime_ns <= finish_ns,
                    "stale or substituted output timestamps")
            if path.suffix == ".kotlin_module":
                with path.open("rb") as stream:
                    verify_module_metadata(stream.read(MAX_METADATA_BYTES + 1))
            outputs[rel] = {"bytes": info.st_size, "createdNs": created, "modifiedNs": info.st_mtime_ns,
                            "fileId": info.st_ino, "sha256": file_digest(path)}
            require(file_identity(info) == file_identity(path.stat()), "output changed while hashing")
    expected_folders = {parent for rel in outputs for parent in (directory / rel).parents
                        if parent != directory and parent.is_relative_to(directory)}
    require(dirs == expected_folders, "foreign or empty output directory")
    return outputs


def capture_classes(directory, sources, identities, artifacts, order, folder, start_ns, finish_ns):
    """Write the existing API24 manifest schema and its measured file-stat sidecar."""
    files = output_inventory(directory, start_ns, finish_ns)
    classes, observed = read_classes(directory, sources)
    require(bool(classes), "missing production classes")
    require(sum(name.endswith(".kotlin_module") for name in files) == 1, "expected one Kotlin module map")
    require(observed == {name: item["sha256"] for name, item in files.items()}
            and files == output_inventory(directory, start_ns, finish_ns),
            "output changed between validation and capture")
    capture = {"schema": 1, "sourceIdentities": identities["files"],
               "buildFile": identities["buildFile"], "apiSha256": artifacts["apiSha256"],
               "sdkSha256": artifacts["sdkSha256"], "runtimeSha256": artifacts["runtimeSha256"],
               "annotationsSha256": artifacts["annotationsSha256"], "launchCommit": order["launchCommit"],
               "launchTree": order["launchTree"], "compileLogSha256": file_digest(folder / "stdout.log"),
               "compileReceiptSha256": file_digest(folder / "invocation.receipt"), "outputs": observed}
    save_json(folder / "output-capture.json", capture)
    save_json(folder / "output-measurements.json",
              {"schema": 1, "authorizationId": order["authorizationId"], "stage": order["stage"],
               "spawnStartNs": start_ns, "childExitNs": finish_ns, "files": files,
               "captureSha256": file_digest(folder / "output-capture.json"),
               "stderrSha256": file_digest(folder / "stderr.log")})
    return capture

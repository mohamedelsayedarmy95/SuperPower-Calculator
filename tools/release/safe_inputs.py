"""Bounded input reads for release inventory tools; not an OS isolation boundary."""
import hashlib
import json
import os
import re
import stat
from pathlib import Path

MIB = 1024 * 1024
MAX_METADATA = 4 * MIB
MAX_POM = MIB
MAX_BINARY = 64 * MIB
MAX_TOTAL = 512 * MIB
MAX_COMPONENTS = 1000
MAX_COPIES = 64
MAX_PARENTS = 5
TOKEN = re.compile(r"[A-Za-z0-9][A-Za-z0-9_.+-]{0,254}\Z")
RESERVED = re.compile(r"(?:CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])(?:\..*)?\Z", re.I)


class InventoryError(RuntimeError):
    pass


def token(value):
    if (not isinstance(value, str) or not TOKEN.fullmatch(value) or ".." in value
            or value.endswith(".") or RESERVED.fullmatch(value)):
        raise InventoryError("unsafe coordinate or artifact name")
    return value


def coordinate(value):
    if not isinstance(value, (tuple, list)) or len(value) != 3:
        raise InventoryError("invalid Maven coordinate")
    return tuple(token(part) for part in value)


def digest_text(value, length=64):
    if not isinstance(value, str) or not re.fullmatch(rf"[0-9a-f]{{{length}}}", value):
        raise InventoryError("invalid digest")
    return value


def unique_object(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise InventoryError("duplicate JSON key")
        result[key] = value
    return result


def parse_json(data):
    def invalid(_):
        raise InventoryError("non-finite JSON number")
    try:
        return json.loads(data.decode("utf-8"), object_pairs_hook=unique_object, parse_constant=invalid)
    except (ValueError, RecursionError) as error:
        raise InventoryError("invalid JSON input") from error


def checked(path, directory=False):
    """Reject unsafe observed ancestors and aliases without following links."""
    if ".." in Path(path).parts:
        raise InventoryError("unsafe path")
    path = Path(os.path.abspath(path))
    for part in (*reversed(path.parents), path):
        info = part.lstat()
        if stat.S_ISLNK(info.st_mode) or getattr(info, "st_file_attributes", 0) & 0x400:
            raise InventoryError(f"link or reparse point refused: {part.name}")
        if part != path or directory:
            if not stat.S_ISDIR(info.st_mode):
                raise InventoryError("non-directory ancestor")
        elif not stat.S_ISREG(info.st_mode) or info.st_nlink != 1:
            raise InventoryError(f"not a single regular file: {part.name}")
    return path, info


def signature(info):
    return (info.st_dev, info.st_ino, info.st_mode, info.st_nlink, info.st_size,
            info.st_mtime_ns, info.st_ctime_ns)


class ReadBudget:
    def __init__(self):
        self.remaining = MAX_TOTAL

    def read(self, path, maximum, retain=True):
        try:
            path, before = checked(path)
            if before.st_size > maximum or before.st_size > self.remaining:
                raise InventoryError(f"size or cumulative read limit: {path.name}")
            flags = os.O_RDONLY | getattr(os, "O_BINARY", 0) | getattr(os, "O_NOFOLLOW", 0) | getattr(os, "O_NONBLOCK", 0)
            with os.fdopen(os.open(path, flags), "rb") as stream:
                if signature(os.fstat(stream.fileno())) != signature(before):
                    raise InventoryError("file changed before read")
                hashed, parts, count = hashlib.sha256(), [], 0
                while True:
                    block = stream.read(min(65536, maximum - count + 1, self.remaining + 1))
                    if not block:
                        break
                    count += len(block)
                    self.remaining -= len(block)
                    if count > maximum or self.remaining < 0:
                        raise InventoryError("size or cumulative read limit")
                    hashed.update(block)
                    if retain:
                        parts.append(block)
                if count != before.st_size or signature(os.fstat(stream.fileno())) != signature(before):
                    raise InventoryError("file changed during read")
                if signature(checked(path)[1]) != signature(before):
                    raise InventoryError("file path changed during read")
                return (b"".join(parts) if retain else None), hashed.hexdigest()
        except OSError as error:
            raise InventoryError(f"cannot read input: {Path(path).name}") from error


def cache_copies(root, key, filename):
    key, filename = coordinate(key), token(filename)
    root = Path(os.path.abspath(root))
    directory = root.joinpath(*key)
    try:
        checked(root, directory=True)
        checked(directory, directory=True)
    except FileNotFoundError:
        return []
    except OSError as error:
        raise InventoryError("cannot inspect cache directory") from error
    paths = []
    try:
        with os.scandir(directory) as entries:
            for count, entry in enumerate(entries, 1):
                if count > MAX_COPIES:
                    raise InventoryError("too many cache copies")
                if not re.fullmatch(r"[0-9a-f]{40}", entry.name):
                    raise InventoryError("unexpected cache hash directory")
                checked(entry.path, directory=True)
                path = Path(entry.path) / filename
                if os.path.lexists(path):
                    paths.append(path)
    except OSError as error:
        raise InventoryError("cannot enumerate cache copies") from error
    return sorted(paths)


def publisher_url(key, algorithm):
    group, name, version = coordinate(key)
    if algorithm not in ("sha1", "sha256"):
        raise InventoryError("unknown checksum algorithm")
    root = ("https://dl.google.com/dl/android/maven2" if group.startswith(("androidx.", "com.android", "com.google.android"))
            else "https://repo1.maven.org/maven2")
    return f"{root}/{group.replace('.', '/')}/{name}/{version}/{name}-{version}.pom.{algorithm}"

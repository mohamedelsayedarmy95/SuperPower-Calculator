"""Offline, fail-closed B1 source identity and compiled constant-pool gate.

Run from any directory with Python 3 (standard library only). No build, network
or dependency resolution. Compiled mode requires separately authorized fresh
production class output. Source mode is identity + author inventory review,
not Kotlin semantic resolution. Neither mode is a device qualification.
"""
import argparse
import hashlib
import json
from pathlib import Path
import re
import struct
import sys

AUDIT = Path(__file__).resolve().parent
MODULE = AUDIT.parent
PLATFORM = ("java/", "javax/", "android/", "androidx/", "dalvik/", "sun/",
            "com/sun/", "jdk/", "org/w3c/", "org/xml/", "org/json/")
PACKAGE = "com/superpowercalculator/math/numeric/"


def load(name):
    return json.loads((AUDIT / name).read_text(encoding="utf-8"))


def require(condition, message):
    if not condition:
        raise ValueError(message)


def blob_id(data):
    # A Windows Git checkout may use CRLF. No other normalization is admitted.
    data = data.replace(b"\r\n", b"\n")
    return hashlib.sha1(b"blob " + str(len(data)).encode("ascii") + b"\0" + data).hexdigest()


def source_gate(module=MODULE, manifest=None, inventory=None):
    manifest = load("source-identities.json") if manifest is None else manifest
    inventory = load("source-inventory.json") if inventory is None else inventory
    require(manifest["schema"] == inventory["schema"] == 1, "unknown source schema")
    expected = manifest["files"]
    root = module / "src/main"
    require(root.is_dir() and not root.is_symlink(), "missing or linked source root")
    actual = {}
    for path in root.rglob("*"):
        require(not path.is_symlink(), f"linked source entry: {path}")
        if path.is_file():
            actual[path.relative_to(module).as_posix()] = blob_id(path.read_bytes())
    require(bool(expected), "empty source manifest")
    require(set(actual) == set(expected),
            f"source set mismatch: missing={sorted(set(expected)-set(actual))}; "
            f"extra={sorted(set(actual)-set(expected))}")
    for path, digest in expected.items():
        require(re.fullmatch(r"[0-9a-f]{40}", digest) is not None, "invalid source identity")
        require(actual[path] == digest, f"unreviewed source bytes: {path}")
    require(set(inventory["files"]) == {Path(p).stem for p in expected}, "inventory coverage mismatch")
    require(all(inventory["files"].values()), "empty inventory entry")
    require(set(inventory["descriptorsByFile"]) == set(inventory["files"]),
            "descriptor inventory coverage mismatch")
    _, allowed = allowlist()
    for file, refs in inventory["descriptorsByFile"].items():
        require(len(refs) == len({tuple(r) for r in refs}), f"duplicate source descriptor: {file}")
        require(all(tuple(r) in allowed for r in refs), f"unlisted source descriptor: {file}")
    return len(actual)


def allowlist(data=None):
    data = load("platform-allowlist.json") if data is None else data
    require(data["schema"] == 1 and data["maxApi"] == 24, "invalid platform schema")
    classes = set()
    members = set()
    for row in data["classes"]:
        owner = row["owner"]
        require(owner.startswith(PLATFORM) and owner not in classes, "invalid/duplicate class")
        require(1 <= row["apiAtMost"] <= 24 and row["reference"].startswith(
            "https://developer.android.com/reference/"), f"invalid class basis: {owner}")
        classes.add(owner)
    for row in data["members"]:
        key = (row["owner"], row["name"], row["descriptor"])
        require(key[0] in classes and key not in members, f"invalid/duplicate member: {key}")
        require(1 <= row["apiAtMost"] <= 24 and row["reference"].startswith(
            "https://developer.android.com/reference/"), f"invalid member basis: {key}")
        require("*" not in "".join(key), "wildcard member forbidden")
        members.add(key)
    require(classes and members, "empty allowlist")
    return classes, members


class ClassPool:
    """Parse JVM constant-pool references, including unused and bootstrap refs."""
    def __init__(self, data):
        self.data = data
        self.offset = 0
        require(self.take(4) == b"\xca\xfe\xba\xbe", "not a class file")
        self.u2()
        major = self.u2()
        require(45 <= major <= 61, f"unsupported classfile major: {major}")
        count = self.u2()
        require(count > 1, "empty constant pool")
        self.pool = [None] * count
        index = 1
        while index < count:
            tag = self.u1()
            if tag == 1:
                # All owner/member/descriptor identifiers in this scope are ASCII.
                # Keep raw MUTF-8 bytes for non-reference constants.
                value = self.take(self.u2())
            elif tag in (3, 4):
                value = self.take(4)
            elif tag in (5, 6):
                value = self.take(8)
                require(index + 1 < count, "truncated wide constant")
            elif tag in (7, 8, 16, 19, 20):
                value = self.u2()
            elif tag in (9, 10, 11, 12, 17, 18):
                value = (self.u2(), self.u2())
            elif tag == 15:
                value = (self.u1(), self.u2())
            else:
                raise ValueError(f"unrecognized constant-pool tag {tag}")
            self.pool[index] = (tag, value)
            index += 2 if tag in (5, 6) else 1
        self.u2()  # access flags
        self.name = self.class_name(self.u2())
        self.u2()  # superclass
        # Scan declared field/method descriptors too; these need not occur in
        # a NameAndType entry when no code refers to the declared member.
        for _ in range(self.u2()):
            self.class_name(self.u2())
        self.declared_descriptors = []
        for _ in range(2):
            for _ in range(self.u2()):
                self.u2()
                self.utf(self.u2())
                self.declared_descriptors.append(self.utf(self.u2()))
                self.skip_attributes()
        self.skip_attributes()
        require(self.offset == len(self.data), "unexpected trailing classfile bytes")

    def skip_attributes(self):
        for _ in range(self.u2()):
            self.utf(self.u2())
            length = struct.unpack(">I", self.take(4))[0]
            self.take(length)

    def take(self, count):
        end = self.offset + count
        require(0 <= count and end <= len(self.data), "truncated classfile")
        value = self.data[self.offset:end]
        self.offset = end
        return value

    def u1(self):
        return self.take(1)[0]

    def u2(self):
        return struct.unpack(">H", self.take(2))[0]

    def get(self, index, tag):
        require(0 < index < len(self.pool), "invalid constant index")
        row = self.pool[index]
        require(row is not None and row[0] == tag, "wrong constant tag")
        return row[1]

    def utf(self, index):
        return self.get(index, 1).decode("ascii")

    def class_name(self, index):
        return self.utf(self.get(index, 7))

    def references(self):
        classes = set()
        members = set()

        def descriptor(value):
            classes.update(re.findall(r"L([^;]+);", value))

        for value in self.declared_descriptors:
            descriptor(value)
        for row in self.pool:
            if row is None:
                continue
            tag, value = row
            if tag == 7:
                owner = self.utf(value)
                if owner.startswith("["):
                    descriptor(owner)
                else:
                    classes.add(owner)
            elif tag in (9, 10, 11):
                owner = self.class_name(value[0])
                name, desc = self.get(value[1], 12)
                name, desc = self.utf(name), self.utf(desc)
                members.add((owner, name, desc))
                descriptor(desc)
            elif tag == 12:
                descriptor(self.utf(value[1]))
            elif tag == 16:
                descriptor(self.utf(value))
        return classes, members


def check_refs(classes, members, permitted_classes, permitted_members):
    # Only the existing project contracts, this package and pinned Kotlin
    # runtime/annotations are outside this module's platform allowlist.
    def nonplatform(owner):
        return owner.startswith((PACKAGE, "com/superpowercalculator/math/contracts/",
                                 "kotlin/", "org/jetbrains/annotations/"))

    forbidden_classes = sorted(c for c in classes
                               if not nonplatform(c) and c not in permitted_classes)
    forbidden_members = sorted(m for m in members
                               if not nonplatform(m[0]) and m not in permitted_members
                               and not (m[0].startswith("[") and m[1:] == ("clone", "()Ljava/lang/Object;")))
    require(not forbidden_classes and not forbidden_members,
            f"unlisted platform classes={forbidden_classes}; members={forbidden_members}")


def compiled_gate(directory, permitted_classes, permitted_members):
    require(directory.is_dir() and not directory.is_symlink(), "missing production classes")
    paths = sorted(directory.rglob("*.class"))
    require(paths, "empty compiled output")
    names = set()
    all_classes = set()
    all_members = set()
    for path in paths:
        require(not path.is_symlink(), "linked class file")
        pool = ClassPool(path.read_bytes())
        require(pool.name.startswith(PACKAGE), f"non-B1 class: {pool.name}")
        require(path.relative_to(directory).as_posix() == pool.name + ".class", "class path mismatch")
        require(pool.name not in names, "duplicate class")
        names.add(pool.name)
        classes, members = pool.references()
        all_classes.update(classes)
        all_members.update(members)
    required = {"ScientificEngine", "ScientificRequest", "ScientificValue", "ScientificOutcome",
                "ScientificEvaluator", "IndependentCertificateChecker", "IndependentSource",
                "IndependentRounding", "BoundedIntegers", "DirectedDecimals", "DirectedRoots",
                "ScientificExact", "ScientificIntervals", "ScientificLexer", "ScientificParser",
                "ScientificLiteral", "NumericLedger", "ScientificBudget", "IndependentArithmetic",
                "IndependentSourceProof", "NumericCandidate"}
    require({PACKAGE + n for n in required} <= names, "incomplete B1 compiled class inventory")
    check_refs(all_classes, all_members, permitted_classes, permitted_members)
    return len(names), sorted(m for m in all_members if m[0].startswith(PLATFORM))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--classes", type=Path, help="fresh production Kotlin JVM class directory")
    args = parser.parse_args()
    try:
        classes, members = allowlist()
        count = source_gate()
        print(f"SOURCE_IDENTITY_PASS: {count} files; {len(members)} candidate descriptors")
        if args.classes is None:
            print("COMPILED_GATE_NOT_RUN; semantic/API acceptance remains pending")
        else:
            count, observed = compiled_gate(args.classes, classes, members)
            for owner, name, desc in observed:
                print(f"{owner} {name} {desc}")
            print(f"COMPILED_REFERENCE_PASS: {count} classes; {len(observed)} platform members")
    except (ValueError, OSError, KeyError, TypeError, UnicodeError, struct.error) as error:
        print(f"GATE_FAIL: {error}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())

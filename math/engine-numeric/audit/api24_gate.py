"""Offline, fail-closed Android API 24 gate for the B1 numeric module.

Python 3 standard library only: no build, network or dependency resolution.

Source mode binds the reviewed bytes. It then asks for a reviewed row for every
name the module does not declare, for every library name that it also declares, and
for every construct that reaches the platform without a name. The scan is lexical.
It resolves neither types nor overloads, so on its own it cannot establish
compatibility.

Compiled mode (--classes with --runtime) decides. Every platform member that fresh
production class files refer to, by name or by inheritance through a class of the
module or of the Kotlin library, must be on the reviewed allowlist. Neither mode is
a device qualification.
"""
import argparse
import hashlib
import io
import json
from pathlib import Path
import re
import sys
from typing import NamedTuple
from xml.etree import ElementTree
import zipfile

AUDIT = Path(__file__).resolve().parent
MODULE = AUDIT.parent
PACKAGE = "com/superpowercalculator/math/numeric/"
MAX_API = 24
REVIEWED = ("source-identities.json", "source-inventory.json", "platform-allowlist.json")

BINARY_NAME = r"[\w$]+(?:/[\w$]+)*"
FIELD_TYPE = rf"\[*(?:[BCDFIJSZ]|L{BINARY_NAME};)"
METHOD_TYPE = rf"\((?:{FIELD_TYPE})*\)(?:V|{FIELD_TYPE})"
MEMBER = re.compile(rf"{BINARY_NAME} (?:<init>|[\w$]+) (?:{FIELD_TYPE}|{METHOD_TYPE})", re.ASCII)


def require(condition, message):
    if not condition:
        raise ValueError(message)


def located(place, read, *arguments):
    """Name the file in whatever error reading it raises."""
    try:
        return read(*arguments)
    except ValueError as error:
        raise ValueError(f"{place}: {error}") from error


def blob_id(data):
    # A Windows Git checkout may use CRLF. No other normalization is admitted.
    data = data.replace(b"\r\n", b"\n")
    return hashlib.sha1(b"blob " + str(len(data)).encode("ascii") + b"\0" + data).hexdigest()


class Policy(NamedTuple):
    """The reviewed names in platform-allowlist.json."""
    classes: dict   # platform class -> API level that introduced it
    members: dict   # "owner name descriptor" -> API level that introduced it
    contracts: set  # the contracts module's members that this module may use
    library: set    # names that can start or continue a call into library code


def types_in(members):
    """Every class that a list of "owner name descriptor" entries mentions."""
    return {name for member in members
            for name in [member.split(" ")[0], *re.findall(r"L([\w$/]+);", member.split(" ")[2])]}


def read_policy(data):
    require(data["schema"] == 2 and data["maxApi"] == MAX_API, "unknown allowlist schema")
    classes = {owner: row["since"] for owner, row in data["classes"].items()}
    members = {f"{owner} {member}": since for owner, row in data["classes"].items()
               for member, since in row["members"].items()}
    contracts = set(data["contractMembers"])
    for name, since in [*classes.items(), *members.items()]:
        require(type(since) is int and 1 <= since <= MAX_API, f"not an API {MAX_API} entry: {name}")
    for member in [*members, *contracts]:
        require(MEMBER.fullmatch(member), f"not an exact member: {member}")
    mentioned = types_in([*members, *contracts])
    for owner, row in data["classes"].items():
        require(row["members"] or owner in mentioned or row.get("note"), f"unexplained class: {owner}")
    library = {owner.rpartition("/")[2] for owner in classes}
    library.update(" ".join(data["memberNames"] + data["visibleNames"]).split())
    return Policy(classes, members, contracts, library)


# Source scan. The admitted dialect is narrower than Kotlin: a form that these
# patterns cannot account for is refused, never skipped.
LITERAL_OR_COMMENT = re.compile(
    r'/\*[\s\S]*?\*/|//[^\n]*|"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\\n])*\'')
HEADER = re.compile(r"\s*(?:package\s+([\w.]+)|import\s+([\w.]+))\s*")
QUALIFIED = re.compile(r"\b(?:java|javax|android|androidx|kotlin|kotlinx|sun|jdk)\s*\.")
IDENTIFIER = re.compile(r"\b[A-Za-z_]\w*")
ACCESSOR = re.compile(r"(?<![.\w])get\(\)\s*=(?!=)")
KEYWORDS = set("""as break class continue do else false for fun if in interface is null object package
    return super this throw true try typealias typeof val var when while""".split())
SOFT_KEYWORDS = set("""abstract actual annotation by catch companion const constructor crossinline data
    delegate dynamic enum expect external field file final finally get import infix init inline inner
    internal it lateinit noinline open operator out override param private property protected public
    receiver reified sealed set setparam suspend tailrec value vararg where""".split())
DECLARATIONS = [re.compile(pattern) for pattern in (
    r"\bfun\s+(?:<\s*\w+\s*>\s*)?([A-Za-z_]\w*)\s*\(",
    r"\bfun\s+<\s*(\w+)\s*>",
    r"(?<!:)\b(?:class|interface|object)\s+([A-Za-z_]\w*)",
    r"\b(?:val|var)\s+([A-Za-z_]\w*)",
    r"\bfor\s*\(\s*([A-Za-z_]\w*)\s+in\b",
    r"\b([A-Za-z_]\w*)\s*:(?!:)",
)]
DECLARED_TYPE = DECLARATIONS[2]
GENERIC_FUNCTION = re.compile(r"\bfun\s+<\s*\w+\s*>\s*(\w+)")
ENUM_BODY = re.compile(r"\benum\s+class\s+\w+(?:\s*\([^)]*\))?\s*\{([^;}]*)")
ENUM_ENTRY = re.compile(r"(?:^|,)\s*([A-Z]\w*)")
# Constructs whose lowering reaches a platform member that the source never names.
CONSTRUCTS = {
    "class declaration": r"\b(?:class|object)\b",
    "enum class": r"\benum\b",
    "data class": r"\bdata\b",
    "nullable primitive": r"\b(?:Boolean|Byte|Char|Double|Float|Int|Long|Short)\s*\?",
    "index operator": r"\[",
    "for loop": r"\bfor\b",
    "when expression": r"\bwhen\b",
    "string concatenation": r'""\s*\+|\+=?\s*""',
}


def clean_source(raw, importable):
    """Blank comments and literals, check the header lines and return the body."""
    def blank(match):
        token = match.group()
        if token.startswith("/"):
            require(token.startswith("//") or "/*" not in token[2:], "nested comment requires review")
            return "\n" * token.count("\n") or " "
        require("$" not in token, "string template requires review")
        return token[0] * 2

    raw = raw.replace("\r\n", "\n")
    require("\r" not in raw and '"""' not in raw, "lone carriage return or raw string requires review")
    text = LITERAL_OR_COMMENT.sub(blank, raw)
    remainder = text.replace('""', "").replace("''", "")
    require(text.isascii() and "/*" not in text and not set("\"'`") & set(remainder),
            "unrecognized lexical construct")
    body = []
    for line in text.split("\n"):
        header = HEADER.fullmatch(line)
        if header is None:
            body.append(line)
        else:
            require(header[1] == PACKAGE[:-1].replace("/", ".") or header[2] in importable,
                    f"unreviewed header: {line.strip()}")
    text = "\n".join(body)
    require(not re.search(r"\b(?:package|import)\b", text), "alias, wildcard or shared header line")
    require(not QUALIFIED.search(text), "fully qualified platform or runtime name requires review")
    # An integer literal admits no BigDecimal or BigInteger operand (R-06).
    require(not re.search(r"[/%](?!\s*\d)", text), "division is reviewed only by an integer literal")
    return text


def declared_names(text):
    names = {name for pattern in DECLARATIONS for name in pattern.findall(text)}
    return names.union(*(ENUM_ENTRY.findall(body) for body in ENUM_BODY.findall(text)))


def needed_rows(sources, library):
    """The (name or construct, file) pairs that the module's own declarations do not settle."""
    whole = "\n".join(sources.values())
    declared = SOFT_KEYWORDS | declared_names(whole)
    constructs = dict(CONSTRUCTS)
    generic = GENERIC_FUNCTION.findall(whole)
    if generic:
        constructs["generic call"] = rf"\b(?:{'|'.join(sorted(set(generic)))})\b"
    needed = set()
    for file, text in sources.items():
        used = set(IDENTIFIER.findall(ACCESSOR.sub(" ", text))) - KEYWORDS
        keys = (used - declared) | (used & library)
        keys.update(label for label, pattern in constructs.items() if re.search(pattern, text))
        needed.update((key, file) for key in keys)
    return needed, declared


def check_inventory(inventory, sources, policy):
    """Require exactly one reviewed row per needed pair, and a row for every allowlisted member."""
    require(inventory["schema"] == 2, "unknown inventory schema")
    needed, declared = needed_rows(sources, policy.library)
    rows = [(key, "LOWERING", row) for key, group in inventory["constructs"].items() for row in group]
    rows += [(key, row["basis"], row) for key, group in inventory["names"].items() for row in group]
    classes = {owner.rpartition("/")[2] for owner in policy.classes}
    covered, explained = set(), set()
    for key, basis, row in rows:
        members = row.get("members", [])
        require(row["files"] and row["note"], f"incomplete row: {key}")
        require(basis in ("LOWERING", "KOTLIN")
                or basis == "PLATFORM" and (members or key in classes)
                or basis == "CONTRACTS" and not members
                or basis == "MODULE" and not members and key in declared,
                f"invalid row basis: {key} {basis}")
        for file in row["files"]:
            require((key, file) not in covered, f"duplicate row: {key} in {file}")
            covered.add((key, file))
        explained.update(members)
    require(covered == needed, f"rows differ from source: missing={sorted(needed - covered)}; "
                               f"stale={sorted(covered - needed)}")
    allowed = set(policy.members)
    require(explained == allowed, f"rows differ from allowlist: unlisted={sorted(explained - allowed)}; "
                                  f"unexplained={sorted(allowed - explained)}")
    return len(rows)


def read_sources(module, manifest, policy):
    """Bind every reviewed byte, then return the cleaned text of each production source."""
    require(manifest["schema"] == 2, "unknown identity schema")
    require(blob_id((module / "build.gradle.kts").read_bytes()) == manifest["buildFile"],
            "build file differs from the reviewed bytes")
    root = module / "src/main"
    require(root.is_dir() and not root.is_symlink(), "missing or linked source root")
    data = {}
    for path in sorted(root.rglob("*")):
        require(not path.is_symlink(), f"linked source entry: {path}")
        if path.is_file():
            data[path.relative_to(module)] = path.read_bytes()
    actual = {place.as_posix(): blob_id(content) for place, content in data.items()}
    expected = manifest["files"]
    changed = sorted(p for p in actual.keys() | expected.keys() if actual.get(p) != expected.get(p))
    require(actual and not changed, f"sources differ from the reviewed bytes: {changed}")
    require(all(p.suffix == ".kt" for p in data) and len({p.stem for p in data}) == len(data),
            "source files must be uniquely named Kotlin files")
    importable = {name.replace("/", ".") for name in {*policy.classes, *types_in(policy.contracts)}}
    return {p.stem: located(p.name, lambda c: clean_source(c.decode("utf-8"), importable), content)
            for p, content in data.items()}


# Compiled scan.
TYPE_IN_TEXT = re.compile(rb"L([\w$]+(?:/[\w$]+)+)[;<]")
KOTLIN = "kotlin/"
ANNOTATIONS = "org/jetbrains/annotations/"
DYNAMIC = {15, 16, 17, 18}  # method handle, method type, dynamic constant, invokedynamic


class ClassFile:
    """The structure of one class file, read strictly to its last byte."""

    def __init__(self, data):
        self.data, self.offset = data, 0
        require(self.take(4) == b"\xca\xfe\xba\xbe", "not a class file")
        minor, major = self.number(2), self.number(2)
        self.version = f"{major}.{minor}"
        self.pool = self.read_pool()
        self.number(2)  # access flags
        self.name = self.class_name(self.number(2))
        self.parents = [self.class_name(self.number(2))]
        self.parents += [self.class_name(self.number(2)) for _ in range(self.number(2))]
        self.members = set()
        for grammar in (FIELD_TYPE, METHOD_TYPE):
            for _ in range(self.number(2)):
                self.number(2)  # access flags
                self.members.add((self.text(self.number(2)), self.descriptor(self.number(2), grammar)))
                self.read_attributes()
        self.source_files = self.read_attributes()
        require(self.offset == len(data), "trailing class file bytes")

    def take(self, count):
        end = self.offset + count
        require(end <= len(self.data), "truncated class file")
        value, self.offset = self.data[self.offset:end], end
        return value

    def number(self, size):
        return int.from_bytes(self.take(size), "big")

    def read_pool(self):
        pool = [None] * self.number(2)
        index = 1
        while index < len(pool):
            tag = self.number(1)
            if tag == 1:
                value = self.take(self.number(2))
            elif tag in (3, 4, 5, 6):
                value = self.take(8 if tag in (5, 6) else 4)
            elif tag in (7, 8, 16):
                value = self.number(2)
            elif tag in (9, 10, 11, 12, 17, 18):
                value = (self.number(2), self.number(2))
            elif tag == 15:
                value = (self.number(1), self.number(2))
            else:
                raise ValueError(f"unknown constant-pool tag {tag}")
            pool[index] = (tag, value)
            index += 2 if tag in (5, 6) else 1
        require(index == len(pool), "invalid constant-pool size")
        return pool

    def constant(self, index, tag):
        entry = self.pool[index] if 0 < index < len(self.pool) else None
        require(entry is not None and entry[0] == tag, "invalid constant-pool index")
        return entry[1]

    def text(self, index):
        return self.constant(index, 1).decode("ascii")

    def class_name(self, index):
        name = self.text(self.constant(index, 7))
        require(re.fullmatch(rf"{BINARY_NAME}|\[{FIELD_TYPE}", name), f"malformed class name: {name}")
        return name

    def descriptor(self, index, grammar):
        descriptor = self.text(index)
        require(re.fullmatch(grammar, descriptor), f"malformed descriptor: {descriptor}")
        return descriptor

    def read_attributes(self):
        """Step over an attribute table by its exact lengths; return the SourceFile names in it."""
        source = []
        for _ in range(self.number(2)):
            name = self.text(self.number(2))
            value = self.take(self.number(4))
            if name == "SourceFile":
                require(len(value) == 2, "invalid SourceFile")
                source.append(self.text(int.from_bytes(value, "big")))
        return source

    def references(self):
        """Every field and method constant, used by code or not."""
        found = set()
        for entry in self.pool:
            if entry is not None and entry[0] in (9, 10, 11):
                owner, pair = entry[1]
                name, descriptor = self.constant(pair, 12)
                found.add((self.class_name(owner), self.text(name),
                           self.descriptor(descriptor, FIELD_TYPE if entry[0] == 9 else METHOD_TYPE)))
        return found

    def types(self):
        """Every class named by a class constant, descriptor, signature, annotation or metadata text."""
        found = set()
        for index, entry in enumerate(self.pool):
            if entry is not None and entry[0] == 7:
                name = self.class_name(index)
                if not name.startswith("["):  # an array's element type is in its own text
                    found.add(name)
            elif entry is not None and entry[0] == 1:
                found.update(name.decode("ascii") for name in TYPE_IN_TEXT.findall(entry[1]))
        return found


def module_class(data):
    """One class file of this module. Whatever CP-1 output should not contain is an error."""
    item = ClassFile(data)
    require(item.version == "61.0", f"class file version {item.version} instead of 61.0")
    dynamic = DYNAMIC & {entry[0] for entry in item.pool if entry is not None}
    require(not dynamic, f"constant-pool tags {sorted(dynamic)} require review")
    require(len(item.source_files) == 1, "missing or duplicate SourceFile")
    return item


def read_classes(directory, sources):
    """Parse one complete, unmixed production class directory."""
    require(directory.is_dir() and not directory.is_symlink(), "missing or linked class output")
    reviewed = {f"{file}.kt" for file in sources}
    classes, hashes = {}, {}
    for path in sorted(directory.rglob("*")):
        place = path.relative_to(directory).as_posix()
        require(not path.is_symlink(), f"linked class output: {place}")
        if path.is_dir() or re.fullmatch(r"META-INF/[\w.-]+\.kotlin_module", place):
            continue
        data = path.read_bytes()
        item = located(place, module_class, data)
        require(place == f"{item.name}.class" and item.name.rpartition("/")[0] + "/" == PACKAGE
                and item.source_files[0] in reviewed, f"foreign class output: {place}")
        classes[item.name] = item
        hashes[item.name] = hashlib.sha256(data).hexdigest()
    for file, text in sources.items():
        compiled = {name.rpartition("/")[2].rpartition("$")[2]
                    for name, item in classes.items() if item.source_files == [f"{file}.kt"]}
        missing = set(DECLARED_TYPE.findall(text)) - compiled
        require(compiled and not missing, f"incomplete class output for {file}: {sorted(missing)}")
    return classes, hashes


def read_runtime(jar, digest):
    """The pinned Kotlin library's classes: they tell its own members from inherited platform members."""
    data = jar.read_bytes()
    require(hashlib.sha256(data).hexdigest() == digest, "not the pinned Kotlin library")
    with zipfile.ZipFile(io.BytesIO(data)) as archive:
        items = [located(name, ClassFile, archive.read(name)) for name in archive.namelist()
                 if name.startswith(KOTLIN) and name.endswith(".class")]
    return {item.name: item for item in items}


def suppliers(known, owner, name, descriptor):
    """The nearest known classes that declare a member and the unknown types that may supply it."""
    item = known.get(owner)
    if item is None or (name, descriptor) in item.members:
        return {owner}
    require(name != "<init>", f"undeclared constructor: {owner} {descriptor}")
    return set().union(*(suppliers(known, parent, name, descriptor) for parent in item.parents))


def compiled_gate(directory, sources, policy, runtime):
    """Check fresh production class output; return its hashes and every outside member it uses."""
    classes, hashes = read_classes(directory, sources)
    known = {**runtime, **classes}
    known_types = {*classes, *policy.classes, *types_in(policy.contracts)}
    reviewed = policy.contracts.union(policy.members)
    used, unreviewed = set(), set()
    for item in classes.values():
        unreviewed.update(name for name in located(item.name, item.types)
                          if name not in known_types and not name.startswith((KOTLIN, ANNOTATIONS)))
        for owner, name, descriptor in located(item.name, item.references):
            found = suppliers(known, owner, name, descriptor)
            if found & classes.keys():
                continue
            reached = {f"{supplier} {name} {descriptor}": supplier in runtime for supplier in found}
            admitted = {member for member, declared in reached.items() if declared or member in reviewed}
            used |= admitted
            if not admitted:
                unreviewed.update(reached)
    require(not unreviewed, f"unreviewed or missing references: {sorted(unreviewed)}")
    return hashes, used


def seal(reviewed, hashes):
    """One digest over the reviewed files and the exact class bytes checked against them."""
    payload = json.dumps({"reviewed": reviewed, "classes": hashes}, sort_keys=True, separators=(",", ":"))
    return hashlib.sha256(payload.encode("ascii")).hexdigest()


def check_levels(data, policy):
    """Compare every reviewed API level and the member names with the SDK's api-versions.xml."""
    text = data.decode("utf-8")
    require("<!DOCTYPE" not in text, "the API table must not declare entities")
    table = {row.get("name"): row for row in ElementTree.fromstring(text).iter("class")}

    def lineage(owner, since=1):
        """A class and its supertypes, each with the level from which its members are inherited."""
        row = table.get(owner)
        if row is not None:
            since = max(since, int(row.get("since", 1)))
            yield row, since
            for link in row:
                if link.tag in ("extends", "implements"):
                    yield from lineage(link.get("name"), max(since, int(link.get("since", 1))))

    spelled = set()
    for owner, level in policy.classes.items():
        require(owner in table and int(table[owner].get("since", 1)) == level, f"API level differs: {owner}")
        spelled.update(member.get("name") for row, _ in lineage(owner)
                       for member in row if member.tag in ("method", "field"))
    # Kotlin also spells a getter as a property, and java.lang needs no import.
    names = {member.partition("(")[0] for member in spelled}
    names.update(member[3].lower() + member[4:].partition("(")[0] for member in spelled
                 if re.match(r"get[A-Z]\w*\(\)[^V]", member))
    names.update(name.rpartition("/")[2] for name in table if re.fullmatch(r"java/lang/\w+", name))
    for entry, level in policy.members.items():
        owner, name, descriptor = entry.split(" ")
        key = name + descriptor if descriptor.startswith("(") else name
        levels = [max(since, int(member.get("since", 1))) for row, since in lineage(owner)
                  for member in row if member.tag in ("method", "field") and member.get("name") == key
                  and "removed" not in member.attrib and (name != "<init>" or row.get("name") == owner)]
        require(levels and min(levels) == level, f"API level differs: {entry}")
    missing = names - policy.library - {"<init>", "<clinit>"}
    require(not missing, f"library names missing from the allowlist: {sorted(missing)}")
    return hashlib.sha256(data).hexdigest()


def run(arguments):
    manifest, inventory, allowlist = (
        json.loads((AUDIT / name).read_text(encoding="utf-8")) for name in REVIEWED)
    policy = read_policy(allowlist)
    sources = read_sources(MODULE, manifest, policy)
    rows = check_inventory(inventory, sources, policy)
    print(f"SOURCE_GATE_PASS: {len(sources)} files; {rows} rows; {len(policy.members)} platform members")
    if arguments.api_versions is None:
        print("API_LEVELS_NOT_CHECKED")
    else:
        print(f"API_LEVELS_PASS: {check_levels(arguments.api_versions.read_bytes(), policy)}")
    require((arguments.classes is None) == (arguments.runtime is None), "--classes needs --runtime")
    if arguments.classes is None:
        print("COMPILED_GATE_NOT_RUN; source names alone do not establish API 24 compatibility")
        return
    runtime = read_runtime(arguments.runtime, manifest["kotlinRuntime"]["sha256"])
    hashes, used = compiled_gate(arguments.classes, sources, policy, runtime)
    reviewed = {name: blob_id((AUDIT / name).read_bytes()) for name in (*REVIEWED, Path(__file__).name)}
    for label, members in (("USED", used), ("NOT_USED", set(policy.members) - used)):
        for member in sorted(members):
            print(f"{label}: {member}")
    print(f"SOURCE_CLASS_SEAL_SHA256: {seal(reviewed, hashes)}")
    platform = len(used & set(policy.members))
    print(f"COMPILED_REFERENCE_PASS: {len(hashes)} classes; {platform} platform members")


def main():
    parser = argparse.ArgumentParser(
        description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--classes", type=Path, help="fresh production Kotlin class directory")
    parser.add_argument("--runtime", type=Path, help="the pinned kotlin-stdlib jar")
    parser.add_argument("--api-versions", type=Path, help="api-versions.xml of an installed SDK platform")
    try:
        run(parser.parse_args())
    except (ValueError, OSError, LookupError, TypeError, AttributeError, RecursionError,
            ElementTree.ParseError) as error:
        print(f"GATE_FAIL: {type(error).__name__}: {error}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())

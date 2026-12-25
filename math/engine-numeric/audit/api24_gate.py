"""Offline, fail-closed Android API 24 gate for the B1 numeric module.

Python 3 standard library only: no build, network or dependency resolution.

Source mode binds the reviewed bytes, all lexical inventory rows and a separate
per-use certificate with exact member descriptors and reviewed source contexts.
The per-use review is manual, checked mechanically, not compiler type resolution.
Generated lowering is a candidate until observed in separately qualified output.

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

from jvm_signatures import signature_types

AUDIT = Path(__file__).resolve().parent
MODULE = AUDIT.parent
PACKAGE = "com/superpowercalculator/math/numeric/"
MAX_API = 24
REVIEWED = ("source-identities.json", "source-inventory.json", "platform-allowlist.json", "source-sites.json")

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
    "primitive division": r"[/%]",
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
    # Require the complete right operand to be a plain integer literal, not
    # a digit-prefixed decimal, call, cast, indexing or postfix conversion.
    # This is a syntax restriction, not a proof of the left operand's type;
    # the independently reviewed per-use record binds that source expression.
    for occurrence in re.finditer(r"[/%]", text):
        rest = text[occurrence.end():]
        literal = re.match(r"\s*[0-9]+(?:_[0-9]+)*(?:L)?(?![\w.])", rest)
        require(literal is not None, "division is reviewed only by a complete integer literal")
        suffix = rest[literal.end():]
        continuation = suffix.lstrip()
        require(not continuation.startswith((".", "?.", "::", "[", "(", "!!", "++", "--"))
                and not re.match(r"as\b|<[^<>]+>\s*\(", continuation),
                "postfix or cast division operand requires review")
        tail = suffix.lstrip(" \t")
        require(not tail or tail[0] in "\n),]}+-*/%<>=!&|?:;",
                "nonliteral division operand requires review")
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


def site_locations(sources, inventory):
    """Enumerate every reviewed name/construct occurrence at a lexical location.

    Coordinates are in the normalized, comment/literal-redacted source body
    used by check_inventory, not raw diagnostic coordinates. Each row also
    carries its exact normalized line. The separate reviewed Git blob binds
    the complete original file, including declarations/imports elsewhere.
    """
    whole = "\n".join(sources.values())
    constructs = dict(CONSTRUCTS)
    generic = GENERIC_FUNCTION.findall(whole)
    if generic:
        constructs["generic call"] = rf"\b(?:{'|'.join(sorted(set(generic)))})\b"
    by_file = {file: {} for file in sources}
    for key, group in inventory["names"].items():
        for row in group:
            for file in row["files"]:
                by_file[file][key] = (row, rf"\b{re.escape(key)}\b", False)
    for key, group in inventory["constructs"].items():
        for row in group:
            for file in row["files"]:
                by_file[file][key] = (row, constructs[key], True)
    result = {}
    for file, source in sources.items():
        sites = []
        lines = source.split("\n")
        ignored_getters = [match.span() for match in ACCESSOR.finditer(source)]
        for key, (row, pattern, construct) in by_file[file].items():
            for match in re.finditer(pattern, source):
                if not construct and any(start <= match.start() < end for start, end in ignored_getters):
                    continue
                line = source.count("\n", 0, match.start()) + 1
                col = match.start() - source.rfind("\n", 0, match.start())
                sites.append(([key, line, col, lines[line - 1]], row, construct))
        result[file] = sorted(sites, key=lambda site: (site[0][1], site[0][2], site[0][0]))
    return result


def check_direct_form(location, member):
    """Reject syntactic mismatches even when a reviewer rebinds a site record.

    Exact receiver types still belong to the reviewed source certificate;
    no claim of general Kotlin type inference is made here.
    """
    key, _, column, line = location
    owner, name, descriptor = member.split(" ")
    before, suffix = line[:column - 1], line[column - 1:]
    if name == "<init>":
        require(key == owner.rpartition("/")[2] and
                re.match(rf"{re.escape(key)}\s*(?:<[^>]+>\s*)?\(", suffix),
                "constructor form differs from reviewed signature")
    else:
        require(key == name and before.rstrip().endswith("."),
                "member spelling or receiver differs from exact signature")
        if descriptor.startswith("(") and name not in ("name", "size", "length"):
            require(re.match(rf"{re.escape(name)}\s*\(", suffix),
                    "method form differs from reviewed signature")


# These files use divide/round as module methods, or as BigInteger.divide
# in BoundedIntegers. Bind the exception to the entire reviewed production
# source set so another file cannot change receiver declarations or shadow
# bindings while retaining a historical exception.
NON_DECIMAL_SCOPE_SHA256 = "0a2d84f38a21d888627d93a3329f8d0272d8085c6333edf2154f50e1406389ba"
NON_DECIMAL_FILES = {
    "BoundedIntegers",
    "DirectedRoots",
    "IndependentArithmetic",
    "IndependentRounding",
    "ScientificEvaluator",
    "ScientificExact",
    "ScientificIntervals",
}
DECIMAL_CALLS = {
    "divide": ("(Ljava/math/BigDecimal;Ljava/math/MathContext;)Ljava/math/BigDecimal;",
               r"divide\(b\.value,\s*MathContext\(working,\s*direction\)\)"),
    "round": ("(Ljava/math/MathContext;)Ljava/math/BigDecimal;",
              r"round\(MathContext\((?:working|precision),\s*direction\)\)"),
}


def guarded_decimal_sites(source, file, reviewed_scope):
    """Find protected spellings without reading the inventory or classifications."""
    if reviewed_scope and file in NON_DECIMAL_FILES:
        return set()
    declarations = {match.start(1) for match in DECLARATIONS[0].finditer(source)}
    return {(name.group(), source.count("\n", 0, name.start()) + 1,
             name.start() - source.rfind("\n", 0, name.start()))
            for name in re.finditer(r"\b(?:divide|round)\b", source)
            if name.start() not in declarations}


def check_decimal_form(location, basis, members):
    name, _, column, line = location
    descriptor, form = DECIMAL_CALLS[name]
    member = f"java/math/BigDecimal {name} {descriptor}"
    require(re.match(form, line[column - 1:]),
            f"BigDecimal.{name} must use the reviewed MathContext overload")
    require(basis == "DIRECT" and members == [member],
            f"BigDecimal.{name} requires its exact DIRECT MathContext descriptor")


def check_sites(review, manifest, inventory, sources, policy):
    """A per-use review certificate; rehashing source-identities alone is not approval.

    Direct calls carry exactly one exact JVM member; generated/lowered constructs
    carry an explicit reviewed set (compiled observation remains authoritative).
    Nonmember lexical uses are explicitly classified rather than granted a
    file-wide overload exemption. The recorded contexts must be reviewed by a
    non-author whenever the source changes; this is not a Kotlin type resolver.
    """
    require(review["schema"] == 1, "unknown per-use review schema")
    actual = site_locations(sources, inventory)
    files = review["files"]
    require(set(files) == set(actual), "per-use file inventory differs")
    identities = {Path(path).stem: digest for path, digest in manifest["files"].items()}
    source_binding = json.dumps(manifest["files"], sort_keys=True, separators=(",", ":")).encode("ascii")
    reviewed_scope = hashlib.sha256(source_binding).hexdigest() == NON_DECIMAL_SCOPE_SHA256
    explained = set()
    expected_by_row, explained_by_row = {}, {}
    count = 0
    for file, locations in actual.items():
        document = files[file]
        require(document["reviewedBlob"] == identities[file],
                f"per-use approval has not been rebound to reviewed bytes: {file}")
        protected = guarded_decimal_sites(sources[file], file, reviewed_scope)
        records = document["sites"]
        require(len(records) == len(locations), f"per-use location count differs: {file}")
        for record, (location, row, construct) in zip(records, locations):
            require(isinstance(record, list) and len(record) == 6 and record[:4] == location,
                    f"unreviewed source use: {file}:{location[1]}:{location[2]} {location[0]}")
            basis, members = record[4:]
            require(basis in ("DIRECT", "LOWERING", "NONMEMBER") and isinstance(members, list),
                    f"invalid per-use classification: {file}:{location[1]}")
            require(all(isinstance(member, str) for member in members) and len(set(members)) == len(members),
                    "invalid or duplicate per-use member")
            require(set(members) <= set(row.get("members", [])) and set(members) <= set(policy.members),
                    f"unlisted exact use: {file}:{location[1]}")
            require((basis == "NONMEMBER" and not members)
                    or (basis == "DIRECT" and not construct and len(members) == 1)
                    or (basis == "LOWERING" and bool(members)),
                    f"per-use member cardinality differs: {file}:{location[1]}")
            position = tuple(location[:3])
            if position in protected:
                check_decimal_form(location, basis, members)
                protected.remove(position)
            if basis == "DIRECT":
                check_direct_form(location, members[0])
            row_key = (file, location[0])
            expected_by_row[row_key] = set(row.get("members", []))
            explained_by_row.setdefault(row_key, set()).update(members)
            explained.update(members)
            count += 1
        require(not protected, f"missing protected divide/round use: {file} {sorted(protected)}")
    require(explained_by_row == expected_by_row, "per-use signatures do not cover every reviewed file/name row")
    require(explained == set(policy.members),
            f"platform members not covered by exact uses: {sorted(set(policy.members) - explained)}")
    return count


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

    def __init__(self, data, strict=False):
        self.data, self.offset = data, 0
        self.strict = strict
        self.attribute_members = set()
        self.attribute_types = set()
        self.owned_classes = set()
        require(self.take(4) == b"\xca\xfe\xba\xbe", "not a class file")
        minor, major = self.number(2), self.number(2)
        self.version = f"{major}.{minor}"
        self.pool = self.read_pool()
        self.access = self.number(2)
        self.name = self.class_name(self.number(2))
        above = self.number(2)
        self.superclass = self.class_name(above) if above else None
        self.interfaces = [self.class_name(self.number(2)) for _ in range(self.number(2))]
        self.parents = ([self.superclass] if self.superclass else []) + self.interfaces
        self.members = set()
        self.member_flags = {}
        for grammar, context in ((FIELD_TYPE, "field"), (METHOD_TYPE, "method")):
            for _ in range(self.number(2)):
                flags = self.number(2)
                key = (self.text(self.number(2)), self.descriptor(self.number(2), grammar))
                require(key not in self.members, "duplicate declared member")
                self.members.add(key)
                self.member_flags[key] = flags
                self.read_attributes(context, flags)
        self.source_files = self.read_attributes("class")
        require(self.offset == len(data), "trailing class file bytes")

    def take(self, count):
        end = self.offset + count
        require(0 <= count and end <= len(self.data), "truncated class file")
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
        self.attribute_types.update(re.findall(rf"L({BINARY_NAME});", descriptor))
        return descriptor

    def read_attributes(self, context, flags=0):
        """Parse the admitted module attribute dialect; pinned libraries only supply declarations."""
        source = []
        seen = set()
        for _ in range(self.number(2)):
            name = self.text(self.number(2))
            length = self.number(4)
            end = self.offset + length
            require(end <= len(self.data), "truncated attribute")
            if self.strict:
                require(name not in seen or name in ("LineNumberTable", "LocalVariableTable",
                                                     "LocalVariableTypeTable"), "duplicate attribute: " + name)
            seen.add(name)
            if name == "SourceFile":
                require(length == 2 and context == "class", "invalid SourceFile")
                source.append(self.text(self.number(2)))
            elif not self.strict:
                self.take(length)
            else:
                self.read_attribute(name, context, end)
            require(self.offset == end, "invalid attribute length: " + name)
        if self.strict and context == "method":
            require(not flags & 0x0100, "native module method not admitted")
            require(("Code" in seen) == (not flags & 0x0400),
                    "concrete method requires Code; abstract method forbids Code")
        return source

    def annotation(self):
        descriptor = self.descriptor(self.number(2), rf"L{BINARY_NAME};")
        self.attribute_types.add(descriptor[1:-1])
        names = set()
        for _ in range(self.number(2)):
            name = self.text(self.number(2))
            require(name not in names, "duplicate annotation element")
            names.add(name)
            self.element_value()

    def element_value(self):
        tag = chr(self.number(1))
        if tag in "BCISZ":
            self.constant(self.number(2), 3)
        elif tag in "DFJ":
            self.constant(self.number(2), {"D": 6, "F": 4, "J": 5}[tag])
        elif tag == "s":
            self.constant(self.number(2), 1)  # modified UTF-8, not a JVM name
        elif tag == "e":
            descriptor = self.descriptor(self.number(2), rf"L{BINARY_NAME};")
            member = self.text(self.number(2))
            require(re.fullmatch(r"[\w$]+", member, re.ASCII), "bad annotation enum member")
            self.attribute_types.add(descriptor[1:-1])
            self.attribute_members.add((9, descriptor[1:-1], member, descriptor))
        elif tag == "c":
            desc = self.descriptor(self.number(2), rf"V|{FIELD_TYPE}")
            self.attribute_types.update(re.findall(r"L([\w$/]+);", desc))
        elif tag == "@":
            self.annotation()
        elif tag == "[":
            for _ in range(self.number(2)):
                self.element_value()
        else:
            raise ValueError("invalid annotation tag")

    def verification_type(self):
        tag = self.number(1)
        require(tag <= 8, "invalid stack map verification type")
        if tag == 7:
            self.class_name(self.number(2))
        elif tag == 8:
            self.number(2)

    def stack_map(self):
        for _ in range(self.number(2)):
            frame = self.number(1)
            if frame <= 63:
                continue
            if frame <= 127:
                self.verification_type()
            elif frame == 247:
                self.number(2)
                self.verification_type()
            elif 248 <= frame <= 251:
                self.number(2)
            elif 252 <= frame <= 254:
                self.number(2)
                for _ in range(frame - 251):
                    self.verification_type()
            elif frame == 255:
                self.number(2)
                for _ in range(2):
                    for _ in range(self.number(2)):
                        self.verification_type()
            else:
                raise ValueError("invalid stack map frame")

    def type_annotation(self):
        target = self.number(1)
        if target in (0x00, 0x01, 0x16):
            self.number(1)
        elif target in (0x10, 0x17, 0x42, 0x43, 0x44, 0x45, 0x46):
            self.number(2)
        elif target in (0x11, 0x12):
            self.take(2)
        elif target in (0x13, 0x14, 0x15):
            pass
        elif target in (0x40, 0x41):
            self.take(6 * self.number(2))
        elif 0x47 <= target <= 0x4B:
            self.take(3)
        else:
            raise ValueError("unknown type annotation target")
        for _ in range(self.number(1)):
            kind, argument = self.number(1), self.number(1)
            require(kind <= 3 and (kind == 3 or argument == 0), "invalid annotation type path")
        self.annotation()

    def read_attribute(self, name, context, end):
        if name == "Code":
            require(context == "method", "Code outside method")
            self.take(4)  # max_stack, max_locals
            length = self.number(4)
            require(0 < length <= 65535, "invalid Code length")
            self.take(length)
            for _ in range(self.number(2)):
                start, stop, handler, catch = (self.number(2) for _ in range(4))
                require(0 <= start < stop <= length and handler < length, "invalid exception range")
                if catch:
                    self.class_name(catch)
            self.read_attributes("code")
        elif name in ("RuntimeVisibleAnnotations", "RuntimeInvisibleAnnotations"):
            require(context in ("class", "field", "method"), "annotation in wrong context")
            for _ in range(self.number(2)):
                self.annotation()
        elif name in ("RuntimeVisibleParameterAnnotations", "RuntimeInvisibleParameterAnnotations"):
            require(context == "method", "parameter annotation outside method")
            for _ in range(self.number(1)):
                for _ in range(self.number(2)):
                    self.annotation()
        elif name in ("RuntimeVisibleTypeAnnotations", "RuntimeInvisibleTypeAnnotations"):
            for _ in range(self.number(2)):
                self.type_annotation()
        elif name == "AnnotationDefault":
            require(context == "method", "annotation default outside method")
            self.element_value()
        elif name == "InnerClasses":
            require(context == "class", "InnerClasses outside class")
            for _ in range(self.number(2)):
                inner, outer, simple, _ = (self.number(2) for _ in range(4))
                item = self.class_name(inner)
                if outer:
                    self.class_name(outer)
                if simple:
                    self.text(simple)
                if item.startswith(PACKAGE):
                    self.owned_classes.add(item)
        elif name == "EnclosingMethod":
            require(context == "class", "EnclosingMethod outside class")
            owner, pair = self.class_name(self.number(2)), self.number(2)
            if pair:
                key, desc = self.constant(pair, 12)
                self.attribute_members.add((10, owner, self.text(key), self.descriptor(desc, METHOD_TYPE)))
        elif name in ("NestHost", "NestMembers"):
            require(context == "class", "nest attribute outside class")
            for _ in range(1 if name == "NestHost" else self.number(2)):
                item = self.class_name(self.number(2))
                if item.startswith(PACKAGE):
                    self.owned_classes.add(item)
        elif name == "PermittedSubclasses":
            require(context == "class" and not self.access & 0x0010,
                    "invalid PermittedSubclasses context")
            require(end - self.offset >= 2, "invalid PermittedSubclasses length")
            count = self.number(2)
            require(end - self.offset == 2 * count, "invalid PermittedSubclasses length")
            subclasses = set()
            for _ in range(count):
                item = self.class_name(self.number(2))
                require(not item.startswith("[") and item != self.name, "invalid permitted subclass")
                require(item not in subclasses, "duplicate permitted subclass")
                subclasses.add(item)
            self.attribute_types.update(subclasses)
            self.owned_classes.update(item for item in subclasses if item.startswith(PACKAGE))
        elif name == "Exceptions":
            require(context == "method", "Exceptions outside method")
            for _ in range(self.number(2)):
                self.class_name(self.number(2))
        elif name == "Signature":
            require(context != "code", "Signature inside Code")
            self.attribute_types.update(signature_types(self.text(self.number(2)), context))
        elif name == "ConstantValue":
            require(context == "field", "ConstantValue outside field")
            index = self.number(2)
            require(0 < index < len(self.pool) and self.pool[index] is not None
                    and self.pool[index][0] in (3, 4, 5, 6, 8), "bad ConstantValue")
        elif name == "MethodParameters":
            require(context == "method", "MethodParameters outside method")
            for _ in range(self.number(1)):
                index = self.number(2)
                if index:
                    self.text(index)
                self.number(2)
        elif name == "LineNumberTable":
            require(context == "code", "line table outside Code")
            self.take(4 * self.number(2))
        elif name in ("LocalVariableTable", "LocalVariableTypeTable"):
            require(context == "code", "local variable table outside Code")
            for _ in range(self.number(2)):
                self.take(4)
                self.text(self.number(2))
                if name == "LocalVariableTable":
                    self.descriptor(self.number(2), FIELD_TYPE)
                else:
                    self.attribute_types.update(signature_types(self.text(self.number(2)), "field"))
                self.number(2)
        elif name == "StackMapTable":
            require(context == "code", "stack map outside Code")
            self.stack_map()
        elif name in ("Synthetic", "Deprecated"):
            require(context != "code", "marker inside Code")
        elif name == "SourceDebugExtension":
            require(context == "class", "source debug extension outside class")
            self.take(end - self.offset)
        else:
            raise ValueError("unreviewed class attribute: " + name)

    def typed_references(self):
        """Every member constant and member-bearing annotation/enclosing attribute."""
        found = set(self.attribute_members)
        for entry in self.pool:
            if entry is not None and entry[0] in (9, 10, 11):
                owner, pair = entry[1]
                name, descriptor = self.constant(pair, 12)
                found.add((entry[0], self.class_name(owner), self.text(name),
                           self.descriptor(descriptor, FIELD_TYPE if entry[0] == 9 else METHOD_TYPE)))
        return found

    def references(self):
        return {entry[1:] for entry in self.typed_references()}

    def types(self):
        """Every class named by a class constant, descriptor, signature, annotation or metadata text."""
        found = set(self.attribute_types) | self.owned_classes
        for index, entry in enumerate(self.pool):
            if entry is not None and entry[0] == 7:
                name = self.class_name(index)
                if not name.startswith("["):  # an array's element type is in its own text
                    found.add(name)
            elif entry is not None and entry[0] == 1:
                found.update(name.decode("ascii") for name in TYPE_IN_TEXT.findall(entry[1]))
        return found | self.attribute_types


def module_class(data):
    """One class file of this module. Whatever CP-1 output should not contain is an error."""
    item = ClassFile(data, strict=True)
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
        if path.is_dir():
            continue
        data = path.read_bytes()
        require(place not in hashes, "duplicate output path")
        if re.fullmatch(r"META-INF/[\w.-]+\.kotlin_module", place):
            require(data, "empty Kotlin module metadata")
            hashes[place] = hashlib.sha256(data).hexdigest()
            continue
        item = located(place, module_class, data)
        require(place == f"{item.name}.class" and item.name.rpartition("/")[0] + "/" == PACKAGE
                and item.source_files[0] in reviewed, f"foreign class output: {place}")
        classes[item.name] = item
        hashes[place] = hashlib.sha256(data).hexdigest()
    for file, text in sources.items():
        compiled = {name.rpartition("/")[2].rpartition("$")[2]
                    for name, item in classes.items() if item.source_files == [f"{file}.kt"]}
        missing = set(DECLARED_TYPE.findall(text)) - compiled
        require(compiled and not missing, f"incomplete class output for {file}: {sorted(missing)}")
    for item in classes.values():
        require(item.owned_classes <= classes.keys(),
                f"missing nested/generated class: {sorted(item.owned_classes - classes.keys())}")
    return classes, hashes


def read_runtime(jar, digest):
    """The pinned Kotlin library's classes: they tell its own members from inherited platform members."""
    data = jar.read_bytes()
    require(hashlib.sha256(data).hexdigest() == digest, "not the pinned Kotlin library")
    with zipfile.ZipFile(io.BytesIO(data)) as archive:
        names = [name for name in archive.namelist() if name.startswith(KOTLIN) and name.endswith(".class")]
        require(len(names) == len(set(names)), "duplicate pinned runtime path")
        items = [located(name, ClassFile, archive.read(name)) for name in names]
        require(all(name == item.name + ".class" for name, item in zip(names, items)),
                "pinned runtime class identity differs")
    require(len(items) == len({item.name for item in items}), "duplicate pinned runtime class")
    return {item.name: item for item in items}


class PlatformClasses:
    """Exact declarations from the installed SDK jar, bound to a reviewed digest."""
    def __init__(self, path, digest):
        data = path.read_bytes()
        require(hashlib.sha256(data).hexdigest() == digest, "SDK jar digest differs")
        self.archive = zipfile.ZipFile(io.BytesIO(data))
        entries = [name for name in self.archive.namelist() if name.endswith(".class")]
        require(len(entries) == len(set(entries)), "duplicate SDK class entry")
        self.entries = set(entries)
        self.cache = {}

    def get(self, name):
        if name + ".class" not in self.entries:
            return None
        if name not in self.cache:
            item = located(name, ClassFile, self.archive.read(name + ".class"))
            require(item.name == name, "SDK class identity differs")
            self.cache[name] = item
        return self.cache[name]

    def close(self):
        self.archive.close()


def resolve_reference(known, platform, tag, owner, name, descriptor):
    """JVMS class/superclass precedence, then maximally-specific interfaces.

    Constructors are declared-only; field lookup is declaration, interfaces,
    then superclass. Unsupported/ambiguous hierarchy is refused, never accepted
    because some other branch contains an allowed member.
    """
    require(tag in (9, 10, 11) and (tag == 9) != descriptor.startswith("("),
            f"descriptor differs from reference kind: {owner} {name} {descriptor}")
    key = (name, descriptor)

    def lookup(item):
        value = known.get(item)
        if value is None:
            value = platform.get(item)
        return value

    def need(item):
        value = lookup(item)
        require(value is not None, f"missing class declaration: {item}")
        return value

    if owner.startswith("["):
        require(tag == 10 and name == "clone" and descriptor == "()Ljava/lang/Object;",
                "unreviewed array member")
        return "java/lang/Object"
    item = need(owner)
    if name == "<init>":
        require(tag == 10 and not item.access & 0x0200 and descriptor.endswith(")V")
                and key in item.members and not item.member_flags[key] & 0x0008,
                f"undeclared or invalid constructor: {owner} {descriptor}")
        return owner
    require(name != "<clinit>", "class initializer reference")
    if tag == 9:
        def fields(current, seen):
            require(current not in seen, "cyclic field hierarchy")
            value = need(current)
            if key in value.members:
                return current
            found = {supplier for interface in value.interfaces
                     if (supplier := fields(interface, seen | {current})) is not None}
            require(len(found) <= 1, f"ambiguous field: {owner} {name} {descriptor}")
            if found:
                return next(iter(found))
            return fields(value.superclass, seen | {current}) if value.superclass else None
        supplier = fields(owner, set())
        require(supplier is not None, f"missing field: {owner} {name} {descriptor}")
        return supplier

    require(tag in (10, 11) and bool(item.access & 0x0200) == (tag == 11),
            f"method-reference kind differs from class flags: {owner}")
    interfaces = []
    if tag == 10:
        seen = set()
        current = owner
        while current:
            require(current not in seen, "cyclic superclass hierarchy")
            seen.add(current)
            value = need(current)
            if key in value.members:
                return current
            interfaces.extend(value.interfaces)
            current = value.superclass
    else:
        if key in item.members:
            return owner
        root = need("java/lang/Object")
        if key in root.members and root.member_flags[key] & 0x0001 and not root.member_flags[key] & 0x0008:
            return "java/lang/Object"
        interfaces.extend(item.interfaces)

    def closure(roots, visiting=None, done=None):
        visiting = set() if visiting is None else visiting
        done = set() if done is None else done
        for interface in roots:
            require(interface not in visiting, "cyclic interface hierarchy")
            if interface not in done:
                value = need(interface)
                require(value.access & 0x0200, "non-interface in interface table")
                closure(value.interfaces, visiting | {interface}, done)
                done.add(interface)
        return done

    candidates = {x for x in closure(interfaces)
                  if key in need(x).members and not need(x).member_flags[key] & 0x000A}
    maximal = {x for x in candidates if not any(
        x in closure(need(y).interfaces) for y in candidates - {x})}
    defaults = {x for x in maximal if not need(x).member_flags[key] & 0x0400}
    if len(defaults) == 1:
        return next(iter(defaults))
    # JVMS 5.4.3.3/4 permits any eligible declaration at this step,
    # including non-maximal ones. Refuse an open choice conservatively.
    require(len(candidates) == 1, f"missing or ambiguous method: {owner} {name} {descriptor}")
    return next(iter(candidates))


def check_platform_reference(policy, platform, tag, owner, name, descriptor):
    symbolic = f"{owner} {name} {descriptor}"
    require(symbolic in policy.members, f"unreviewed platform reference: {symbolic}")
    supplier = resolve_reference({}, platform, tag, owner, name, descriptor)
    declared = f"{supplier} {name} {descriptor}"
    require(declared in policy.members, f"unreviewed platform declaration: {declared} (from {symbolic})")
    return {symbolic, declared}


def reconcile_platform(policy, platform):
    """Resolve every reviewed SDK member with the same rule used for class output."""
    require(all(platform.get(owner) is not None for owner in policy.classes), "SDK policy class missing")
    for entry in sorted(policy.members):
        owner, name, descriptor = entry.split(" ")
        klass = platform.get(owner)
        require(klass is not None, f"SDK class missing: {owner}")
        tag = 9 if not descriptor.startswith("(") else (11 if klass.access & 0x0200 else 10)
        check_platform_reference(policy, platform, tag, owner, name, descriptor)


def compiled_gate(directory, sources, policy, runtime, platform, annotations=None,
                  expected_output=None):
    """Check the full supplied output. A fresh sealed capture is mandatory in CLI mode."""
    classes, hashes = read_classes(directory, sources)
    if expected_output is not None:
        require(hashes == expected_output, "compiled output differs from captured inventory")
        require(sum(path.endswith(".kotlin_module") for path in hashes) == 1,
                "missing or duplicate Kotlin module metadata")
    annotations = {} if annotations is None else annotations
    known = {**runtime, **annotations, **classes}
    known_types = {*known, *policy.classes, *types_in(policy.contracts)}
    reviewed = policy.contracts.union(policy.members)
    used, unreviewed = set(), set()
    for item in classes.values():
        references = located(item.name, item.typed_references)
        unreviewed.update(name for name in located(item.name, item.types)
                          if name not in known_types)
        for tag, owner, name, descriptor in references:
            direct = f"{owner} {name} {descriptor}"
            if owner not in known and not owner.startswith("["):
                if direct not in reviewed:
                    unreviewed.add(direct)
                    continue
                if direct in policy.contracts:
                    used.add(direct)
                else:
                    used.update(check_platform_reference(policy, platform, tag, owner, name, descriptor))
                continue
            supplier = resolve_reference(known, platform, tag, owner, name, descriptor)
            if supplier in classes:
                continue
            member = f"{supplier} {name} {descriptor}"
            if supplier in runtime or supplier in annotations or member in reviewed:
                used.add(member)
            else:
                unreviewed.add(member)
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
    rows = list(ElementTree.fromstring(text).iter("class"))
    table = {row.get("name"): row for row in rows}
    require(None not in table and len(table) == len(rows), "duplicate or missing SDK class entry")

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


def unique_json(pairs):
    result = {}
    for key, value in pairs:
        require(key not in result, "duplicate JSON key: " + key)
        result[key] = value
    return result


def run(arguments):
    manifest, inventory, allowlist, site_review = (
        json.loads((AUDIT / name).read_text(encoding="utf-8"), object_pairs_hook=unique_json)
        for name in REVIEWED)
    policy = read_policy(allowlist)
    sources = read_sources(MODULE, manifest, policy)
    rows = check_inventory(inventory, sources, policy)
    sites = check_sites(site_review, manifest, inventory, sources, policy)
    print(f"SOURCE_GATE_PASS: {len(sources)} files; {rows} rows; {sites} reviewed uses; {len(policy.members)} platform members")
    api_digest = None
    if arguments.api_versions is None:
        print("API_LEVELS_NOT_CHECKED")
    else:
        api_digest = check_levels(arguments.api_versions.read_bytes(), policy)
        require(arguments.api_sha256 == api_digest, "SDK API metadata digest differs from reviewed input")
        print(f"API_LEVELS_PASS: {api_digest}")
    require((arguments.classes is None) == (arguments.runtime is None), "--classes needs --runtime")
    if arguments.classes is None:
        print("COMPILED_GATE_NOT_RUN; source names alone do not establish API 24 compatibility")
        return
    require(api_digest and arguments.sdk_jar and arguments.sdk_sha256 and arguments.annotations
            and arguments.output_manifest and arguments.output_manifest_sha256,
            "compiled gate requires reviewed API metadata, SDK jar, pinned annotations and captured output inventory")
    runtime = read_runtime(arguments.runtime, manifest["kotlinRuntime"]["sha256"])
    annotation_data = arguments.annotations.read_bytes()
    annotation_digest = hashlib.sha256(annotation_data).hexdigest()
    require(annotation_digest == manifest["annotationsRuntime"]["sha256"], "annotations jar pin differs")
    with zipfile.ZipFile(io.BytesIO(annotation_data)) as archive:
        entries = [name for name in archive.namelist() if name.startswith(ANNOTATIONS) and name.endswith(".class")]
        require(len(entries) == len(set(entries)), "duplicate annotations class")
        annotations = {name[:-6]: located(name, ClassFile, archive.read(name)) for name in entries}
        require(all(name == item.name for name, item in annotations.items()), "annotations class identity differs")
    raw_output = arguments.output_manifest.read_bytes()
    capture_digest = hashlib.sha256(raw_output).hexdigest()
    require(capture_digest == arguments.output_manifest_sha256, "output capture digest differs")
    capture = json.loads(raw_output.decode("utf-8"), object_pairs_hook=unique_json)
    require(set(capture) == {"schema", "sourceIdentities", "buildFile", "apiSha256", "sdkSha256",
                            "runtimeSha256", "annotationsSha256", "launchCommit", "launchTree",
                            "compileLogSha256", "compileReceiptSha256", "outputs"},
            "capture fields differ from reviewed schema")
    for key in ("launchCommit", "launchTree"):
        require(re.fullmatch(r"[0-9a-f]{40}", capture[key]), "invalid capture launch identity")
    for key in ("compileLogSha256", "compileReceiptSha256"):
        require(re.fullmatch(r"[0-9a-f]{64}", capture[key]), "invalid capture evidence identity")
    require(isinstance(capture["outputs"], dict) and capture["outputs"]
            and all(re.fullmatch(r"[0-9a-f]{64}", digest) for digest in capture["outputs"].values()),
            "invalid capture output identities")
    require(capture["schema"] == 1 and capture["sourceIdentities"] == manifest["files"]
            and capture["buildFile"] == manifest["buildFile"] and capture["apiSha256"] == api_digest
            and capture["sdkSha256"] == arguments.sdk_sha256 and capture["runtimeSha256"] == manifest["kotlinRuntime"]["sha256"]
            and capture["annotationsSha256"] == annotation_digest, "capture input identity differs")
    platform = PlatformClasses(arguments.sdk_jar, arguments.sdk_sha256)
    try:
        reconcile_platform(policy, platform)
        hashes, used = compiled_gate(arguments.classes, sources, policy, runtime,
                                      platform, annotations, capture["outputs"])
    finally:
        platform.close()
    reviewed = {name: blob_id((AUDIT / name).read_bytes())
                for name in (*REVIEWED, Path(__file__).name, "jvm_signatures.py")}
    reviewed.update({"apiVersionsSha256": api_digest, "sdkJarSha256": arguments.sdk_sha256,
                     "kotlinRuntimeSha256": manifest["kotlinRuntime"]["sha256"],
                     "annotationsSha256": annotation_digest, "outputCaptureSha256": capture_digest})
    for label, members in (("USED", used), ("NOT_USED", set(policy.members) - used)):
        for member in sorted(members):
            print(f"{label}: {member}")
    print(f"SOURCE_CLASS_SEAL_SHA256: {seal(reviewed, hashes)}")
    platform = len(used & set(policy.members))
    print(f"COMPILED_REFERENCE_PASS: {sum(path.endswith('.class') for path in hashes)} classes; {platform} platform members")


def main():
    parser = argparse.ArgumentParser(
        description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--classes", type=Path, help="fresh production Kotlin class directory")
    parser.add_argument("--runtime", type=Path, help="the pinned kotlin-stdlib jar")
    parser.add_argument("--api-versions", type=Path, help="api-versions.xml of an installed SDK platform")
    parser.add_argument("--api-sha256", help="reviewed SHA-256 of API metadata")
    parser.add_argument("--sdk-jar", type=Path, help="android.jar from the same reviewed installed SDK")
    parser.add_argument("--sdk-sha256", help="reviewed SHA-256 of android.jar")
    parser.add_argument("--annotations", type=Path, help="pinned annotations-13.0.jar")
    parser.add_argument("--output-manifest", type=Path, help="trusted fresh compiler output capture JSON")
    parser.add_argument("--output-manifest-sha256", help="reviewed SHA-256 of output capture")
    try:
        run(parser.parse_args())
    except (ValueError, OSError, LookupError, TypeError, AttributeError, RecursionError,
            ElementTree.ParseError, zipfile.BadZipFile) as error:
        print(f"GATE_FAIL: {type(error).__name__}: {error}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())

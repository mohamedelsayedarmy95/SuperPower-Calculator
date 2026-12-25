"""Host-only adversarial tests of the API 24 gate. Not product tests.

Finding A01 is listed in docs/reports/CAL-P05-B1-SOURCE-CORRECTION-01.md, findings N01
to N05 in docs/reports/CAL-P05-B1-SOURCE-CORRECTION-01-INDEPENDENT-REVIEW.md. The class
files built here are synthetic. They are never evidence of compiler output.
"""
import hashlib
import json
from pathlib import Path
import struct
import tempfile
from types import SimpleNamespace
import unittest
import zipfile

from jvm_signatures import signature_types

from api24_gate import (AUDIT, MODULE, PACKAGE, ClassFile, blob_id, check_inventory, check_levels,
                        clean_source, compiled_gate, module_class, needed_rows, read_policy,
                        read_runtime, read_sources, seal, check_sites, site_locations,
                        PlatformClasses, reconcile_platform, resolve_reference, run)

FOO = PACKAGE + "Foo"
OBJECT_INIT = "java/lang/Object <init> ()V"
IMPORTABLE = {"java.math.BigInteger"}


def reviewed(name):
    return json.loads((AUDIT / name).read_text(encoding="utf-8"))


def policy(members=(OBJECT_INIT,), contracts=(), library=""):
    """A small allowlist in the reviewed format, with every member at API 1."""
    classes = {}
    for member in members:
        owner, rest = member.split(" ", 1)
        classes.setdefault(owner, {"since": 1, "members": {}})["members"][rest] = 1
    return read_policy({"schema": 2, "maxApi": 24, "classes": classes, "contractMembers": list(contracts),
                        "memberNames": [library], "visibleNames": []})


def needed(code, library=""):
    """The names and constructs for which a one-file module needs a row."""
    pairs, _ = needed_rows({"Foo": clean_source(code, IMPORTABLE)}, set(library.split()))
    return {key for key, _ in pairs}


def class_file(name=FOO, source="Foo.kt", parent="java/lang/Object", declares=(), refers=(),
               mentions=(), constants=(), version=(61, 0), tail=b"", interfaces=(),
               access=0x21, no_code=False, enum_annotation=None, inner_classes=(), fields=(),
               signature=None, local_signature=None, permitted=None,
               extra_class_attributes=(), extra_method_attributes=()):
    """Synthetic minimal reference-bearing class, never evidence of compiler output.

    Concrete fixture methods contain a structural Code attribute. This fixture
    is not a general JVM code generator; only its reference structure is tested.
    """
    pool = []

    def u2(number):
        return struct.pack(">H", number)

    def put(tag, payload):
        pool.append(bytes([tag]) + payload)
        return len(pool)

    def text(value):
        return put(1, u2(len(value)) + value.encode("ascii"))

    def class_constant(value):
        return put(7, u2(text(value)))

    def attribute(key, data):
        return u2(text(key)) + struct.pack(">I", len(data)) + data

    this, above = class_constant(name), class_constant(parent) if parent else 0
    interface_table = b"".join(u2(class_constant(item)) for item in interfaces)
    methods = b""
    for member, descriptor, *specified in declares:
        flags = specified[0] if specified else (0x0401 if access & 0x0200 else 1)
        attributes = []
        if not (flags & 0x0400) and not no_code:
            # A return of the descriptor's kind, with no references of its own.
            result = descriptor.partition(")")[2][:1]
            code = {"V": b"\xb1", "J": b"\x09\xad", "F": b"\x0b\xae",
                    "D": b"\x0e\xaf", "L": b"\x01\xb0", "[": b"\x01\xb0"}.get(result, b"\x03\xac")
            local_attrs = []
            if local_signature is not None:
                local = u2(1) + u2(0) + u2(len(code)) + u2(text("value")) + u2(text(local_signature)) + u2(0)
                local_attrs.append(attribute("LocalVariableTypeTable", local))
            payload = (u2(2) + u2(64) + struct.pack(">I", len(code)) + code + u2(0)
                       + u2(len(local_attrs)) + b"".join(local_attrs))
            attributes.append(attribute("Code", payload))
        attributes.extend(attribute(key, data) for key, data in extra_method_attributes)
        methods += u2(flags) + u2(text(member)) + u2(text(descriptor)) + u2(len(attributes)) + b"".join(attributes)
    field_table = b"".join(u2(0x0001) + u2(text(member)) + u2(text(desc)) + u2(0)
                           for member, desc in fields)
    for reference in refers:
        if len(reference) == 4:
            tag, owner, member, descriptor = reference
        else:
            owner, member, descriptor = reference
            tag = 10 if descriptor.startswith("(") else 9
        pair = put(12, u2(text(member)) + u2(text(descriptor)))
        put(tag, u2(class_constant(owner)) + u2(pair))
    for value in mentions:
        text(value)
    for tag, payload in constants:
        put(tag, payload)
    attributes = []
    if source is not None:
        attributes.append(attribute("SourceFile", u2(text(source))))
    if signature is not None:
        attributes.append(attribute("Signature", u2(text(signature))))
    if permitted is not None:
        entries = b"".join(u2(item if isinstance(item, int) else class_constant(item)) for item in permitted)
        attributes.append(attribute("PermittedSubclasses", u2(len(permitted)) + entries))
    attributes.extend(attribute(key, data) for key, data in extra_class_attributes)
    if enum_annotation:
        annotation, enum_type, member = enum_annotation
        payload = u2(1) + u2(text("L" + annotation + ";")) + u2(1) + u2(text("value"))
        payload += b"e" + u2(text("L" + enum_type + ";")) + u2(text(member))
        attributes.append(attribute("RuntimeVisibleAnnotations", payload))
    if inner_classes:
        payload = u2(len(inner_classes))
        for inner in inner_classes:
            payload += u2(class_constant(inner)) + u2(this) + u2(text(inner.rpartition("$")[2])) + u2(1)
        attributes.append(attribute("InnerClasses", payload))
    return (b"\xca\xfe\xba\xbe" + u2(version[1]) + u2(version[0]) + u2(len(pool) + 1) + b"".join(pool)
            + u2(access) + u2(this) + u2(above) + u2(len(interfaces)) + interface_table + u2(len(fields)) + field_table
            + u2(len(declares)) + methods + u2(len(attributes)) + b"".join(attributes) + tail)


class PolicyTest(unittest.TestCase):
    def test_reviewed_files_agree_with_each_other_and_with_the_sources(self):
        rules = read_policy(reviewed("platform-allowlist.json"))
        manifest = reviewed("source-identities.json")
        inventory = reviewed("source-inventory.json")
        sources = read_sources(MODULE, manifest, rules)
        self.assertEqual(19, len(sources))
        self.assertGreater(check_inventory(inventory, sources, rules), 0)
        self.assertEqual(1695, check_sites(reviewed("source-sites.json"), manifest, inventory, sources, rules))

    def test_entries_above_api_24_inexact_members_and_unexplained_classes_are_rejected(self):
        good = {"schema": 2, "maxApi": 24, "contractMembers": [], "memberNames": [], "visibleNames": [],
                "classes": {"java/lang/Object": {"since": 1, "members": {"<init> ()V": 1}}}}
        self.assertEqual({OBJECT_INIT: 1}, read_policy(good).members)
        for classes in ({"java/lang/Math": {"since": 1, "members": {"floorDiv (JI)J": 31}}},
                        {"java/lang/Record": {"since": 34, "members": {"hashCode ()I": 1}}},
                        {"java/lang/Math": {"since": 1, "members": {"max *": 1}}},
                        {"java/lang/Math": {"since": 1, "members": {"max": 1}}},
                        {"java/lang/System": {"since": 1, "members": {}}}):
            with self.subTest(classes=classes), self.assertRaises(ValueError):
                read_policy({**good, "classes": classes})


class SourceNameTest(unittest.TestCase):
    def test_every_use_of_an_undeclared_name_needs_a_row(self):
        """N03: a name counts wherever it stands, not only before a call bracket."""
        for name, code in (
                ("mystery", "class Foo { fun work() = mystery() }"),
                ("plus", "class Foo(val x: Foo) { fun work() = x plus x }"),
                ("Runnable", "class Foo { fun work(x: Runnable) = x }"),
                ("Runtime", "class Foo { fun work() = Runtime::class }"),
                ("bitCount", "class Foo { fun work() = Foo::bitCount }"),
                ("synchronized", "class Foo { fun work() = synchronized { 1 } }"),
                ("Deque", "class Foo { fun work(x: Foo<Foo<Deque>>) = x }"),
                ("Deprecated", "@Deprecated class Foo"),
                ("stackTrace", "class Foo(val x: Foo) { fun work() = x.stackTrace }")):
            with self.subTest(name=name):
                self.assertIn(name, needed(code))

    def test_module_names_literals_and_comments_need_no_row(self):
        code = ("// mystery()\n/* mystery() */ class Foo(val x: Foo) { val sign get() = 'm'\n"
                "fun work(y: Foo) { for (z in y) work(x) }; fun text() = \"mystery()\" }")
        self.assertEqual({"class declaration", "for loop"}, needed(code))

    def test_a_declaration_does_not_hide_a_library_name(self):
        """N02: the module's own floor, check or enum entry says nothing about another use."""
        library = "floor check System nanoTime"
        code = "class Foo { fun floor(x: Foo) = Math.floor(x); fun check(x: Foo) = x }"
        self.assertEqual({"class declaration", "Math", "floor", "check"}, needed(code, library))
        self.assertLessEqual({"System", "nanoTime"},
                             needed("enum class Foo { System }\nval nanoTime = System.nanoTime()", library))

    def test_reviewed_library_names_cover_members_and_default_imports(self):
        library = read_policy(reviewed("platform-allowlist.json")).library
        self.assertLessEqual({"floor", "sqrt", "printStackTrace", "stackTrace", "name", "check", "last",
                              "System", "Runtime", "Regex", "ArrayList"}, library)

    def test_unnamed_lowering_needs_a_row(self):
        """N03: these constructs reach a platform member that no name shows."""
        for construct, code in (
                ("enum class", "enum class Foo { A }"),
                ("data class", "data class Foo(val x: Foo)"),
                ("nullable primitive", "class Foo(val x: Int?)"),
                ("index operator", "class Foo(val x: Foo) { fun work() = x[x] }"),
                ("for loop", "class Foo(val x: Foo) { fun work() { for (y in x) work() } }"),
                ("when expression", "class Foo(val x: Foo) { fun work() = when (x) { else -> x } }"),
                ("string concatenation", "class Foo(val x: Foo) { fun work() = \"a\" + x }"),
                ("generic call", "class Foo(val x: Foo) { fun <T> same(y: T): T = y; val z = same(x) }")):
            with self.subTest(construct=construct):
                self.assertIn(construct, needed(code))

    def test_unsupported_source_forms_are_refused(self):
        """N03 and N04: a form that the patterns cannot account for is an error, not a gap."""
        for code in ("import java.math.BigInteger as B",
                     "import java.math.*",
                     "import java.util.Arrays",
                     "import kotlin.math.abs",
                     "package elsewhere",
                     "package com.superpowercalculator.math.numeric; val x = 1",
                     "val x = java.math.BigInteger.ZERO",
                     "val x = kotlin . math.abs(y)",
                     "// comment\rval x = 1",
                     "/* outer /* inner */ val x = 1 */",
                     "/* unterminated",
                     "val x = \"unterminated",
                     "val x = \"\"\"raw\"\"\"",
                     "val x = \"$y\"",
                     "val `x` = 1",
                     "val \u03c0 = 1",
                     "val x = a / b",
                     "val x = a % b",
                     "fun work() { x /= y }"):
            with self.subTest(code=code), self.assertRaises(ValueError):
                clean_source(code, IMPORTABLE)

    def test_supported_header_and_literal_division_are_accepted(self):
        code = ("package com.superpowercalculator.math.numeric\r\n\r\nimport java.math.BigInteger\r\n"
                "val x = (y + 1) / 2 // Newton's step\r\nval z = '\u0660'\r\n")
        self.assertEqual("\nval x = (y + 1) / 2  \nval z = ''\n", clean_source(code, IMPORTABLE))


class InventoryTest(unittest.TestCase):
    MEMBER = "java/math/BigInteger bitLength ()I"
    SOURCES = {"Foo": "class Foo { fun work(x: Foo) = x.bitLength() }"}

    def inventory(self, **changes):
        row = {"basis": "PLATFORM", "files": ["Foo"], "members": [self.MEMBER], "note": "magnitude"}
        return {"schema": 2, "names": {"bitLength": [{**row, **changes}]},
                "constructs": {"class declaration": [
                    {"files": ["Foo"], "members": [OBJECT_INIT], "note": "constructor"}]}}

    def check(self, inventory, sources=None, members=(OBJECT_INIT, MEMBER)):
        return check_inventory(inventory, sources or self.SOURCES, policy(members))

    def test_complete_rows_pass(self):
        self.assertEqual(2, self.check(self.inventory()))

    def test_missing_stale_duplicate_and_empty_rows_are_rejected(self):
        duplicate = self.inventory()
        duplicate["names"]["bitLength"] *= 2
        unnamed = self.inventory()
        unnamed["constructs"] = {}
        for inventory, sources in (
                (self.inventory(), {"Foo": "class Foo { fun work(x: Foo) = x.bitCount() }"}),
                (self.inventory(), {"Foo": "class Foo"}),
                (self.inventory(files=["Foo", "Bar"]), None),
                (self.inventory(files=[]), None),
                (self.inventory(note=""), None),
                (duplicate, None),
                (unnamed, None)):
            with self.subTest(inventory=inventory, sources=sources), self.assertRaises(ValueError):
                self.check(inventory, sources)

    def test_row_members_and_allowlist_members_must_be_the_same_set(self):
        """N05: no allowlist member without a use, and no use without its exact descriptor."""
        extra = "java/math/BigInteger bitCount ()I"
        with self.assertRaisesRegex(ValueError, "unexplained=.*bitCount"):
            self.check(self.inventory(), members=(OBJECT_INIT, self.MEMBER, extra))
        with self.assertRaisesRegex(ValueError, "unlisted=.*bitCount"):
            self.check(self.inventory(members=[self.MEMBER, extra]))

    def test_basis_must_fit_the_row(self):
        for changes in ({"members": []}, {"basis": "MODULE", "members": []}, {"basis": "CONTRACTS"},
                        {"basis": "LIKELY"}):
            with self.subTest(changes=changes), self.assertRaisesRegex(ValueError, "invalid row basis"):
                self.check(self.inventory(**changes))


class SourceIdentityTest(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.module = Path(folder.name)
        self.source = self.module / "src/main/kotlin/Foo.kt"
        self.source.parent.mkdir(parents=True)
        self.source.write_bytes(b"class Foo\n")
        self.build = self.module / "build.gradle.kts"
        self.build.write_bytes(b"plugins\n")
        self.manifest = {"schema": 2, "buildFile": blob_id(b"plugins\n"),
                         "files": {"src/main/kotlin/Foo.kt": blob_id(b"class Foo\n")}}

    def read(self):
        return read_sources(self.module, self.manifest, policy())

    def test_only_line_endings_may_differ(self):
        self.assertEqual({"Foo": "class Foo\n"}, self.read())
        self.source.write_bytes(b"class Foo\r\n")
        self.build.write_bytes(b"plugins\r\n")
        self.assertEqual({"Foo": "class Foo\n"}, self.read())
        self.source.write_bytes(b"class Foo { fun x() = 1 }\n")
        with self.assertRaisesRegex(ValueError, "Foo.kt"):
            self.read()

    def test_new_missing_and_changed_files_are_rejected(self):
        """N05: the build file carries the compiler options, so its bytes are bound as well."""
        self.build.write_bytes(b"plugins // changed\n")
        with self.assertRaisesRegex(ValueError, "build file"):
            self.read()
        self.build.write_bytes(b"plugins\n")
        for extra in ("src/main/kotlin/Extra.kt", "src/main/java/Extra.java"):
            path = self.module / extra
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(b"class Extra\n")
            with self.subTest(extra=extra), self.assertRaisesRegex(ValueError, "Extra"):
                self.read()
            path.unlink()
        self.source.unlink()
        with self.assertRaises(ValueError):
            self.read()


class ClassFileTest(unittest.TestCase):
    def test_smallest_class_file_is_read(self):
        reference = ("java/lang/Object", "<init>", "()V")
        item = module_class(class_file(declares=[("work", "()V")], refers=[reference]))
        self.assertEqual((FOO, ["Foo.kt"], ["java/lang/Object"]), (item.name, item.source_files, item.parents))
        self.assertEqual({("work", "()V")}, item.members)
        self.assertEqual({reference}, item.references())

    def test_malformed_input_is_rejected(self):
        """N05: nothing in a class file is skipped because it looks wrong."""
        whole = class_file()
        for label, data in (
                ("empty", b""),
                ("other file", b"not a class"),
                ("truncated", whole[:-1]),
                ("trailing byte", class_file(tail=b"\0")),
                ("preview class", class_file(version=(61, 65535))),
                ("older class", class_file(version=(52, 0))),
                ("no source file", class_file(source=None)),
                ("bad class name", class_file(refers=[("java.lang.Object", "work", "()V")])),
                ("bad method descriptor", class_file(refers=[("java/lang/Object", "work", "(Q)V")])),
                ("open method descriptor", class_file(refers=[("java/lang/Object", "work", "(")])),
                ("bad field descriptor", class_file(refers=[("java/lang/Object", "work", "Ljava/lang")])),
                ("bad declared descriptor", class_file(declares=[("work", "()")])),
                ("bad index", class_file(constants=[(7, b"\xff\xff")])),
                ("long in one slot", class_file(constants=[(5, b"\0" * 8)]))):
            with self.subTest(label), self.assertRaises(ValueError):
                item = module_class(data)
                item.references()
                item.types()

    def test_dynamic_constants_are_refused(self):
        """A01: no method handle, method type, invokedynamic or module constant is admitted."""
        for tag, payload in ((15, b"\6\0\1"), (16, b"\0\1"), (17, b"\0\1\0\1"), (18, b"\0\1\0\1"),
                             (19, b"\0\1"), (20, b"\0\1")):
            with self.subTest(tag=tag), self.assertRaisesRegex(ValueError, "constant-pool tag"):
                module_class(class_file(constants=[(tag, payload)]))

    def test_types_are_found_in_every_text(self):
        """N05: a descriptor, signature or annotation can name a type that no class constant names."""
        for text in ("(Ljava/time/Instant;)V", "Ljava/util/List<Ljava/time/Instant;>;",
                     "[Ljava/time/Instant;", "Ljava/time/Instant;"):
            with self.subTest(text=text):
                self.assertIn("java/time/Instant", module_class(class_file(mentions=[text])).types())

    def test_only_the_pinned_kotlin_library_is_read(self):
        """N05: the library that settles inheritance is bound by its digest, like every other input."""
        with tempfile.TemporaryDirectory() as folder:
            jar = Path(folder) / "runtime.jar"
            with zipfile.ZipFile(jar, "w") as archive:
                archive.writestr("kotlin/Unit.class", class_file("kotlin/Unit", source=None, version=(52, 0)))
                archive.writestr("META-INF/versions/9/module-info.class", b"not read")
            digest = hashlib.sha256(jar.read_bytes()).hexdigest()
            self.assertEqual({"kotlin/Unit"}, set(read_runtime(jar, digest)))
            with self.assertRaisesRegex(ValueError, "not the pinned"):
                read_runtime(jar, "0" * 64)


    def test_permitted_subclasses_valid_and_malformed_structures(self):
        child = FOO + "$Child"
        self.assertEqual({child}, module_class(class_file(permitted=[child])).owned_classes)
        bad = (
            ("length", class_file(extra_class_attributes=[("PermittedSubclasses", b"\0\1")])),
            ("index", class_file(permitted=[0])),
            ("index", class_file(permitted=[1])),
            ("index", class_file(permitted=[65535])),
            ("context", class_file(declares=[("work", "()V")],
                                   extra_method_attributes=[("PermittedSubclasses", b"\0\0")])),
            ("duplicate attribute", class_file(permitted=[], extra_class_attributes=[
                ("PermittedSubclasses", b"\0\0")])),
            ("duplicate permitted subclass", class_file(permitted=[child, child])),
            ("invalid permitted subclass", class_file(permitted=["[Ljava/lang/Object;"])),
            ("invalid permitted subclass", class_file(permitted=[FOO])),
        )
        for pattern, data in bad:
            with self.subTest(pattern=pattern), self.assertRaisesRegex(ValueError, pattern):
                module_class(data)


class SignatureTest(unittest.TestCase):
    def test_complete_signature_grammar(self):
        self.assertEqual({"java/lang/Object", "java/util/Map$Entry", "java/lang/Comparable"},
                         signature_types("<T::Ljava/lang/Comparable<TT;>;U:>Ljava/lang/Object;"
                                         "Ljava/util/Map<TT;TU;>.Entry<*>;", "class"))
        self.assertEqual({"java/lang/Number", "java/lang/String", "java/util/List", "java/io/IOException"},
                         signature_types("<E:Ljava/lang/Number;>([I[TE;Ljava/util/List<+Ljava/lang/String;>;)"
                                         "Ljava/util/List<-TE;>;^TE;^Ljava/io/IOException;", "method"))
        self.assertEqual({"java/lang/Character$UnicodeBlock"},
                         signature_types("[Ljava/lang/Character.UnicodeBlock;", "field"))

    def test_signatures_reject_malformed_and_oversized_input(self):
        malformed = ("", "L", "Lpkg/Type", "Lpkg//Type;", "Lpkg/Type<>;", "Lpkg/Type<TT;>.",
                     "Lpkg/Type<+I>;", "Lpkg/Type..Nested;", "Lpkg/Type;;", "[V", "TT",
                     "Lpkg/Type<" * 70 + "TT;" + ">;" * 70, "[" * 70 + "Ljava/lang/Object;",
                     "L" * 65536)
        for text in malformed:
            with self.subTest(length=len(text), prefix=text[:30]), self.assertRaisesRegex(ValueError, "signature"):
                signature_types(text, "field")
        for text in ("(I", "(V)V", "()V^[I", "<T:Ljava/lang/Object;T:>()V"):
            with self.subTest(text=text), self.assertRaisesRegex(ValueError, "signature"):
                signature_types(text, "method")


class CompiledGateTest(unittest.TestCase):
    PLATFORM = {item.name: item for item in (
        ClassFile(class_file("java/lang/Object", source=None, parent=None,
                             declares=[("<init>", "()V"), ("hashCode", "()I")])),
        ClassFile(class_file("java/lang/RuntimeException", source=None,
                             declares=[("hashCode", "()I"), ("printStackTrace", "()V")])),
        ClassFile(class_file("java/util/AbstractList", source=None,
                             declares=[("removeLast", "()Ljava/lang/Object;")])),
        ClassFile(class_file("java/math/BigDecimal", source=None,
                             declares=[("divide", "(Ljava/math/BigDecimal;Ljava/math/MathContext;)Ljava/math/BigDecimal;")]))
    )}
    SOURCES = {"Foo": "class Foo"}
    EQUAL = ("kotlin/jvm/internal/Intrinsics", "areEqual", "(Ljava/lang/Object;Ljava/lang/Object;)Z")
    KOTLIN_LIST = "kotlin/collections/AbstractMutableList"
    RUNTIME = {item.name: item for item in (
        ClassFile(class_file(EQUAL[0], declares=[EQUAL[1:]])),
        ClassFile(class_file(KOTLIN_LIST, parent="java/util/AbstractList", declares=[("getSize", "()I")])))}

    def run_gate(self, *files, rules=None, sources=None, platform=None, runtime=None, expected_output=None):
        """Write each class file where its name says, or at an explicit (path, data)."""
        with tempfile.TemporaryDirectory() as folder:
            for file in files:
                place, data = file if isinstance(file, tuple) else (ClassFile(file).name + ".class", file)
                path = Path(folder) / place
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_bytes(data)
            return compiled_gate(Path(folder), sources or self.SOURCES, rules or policy(),
                                 self.RUNTIME if runtime is None else runtime,
                                 platform=self.PLATFORM if platform is None else platform, expected_output=expected_output)

    def refuse(self, pattern, *files, **options):
        with self.assertRaisesRegex(ValueError, pattern):
            self.run_gate(*files, **options)

    def test_listed_references_pass_and_are_reported(self):
        hashes, used = self.run_gate(
            class_file(refers=[("java/lang/Object", "<init>", "()V"), self.EQUAL], declares=[("work", "()V")]),
            ("META-INF/engine-numeric.kotlin_module", b"\0"))
        self.assertEqual({FOO + ".class", "META-INF/engine-numeric.kotlin_module"}, set(hashes))
        self.assertEqual({OBJECT_INIT, " ".join(self.EQUAL)}, used)

    def test_descriptor_and_not_name_decides(self):
        """R-06: a listed name does not admit another overload."""
        rules = read_policy(reviewed("platform-allowlist.json"))
        decimal, integer = "java/math/BigDecimal", "java/math/BigInteger"
        self.run_gate(class_file(refers=[
            (decimal, "divide", f"(L{decimal};Ljava/math/MathContext;)L{decimal};")]), rules=rules)
        for owner, name, descriptor in ((decimal, "divide", f"(L{decimal};I)L{decimal};"),
                                        (integer, "sqrt", f"()L{integer};"),
                                        ("java/lang/Math", "floorDiv", "(JI)J"),
                                        ("java/lang/Math", "multiplyExact", "(JI)J")):
            with self.subTest(name=name, descriptor=descriptor):
                self.refuse(name, class_file(refers=[(owner, name, descriptor)]), rules=rules)

    def test_inherited_platform_member_needs_its_own_entry(self):
        """N01: the receiver type in the class file is the module's, the member is the platform's."""
        failure = "java/lang/RuntimeException"
        listed = policy((OBJECT_INIT, f"{failure} hashCode ()I"))
        own = class_file(parent=failure, declares=[("work", "()V")],
                         refers=[(FOO, "hashCode", "()I"), (FOO, "work", "()V")])
        self.assertEqual({f"{failure} hashCode ()I"}, self.run_gate(own, rules=listed)[1])
        trace = class_file(parent=failure, refers=[(FOO, "printStackTrace", "()V")])
        self.refuse("RuntimeException printStackTrace", trace, rules=listed)

    def test_inheritance_is_followed_through_module_classes(self):
        child = class_file(FOO + "$Child", parent=FOO, refers=[(FOO + "$Child", "hashCode", "()I")])
        self.refuse("java/lang/Object hashCode", class_file(), child)
        self.refuse("undeclared or invalid constructor", class_file(refers=[(FOO, "<init>", "(I)V")]))

    def test_kotlin_library_class_does_not_hide_a_platform_member(self):
        """N01: the library declares getSize itself; it inherits removeLast from the platform."""
        for owner in (self.KOTLIN_LIST, FOO):
            size, last = (class_file(parent=self.KOTLIN_LIST, refers=[(owner, name, descriptor)])
                          for name, descriptor in (("getSize", "()I"), ("removeLast", "()Ljava/lang/Object;")))
            with self.subTest(owner=owner):
                self.assertEqual({f"{self.KOTLIN_LIST} getSize ()I"}, self.run_gate(size)[1])
                self.refuse("java/util/AbstractList removeLast", last)
        self.refuse("kotlin/Absent work", class_file(refers=[("kotlin/Absent", "work", "()V")]))

    def test_contract_members_are_reviewed_one_by_one(self):
        rational = "com/superpowercalculator/math/contracts/Rational"
        rules = policy(contracts=[f"{rational} isInteger ()Z"])
        self.assertEqual({f"{rational} isInteger ()Z"},
                         self.run_gate(class_file(refers=[(rational, "isInteger", "()Z")]), rules=rules)[1])
        self.refuse("Rational toDouble", class_file(refers=[(rational, "toDouble", "()D")]), rules=rules)

    def test_unlisted_types_are_refused_without_any_member(self):
        self.refuse("java/time/Instant", class_file(mentions=["Ljava/time/Instant;"]))
        self.refuse("LambdaMetafactory", class_file(mentions=["Ljava/lang/invoke/LambdaMetafactory;"]))
        self.refuse(r"Foo\$Missing", class_file(mentions=[f"L{FOO}$Missing;"]))

    def test_class_output_must_be_complete_and_unmixed(self):
        """N05: the reviewed sources, not a list kept by hand, say which classes must be there."""
        foo, nested = class_file(), class_file(FOO + "$Nested")
        two = {"Foo": "class Foo { class Nested }"}
        self.assertEqual({FOO + ".class", FOO + "$Nested.class"}, set(self.run_gate(foo, nested, sources=two)[0]))
        self.refuse("incomplete.*Nested", foo, sources=two)
        self.refuse("incomplete.*Bar", foo, sources={"Foo": "class Foo", "Bar": "val x = 1"})
        self.refuse("incomplete")
        self.refuse("foreign", class_file(source="Foreign.kt"))
        self.refuse("foreign", class_file("com/example/Foo"))
        self.refuse("foreign", class_file(PACKAGE + "inner/Foo"))
        self.refuse("foreign", foo, (PACKAGE + "Other.class", foo))
        self.refuse("notes.txt", foo, ("notes.txt", b"left behind"))

    def test_seal_changes_with_every_input(self):
        hashes, _ = self.run_gate(class_file())
        changed, _ = self.run_gate(class_file(declares=[("work", "()V")]))
        first = seal({"source-identities.json": "a" * 40}, hashes)
        self.assertRegex(first, r"\A[0-9a-f]{64}\Z")
        self.assertEqual(first, seal({"source-identities.json": "a" * 40}, dict(hashes)))
        self.assertNotEqual(first, seal({"source-identities.json": "b" * 40}, hashes))
        self.assertNotEqual(first, seal({"source-identities.json": "a" * 40}, changed))


class ExactUseReviewTest(unittest.TestCase):
    MEMBER = "java/math/BigDecimal divide (Ljava/math/BigDecimal;Ljava/math/MathContext;)Ljava/math/BigDecimal;"
    GOOD = "val result = a.value.divide(b.value, MathContext(working, direction))"
    BAD = "val result = a.value.divide(b.value, 2)"

    def fixture(self, source, name="divide", member=MEMBER):
        inv = {"names": {name: [{"files": ["Foo"], "members": [member]}]}, "constructs": {}}
        rules = policy((member,))
        sources = {"Foo": source}
        manifest = {"files": {"src/main/kotlin/Foo.kt": blob_id(source.encode())}}
        sites = [loc + ["DIRECT", [member]] for loc, _, _ in site_locations(sources, inv)["Foo"]]
        review = {"schema": 1, "files": {"Foo": {"reviewedBlob": manifest["files"]["src/main/kotlin/Foo.kt"],
                                                "sites": sites}}}
        return review, manifest, inv, sources, rules

    def test_overload_change_with_rebound_identity_fails(self):
        old = self.fixture(self.GOOD)
        self.assertEqual(1, check_sites(*old))
        new = self.fixture(self.BAD)
        with self.assertRaisesRegex(ValueError, "approval has not been rebound"):
            check_sites(old[0], *new[1:])
        old[0]["files"]["Foo"]["reviewedBlob"] = new[0]["files"]["Foo"]["reviewedBlob"]
        with self.assertRaisesRegex(ValueError, "unreviewed source use"):
            check_sites(old[0], *new[1:])
        with self.assertRaisesRegex(ValueError, "MathContext overload"):
            check_sites(*new)

    def test_local_name_and_platform_call_are_distinct_sites(self):
        source = "fun divide(x: Foo) = x\n" + self.GOOD
        review, manifest, inv, sources, rules = self.fixture(source)
        sites = review["files"]["Foo"]["sites"]
        self.assertEqual(2, len(sites))
        sites[0][4:] = ["NONMEMBER", []]
        self.assertEqual(2, check_sites(review, manifest, inv, sources, rules))
        sites[1][4:] = ["NONMEMBER", []]
        with self.assertRaisesRegex(ValueError, "exact DIRECT"):
            check_sites(review, manifest, inv, sources, rules)

    def test_digit_prefix_is_not_an_integer_operand_proof(self):
        for code in ("val x = a / 2.toBigDecimal()", "val x = a / 2.0",
                     "val x = a / 2 as BigDecimal", "val x = a / 2\n.toBigDecimal()",
                     "val x = a / 2[0]", "val x = a % 2e3"):
            with self.subTest(code=code), self.assertRaises(ValueError):
                clean_source(code, IMPORTABLE)
        self.assertEqual("val x = a / 1_000L + 2", clean_source("val x = a / 1_000L + 2", IMPORTABLE))


    def test_round_requires_exact_math_context(self):
        member = "java/math/BigDecimal round (Ljava/math/MathContext;)Ljava/math/BigDecimal;"
        good = "val result = a.value.round(MathContext(precision, direction))"
        self.assertEqual(1, check_sites(*self.fixture(good, "round", member)))
        with self.assertRaisesRegex(ValueError, "MathContext overload"):
            check_sites(*self.fixture("val result = a.value.round(context)", "round", member))

    def test_same_name_cannot_hide_an_unreviewed_overload(self):
        source = self.GOOD + "\nval result2 = a.value.divide(b.value)"
        for basis, members in (("LOWERING", [self.MEMBER]), ("NONMEMBER", [])):
            review, *inputs = self.fixture(source)
            review["files"]["Foo"]["sites"][1][4:] = [basis, members]
            with self.subTest(basis=basis), self.assertRaisesRegex(ValueError, "MathContext overload"):
                check_sites(review, *inputs)

    def test_correct_overload_requires_exact_direct_classification(self):
        for basis, members in (("LOWERING", [self.MEMBER]), ("NONMEMBER", [])):
            review, *inputs = self.fixture(self.GOOD)
            review["files"]["Foo"]["sites"][0][4:] = [basis, members]
            with self.subTest(basis=basis), self.assertRaisesRegex(ValueError, "exact DIRECT"):
                check_sites(review, *inputs)
        member = "java/math/BigDecimal divide (Ljava/math/BigDecimal;)Ljava/math/BigDecimal;"
        with self.assertRaisesRegex(ValueError, "exact DIRECT"):
            check_sites(*self.fixture(self.GOOD, "divide", member))

    def test_certificate_cannot_omit_a_protected_call(self):
        review, manifest, _, sources, _ = self.fixture(self.GOOD)
        review["files"]["Foo"]["sites"] = []
        with self.assertRaisesRegex(ValueError, "missing protected"):
            check_sites(review, manifest, {"names": {}, "constructs": {}}, sources, policy(()))

    def test_reviewed_local_division_and_rounding_survive(self):
        manifest = reviewed("source-identities.json")
        rules = read_policy(reviewed("platform-allowlist.json"))
        sources = read_sources(MODULE, manifest, rules)
        self.assertIn("ints.divide", sources["DirectedRoots"])
        self.assertIn("decimals.round", sources["DirectedRoots"])
        self.assertEqual(1695, check_sites(reviewed("source-sites.json"), manifest,
                                          reviewed("source-inventory.json"), sources, rules))

    def test_local_bindings_do_not_transfer_to_rebound_source_set(self):
        manifest = reviewed("source-identities.json")
        rules = read_policy(reviewed("platform-allowlist.json"))
        sources = read_sources(MODULE, manifest, rules)
        review = reviewed("source-sites.json")
        # A byte change in a different compilation unit requires re-review of
        # cross-file receiver bindings even if its lexical contexts are stable.
        path = next(path for path in manifest["files"] if path.endswith("/ScientificBudget.kt"))
        manifest["files"][path] = "7" * 40
        review["files"]["ScientificBudget"]["reviewedBlob"] = "7" * 40
        with self.assertRaisesRegex(ValueError, "MathContext overload"):
            check_sites(review, manifest, reviewed("source-inventory.json"), sources, rules)

    def test_division_continuation_across_whitespace(self):
        for continuation in ("as Int", "as? Int", "!!", ".toInt()", "?.toInt()", "::toString",
                             "[0]", "(0)", "++", "--", "<Int>()"):
            for gap in ("", " ", "\n \t", " /* space */ \n"):
                code = "val x = a / 2" + gap + continuation
                with self.subTest(code=code), self.assertRaises(ValueError):
                    clean_source(code, IMPORTABLE)
        for code in ("val x = a / \n 2L\nval y = 3", "val x = (a %\n 2)\nval y = 3",
                     "val x = a / 2\n + 3", "val x = a / 2 < 3", "val x = a / 2 != 3"):
            with self.subTest(code=code):
                self.assertEqual(code, clean_source(code, IMPORTABLE))


# Bind helpers without inheriting TestCase methods a second time.
class Ir03CompiledTest(unittest.TestCase):
    SOURCES = CompiledGateTest.SOURCES
    RUNTIME = CompiledGateTest.RUNTIME
    PLATFORM = CompiledGateTest.PLATFORM
    run_gate = CompiledGateTest.run_gate
    refuse = CompiledGateTest.refuse

    def hierarchy(self):
        superclass = "java/util/ArrayList"
        platform = {name: ClassFile(data) for name, data in (
            ("java/lang/Object", class_file("java/lang/Object", parent=None, source=None)),
            (superclass, class_file(superclass, source=None, declares=[("isEmpty", "()Z")])) )}
        interface = FOO + "$Iface"
        local = class_file(interface, access=0x0601, declares=[("isEmpty", "()Z")])
        return superclass, platform, interface, local

    def test_superclass_method_cannot_be_hidden_by_local_interface(self):
        superclass, platform, interface, local = self.hierarchy()
        child = class_file(parent=superclass, interfaces=[interface], refers=[(FOO, "isEmpty", "()Z")])
        rules = policy((OBJECT_INIT, f"{superclass} <init> (I)V"))
        self.refuse("ArrayList isEmpty", child, local, rules=rules, platform=platform,
                    sources={"Foo": "class Foo { interface Iface }"})
        allowed = policy((OBJECT_INIT, f"{superclass} <init> (I)V", f"{superclass} isEmpty ()Z"))
        used = self.run_gate(child, local, rules=allowed, platform=platform,
                             sources={"Foo": "class Foo { interface Iface }"})[1]
        self.assertIn(f"{superclass} isEmpty ()Z", used)

    def test_kotlin_inheritance_does_not_change_class_precedence(self):
        superclass, platform, interface, local = self.hierarchy()
        kotlin = "kotlin/FixtureParent"
        runtime = {kotlin: ClassFile(class_file(kotlin, parent=superclass, source=None))}
        child = class_file(parent=kotlin, interfaces=[interface], refers=[(FOO, "isEmpty", "()Z")])
        rules = policy((OBJECT_INIT, f"{superclass} <init> (I)V"))
        self.refuse("ArrayList isEmpty", child, local, rules=rules, platform=platform, runtime=runtime,
                    sources={"Foo": "class Foo { interface Iface }"})

    def test_concrete_code_attribute_is_mandatory(self):
        with self.assertRaisesRegex(ValueError, "requires Code"):
            module_class(class_file(declares=[("work", "()V")], no_code=True))
        abstract = module_class(class_file(access=0x0601, declares=[("work", "()V")]))
        self.assertIn(("work", "()V"), abstract.members)

    def test_enum_annotation_reference_is_not_just_a_type(self):
        annotation = FOO + "$Annotation"
        enum = "java/math/RoundingMode"
        data = class_file(enum_annotation=(annotation, enum, "FLOOR"))
        item = module_class(data)
        self.assertIn((enum, "FLOOR", "L" + enum + ";"), item.references())
        local = class_file(annotation, access=0x0601)
        rules = policy((OBJECT_INIT, f"{enum} CEILING L{enum};"))
        self.refuse("RoundingMode FLOOR", data, local, rules=rules,
                    sources={"Foo": "class Foo { interface Annotation }"})

    def test_unlisted_kotlin_and_annotation_types_fail(self):
        for owner in ("kotlin/Absent", "org/jetbrains/annotations/Absent"):
            self.refuse(owner, class_file(mentions=["L" + owner + ";"]))

    def test_inner_class_inventory_detects_missing_generated_class(self):
        child = FOO + "$Generated"
        self.refuse("missing nested/generated class", class_file(inner_classes=[child]))
        self.assertIn(child + ".class", self.run_gate(
            class_file(inner_classes=[child]), class_file(child))[0])

    def test_full_capture_seals_metadata_and_every_output(self):
        metadata = ("META-INF/engine-numeric.kotlin_module", b"metadata")
        foo = class_file()
        hashes = self.run_gate(foo, metadata)[0]
        self.assertEqual(hashes, self.run_gate(foo, metadata, expected_output=hashes)[0])
        self.refuse("differs from captured inventory", foo, expected_output=hashes)
        self.refuse("differs from captured inventory", foo, (metadata[0], b"changed"), expected_output=hashes)
        self.refuse("missing or duplicate Kotlin module metadata", foo,
                    expected_output=self.run_gate(foo)[0])

    def test_cli_compiled_mode_requires_sdk_evidence(self):
        args = SimpleNamespace(api_versions=None, classes=Path("not-read"), runtime=Path("not-read"),
                               sdk_jar=None, sdk_sha256=None, annotations=None,
                               output_manifest=None, output_manifest_sha256=None, api_sha256=None)
        with self.assertRaisesRegex(ValueError, "requires reviewed API metadata"):
            run(args)


    def test_symbolic_and_actual_sdk_declaration_are_both_required(self):
        parent, child = "java/util/AbstractList", "java/util/ArrayList"
        declarations = (
            class_file("java/lang/Object", source=None, parent=None, declares=[("<init>", "()V")]),
            class_file(parent, source=None, declares=[("size", "()I")], fields=[("count", "I")]),
            class_file(child, source=None, parent=parent))
        with tempfile.TemporaryDirectory() as folder:
            jar = Path(folder) / "sdk.jar"
            with zipfile.ZipFile(jar, "w") as archive:
                for data in declarations:
                    archive.writestr(ClassFile(data).name + ".class", data)
            platform = PlatformClasses(jar, hashlib.sha256(jar.read_bytes()).hexdigest())
            try:
                for tag, name, desc in ((10, "size", "()I"), (9, "count", "I")):
                    symbolic = f"{child} {name} {desc}"
                    actual = f"{parent} {name} {desc}"
                    output = class_file(refers=[(tag, child, name, desc)])
                    incomplete = policy((OBJECT_INIT, symbolic))
                    with self.subTest(name=name):
                        self.refuse("unreviewed platform declaration", output, rules=incomplete, platform=platform)
                        with self.assertRaisesRegex(ValueError, "unreviewed platform declaration"):
                            reconcile_platform(incomplete, platform)
                        exact = policy((OBJECT_INIT, symbolic, actual))
                        reconcile_platform(exact, platform)
                        self.assertEqual({symbolic, actual}, self.run_gate(output, rules=exact, platform=platform)[1])
                with self.assertRaisesRegex(ValueError, "invalid constructor"):
                    resolve_reference({}, platform, 10, child, "<init>", "()V")
                with self.assertRaisesRegex(ValueError, "descriptor differs from reference kind"):
                    resolve_reference({}, platform, 9, child, "size", "()I")
                with self.assertRaisesRegex(ValueError, "method-reference kind"):
                    resolve_reference({}, platform, 11, child, "size", "()I")
            finally:
                platform.close()

    def test_abstract_redeclaration_does_not_hide_interface_ancestor(self):
        iterator, local = "java/util/Iterator", FOO + "$Local"
        platform = dict(self.PLATFORM)
        platform[iterator] = ClassFile(class_file(
            iterator, source=None, access=0x0601, declares=[("remove", "()V", 0x0001)]))
        child = class_file(interfaces=[local], refers=[(10, FOO, "remove", "()V")])
        redeclaration = class_file(local, access=0x0601, interfaces=[iterator], declares=[("remove", "()V")])
        rules = policy(("java/util/Iterator hasNext ()Z",))
        self.refuse("ambiguous method", child, redeclaration, platform=platform, rules=rules,
                    sources={"Foo": "class Foo { interface Local }"})

    def test_interface_fallback_requires_one_closed_resolution(self):
        root = ClassFile(class_file("java/lang/Object", parent=None))
        first, second, child = FOO + "$First", FOO + "$Second", FOO
        declarations = {"java/lang/Object": root}
        declarations[child] = ClassFile(class_file(child, interfaces=[first, second]))

        def interface(name, flags, parents=()):
            return ClassFile(class_file(name, access=0x0601, interfaces=parents,
                                        declares=[("work", "()V", flags)]))

        def resolve():
            return resolve_reference(declarations, {}, 10, child, "work", "()V")

        for others in (0x0401, 0x0009, 0x0002):
            declarations[first] = interface(first, 0x0001)
            declarations[second] = interface(second, others)
            self.assertEqual(first, resolve())
        declarations[second] = interface(second, 0x0001)
        with self.assertRaisesRegex(ValueError, "ambiguous"):
            resolve()
        declarations[first] = interface(first, 0x0401)
        declarations[second] = interface(second, 0x0009)
        self.assertEqual(first, resolve())
        declarations[second] = interface(second, 0x0401, [first])
        with self.assertRaisesRegex(ValueError, "ambiguous"):
            resolve()
        declarations[first] = interface(first, 0x0401, [second])
        with self.assertRaisesRegex(ValueError, "cyclic"):
            resolve()
        del declarations[second]
        with self.assertRaisesRegex(ValueError, "missing class"):
            resolve()


    def test_permitted_subclasses_are_required_in_complete_output(self):
        child = FOO + "$Child"
        outer = class_file(permitted=[child])
        self.refuse(r"missing nested/generated class.*Foo\$Child", outer)
        self.assertEqual({FOO + ".class", child + ".class"},
                         set(self.run_gate(outer, class_file(child, parent=FOO))[0]))

    def test_nested_reference_checked_in_signature_and_local_type_table(self):
        rejected = "Ljava/lang/Character.UnicodeBlock;"
        rules = policy((OBJECT_INIT, "java/lang/Character charValue ()C"))
        fixtures = (class_file(signature="Ljava/lang/Object;Lkotlin/Pair<" + rejected + ">;"),
                    class_file(declares=[("work", "()V")], local_signature=rejected))
        runtime = {"kotlin/Pair": ClassFile(class_file("kotlin/Pair", source=None))}
        for fixture in fixtures:
            self.assertIn("java/lang/Character$UnicodeBlock", module_class(fixture).types())
            self.refuse(r"java/lang/Character\$UnicodeBlock", fixture, runtime=runtime, rules=rules)
        with self.assertRaisesRegex(ValueError, "malformed generic signature"):
            module_class(class_file(signature="Ljava/lang/Object"))
        with self.assertRaisesRegex(ValueError, "malformed generic signature"):
            module_class(class_file(declares=[("work", "()V")], local_signature="Lx/Y<+>"))

    def test_signature_referenced_module_type_is_required(self):
        local = "L" + FOO + ".Nested;"
        outer = class_file(declares=[("work", "()V")], local_signature=local)
        self.refuse(r"Foo\$Nested", outer)
        self.assertEqual(2, len(self.run_gate(outer, class_file(FOO + "$Nested"))[0]))


class ApiLevelTest(unittest.TestCase):
    TABLE = """<?xml version="1.0" encoding="utf-8"?><api version="3">
        <class name="java/lang/Object" since="1"><method name="&lt;init>()V"/><method name="getClass()V"/></class>
        <class name="java/lang/Math" since="1"><extends name="java/lang/Object"/>
            <method name="max(II)I"/><method name="floorDiv(JI)J" since="31"/>
            <method name="old()V" removed="23"/><method name="getSeed()J"/></class></api>"""
    NAMES = "getClass max floorDiv old getSeed seed Object"

    def check(self, *members, library=NAMES, table=TABLE):
        return check_levels(table.encode("utf-8"), policy(members, library=library))

    def test_matching_levels_pass_including_inherited_members(self):
        self.assertRegex(self.check("java/lang/Math max (II)I", "java/lang/Math getClass ()V"),
                         r"\A[0-9a-f]{64}\Z")

    def test_wrong_absent_removed_and_inherited_constructor_entries_are_rejected(self):
        for member in ("java/lang/Math floorDiv (JI)J", "java/lang/Math max (JJ)J", "java/lang/Math old ()V",
                       "java/lang/Math <init> ()V", "java/lang/Absent work ()V"):
            with self.subTest(member=member), self.assertRaisesRegex(ValueError, "API level differs"):
                self.check(member)

    def test_library_names_must_cover_the_table(self):
        """N02: a member, a getter's property form or a java.lang type may not be left out."""
        for name in self.NAMES.split():
            library = " ".join(other for other in self.NAMES.split() if other != name)
            with self.subTest(name=name), self.assertRaisesRegex(ValueError, "library names missing"):
                self.check("java/lang/Math max (II)I", library=library)

    def test_a_table_that_declares_a_document_type_is_refused(self):
        with self.assertRaisesRegex(ValueError, "entities"):
            self.check("java/lang/Math max (II)I", table='<!DOCTYPE api [<!ENTITY x "y">]><api/>')


if __name__ == "__main__":
    unittest.main()

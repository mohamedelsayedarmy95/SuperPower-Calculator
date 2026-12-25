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
import unittest
import zipfile

from api24_gate import (AUDIT, MODULE, PACKAGE, ClassFile, blob_id, check_inventory, check_levels,
                        clean_source, compiled_gate, module_class, needed_rows, read_policy,
                        read_runtime, read_sources, seal)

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
               mentions=(), constants=(), version=(61, 0), tail=b""):
    """The smallest class file with these parts; constants holds raw (tag, payload) entries."""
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

    this, above = class_constant(name), class_constant(parent)
    methods = b"".join(u2(1) + u2(text(member)) + u2(text(descriptor)) + u2(0)
                       for member, descriptor in declares)
    for owner, member, descriptor in refers:
        pair = put(12, u2(text(member)) + u2(text(descriptor)))
        put(10 if descriptor.startswith("(") else 9, u2(class_constant(owner)) + u2(pair))
    for value in mentions:
        text(value)
    for tag, payload in constants:
        put(tag, payload)
    attributes = b"" if source is None else u2(text("SourceFile")) + struct.pack(">I", 2) + u2(text(source))
    return (b"\xca\xfe\xba\xbe" + u2(version[1]) + u2(version[0]) + u2(len(pool) + 1) + b"".join(pool)
            + u2(0x21) + u2(this) + u2(above) + u2(0) + u2(0) + u2(len(declares)) + methods
            + u2(1 if attributes else 0) + attributes + tail)


class PolicyTest(unittest.TestCase):
    def test_reviewed_files_agree_with_each_other_and_with_the_sources(self):
        rules = read_policy(reviewed("platform-allowlist.json"))
        sources = read_sources(MODULE, reviewed("source-identities.json"), rules)
        self.assertEqual(19, len(sources))
        self.assertGreater(check_inventory(reviewed("source-inventory.json"), sources, rules), 0)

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


class CompiledGateTest(unittest.TestCase):
    SOURCES = {"Foo": "class Foo"}
    EQUAL = ("kotlin/jvm/internal/Intrinsics", "areEqual", "(Ljava/lang/Object;Ljava/lang/Object;)Z")
    KOTLIN_LIST = "kotlin/collections/AbstractMutableList"
    RUNTIME = {item.name: item for item in (
        ClassFile(class_file(EQUAL[0], declares=[EQUAL[1:]])),
        ClassFile(class_file(KOTLIN_LIST, parent="java/util/AbstractList", declares=[("getSize", "()I")])))}

    def run_gate(self, *files, rules=None, sources=None):
        """Write each class file where its name says, or at an explicit (path, data)."""
        with tempfile.TemporaryDirectory() as folder:
            for file in files:
                place, data = file if isinstance(file, tuple) else (ClassFile(file).name + ".class", file)
                path = Path(folder) / place
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_bytes(data)
            return compiled_gate(Path(folder), sources or self.SOURCES, rules or policy(), self.RUNTIME)

    def refuse(self, pattern, *files, **options):
        with self.assertRaisesRegex(ValueError, pattern):
            self.run_gate(*files, **options)

    def test_listed_references_pass_and_are_reported(self):
        hashes, used = self.run_gate(
            class_file(refers=[("java/lang/Object", "<init>", "()V"), self.EQUAL], declares=[("work", "()V")]),
            ("META-INF/engine-numeric.kotlin_module", b"\0"))
        self.assertEqual({FOO}, set(hashes))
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
        self.refuse("undeclared constructor", class_file(refers=[(FOO, "<init>", "(I)V")]))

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
        self.assertEqual({FOO, FOO + "$Nested"}, set(self.run_gate(foo, nested, sources=two)[0]))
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

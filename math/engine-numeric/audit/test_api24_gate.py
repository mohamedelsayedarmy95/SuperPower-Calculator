"""Host-only adversarial tests of the audit tool. Not product tests."""
import struct
import tempfile
import unittest
from pathlib import Path

from api24_gate import (PACKAGE, blob_id, source_gate, check_refs, ClassPool, allowlist,
                        compiled_gate, source_tokens, name_gate)


def fixture(name, source_file="Foo.kt", extra_classes=(), refs=()):
    """Minimal structurally valid classfile; synthetic, never compiler evidence."""
    pool = []
    def put(tag, payload):
        pool.append(bytes([tag]) + payload)
        return len(pool)
    def u2(n):
        return struct.pack(">H", n)
    def utf(value):
        data = value.encode("ascii")
        return put(1, u2(len(data)) + data)
    def cls(value):
        return put(7, u2(utf(value)))
    this = cls(name)
    parent = cls("java/lang/Object")
    for other in extra_classes:
        cls(other)
    for owner, member, desc in refs:
        owner_index = cls(owner)
        pair = put(12, u2(utf(member)) + u2(utf(desc)))
        put(10, u2(owner_index) + u2(pair))
    attrs = b""
    if source_file is not None:
        attrs = u2(utf("SourceFile")) + struct.pack(">I", 2) + u2(utf(source_file))
    return (b"\xca\xfe\xba\xbe" + u2(0) + u2(61) + u2(len(pool)+1)
            + b"".join(pool) + u2(0x21) + u2(this) + u2(parent)
            + u2(0) + u2(0) + u2(0) + u2(int(bool(attrs))) + attrs)


class AuditGateTest(unittest.TestCase):
    def test_current_allowlist_and_inventory_are_nonempty(self):
        classes, members = allowlist()
        self.assertIn("java/math/BigInteger", classes)
        self.assertIn(("java/math/BigInteger", "getLowestSetBit", "()I"), members)
        self.assertEqual(19, source_gate())

    def test_source_change_and_new_file_are_rejected(self):
        with tempfile.TemporaryDirectory() as folder:
            module = Path(folder)
            source = module / "src/main/kotlin/Foo.kt"
            source.parent.mkdir(parents=True)
            source.write_bytes(b"class Foo\n")
            manifest = {"schema": 1, "files": {
                "src/main/kotlin/Foo.kt": blob_id(source.read_bytes())}}
            inventory = {"schema": 1, "files": {"Foo": ["no platform members"]},
                         "descriptorsByFile": {"Foo": []},
                         "externalNames": {"Foo": {}}, "ambiguousNames": {"Foo": {}}}
            self.assertEqual(1, source_gate(module, manifest, inventory))
            source.write_bytes(b"class Foo\r\n")
            self.assertEqual(1, source_gate(module, manifest, inventory))
            source.write_bytes(b"class Foo { fun x() = 1 }\n")
            with self.assertRaises(ValueError):
                source_gate(module, manifest, inventory)
            source.write_bytes(b"class Foo\n")
            (source.parent / "Extra.kt").write_bytes(b"class Extra\n")
            with self.assertRaises(ValueError):
                source_gate(module, manifest, inventory)

    def test_descriptor_not_name_determines_admission(self):
        classes, members = allowlist()
        check_refs({"java/math/BigDecimal"}, {
            ("java/math/BigDecimal", "divide",
             "(Ljava/math/BigDecimal;Ljava/math/MathContext;)Ljava/math/BigDecimal;")
        }, classes, members)
        for member in [
            ("java/math/BigDecimal", "divide", "(Ljava/math/BigDecimal;I)Ljava/math/BigDecimal;"),
            ("java/math/BigInteger", "sqrt", "()Ljava/math/BigInteger;"),
            ("java/lang/Math", "floorDiv", "(JI)J"),
            ("java/lang/Math", "multiplyExact", "(JI)J"),
        ]:
            with self.assertRaises(ValueError):
                check_refs({member[0]}, {member}, classes, members)

    def test_unlisted_class_is_rejected_even_without_member(self):
        classes, members = allowlist()
        with self.assertRaises(ValueError):
            check_refs({"java/lang/invoke/StringConcatFactory"}, set(), classes, members)

    def test_malformed_class_fails_closed(self):
        for data in (b"", b"not a class", b"\xca\xfe\xba\xbe\x00\x00\x00\x3d\x00\x02\xff"):
            with self.assertRaises(ValueError):
                ClassPool(data)


    def test_source_new_or_stale_name_rejected(self):
        classes, members = allowlist()
        sources = {"Foo": source_tokens("class Foo { fun work() = require(true) }")}
        inventory = {"externalNames": {"Foo": {"require": {
            "basis": "KOTLIN", "note": "precondition", "descriptors": []}}},
            "ambiguousNames": {"Foo": {}}, "descriptorsByFile": {"Foo": []}}
        self.assertEqual(1, name_gate(sources, inventory, members))
        for code in ("class Foo { fun work() = mystery() }",
                     "class Foo { fun work() = true }"):
            with self.assertRaises(ValueError):
                name_gate({"Foo": source_tokens(code)}, inventory, members)

    def test_source_alias_wildcard_and_qualified_rejected(self):
        for code in ("import java.math.BigInteger as B", "import java.math.*",
                     "val x = java.math.BigInteger.ZERO"):
            with self.assertRaises(ValueError):
                source_tokens(code)

    def test_source_descriptor_omission_rejected(self):
        _, members = allowlist()
        sources = {"Foo": source_tokens("class Foo { fun work() = x.bitLength() }")}
        descriptor = ["java/math/BigInteger", "bitLength", "()I"]
        inventory = {"externalNames": {"Foo": {"bitLength": {
            "basis": "PLATFORM", "note": "integer magnitude", "descriptors": [descriptor]}}},
            "ambiguousNames": {"Foo": {}}, "descriptorsByFile": {"Foo": [descriptor]}}
        self.assertEqual(1, name_gate(sources, inventory, members))
        inventory["descriptorsByFile"]["Foo"] = []
        with self.assertRaises(ValueError):
            name_gate(sources, inventory, members)

    def test_valid_fixture_and_new_generated_members(self):
        classes, members = allowlist()
        name = PACKAGE + "Foo"
        data = fixture(name, extra_classes=("java/lang/Void",), refs=(
            ("java/lang/Object", "clone", "()Ljava/lang/Object;"),
            ("java/lang/Character", "valueOf", "(C)Ljava/lang/Character;"),
            ("java/lang/Character", "charValue", "()C")))
        self.assertEqual("Foo.kt", ClassPool(data).source_file)
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            path = root / (name + ".class")
            path.parent.mkdir(parents=True)
            path.write_bytes(data)
            manifest = {"files": {"src/main/kotlin/Foo.kt": "a"*40}}
            count, refs, seal = compiled_gate(root, classes, members, manifest, {"Foo"})
            self.assertEqual(1, count)
            self.assertEqual(3, len(refs))
            self.assertEqual(64, len(seal))
            self.assertEqual(seal, compiled_gate(root, classes, members, manifest, {"Foo"})[2])
            changed = {"files": {"src/main/kotlin/Foo.kt": "b"*40}}
            self.assertNotEqual(seal, compiled_gate(root, classes, members, changed, {"Foo"})[2])

    def test_missing_nested_or_foreign_source_rejected(self):
        classes, members = allowlist()
        name = PACKAGE + "Foo"
        manifest = {"files": {"src/main/kotlin/Foo.kt": "a"*40}}
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            path = root / (name + ".class")
            path.parent.mkdir(parents=True)
            for data in (fixture(name, extra_classes=(name+"$Nested",)),
                         fixture(name, source_file="Foreign.kt"),
                         fixture(name, source_file=None)):
                path.write_bytes(data)
                with self.assertRaises(ValueError):
                    compiled_gate(root, classes, members, manifest, {"Foo"})
            path.write_bytes(fixture(name, extra_classes=(name+"$Nested",)))
            (root / (name+"$Nested.class")).write_bytes(fixture(name+"$Nested"))
            self.assertEqual(2, compiled_gate(root, classes, members, manifest, {"Foo"})[0])

    def test_invokedynamic_factories_are_not_admitted(self):
        classes, members = allowlist()
        for owner in ("java/lang/invoke/LambdaMetafactory", "java/lang/invoke/StringConcatFactory"):
            pool = ClassPool(fixture(PACKAGE+"Foo", extra_classes=(owner,)))
            used_classes, used_members = pool.references()
            with self.assertRaises(ValueError):
                check_refs(used_classes, used_members, classes, members)


if __name__ == "__main__":
    unittest.main()

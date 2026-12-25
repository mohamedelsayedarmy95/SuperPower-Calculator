"""Host-only adversarial tests of the audit tool. Not product tests."""
import tempfile
import unittest
from pathlib import Path

from api24_gate import blob_id, source_gate, check_refs, ClassPool, allowlist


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
                         "descriptorsByFile": {"Foo": []}}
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


if __name__ == "__main__":
    unittest.main()

import hashlib
import json
import os
import unittest

import sbom
from cache_fixture import APACHE, CacheFixture, pom
from safe_inputs import MAX_POM, MAX_BINARY, ReadBudget

POM_ONLY = "<packaging>pom</packaging>"


def module(targets, files=None):
    return json.dumps({"formatVersion": "1.1", "component": {"group": "org.a", "module": "meta", "version": "1.0"},
                       "variants": [{"name": f"runtime{i}", "attributes": {"org.gradle.usage": "java-runtime"},
                                     "files": files or [], "available-at": dict(zip(("group", "module", "version"), target))}
                                    for i, target in enumerate(targets)]}).encode()


class SbomTest(CacheFixture):
    def test_lists_only_release_runtime_components_in_order_with_license_and_hash(self):
        self.publish("org.b:late:1.0", {"late-1.0.jar": b"late", "late-1.0.pom": pom(APACHE)})
        self.publish("org.a:early:2.0", {"early-2.0.aar": b"early", "early-2.0.pom": pom(APACHE)},
                     "debugRuntimeClasspath,releaseRuntimeClasspath")
        self.publish("junit:junit:4", {"junit-4.pom": pom(APACHE)}, "debugUnitTestRuntimeClasspath")
        components = self.build()["components"]
        self.assertEqual(["pkg:maven/org.a/early@2.0", "pkg:maven/org.b/late@1.0"],
                         [component["purl"] for component in components])
        self.assertEqual([{"license": {"id": "Apache-2.0"}}], components[0]["licenses"])
        self.assertEqual([{"alg": "SHA-256", "content": hashlib.sha256(b"early").hexdigest()}], components[0]["hashes"])

    def test_component_without_a_binary_has_no_hash(self):
        self.publish("org.a:meta:1.0", {"meta-1.0.pom": pom(APACHE + POM_ONLY)})
        self.assertNotIn("hashes", self.build()["components"][0])

    def test_license_is_inherited_from_the_pinned_parent(self):
        parent = "<parent><groupId>org.a</groupId><artifactId>parent</artifactId><version>9</version></parent>"
        self.publish("org.a:child:1.0", {"child-1.0.pom": pom(parent + POM_ONLY)})
        self.publish("org.a:parent:9", {"parent-9.pom": pom(APACHE)}, configurations=None)
        self.assertEqual([{"license": {"id": "Apache-2.0"}}], self.build()["components"][0]["licenses"])

    def test_refuses_a_pom_that_does_not_match_its_pin(self):
        self.publish("org.a:one:1.0", {"one-1.0.pom": pom(APACHE)})
        next(self.cache.rglob("one-1.0.pom")).write_bytes(pom(APACHE + "<name>changed</name>"))
        self.refuses("one-1.0.pom")

    def test_refuses_a_binary_that_does_not_match_its_pin(self):
        self.publish("org.a:one:1.0", {"one-1.0.jar": b"real", "one-1.0.pom": pom(APACHE)})
        next(self.cache.rglob("one-1.0.jar")).write_bytes(b"replaced")
        self.refuses("one-1.0.jar")

    def test_refuses_an_unpinned_component(self):
        self.locked.append("org.a:ghost:1.0=releaseRuntimeClasspath")
        self.refuses("org.a:ghost:1.0")

    def test_refuses_an_unknown_license_and_reports_every_failure(self):
        other = "<licenses><license><name>Some Other License</name></license></licenses>"
        self.publish("org.a:one:1.0", {"one-1.0.pom": pom(other)})
        self.publish("org.a:two:1.0", {"two-1.0.pom": pom("")})
        with self.assertRaises(sbom.InventoryError) as caught:
            self.build()
        self.assertIn("Some Other License", str(caught.exception))
        self.assertIn("org.a:two:1.0", str(caught.exception))

    def test_refuses_a_document_type_declaration(self):
        self.publish("org.a:one:1.0", {"one-1.0.pom": b"<!DOCTYPE project [ ]><project/>"})
        self.refuses("DOCTYPE")

    def test_refuses_a_document_type_declaration_in_any_encoding(self):
        document = '<?xml version="1.0" encoding="UTF-16"?><!DOCTYPE project [<!ENTITY a "b">]><project/>'
        self.publish("org.a:one:1.0", {"one-1.0.pom": document.encode("utf-16")})
        self.refuses("DOCTYPE")

    def test_output_is_identical_between_runs(self):
        self.publish("org.a:one:1.0", {"one-1.0.pom": pom(APACHE + POM_ONLY)})
        self.assertEqual(json.dumps(self.build()), json.dumps(self.build()))

    def test_unpinned_binary_is_not_metadata_only(self):
        self.publish("org.a:one:1.0", {"one-1.0.pom": pom(APACHE + "<packaging>aar</packaging>")})
        self.refuses("missing binary pin")

    def test_valid_redirect_requires_selected_binary(self):
        self.publish("org.a:meta:1.0", {"meta-1.0.pom": pom(APACHE),
                     "meta-1.0.module": module([("org.a", "target", "1.0")])})
        self.publish("org.a:target:1.0", {"target-1.0.pom": pom(APACHE), "target-1.0.jar": b"binary"})
        self.assertNotIn("hashes", self.build()["components"][0])
        self.locked.pop()
        self.refuses("redirect target")

    def test_ambiguous_or_file_bearing_runtime_metadata_refused(self):
        for targets, files, error in [([("org.a", "x", "1"), ("org.a", "y", "1")], None, "ambiguous"),
                                      ([("org.a", "x", "1")], [{"name": "x.jar"}], "unpinned binary")]:
            with self.subTest(error=error):
                self.assertRaisesRegex(sbom.InventoryError, error, sbom.redirect_target,
                                       module(targets, files), ("org.a", "meta", "1.0"), "pom")

    def test_empty_and_invalid_lockfile_entries(self):
        path = self.root / "lock"
        path.write_text("empty=releaseRuntimeClasspath\n", encoding="utf-8")
        self.assertEqual([], sbom.locked_coordinates(path))
        for line in ("../a:x:1=releaseRuntimeClasspath", "a:b=releaseRuntimeClasspath", "a:b:1=",
                     "a:b:1=releaseRuntimeClasspath\na:b:1=releaseRuntimeClasspath", "empty=releaseRuntimeClasspath\na:b:1=releaseRuntimeClasspath"):
            with self.subTest(line=line):
                path.write_text(line + "\nempty=\n", encoding="utf-8")
                self.assertRaises(sbom.InventoryError, sbom.locked_coordinates, path)

    def test_oversized_files_refused_before_read(self):
        for maximum in (MAX_POM, MAX_BINARY):
            path = self.root / "oversize"
            with path.open("wb") as stream:
                stream.truncate(maximum + 1)
            self.assertRaisesRegex(sbom.InventoryError, "size", ReadBudget().read, path, maximum)

    def test_symlink_refused(self):
        source = self.root / "original"
        source.write_bytes(b"data")
        link = self.root / "link"
        try:
            link.symlink_to(source)
        except (OSError, NotImplementedError):
            self.skipTest("symbolic links unavailable")
        self.assertRaisesRegex(sbom.InventoryError, "link", ReadBudget().read, link, MAX_POM)

    def test_hardlink_refused(self):
        source = self.root / "original"
        source.write_bytes(b"data")
        link = self.root / "link"
        try:
            os.link(source, link)
        except (OSError, NotImplementedError):
            self.skipTest("hard links unavailable")
        self.assertRaisesRegex(sbom.InventoryError, "single regular file", ReadBudget().read, link, MAX_POM)

    def test_parent_cycle_refused(self):
        parent = lambda name: f"<parent><groupId>org.a</groupId><artifactId>{name}</artifactId><version>1</version></parent>"
        self.publish("org.a:a:1", {"a-1.pom": pom(parent("b"))})
        self.publish("org.a:b:1", {"b-1.pom": pom(parent("a"))}, configurations=None)
        self.refuses("cycle")

    def test_auxiliary_record_cannot_extend_existing_pom_pin(self):
        key = ("org.a", "one", "1.0")
        pins = {key: {"one-1.0.pom": {"0" * 64}}}
        records = {":".join(key): {"sha256": "1" * 64,
                   "confirmedBy": "https://repo1.maven.org/maven2/org/a/one/1.0/one-1.0.pom.sha256"}}
        self.assertRaisesRegex(sbom.InventoryError, "must not extend", sbom.add_pom_pins, pins, records)


if __name__ == "__main__":
    unittest.main()

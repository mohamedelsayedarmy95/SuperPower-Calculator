import hashlib
import json
import unittest

import sbom
from cache_fixture import APACHE, CacheFixture, pom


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
        self.assertEqual([{"alg": "SHA-256", "content": hashlib.sha256(b"early").hexdigest()}],
                         components[0]["hashes"])

    def test_component_without_a_binary_has_no_hash(self):
        self.publish("org.a:meta:1.0", {"meta-1.0.pom": pom(APACHE), "meta-1.0.module": b"{}"})

        component = self.build()["components"][0]

        self.assertNotIn("hashes", component)

    def test_license_is_inherited_from_the_pinned_parent(self):
        parent = "<parent><groupId>org.a</groupId><artifactId>parent</artifactId><version>9</version></parent>"
        self.publish("org.a:child:1.0", {"child-1.0.pom": pom(parent)})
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
        self.publish("org.a:one:1.0", {"one-1.0.pom": pom(APACHE)})

        self.assertEqual(json.dumps(self.build()), json.dumps(self.build()))


if __name__ == "__main__":
    unittest.main()

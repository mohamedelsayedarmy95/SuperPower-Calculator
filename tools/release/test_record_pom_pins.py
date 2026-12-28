import hashlib
import unittest

import record_pom_pins
import sbom
from cache_fixture import APACHE, CacheFixture, pom

GOOGLE = "https://dl.google.com/dl/android/maven2/androidx/a/one/1.0/one-1.0.pom"
CENTRAL = "https://repo1.maven.org/maven2/org/b/parent/9/parent-9.pom"
PARENT = "<parent><groupId>org.b</groupId><artifactId>parent</artifactId><version>9</version></parent>"


class RecordPomPinsTest(CacheFixture):
    def unpinned(self):
        """A component whose POM and parent POM are cached but absent from the metadata."""
        self.publish("androidx.a:one:1.0", {"one-1.0.pom": pom(PARENT)})
        self.publish("org.b:parent:9", {"parent-9.pom": pom(APACHE)}, configurations=None)
        self.pins = {coordinate: {} for coordinate in self.pins}
        with self.assertRaises(sbom.InventoryError):
            self.build()

    def record(self, upstream):
        return record_pom_pins.record(self.root / "gradle.lockfile", self.root / "metadata.xml",
                                      self.cache, upstream.get)

    def test_records_the_component_and_parent_confirmed_by_the_publisher(self):
        self.unpinned()
        upstream = {GOOGLE + ".sha1": hashlib.sha1(pom(PARENT)).hexdigest(),
                    CENTRAL + ".sha256": hashlib.sha256(pom(APACHE)).hexdigest()}

        records = self.record(upstream)

        self.assertEqual(["androidx.a:one:1.0", "org.b:parent:9"], sorted(records))
        self.assertEqual({"sha256": hashlib.sha256(pom(PARENT)).hexdigest(), "confirmedBy": GOOGLE + ".sha1"},
                         records["androidx.a:one:1.0"])
        inventory = sbom.build_sbom(self.root / "gradle.lockfile", self.root / "metadata.xml",
                                    self.cache, records)
        self.assertEqual([{"license": {"id": "Apache-2.0"}}], inventory["components"][0]["licenses"])

    def test_refuses_a_cached_pom_the_publisher_does_not_confirm(self):
        self.unpinned()

        with self.assertRaises(sbom.InventoryError) as caught:
            self.record({GOOGLE + ".sha1": "0" * 40})

        self.assertIn("androidx.a:one:1.0", str(caught.exception))


if __name__ == "__main__":
    unittest.main()

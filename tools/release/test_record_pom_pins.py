import hashlib
import unittest
import urllib.request
import urllib.error
from unittest.mock import MagicMock
from unittest.mock import patch

import record_pom_pins as recorder
import sbom
from cache_fixture import APACHE, CacheFixture, pom

GOOGLE = "https://dl.google.com/dl/android/maven2/androidx/a/one/1.0/one-1.0.pom"
CENTRAL = "https://repo1.maven.org/maven2/org/b/parent/9/parent-9.pom"
PARENT = "<parent><groupId>org.b</groupId><artifactId>parent</artifactId><version>9</version></parent><packaging>pom</packaging>"


class RecordPomPinsTest(CacheFixture):
    def unpinned(self):
        self.publish("androidx.a:one:1.0", {"one-1.0.pom": pom(PARENT)})
        self.publish("org.b:parent:9", {"parent-9.pom": pom(APACHE)}, configurations=None)
        self.pins = {coordinate: {} for coordinate in self.pins}
        with self.assertRaises(sbom.InventoryError):
            self.build()

    def record(self, upstream):
        return recorder.record(self.root / "gradle.lockfile", self.root / "metadata.xml", self.cache, upstream.get)

    def test_records_the_component_and_parent_confirmed_by_the_publisher(self):
        self.unpinned()
        upstream = {GOOGLE + ".sha1": hashlib.sha1(pom(PARENT)).hexdigest(),
                    CENTRAL + ".sha256": hashlib.sha256(pom(APACHE)).hexdigest()}
        records = self.record(upstream)
        self.assertEqual(["androidx.a:one:1.0", "org.b:parent:9"], sorted(records))
        self.assertEqual({"sha256": hashlib.sha256(pom(PARENT)).hexdigest(), "confirmedBy": GOOGLE + ".sha1"}, records["androidx.a:one:1.0"])
        inventory = sbom.build_sbom(self.root / "gradle.lockfile", self.root / "metadata.xml", self.cache, records)
        self.assertEqual([{"license": {"id": "Apache-2.0"}}], inventory["components"][0]["licenses"])

    def test_refuses_a_cached_pom_the_publisher_does_not_confirm(self):
        self.unpinned()
        with self.assertRaisesRegex(sbom.InventoryError, "androidx.a:one:1.0"):
            self.record({GOOGLE + ".sha1": "0" * 40})

    def test_redirect_destination_is_checked_before_following(self):
        request = urllib.request.Request(GOOGLE + ".sha256")
        handler = recorder.PublisherRedirect()
        for url in (GOOGLE.replace("https:", "http:") + ".sha256", CENTRAL + ".sha256", GOOGLE + ".sha1"):
            self.assertRaises(sbom.InventoryError, handler.redirect_request, request, None, 302, "", {}, url)
        self.assertEqual(3, handler.max_redirections)
        self.assertEqual(1, handler.max_repeats)

    def test_unapproved_urls_rejected_before_open(self):
        with patch.object(urllib.request, "build_opener") as opener:
            for url in ("http://dl.google.com/dl/android/maven2/x.pom.sha256", GOOGLE + ".sha256?x=1",
                        GOOGLE.replace("dl.google.com", "user@dl.google.com") + ".sha256", GOOGLE.replace("dl.google.com", "dl.google.com:444") + ".sha256", GOOGLE.replace("/one/", "/../") + ".sha256"):
                self.assertRaises(sbom.InventoryError, recorder.fetch_checksum, url)
            opener.assert_not_called()

    def test_checksum_grammar(self):
        self.assertEqual("a" * 64, recorder.parse_checksum(b"A" * 64 + b"\n", 64))
        for data in (b"", b"a" * 63, b"g" * 64, b"a" * 64 + b" extra", b"a" * 257, b"\xff"):
            self.assertRaises(sbom.InventoryError, recorder.parse_checksum, data, 64)

    def test_malformed_or_mismatched_sha256_never_falls_back(self):
        self.unpinned()
        for value in ("wrong", "0" * 64):
            calls = []
            def fetch(url):
                calls.append(url)
                return value
            self.assertRaises(sbom.InventoryError, recorder.record, self.root / "gradle.lockfile", self.root / "metadata.xml", self.cache, fetch)
            self.assertEqual([GOOGLE + ".sha256"], calls)

    def test_fetch_success_missing_and_malformed_response(self):
        url = GOOGLE + ".sha256"
        with patch.object(urllib.request, "build_opener") as build:
            opener = build.return_value
            response = MagicMock()
            response.geturl.return_value = url
            response.status = 200
            response.read.return_value = b"a" * 64 + b"\n"
            opener.open.return_value.__enter__.return_value = response
            self.assertEqual("a" * 64, recorder.fetch_checksum(url))
            response.read.assert_called_once_with(257)
            response.read.return_value = b""
            self.assertRaises(sbom.InventoryError, recorder.fetch_checksum, url)
            opener.open.side_effect = urllib.error.HTTPError(url, 404, "missing", {}, None)
            self.assertIsNone(recorder.fetch_checksum(url))

    def test_missing_parent_refused(self):
        self.publish("androidx.a:one:1.0", {"one-1.0.pom": pom(PARENT)})
        self.refuses("org.b:parent:9")
        self.assertRaises(sbom.InventoryError, self.record, {})

    def test_parent_cycle_refused_in_recorder(self):
        parent = lambda name: f"<parent><groupId>org.a</groupId><artifactId>{name}</artifactId><version>1</version></parent>"
        self.publish("org.a:a:1", {"a-1.pom": pom(parent("b"))})
        self.publish("org.a:b:1", {"b-1.pom": pom(parent("a"))}, configurations=None)
        self.refuses("cycle")
        self.assertRaisesRegex(sbom.InventoryError, "cycle", self.record, {})

    def test_parent_depth_bound(self):
        for i in range(7):
            content = APACHE if i == 6 else f"<parent><groupId>org.a</groupId><artifactId>p{i+1}</artifactId><version>1</version></parent>"
            self.publish(f"org.a:p{i}:1", {f"p{i}-1.pom": pom(content)}, configurations="releaseRuntimeClasspath" if i == 0 else None)
        self.refuses("depth")
        self.assertRaisesRegex(sbom.InventoryError, "depth", self.record, {})


if __name__ == "__main__":
    unittest.main()

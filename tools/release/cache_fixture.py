import hashlib
import tempfile
import unittest
from pathlib import Path

import sbom

APACHE = "<licenses><license><name>The Apache Software License, Version 2.0</name></license></licenses>"


def pom(body):
    return f'<project xmlns="http://maven.apache.org/POM/4.0.0">{body}</project>'.encode()


class CacheFixture(unittest.TestCase):
    """A throwaway Gradle module cache with matching lockfile and verification metadata."""

    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.root = Path(folder.name)
        self.cache = self.root / "cache"
        self.pins = {}
        self.locked = []

    def publish(self, coordinate, files, configurations="releaseRuntimeClasspath"):
        group, name, version = coordinate.split(":")
        for filename, data in files.items():
            digest = hashlib.sha256(data).hexdigest()
            path = self.cache / group / name / version / hashlib.sha1(data).hexdigest() / filename
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(data)
            self.pins.setdefault((group, name, version), {})[filename] = digest
        if configurations:
            self.locked.append(f"{coordinate}={configurations}")

    def build(self):
        rows = "".join(
            f'<component group="{g}" name="{n}" version="{v}">'
            + "".join(f'<artifact name="{f}"><sha256 value="{d}"/></artifact>' for f, d in files.items())
            + "</component>"
            for (g, n, v), files in self.pins.items())
        metadata = self.root / "metadata.xml"
        metadata.write_text('<verification-metadata xmlns="https://schema.gradle.org/dependency-verification">'
                            f"<components>{rows}</components></verification-metadata>", encoding="utf-8")
        lockfile = self.root / "gradle.lockfile"
        lockfile.write_text("# comment\n" + "\n".join(self.locked) + "\nempty=\n", encoding="utf-8")
        return sbom.build_sbom(lockfile, metadata, self.cache)

    def refuses(self, message):
        with self.assertRaises(sbom.InventoryError) as caught:
            self.build()
        self.assertIn(message, str(caught.exception))

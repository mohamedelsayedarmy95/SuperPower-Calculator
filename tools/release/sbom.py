"""Write the CycloneDX inventory of the components shipped in the release build.

Reads the dependency lockfile, the verification metadata and the Gradle module cache.
Other local accounts can write that cache, so every POM and binary must match its
SHA-256 pin before it is used. Nothing is fetched and no build tool is run.
"""
import argparse
import hashlib
import json
import sys
import xml.etree.ElementTree as ElementTree
from pathlib import Path

CONFIGURATION = "releaseRuntimeClasspath"
# License names as published POMs spell them; an unlisted name stops the run for a human to read.
LICENSES = {
    "The Apache Software License, Version 2.0": "Apache-2.0",
    "The Apache License, Version 2.0": "Apache-2.0",
}
MAX_PARENTS = 5


class InventoryError(RuntimeError):
    pass


def local_name(element):
    return element.tag.rsplit("}", 1)[-1]


def children(element, name):
    return [child for child in element if local_name(child) == name]


def child_text(element, name):
    found = children(element, name)
    return (found[0].text or "").strip() if found else ""


def parse_xml(data, source):
    class RefuseDoctype(ElementTree.TreeBuilder):
        # The parser reports a DOCTYPE in any encoding, before it reads entity declarations.
        def doctype(self, name, public_id, system_id):
            raise InventoryError(f"{source}: DOCTYPE is not accepted")

    return ElementTree.fromstring(data, ElementTree.XMLParser(target=RefuseDoctype()))


def declared_licenses(data, source):
    root = parse_xml(data, source)
    return [child_text(item, "name") for group in children(root, "licenses") for item in group]


def unlicensed_parent(data, source):
    """Return the parent's coordinate when the license has to be inherited from it."""
    parent = children(parse_xml(data, source), "parent")
    if not parent or declared_licenses(data, source):
        return None
    return tuple(child_text(parent[0], key) for key in ("groupId", "artifactId", "version"))


def locked_coordinates(lockfile):
    coordinates = []
    for line in Path(lockfile).read_text(encoding="utf-8").splitlines():
        coordinate, _, configurations = line.partition("=")
        if not line.startswith("#") and CONFIGURATION in configurations.split(","):
            coordinates.append(tuple(coordinate.split(":")))
    return sorted(coordinates)


def load_pins(metadata):
    pins = {}
    root = parse_xml(Path(metadata).read_bytes(), metadata)
    for component in (item for group in children(root, "components") for item in group):
        files = pins.setdefault(tuple(component.get(key) for key in ("group", "name", "version")), {})
        for artifact in children(component, "artifact"):
            digests = files.setdefault(artifact.get("name"), set())
            for checksum in children(artifact, "sha256"):
                digests.add(checksum.get("value"))
                digests.update(other.get("value") for other in children(checksum, "also-trust"))
    return pins


class PinnedCache:
    def __init__(self, cache, pins):
        self.cache = Path(cache)
        self.pins = pins

    def files(self, coordinate):
        if coordinate not in self.pins:
            raise InventoryError(f"{':'.join(coordinate)}: not pinned")
        return self.pins[coordinate]

    def read(self, coordinate, filename):
        accepted = self.files(coordinate).get(filename, set())
        for path in sorted(self.cache.joinpath(*coordinate).glob(f"*/{filename}")):
            data = path.read_bytes()
            digest = hashlib.sha256(data).hexdigest()
            if digest in accepted:
                return data, digest
        raise InventoryError(f"{':'.join(coordinate)}: no cached {filename} matches its pin")

    def licenses(self, coordinate, depth=0):
        _, name, version = coordinate
        data, _ = self.read(coordinate, f"{name}-{version}.pom")
        declared = declared_licenses(data, ':'.join(coordinate))
        if declared:
            return [spdx(license_name, coordinate) for license_name in declared]
        parent = unlicensed_parent(data, ':'.join(coordinate))
        if not parent or depth == MAX_PARENTS:
            raise InventoryError(f"{':'.join(coordinate)}: no license declared")
        return self.licenses(parent, depth + 1)


def spdx(license_name, coordinate):
    if license_name not in LICENSES:
        raise InventoryError(f"{':'.join(coordinate)}: unrecognized license {license_name!r}")
    return LICENSES[license_name]


def component(cache, coordinate):
    group, name, version = coordinate
    purl = f"pkg:maven/{group}/{name}@{version}"
    entry = {"type": "library", "bom-ref": purl, "group": group, "name": name, "version": version,
             "purl": purl, "licenses": [{"license": {"id": value}} for value in cache.licenses(coordinate)]}
    binaries = [filename for filename in cache.files(coordinate)
                if filename.endswith((".jar", ".aar"))
                and not filename.endswith(("-sources.jar", "-javadoc.jar"))]
    if len(binaries) > 1:
        raise InventoryError(f"{':'.join(coordinate)}: more than one pinned binary {sorted(binaries)}")
    if binaries:
        entry["hashes"] = [{"alg": "SHA-256", "content": cache.read(coordinate, binaries[0])[1]}]
    return entry


def add_pom_pins(pins, records):
    for coordinate, record in records.items():
        key = tuple(coordinate.split(":"))
        pins.setdefault(key, {}).setdefault(f"{key[1]}-{key[2]}.pom", set()).add(record["sha256"])
    return pins


def build_sbom(lockfile, metadata, cache, pom_records=None):
    pinned = PinnedCache(cache, add_pom_pins(load_pins(metadata), pom_records or {}))
    components, failures = [], []
    for coordinate in locked_coordinates(lockfile):
        try:
            components.append(component(pinned, coordinate))
        except InventoryError as failure:
            failures.append(str(failure))
    if failures:
        raise InventoryError("\n".join(failures))
    return {"bomFormat": "CycloneDX", "specVersion": "1.5", "version": 1, "components": components}


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    for option in ("--lockfile", "--metadata", "--cache", "--output"):
        parser.add_argument(option, required=True, type=Path)
    parser.add_argument("--pom-pins", type=Path, help="digests written by record_pom_pins.py")
    arguments = parser.parse_args(argv)
    records = json.loads(arguments.pom_pins.read_text(encoding="utf-8")) if arguments.pom_pins else {}
    inventory = build_sbom(arguments.lockfile, arguments.metadata, arguments.cache, records)
    arguments.output.write_text(json.dumps(inventory, indent=1) + "\n", encoding="utf-8", newline="\n")
    print(f"{len(inventory['components'])} components -> {arguments.output}")


if __name__ == "__main__":
    main(sys.argv[1:])

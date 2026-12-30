"""Build a historical locked-runtime CycloneDX inventory, not a packaged-artifact attestation."""
import argparse
import json
import re
import sys
import xml.etree.ElementTree as ElementTree
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from safe_inputs import (InventoryError, ReadBudget, MAX_METADATA, MAX_POM, MAX_BINARY,
                         MAX_COMPONENTS, MAX_PARENTS, cache_copies, coordinate, digest_text,
                         parse_json, token, publisher_url)

CONFIGURATION = "releaseRuntimeClasspath"
LICENSES = {
    "The Apache Software License, Version 2.0": "Apache-2.0",
    "The Apache License, Version 2.0": "Apache-2.0",
}


def local_name(element):
    return element.tag.rsplit("}", 1)[-1]


def children(element, name):
    return [child for child in element if local_name(child) == name]


def child_text(element, name):
    found = children(element, name)
    if len(found) > 1:
        raise InventoryError(f"duplicate XML field: {name}")
    return (found[0].text or "").strip() if found else ""


def parse_xml(data, source):
    class RefuseDoctype(ElementTree.TreeBuilder):
        def doctype(self, name, public_id, system_id):
            raise InventoryError(f"{source}: DOCTYPE is not accepted")
    try:
        return ElementTree.fromstring(data, ElementTree.XMLParser(target=RefuseDoctype()))
    except ElementTree.ParseError as error:
        raise InventoryError(f"{source}: invalid XML") from error


def pom_root(data, source):
    root = parse_xml(data, source)
    if local_name(root) != "project":
        raise InventoryError(f"{source}: not a POM")
    return root


def declared_licenses(data, source):
    return [child_text(item, "name") for group in children(pom_root(data, source), "licenses") for item in group]


def unlicensed_parent(data, source):
    root = pom_root(data, source)
    parents = children(root, "parent")
    if len(parents) > 1:
        raise InventoryError("multiple POM parents")
    if not parents or declared_licenses(data, source):
        return None
    return coordinate(tuple(child_text(parents[0], key) for key in ("groupId", "artifactId", "version")))


def locked_coordinates(lockfile, budget=None):
    budget = budget or ReadBudget()
    try:
        lines = budget.read(lockfile, MAX_POM)[0].decode("utf-8").splitlines()
    except UnicodeError as error:
        raise InventoryError("invalid lockfile encoding") from error
    seen, selected, occupied, empty = set(), [], set(), None
    for line in lines:
        if not line or line.startswith("#"):
            continue
        name, sep, value = line.partition("=")
        configs = value.split(",") if value else []
        if (not sep or any(not re.fullmatch(r"[A-Za-z0-9_.-]{1,200}", c) for c in configs)
                or len(set(configs)) != len(configs)):
            raise InventoryError("malformed lockfile entry")
        if name == "empty":
            if empty is not None:
                raise InventoryError("duplicate empty sentinel")
            empty = set(configs)
            continue
        key = coordinate(name.split(":"))
        if not configs or key in seen or len(seen) >= MAX_COMPONENTS:
            raise InventoryError("duplicate, empty or excessive lockfile dependency")
        seen.add(key)
        occupied.update(configs)
        if CONFIGURATION in configs:
            selected.append(key)
    if empty is None or empty & occupied or CONFIGURATION not in occupied | empty:
        raise InventoryError("missing or contradictory locked configuration")
    return sorted(selected)


def load_pins(metadata, budget=None):
    pins = {}
    root = parse_xml((budget or ReadBudget()).read(metadata, MAX_METADATA)[0], metadata)
    if local_name(root) != "verification-metadata" or len(children(root, "components")) != 1:
        raise InventoryError("invalid verification metadata")
    for item in children(children(root, "components")[0], "component"):
        key = coordinate(tuple(item.get(k) for k in ("group", "name", "version")))
        if key in pins or len(pins) >= MAX_COMPONENTS:
            raise InventoryError("duplicate or excessive pinned components")
        files = pins[key] = {}
        for artifact in children(item, "artifact"):
            name = token(artifact.get("name"))
            if name in files:
                raise InventoryError("duplicate pinned artifact")
            values = files[name] = set()
            for checksum in children(artifact, "sha256"):
                values.add(digest_text(checksum.get("value")))
                values.update(digest_text(other.get("value")) for other in children(checksum, "also-trust"))
    return pins


class PinnedCache:
    def __init__(self, cache, pins, budget=None):
        self.cache = Path(cache)
        self.pins = pins
        self.budget = budget or ReadBudget()

    def files(self, key):
        key = coordinate(key)
        if key not in self.pins:
            raise InventoryError(f"{':'.join(key)}: not pinned")
        return self.pins[key]

    def read(self, key, filename):
        accepted = self.files(key).get(token(filename), set())
        if not accepted:
            raise InventoryError(f"{':'.join(key)}: {filename} is not SHA-256 pinned")
        binary = filename.endswith((".jar", ".aar"))
        for path in cache_copies(self.cache, key, filename):
            data, digest = self.budget.read(path, MAX_BINARY if binary else MAX_POM, not binary)
            if digest in accepted:
                return data, digest
        raise InventoryError(f"{':'.join(key)}: no cached {filename} matches its pin")

    def licenses(self, key, chain=()):
        if key in chain or len(chain) > MAX_PARENTS:
            raise InventoryError("POM parent cycle or depth limit")
        _, name, version = key
        data, _ = self.read(key, f"{name}-{version}.pom")
        declared = declared_licenses(data, ':'.join(key))
        if declared:
            return [spdx(license_name, key) for license_name in declared]
        parent = unlicensed_parent(data, ':'.join(key))
        if not parent:
            raise InventoryError(f"{':'.join(key)}: no license declared")
        return self.licenses(parent, (*chain, key))


def spdx(license_name, key):
    if license_name not in LICENSES:
        raise InventoryError(f"{':'.join(key)}: unrecognized license {license_name!r}")
    return LICENSES[license_name]


def binaries(cache, key):
    return sorted(name for name in cache.files(key) if name.endswith((".jar", ".aar"))
                  and not name.endswith(("-sources.jar", "-javadoc.jar")))


def redirect_target(data, key, packaging):
    """Conservative runtime-variant proof, not a substitute for Gradle resolution."""
    module = parse_json(data)
    if not isinstance(module, dict) or module.get("formatVersion") != "1.1":
        raise InventoryError("unsupported module metadata")
    identity, variants = module.get("component"), module.get("variants")
    if (not isinstance(identity, dict) or tuple(identity.get(k) for k in ("group", "module", "version")) != key
            or not isinstance(variants, list) or not 0 < len(variants) <= 256):
        raise InventoryError("invalid module identity or variants")
    targets, metadata_only = set(), False
    for variant in variants:
        if not isinstance(variant, dict) or not isinstance(variant.get("attributes"), dict):
            raise InventoryError("invalid module variant")
        attrs = variant["attributes"]
        if attrs.get("org.gradle.usage") != "java-runtime":
            continue
        if attrs.get("org.jetbrains.kotlin.platform.type") not in (None, "jvm", "androidJvm"):
            continue
        if attrs.get("com.android.build.api.attributes.BuildTypeAttr") not in (None, "release"):
            continue
        files = variant.get("files", [])
        if not isinstance(files, list) or files:
            raise InventoryError("runtime variant declares an unpinned binary")
        target = variant.get("available-at")
        if target is None and packaging == "pom" and attrs.get("org.gradle.category") in ("platform", "enforced-platform"):
            metadata_only = True
        elif isinstance(target, dict):
            targets.add(coordinate(tuple(target.get(k) for k in ("group", "module", "version"))))
        else:
            raise InventoryError("runtime variant lacks non-binary evidence")
    if len(targets) == 1 and not metadata_only:
        return next(iter(targets))
    if not targets and metadata_only:
        return None
    raise InventoryError("ambiguous or absent runtime variant proof")


def nonbinary(cache, key, selected):
    _, name, version = key
    data, _ = cache.read(key, f"{name}-{version}.pom")
    packaging = child_text(pom_root(data, ':'.join(key)), "packaging")
    module = f"{name}-{version}.module"
    if module in cache.files(key):
        target = redirect_target(cache.read(key, module)[0], key, packaging)
        if target is not None and (target == key or target not in selected or len(binaries(cache, target)) != 1):
            raise InventoryError("redirect target not uniquely binary-pinned in selected graph")
    elif packaging != "pom":
        raise InventoryError("missing binary pin without verified non-binary evidence")


def component(cache, key, selected):
    group, name, version = key
    purl = f"pkg:maven/{group}/{name}@{version}"
    entry = {"type": "library", "bom-ref": purl, "group": group, "name": name, "version": version,
             "purl": purl, "licenses": [{"license": {"id": value}} for value in cache.licenses(key)]}
    files = binaries(cache, key)
    if len(files) > 1:
        raise InventoryError(f"{':'.join(key)}: more than one pinned binary {files}")
    if files:
        entry["hashes"] = [{"alg": "SHA-256", "content": cache.read(key, files[0])[1]}]
    else:
        nonbinary(cache, key, selected)
    return entry


def add_pom_pins(pins, records):
    if not isinstance(records, dict) or len(records) > MAX_COMPONENTS:
        raise InventoryError("invalid auxiliary POM records")
    for name, record in records.items():
        key = coordinate(name.split(":"))
        if not isinstance(record, dict) or set(record) != {"sha256", "confirmedBy"}:
            raise InventoryError("invalid auxiliary POM record")
        if not isinstance(record["confirmedBy"], str) or record["confirmedBy"] not in (publisher_url(key, "sha1"), publisher_url(key, "sha256")):
            raise InventoryError("invalid auxiliary provenance")
        filename = f"{key[1]}-{key[2]}.pom"
        files = pins.setdefault(key, {})
        if filename in files:
            raise InventoryError("auxiliary POM must not extend existing Gradle pin")
        files[filename] = {digest_text(record["sha256"])}
    return pins


def build_sbom(lockfile, metadata, cache, pom_records=None):
    budget = ReadBudget()
    selected = locked_coordinates(lockfile, budget)
    pinned = PinnedCache(cache, add_pom_pins(load_pins(metadata, budget), {} if pom_records is None else pom_records), budget)
    components, failures = [], []
    for key in selected:
        try:
            components.append(component(pinned, key, selected))
        except InventoryError as failure:
            failures.append(f"{':'.join(key)}: {failure}")
    if failures:
        raise InventoryError("\n".join(failures))
    return {"bomFormat": "CycloneDX", "specVersion": "1.5", "version": 1, "components": components}


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__)
    for option in ("--lockfile", "--metadata", "--cache", "--output"):
        parser.add_argument(option, required=True, type=Path)
    parser.add_argument("--pom-pins", type=Path)
    args = parser.parse_args(argv)
    try:
        records = parse_json(ReadBudget().read(args.pom_pins, MAX_METADATA)[0]) if args.pom_pins else {}
        inventory = build_sbom(args.lockfile, args.metadata, args.cache, records)
        with args.output.open("x", encoding="utf-8", newline="\n") as output:
            output.write(json.dumps(inventory, indent=1) + "\n")
    except (InventoryError, OSError) as error:
        parser.exit(2, f"Inventory refused: {error}\n")
    print(f"{len(inventory['components'])} components -> {args.output}")


if __name__ == "__main__":
    main(sys.argv[1:])

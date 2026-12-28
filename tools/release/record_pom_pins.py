"""Record SHA-256 digests for release POMs that the verification metadata does not pin.

Gradle pins the .module file, not the POM, where both exist, yet the license is in the
POM. A cached POM is recorded only if it matches the checksum its publisher serves over
HTTPS. Only public coordinates leave the machine; nothing is downloaded to disk.
"""
import argparse
import hashlib
import json
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path

# Run with python -I: only this script's own folder is added to the import path.
sys.path.insert(0, str(Path(__file__).resolve().parent))
import sbom  # noqa: E402

GOOGLE = "https://dl.google.com/dl/android/maven2"
CENTRAL = "https://repo1.maven.org/maven2"
GOOGLE_GROUPS = ("androidx.", "com.android", "com.google.android")


def fetch_checksum(url, attempts=4):
    """Return the published digest, or None where the publisher has no such file."""
    for attempt in range(1, attempts + 1):
        try:
            with urllib.request.urlopen(url, timeout=30) as response:
                return response.read(256).decode("ascii").split()[0].lower()
        except urllib.error.HTTPError as error:
            if error.code == 404:
                return None
            raise
        except OSError:  # dropped connections and timeouts
            if attempt == attempts:
                raise
            time.sleep(2 * attempt)


def pom_url(coordinate):
    group, name, version = coordinate
    repository = GOOGLE if group.startswith(GOOGLE_GROUPS) else CENTRAL
    return f"{repository}/{group.replace('.', '/')}/{name}/{version}/{name}-{version}.pom"


def confirmed(cache, coordinate, fetch):
    """Return the cached POM the publisher vouches for, with the checksum URL used."""
    _, name, version = coordinate
    copies = [path.read_bytes() for path in sorted(cache.joinpath(*coordinate).glob(f"*/{name}-{version}.pom"))]
    for algorithm in ("sha256", "sha1"):
        url = f"{pom_url(coordinate)}.{algorithm}"
        published = fetch(url)
        if published is None:
            continue
        for data in copies:
            if hashlib.new(algorithm, data).hexdigest() == published:
                return data, url
        break
    raise sbom.InventoryError(f"{':'.join(coordinate)}: publisher does not confirm the cached POM")


def record(lockfile, metadata, cache, fetch):
    pins = sbom.load_pins(metadata)
    pinned = sbom.PinnedCache(cache, pins)
    queue, records = sbom.locked_coordinates(lockfile), {}
    while queue:
        coordinate = queue.pop(0)
        _, name, version = coordinate
        if f"{name}-{version}.pom" in pins.get(coordinate, {}):
            data = pinned.read(coordinate, f"{name}-{version}.pom")[0]
        else:
            data, url = confirmed(Path(cache), coordinate, fetch)
            records[":".join(coordinate)] = {"sha256": hashlib.sha256(data).hexdigest(), "confirmedBy": url}
        parent = sbom.unlicensed_parent(data, ":".join(coordinate))
        if parent and parent not in queue and ":".join(parent) not in records:
            queue.append(parent)
    return records


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    for option in ("--lockfile", "--metadata", "--cache", "--output"):
        parser.add_argument(option, required=True, type=Path)
    arguments = parser.parse_args(argv)
    records = record(arguments.lockfile, arguments.metadata, arguments.cache, fetch_checksum)
    document = json.dumps(dict(sorted(records.items())), indent=1) + "\n"
    arguments.output.write_text(document, encoding="utf-8", newline="\n")
    print(f"{len(records)} POM digests -> {arguments.output}")


if __name__ == "__main__":
    main(sys.argv[1:])

"""Record auxiliary POM SHA-256 pins after approved publisher checksum confirmation."""
import argparse
import hashlib
import json
import re
import ssl
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import sbom  # noqa: E402
from safe_inputs import (InventoryError, ReadBudget, MAX_POM, MAX_COMPONENTS, MAX_PARENTS,
                         cache_copies, coordinate, digest_text, publisher_url)

PREFIXES = {"dl.google.com": "/dl/android/maven2/", "repo1.maven.org": "/maven2/"}


def approved_url(url):
    try:
        p = urllib.parse.urlsplit(url)
        if (url != p.geturl() or p.scheme != "https" or p.hostname not in PREFIXES or p.netloc != p.hostname
                or p.query or p.fragment or not p.path.startswith(PREFIXES[p.hostname])
                or not re.fullmatch(r"/[A-Za-z0-9_.+/-]+\.pom\.sha(?:1|256)", p.path)
                or any(part in ("", ".", "..") for part in p.path[1:].split("/"))):
            raise InventoryError("unapproved publisher checksum URL")
        return p
    except ValueError as error:
        raise InventoryError("invalid publisher URL") from error


class PublisherRedirect(urllib.request.HTTPRedirectHandler):
    max_redirections = 3
    max_repeats = 1

    def redirect_request(self, req, fp, code, msg, headers, newurl):
        old, new = approved_url(req.full_url), approved_url(newurl)
        if old.hostname != new.hostname or old.path != new.path:
            raise InventoryError("publisher redirect changes checksum identity")
        return super().redirect_request(req, fp, code, msg, headers, newurl)


def parse_checksum(data, length):
    if len(data) > 256:
        raise InventoryError("oversized publisher checksum")
    try:
        value = data.decode("ascii").strip(" \t\r\n").lower()
    except UnicodeError as error:
        raise InventoryError("invalid publisher checksum encoding") from error
    return digest_text(value, length)


def fetch_checksum(url, attempts=4):
    path = approved_url(url).path
    if type(attempts) is not int or not 1 <= attempts <= 4:
        raise InventoryError("invalid retry limit")
    length = 64 if path.endswith(".sha256") else 40
    opener = urllib.request.build_opener(urllib.request.ProxyHandler({}), PublisherRedirect(),
                                         urllib.request.HTTPSHandler(context=ssl.create_default_context()))
    for attempt in range(attempts):
        try:
            with opener.open(url, timeout=15) as response:
                if response.geturl() != url or response.status != 200:
                    raise InventoryError("unexpected publisher response identity or status")
                return parse_checksum(response.read(257), length)
        except urllib.error.HTTPError as error:
            if error.code == 404 and error.geturl() == url:
                return None
            raise InventoryError("publisher HTTP failure") from error
        except OSError as error:
            if isinstance(getattr(error, "reason", error), ssl.SSLError) or attempt + 1 == attempts:
                raise InventoryError("publisher connection failed") from error
            time.sleep(2 * (attempt + 1))


def confirmed(cache, key, fetch, budget=None):
    budget = budget or ReadBudget()
    _, name, version = coordinate(key)
    paths = cache_copies(cache, key, f"{name}-{version}.pom")
    for algorithm, length in (("sha256", 64), ("sha1", 40)):
        url = publisher_url(key, algorithm)
        approved_url(url)
        published = fetch(url)
        if published is None:
            continue
        digest_text(published, length)
        for path in paths:
            data, sha256 = budget.read(path, MAX_POM)
            if (sha256 if algorithm == "sha256" else hashlib.sha1(data).hexdigest()) == published:
                return data, url
        break  # A present stronger checksum mismatch is not permission to fall back.
    raise InventoryError(f"{':'.join(key)}: publisher does not confirm the cached POM")


def record(lockfile, metadata, cache, fetch):
    budget = ReadBudget()
    pins = sbom.load_pins(metadata, budget)
    pinned = sbom.PinnedCache(cache, pins, budget)
    records, parents = {}, {}

    def visit(key, chain=()):
        if key in chain or len(chain) > MAX_PARENTS:
            raise InventoryError("POM parent cycle or depth limit")
        if key not in parents:
            if len(parents) >= MAX_COMPONENTS:
                raise InventoryError("POM traversal limit")
            _, name, version = key
            if f"{name}-{version}.pom" in pins.get(key, {}):
                data = pinned.read(key, f"{name}-{version}.pom")[0]
            else:
                data, url = confirmed(cache, key, fetch, budget)
                records[":".join(key)] = {"sha256": hashlib.sha256(data).hexdigest(), "confirmedBy": url}
            parents[key] = sbom.unlicensed_parent(data, ":".join(key))
        if parents[key] is not None:
            visit(parents[key], (*chain, key))

    for key in sbom.locked_coordinates(lockfile, budget):
        visit(key)
    return records


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__)
    for option in ("--lockfile", "--metadata", "--cache", "--output"):
        parser.add_argument(option, required=True, type=Path)
    args = parser.parse_args(argv)
    try:
        records = record(args.lockfile, args.metadata, args.cache, fetch_checksum)
        with args.output.open("x", encoding="utf-8", newline="\n") as output:
            output.write(json.dumps(dict(sorted(records.items())), indent=1) + "\n")
    except (InventoryError, OSError) as error:
        parser.exit(2, f"POM confirmation refused: {error}\n")
    print(f"{len(records)} POM digests -> {args.output}")


if __name__ == "__main__":
    main(sys.argv[1:])

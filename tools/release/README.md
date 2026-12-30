# Release inventory

`sbom.py` writes a CycloneDX inventory of the locked `releaseRuntimeClasspath` using
SHA-256-pinned cached inputs. It is not a Gradle variant-resolution or packaged-artifact
attestation. Ambiguous runtime metadata is refused; it must be reconciled rather than
silently dropping a binary hash. POM-only entries or pinned runtime redirects to a
selected binary-pinned component require positive evidence.

`record_pom_pins.py` is the optional network step for auxiliary POM pins. Publisher
checksum requests are restricted to the two approved HTTPS repositories and the exact
checksum identity. A present malformed or mismatched SHA-256 cannot fall back to SHA-1;
only absence (404) permits the legacy fallback. SHA-1 confirmation is weaker evidence;
the recorded local SHA-256 is not publisher SHA-256 provenance.

Use a trusted execution account and project-controlled inputs. File/ancestor checks,
streaming hashes and limits reduce exposure but cannot guarantee isolation from another
process able to replace ancestors or modify files concurrently. No shared cache is changed.
Unexpected metadata, cache links, oversized inputs and parent cycles fail closed.

Use fresh scratch output paths; existing files are never overwritten:

```
python -I -B -m unittest discover -s tools/release
python -I -B tools/release/sbom.py --lockfile app/gradle.lockfile \
  --metadata gradle/verification-metadata.xml --cache <modules-2/files-2.1> \
  --pom-pins tools/release/release-pom-pins.json --output <scratch>/SBOM-check.cdx.json
```

Only under separate publisher-fetch authorization:

```
python -I -B tools/release/record_pom_pins.py --lockfile app/gradle.lockfile \
  --metadata gradle/verification-metadata.xml --cache <modules-2/files-2.1> \
  --output <scratch>/release-pom-pins-check.json
```

The committed historical SBOM and auxiliary POM pin record are preserved. Windows
link/reparse behavior and historical graph regeneration require local non-author
verification before reusing the tooling. After an approved dependency migration,
regenerate and compare the selected graph and actual release artifact; license and
applicable notice obligations remain separate release gates.

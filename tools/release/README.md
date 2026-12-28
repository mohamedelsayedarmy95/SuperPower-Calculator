# Release inventory

`sbom.py` writes [the CycloneDX inventory](../../docs/release/SBOM-release-runtime.cdx.json) of the
components in `releaseRuntimeClasspath`, from the lockfile, the verification metadata and the Gradle
module cache. Every POM and binary must match a SHA-256 pin. No build tool is run.

`record_pom_pins.py` covers POMs the verification metadata does not pin (Gradle pins the `.module`
file instead). It records a cached POM only if it matches the publisher's checksum over HTTPS and
writes [release-pom-pins.json](release-pom-pins.json). It is the only step that uses the network.

```
python -I -B tools/release/record_pom_pins.py --lockfile app/gradle.lockfile \
  --metadata gradle/verification-metadata.xml --cache <modules-2/files-2.1> --output tools/release/release-pom-pins.json
python -B -m unittest discover -s tools/release
python -B tools/release/sbom.py --lockfile app/gradle.lockfile --metadata gradle/verification-metadata.xml \
  --cache <modules-2/files-2.1> --pom-pins tools/release/release-pom-pins.json \
  --output docs/release/SBOM-release-runtime.cdx.json
```

Regenerate after any change to the lockfile. A component that resolves to another module (a Kotlin
multiplatform root) ships no file and carries no hash.

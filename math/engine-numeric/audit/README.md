# B1 Android API 24 audit — host tooling only

**Author correction candidate; not executed; R-06 not accepted.** Python 3 standard library only; outside production source sets. No dependency change.

- source-identities.json: exact production Git blob IDs, with only LF/CRLF checkout normalization.
- source-inventory.json: per-file candidate JVM descriptors, external and ambiguous lexical names and their reviewed owner notes. The source gate now extracts names mechanically after stripping ordinary comments/literals, rejects stale/missing classifications and missing referenced inventory descriptors, rejects unsupported lexical forms, alias/wildcard imports and fully qualified platform/runtime uses. The restricted name scanner is NOT Kotlin semantic resolution: scope, overloads, operators, inherited references and generated owners are not proved by names. Exact bytes are still bound to the reviewed snapshot.
- platform-allowlist.json: exact owner/member/descriptors; no java/lang/invoke factories or wildcard members. CP-1 requests class-based lambda/SAM and inline string concatenation lowering. Generated owners are predictions until compilation.
- api24_gate.py: source identity/name/descriptor check; constant-pool and declared-descriptor scan with required class roots, in-package reference closure, SourceFile membership, SHA-256 seal over sorted classes and source IDs, and unobserved descriptor list. Missing nested referenced classes fail. Attribute content/transitive dependencies and semantic source coverage are not completely analyzed. A seal binds supplied bytes and identities, not proof of freshness or completeness of unreferenced generated classes.
- test_api24_gate.py: 11 host-only authored tests, including synthetic valid classfiles, closure, SourceFile, seal binding, disallowed bootstrap owners, missing/stale source names and descriptor omissions. Fixtures are NOT observed Kotlin compiler output. All NOT RUN.

## Future authorized local steps

Before building, independently review all name and descriptor associations against source and actual Android API24 metadata. Source name matching does not amend R-06; if semantic coverage is insufficient, report the remaining gap rather than accepting it. Only after separate Director authorization:

```powershell
python math/engine-numeric/audit/api24_gate.py
python -m unittest discover -s math/engine-numeric/audit -p test_api24_gate.py
```

For the compiled gate, record the exact source commit and clean/empty production class-output directory before authorized compilation. Seal/reconcile the full output and compiler log, then run:

```powershell
python math/engine-numeric/audit/api24_gate.py --classes math/engine-numeric/build/classes/kotlin/main
```

Compare every actual platform owner/member/descriptor with reviewed API24 signatures; do not add exceptions simply to pass. Do not claim a stale/substituted output is fresh just because its SourceFile and seal look valid. Compiled-reference scan, zero-warning compilation, local lock resolution and physical qualification remain NOT RUN/PENDING. No installation, Gradle or local execution authority is granted here.

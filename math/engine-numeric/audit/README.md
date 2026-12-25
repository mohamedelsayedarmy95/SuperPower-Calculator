# B1 Android API 24 reference audit — host tooling only

**Author candidate, pending non-author review and compiled observation.** This directory is outside production source sets. No dependency, plugin or platform change is introduced. Python 3 standard library only; no Python dependency in the shipped application.

- `source-identities.json`: exact 19 production Git blob IDs; LF/CRLF checkout normalization only.
- `source-inventory.json`: author-reviewed per-file direct reference inventory, 127 file/member descriptor associations. The mapping is manual, not Kotlin semantic analysis. All identifiers must match the candidate allowlist; a changed or added production source file fails the identity gate until separately reviewed.
- `platform-allowlist.json`: 99 exact owner/member/descriptors, including separately marked predicted compiler-generated candidates. API upper bounds and official Android reference links are recorded; not all member anchors or generated owners have been independently reconciled. No wildcard permission.
- `api24_gate.py`: source identity/inventory comparison and separate JVM constant-pool reference/declared descriptor inspection. Rejects unlisted external classes/members, missing required class roots, unsupported classfile format and malformed input. Compiled checks inspect direct references and referenced classes, including method handles through their constant-pool entries. They do not semantically analyze attribute contents, prove transitive Kotlin/contract runtime compatibility, verify DEX/desugaring, establish output freshness or prove that every generated class was supplied; independently seal and reconcile actual full fresh class output. Array clone is the special JVM array operation, not a general owner wildcard. Source identity/inventory PASS is not semantic source gate or compiled acceptance.
- `test_api24_gate.py`: five host-tool tests (not production JUnit tests), including source drift and exact overload rejection. NOT RUN.

## Future authorized local steps only

From the canonical workspace, after non-author source review and separate execution authorization:

```powershell
python math/engine-numeric/audit/api24_gate.py
python -m unittest discover -s math/engine-numeric/audit -p test_api24_gate.py
```

After separately authorized offline resolution, compilation and output provenance/freshness checks:

```powershell
python math/engine-numeric/audit/api24_gate.py --classes math/engine-numeric/build/classes/kotlin/main
```

The source-only invocation prints COMPILED_GATE_NOT_RUN. The compiled invocation prints observed exact platform members; compare all owners and descriptors to Android API 24 signature metadata and the reviewed list. Resolve compiler-generated and attribute/dependency coverage gaps; a missing descriptor is a failure, not authority to append an unreviewed exception. If Python is not already available, do not install it without permission. No Gradle or local commands are authorized by this document. No gate execution claimed here. Physical Android 24/29 and release gates remain separate.

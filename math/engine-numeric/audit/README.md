# Android API 24 audit — B1 numeric module

**Host evidence recorded. R-06 INDEPENDENT ACCEPTANCE PENDING.** The Python audit uses the standard library. The correction targets IR03-01–03. The dedicated B1 guard can launch its harmless substitute only.

| File | Responsibility |
|---|---|
| api24_gate.py | Source identity, lexical and per-use inventory, API levels, structural classfile/reference audit and output seal |
| source-identities.json | 19 production Git blobs, module build blob, pinned Kotlin stdlib 2.1.0 and annotations 13.0 hashes |
| source-inventory.json | 161 author-reviewed rows, 489 file associations; exact member and lowering candidates |
| source-sites.json | 1,695 normalized lexical locations, independently bound to reviewed source blobs; 252 direct, 317 lowering, 1,126 nonmember classifications |
| platform-allowlist.json | Preserved 24 platform classes / 82 exact platform members / 11 contract members |
| jvm_signatures.py | Bounded reference-bearing signature parser for the admitted JVM dialect |
| test_api24_gate.py | 60 host methods on source policy, SDK resolution and synthetic classfiles |
| qualification_plan.py / test_qualification_plan.py | Exact stage-vector and graph contract with five host methods |
| qualification_guard.py / test_qualification_guard.py | Shared identity, canonical JSON and environment checks; substitute worker on isolated Git fixtures |
| production_qualification.py / test_production_qualification.py | Production launcher (disabled): signed order, one measurement of host inputs, final pre-spawn recheck, one-use receipt |
| qualification_capture.py | Fresh class-output capture for stages 4 and 5 |
| stage_transition.py / test_stage_transition.py | Non-destructive move of stage 4 class output before stage 5 |
| control_package.py / test_control_package.py | Unsigned plan, preflight, order and approval summary; no signing, activation or launch |
| test_director_signing.py | Host tests of `gradle/qualification/p05-b1-director-sign.ps1` with in-memory fixture keys |
| director_records.py / test_director_records.py | The three decision records an order binds: scope, toolchain, register digest and stages |
| test_director_envelope.py | The verifier accepts only the envelope structure the reviewed signer emits |

## Source-side proof

The source scan is deliberately restricted. It rejects unsupported lexical forms and requires a complete plain integer literal divisor, rejecting digit-prefixed postfix conversion, decimal, cast and index expressions. It matches every reviewed name and lowering construct, including names shared by module and libraries, at its normalized line/column and exact context. Each direct member site has a single exact owner/name/descriptor, each lowering site an explicit set of candidate descriptors, and nonmember uses are marked separately. All per-file rows and platform members must be explained. The separate per-use certificate binds the complete raw reviewed file, not just a changed identity manifest. The overload gate independently finds restricted divide/round spellings and requires the exact directed MathContext forms. The existing non-decimal bindings are tied to the entire reviewed production source set. A changed site classification cannot waive the check. The primitive divisor check rejects casts and postfix continuations across newlines.

This is a mechanically checked manual/contextual source reference certificate, not general Kotlin type inference. The author generated the candidate site inventory from the actual restricted source and reviewed contextual rules; a non-author must validate exact type/overload and lowering classifications. It does not independently prove a new reviewed source change, compiler-generated references, or R-06 acceptance. Do not relax this requirement. No list is generated while the gate runs.

## Compiled-side proof

Compiled mode requires reviewed API metadata plus its SHA-256, android.jar from the same already-installed SDK plus reviewed SHA-256, pinned Kotlin and annotation jars, and the captured full output inventory with independently bound digest. The SDK supplies exact declaration descriptors, including fields that api-versions.xml names without descriptors. Platform levels still come from the SDK table. Class/superclass method resolution takes precedence over interface candidates; maximally specific interfaces are considered only afterwards. Field resolution follows declaration/interfaces/superclass; unsupported or ambiguous cases fail closed. Constructors are declared-only. Both the direct platform symbolic reference and its resolved declaration must have exact reviewed entries. An open JVM choice among eligible interface declarations fails closed. Pinned Kotlin/annotation type existence is exact, not a prefix exemption. The SDK is a newer signature source (not an API24 runtime).

The module reader checks class version 61.0, exact declared descriptors and CP references, concrete Code presence, known attribute structure, annotation enum members, nested and enclosing class references, permitted subclasses, generic signatures, SourceFile identity and closure over referenced module classes. Unsupported attributes fail. Dynamic constant/method-handle forms are refused. The complete output capture must include one nonempty Kotlin module metadata file and all class files; all hashes enter the final seal together with source/allowlist/site/gate identities, SDK XML and jar, runtime/annotations and capture digest. The capture binds launch commit/tree and compile log/receipt hashes. A missing, added or changed output fails. CLI compiled mode never prints COMPILED_REFERENCE_PASS without these inputs.

## Limits and provenance

This is not a general JVM verifier, bytecode instruction/access verifier, Kotlin metadata protobuf decoder or transitive library audit. The structural classfile reader and exact reference resolver are author code awaiting independent review and real compiler output; they do not certify actual Kotlin lowering, Android desugaring or device execution. The complete output capture is trusted only when produced immediately by the reviewed guard after a fresh authorized compile from empty output; a hash of an arbitrarily incomplete directory is not proof of freshness/completeness. The reviewer must reconcile the full generated output and explain every NOT_USED entry. Substitute execution verifies the staged input and environment model. Actual launch integrity, Director authentication and Gradle lifecycle integration require separate evidence. No unsupported or ambiguous reference may be waved through.

## Future authorized commands

See the qualification protocol for the host evidence scope, trusted input hashes, capture schema, guard integration and launch authority.

```powershell
python -B -m unittest discover -s math/engine-numeric/audit -p 'test_*.py'
python -B math/engine-numeric/audit/api24_gate.py --api-versions $apiVersions --api-sha256 $apiSha256
```

After authorized fresh compilation and trusted full-output capture:

```powershell
python -B math/engine-numeric/audit/api24_gate.py --classes math/engine-numeric/build/classes/kotlin/main --runtime $runtime --annotations $annotations --api-versions $apiVersions --api-sha256 $apiSha256 --sdk-jar $sdkJar --sdk-sha256 $sdkSha256 --output-manifest $capture --output-manifest-sha256 $captureSha256
```

Do not add entries only to pass. New source needs exact contextual re-review and site binding, and new platform members need actual SDK evidence. The closure report records the executed host tests and source gate. Gradle, the observer lifecycle and the compiled B1 scan are NOT RUN.

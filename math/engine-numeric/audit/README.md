# Android API 24 audit of the B1 numeric module

**Status: author candidate, NOT RUN. R-06 is not accepted.** Host tooling only, Python 3 standard library only, no dependency change. This version corrects findings N01 to N05 of `docs/reports/CAL-P05-B1-SOURCE-CORRECTION-01-INDEPENDENT-REVIEW.md`. Only a non-author review and a compiled scan can accept it.

## Files

| File | Content |
|---|---|
| `api24_gate.py` | The gate: source scan, check of API levels, compiled scan |
| `test_api24_gate.py` | 33 host tests on synthetic inputs, NOT RUN |
| `source-identities.json` | Git blob IDs of the 19 production sources and of the module build file, SHA-256 of the pinned Kotlin library |
| `source-inventory.json` | One reviewed row for each name and file, and for each construct, that can reach code outside the module |
| `platform-allowlist.json` | 24 platform classes, 82 exact members with their API levels, 11 members of `:math:contracts`, and the library names that the source scan watches |

## What each scan establishes

**Source scan.** Always runs. Any changed byte in the bound files fails. The scan blanks comments and literals and refuses every form its patterns cannot account for: import aliases, wildcard imports, qualified library names, string templates, raw strings, nested comments, backticks, non-ASCII code, and division by anything but an integer literal. Every name needs a reviewed row unless only the module declares it. A name that the module declares and a library also offers needs a row too, because the scan cannot tell which of the two a use means. The rows and the allowlist must name the same platform members.

**API levels.** With `--api-versions`, the gate compares every reviewed level with the SDK's own table, including inheritance and removals, and checks that the watched names cover that table.

**Compiled scan.** With `--classes` and `--runtime`. This scan decides R-06. The class output must be complete and unmixed: every declared type, no foreign file, version 61.0, one source file name per class. Method handles, method types and dynamic constants are refused. The gate follows inheritance through the module's classes and through the Kotlin library's, so a platform member needs its own allowlist entry whatever class it is called through. It prints each member used and each allowlisted member not used, then one SHA-256 over the reviewed files and the class bytes.

## Limits

- The source scan is lexical. It resolves neither types nor overloads. It does not show which member an operator such as `+`, `==` or `in` calls, nor a new use, in the same file, of a name that already has a row. The compiled scan covers these cases, because each ends as an exact reference in a class file.
- Inventory and allowlist predict compiler output. Nothing has been compiled. A `NOT_USED` line is a prediction that the compiler did not confirm, and a reviewer must explain or remove that entry.
- The seal identifies the bytes that were checked, not their age. The compilation must start from an empty output directory and leave its log.
- Root build scripts can also change compiler options. They lie outside this module, so the qualification protocol must bind them.
- The gate does not examine how the Kotlin library itself uses the platform, nor how a device implements `java.math`. API 24 behaviour needs a physical device.

## Origin of the lists

The levels come from `data/api-versions.xml` of the installed SDK platforms 36 and 35, which agree on every entry. The watched names come from that table, from JDK 17 and from the default-import packages of Kotlin library 2.1.0. The allowlist records the digests under `provenance`. The rows were written by hand against the source. The gate generates no list while it runs.

## Commands

Each run needs separate Director authorization. Run from the repository root. `-B` keeps Python from writing cache files into the source tree.

```powershell
python -B -m unittest discover -s math/engine-numeric/audit -p test_api24_gate.py
```

```powershell
python -B math/engine-numeric/audit/api24_gate.py --api-versions D:\Development\Android\Sdk\platforms\android-36\data\api-versions.xml
```

After an authorized compilation into an empty directory, with `$runtime` holding the path of the pinned `kotlin-stdlib-2.1.0.jar`:

```powershell
python -B math/engine-numeric/audit/api24_gate.py --classes math/engine-numeric/build/classes/kotlin/main --runtime $runtime --api-versions D:\Development\Android\Sdk\platforms\android-36\data\api-versions.xml
```

Never add an entry only to make the gate pass. A new entry needs its exact descriptor, its API level and a reviewed row. A reviewed source change updates its identity and its rows in the same commit.

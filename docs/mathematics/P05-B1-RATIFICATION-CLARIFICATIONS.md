# P05 B1 — ratified clarifications R-01–R-07

**Date:** 2026-12-25 Cairo. **Status:** ACCEPTED — BINDING FOR B1 DESIGN AND SOURCE IMPLEMENTATION (delegated engineering decision, 2026-12-25 Cairo).
**Source:** Claude Opus 5.6 non-author focused independent review and subsequent seven-clause wording provided by Director in chat. GPT-6.2, architecture author, recommends adopting all seven. The Director subsequently delegated this specific engineering decision to GPT-6.2. See [ratification and bounded source authority](../reports/CAL-P05-B1-ARCHITECTURE-RATIFICATION-AND-SOURCE-AUTHORIZATION.md). The original proposed wording remains preserved at 6e9f93feaac1e81c74cc6afc912e6c4e95adbcc4 / blob 99143d2be8ea24682108458fcbd505d6edba123e; no R-01–R-07 clause text changed.

Frozen original design b7a92e83c589c4f3108899e550e432ba2af5842a / 9cb5eac6dd6048c5dc75c6951abbb87bf1abd676, spec blob 2e82dfb281240409158b71e550511fbce941dc37. Frozen amendment 0.2.0 publication 5bf567cf62785b1d3331bbd4b80753f333d35f6c / e18ea46e8f09687dba3e5676296a766799ad1d69, amendment blob 84d0b362852531aef3a6c0dbf9d973ee10fe166b. Review launch ff4ab2d4bbaecdff2a98ed5b61c720762ab6ea74 / e1e10b984489ef6b60d2b57def725bd1088941b7. Line references below are to the frozen amendment. Preserve both original documents unchanged.

## Binding precedence sentence

Amendment 0.2.0 is ratified together with clauses R-01 to R-07. Where a clause differs from the amendment, the clause prevails. All other text is unchanged.

## R-01 — checking enclosed powers (L58)

An enclosed integer power is checked only by step certificates. The evaluator uses left-to-right binary exponentiation. It records one certificate for each squaring, each multiplication, and the final reciprocal when n is negative. The checker derives n and the step sequence from the raw source, then checks each step by exact comparison against the previous checked step. A multiplication step must enclose all four endpoint products. A squaring step must enclose the range of x² over its input interval, so a lower bound of zero is valid when that interval contains zero. The L58 option of an independently recomputed recurrence is withdrawn.

## R-02 — input that is both unsupported and malformed (L22, L33, L63)

Cancellation and resource limits keep their priority under L61–L62. Input is then classified in this order:

1. A malformed token anywhere is ERROR.
2. The structure is parsed with the L24–L31 grammar, widened for classification only. An unknown name or π is an atom. An unknown name followed by a parenthesised expression is a call. Adjacent terms are joined at the precedence of `*`. `%` and `!` are postfix operators, and `=` is an infix operator of lowest precedence. If this parse fails, the outcome is ERROR.
3. If the parse succeeds but used a widened form, the outcome is UNSUPPORTED.

The widened parse never produces a value. The reported span is the first offence, in raw order, within the winning class. An `e` directly after a mantissa starts an exponent. An `e` after a complete exponent starts a name, so `1e5e` is UNSUPPORTED.

## R-03 — square-root domain and zero (L14, L54)

The domain of sqrt is tested before the exactness mode. An exact negative operand, or an enclosure whose upper endpoint is negative, is UNDEFINED in both modes. `sqrt(-2)` under EXACT_ONLY is therefore UNDEFINED. The L54 decimal grid applies only to positive endpoints. The root of a zero endpoint is zero. An exact zero operand gives exact 0, and an enclosed operand stays enclosed.

## R-04 — refinement limits and unavailable checks (L44, L62)

If another pass is needed and the caller's lowered working-digit cap excludes the next scheduled precision, including the first, the outcome is RESOURCE_LIMIT. If the full schedule completes without reaching a limit, the outcome is INCONCLUSIVE. A new pass starts only because a domain, sign or rounding is unresolved. An unavailable check never starts one: it gives NOT_CHECKED under OPTIONAL and INCONCLUSIVE under REQUIRED. A size limit reached only by the verifier's own arithmetic counts as an unavailable check. Shared workspace and deadline breaches remain RESOURCE_LIMIT. An exact integer exponent with |n| > 1000 is RESOURCE_LIMIT.

## R-05 — component size limit (L48, L78)

Before allocation, a predicted magnitude is tested against the 32,768-bit temporary ceiling. The 8,192-bit component ceiling is tested on the actual bit lengths of the reduced numerator and denominator. For component size, this replaces the conservative predicted rejection allowed by L48. If no other limit is reached, `10^1000*10^1000*10^466` (8,192 bits) is accepted and `10^1000*10^1000*10^467` (8,196 bits) is RESOURCE_LIMIT.

## R-06 — Android API 24 gate (L69)

The API gate covers every reference to a Java or Android platform member, not only `java.math`. The source scan and the later compiled-reference scan compare each reference, including its exact parameter types, with a reviewed allowlist. Every entry must be available at API 24 or lower, and an unlisted reference fails the scan. `Math.floorDiv(long,int)` and `Math.multiplyExact(long,int)` are prohibited because they are API 31; the `(long,long)` forms are API 24. Kotlin's `/` operator on `BigDecimal` is prohibited because it silently rounds HALF_EVEN. Text-rendering and narrowing calls such as `toString`, `intValue` and `longValue` need their own entries, and narrowing requires a prior bounds check.

## R-07 — cost of interval division (L50)

Comparing two corner ratios with positive denominators costs three credits: two exact multiplications and one comparison. Choosing the minimum and maximum takes at most six comparisons, or 18 credits. The two directed quotients add two, so an interval division costs at most 20 credits, plus one for each negation performed to make a denominator positive.

## B1 launch considerations (source authority defined in separate decision)

Preserve the full amendment plus all seven clauses. Adopt the four additional vectors from the focused review section J as qualification targets, not observed results:
- 1/(0/sqrt(2)) under ALLOW_APPROXIMATE: UNDEFINED, singleton enclosed zero does not grant exact authority.
- (0/sqrt(2))^0 under ALLOW_APPROXIMATE: UNDEFINED.
- sqrt(-2) under EXACT_ONLY: UNDEFINED.
- sqrt(2)^1000 at p=100 under ALLOW_APPROXIMATE and REQUIRED: independently checked approximate success, subject to the binding hard limits; an actual limit or certificate mismatch must be reported rather than fabricated away.

Author recommends scientific contracts/types in :math:engine-numeric itself, leaving accepted :math:contracts unchanged; production dependency only on existing :math:contracts and existing Kotlin/JDK primitives, test-only :math:engine-exact comparison. The [separate bounded source authority](../reports/CAL-P05-B1-ARCHITECTURE-RATIFICATION-AND-SOURCE-AUTHORIZATION.md) authorizes new module files, settings registration and module build file; the additional lockfile remains gated on separately authorized local resolution. Do not generate or guess lockfile content without valid local resolution evidence; preserve existing six locks and 598 pins. No new external dependency. Source-only work on GitHub must explicitly mark local lock generation, compilation and qualification NOT RUN until separately authorized. API scan covers production references including generated bytecode after authorized compilation; JVM-only test/audit tooling is not shipped and has a separately documented boundary. The reviewer model's API-level assertions are to be verified against exact member descriptors in the actual implementation allowlist; this document is not device qualification.

No new architecture review is recommended by Opus. Ratification and bounded source authorization are recorded as distinct decisions in the linked authority document. No Gradle invocation, local dependency resolution, device action, or publication to main authorized. P04 full phase remains PARTIAL, P05 implementation NOT STARTED, D-45/B10 CONSUMED, P13/P14 mandatory, production NO-GO.

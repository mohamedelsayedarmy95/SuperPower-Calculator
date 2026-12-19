# ZERO COST POLICY

**Document ID:** GOV-ZERO-001  
**Mission of origin:** CAL-SOVEREIGN-REPOSITORY-AND-GOVERNANCE-02 (P01)  
**Status:** BINDING — Director order.  
**Companion policies:** `ENGINEERING_CONSTITUTION.md`, `CI_RESOURCE_GOVERNANCE.md`, `DEPENDENCY_AND_LICENSE_REGISTER.md` (`docs/dependencies/`), `RELEASE_GATES.md` (`docs/release/`).

---

## 1. Binding Principle

Zero additional developer expenditure is an architectural constraint, not a budgeting preference. Essential calculation, tutoring, graphing, physics, engineering, statistics, and notebook functionality must execute locally on supported Android devices. Any capability that depends on an unapproved paid service, metered runtime dependency, or cloud computation is deferred until a compliant local alternative is qualified and approved.

## 2. Prohibited Commitments

Without prior, explicit, written Director authorization for a specific bounded expense, no engineer or agent may introduce, enable, subscribe to, or depend on:

- Paid APIs or paid mathematical computation services.
- Paid AI inference, tutoring, OCR, handwriting, speech, or recognition services.
- Paid hosting, databases, backend compute, object storage, queues, or serverless services.
- Subscription-based or metered runtime SDKs, libraries, fonts, or data feeds.
- Cloud infrastructure creation or configuration (including free-tier trials that require billing data).
- Billing-profile activation, paid trials, or account upgrades.
- Unauthorized spending or financial commitments on behalf of the project or Director.
- Essential functionality that relies on limited free cloud APIs.
- Paid GitHub security products, account-wide billing changes, or other repository/account services at cost.

The existing local workstation, pre-installed toolchain, local test execution, and local files are the default resources. Shared GitHub Actions capacity is governed separately by `CI_RESOURCE_GOVERNANCE.md` and is not a substitute for local-first verification.

## 3. Local-First Requirement

- Android core computation and educational features run on-device. The core app does not request `INTERNET` permission.
- No telemetry, ads, analytics, crash-reporting SaaS, or account requirement may be added to sustain the product.
- A network-dependent optional feature is not approved by this policy; it would require a future Director mission, privacy/security review, cost review, and truthfulness qualification.
- Data needed by features (constants, units, fonts, exercises) must be bundled locally after provenance/license verification or generated deterministically on device.

## 4. Google Play and External Fees

- Google Play developer registration may be an unavoidable external expense if publication is pursued. It is **not authorized by this policy** and must be documented and approved separately before commitment.
- Closed testing itself must not be described as necessarily imposing a mandatory fee; actual requirements and charges are time-sensitive and must be verified from official sources when publication is planned.
- No amount is frozen in foundation documents. Any payment requires a recorded Director decision in the continuity document.

## 5. Qualification and Enforcement

Before a feature enters a proposed scope, the reviewer asks: Does it work fully offline and locally? Does it add any recurring cost, billing dependency, paid SDK, or metered API? If yes, it is rejected or deferred unless a separate authorized exception exists. Dependency approval follows `docs/dependencies/DEPENDENCY_AND_LICENSE_REGISTER.md`; release gates G1, G2, G6, and G11 enforce cost/license/privacy evidence.

## 6. Current Status

At P01 consolidation: zero spending, zero billing profiles, zero cloud resources, zero paid services, zero dependency installations. This is factual status, not a guarantee about future actors.

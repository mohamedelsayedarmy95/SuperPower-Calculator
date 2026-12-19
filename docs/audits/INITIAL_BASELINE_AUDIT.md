# INITIAL BASELINE AUDIT — PHASE A/B/C EVIDENCE

**Mission:** CAL-SOVEREIGN-FOUNDATION-01  
**Audit date:** 2026-12-19 (local time; harness timestamps in UTC `2026-12-19T11:32Z`)  
**Workspace:** `D:\Job\calculator` (canonical and sole workspace)  
**Auditor / executing agent:** DeepSeek (OpenCode) — primary implementation agent; this audit is self-executed evidence subject to independent review by GPT-6.2 (Architecture Authority) and Director acceptance.  
**Scope:** Read-only inspection of the four pre-existing files, local toolchain discovery, and safe non-destructive runtime checks. Original files were not modified.

---

## 1. Method and Constraints

- All inspection commands were read-only. No dependency was installed; no PATH/system environment was changed; no network access was required; no cloud resource was touched; no Git repository was initialized; no commit/push/publication was performed.
- Runtime logic checks executed the inspected `app.js` unmodified inside Node `vm` with minimal stub DOM/localStorage/timers. The harness file lives outside the workspace at `C:\Users\FskaLony\AppData\Local\Temp\opencode\calc_audit\harness.js` and is not a project deliverable.
- The Python script was executed with piped stdin and inspected via `ast.parse` (no `.pyc`/`__pycache__` created).
- No real browser, Android emulator, or device was used. Browser DOM/CSS/rendering and assistive-technology behavior are `NOT RUN`.
- References listed in the execution order were not fetched or inspected; statements about licenses/frameworks are marked `PENDING VERIFICATION` where applicable.

---

## 2. Verified Baseline Inventory (Pre-Artifact State)

Directory listing (`Get-ChildItem -Force` and recursive checks):

| File (absolute path) | Bytes | Lines | LastWriteTime (local) | SHA-256 |
|---|---:|---:|---|---|
| `D:\Job\calculator\app.js` | 28,144 | 974 | 12/19/2026 1:12:20 PM | `7A548B87CB77E70BB617AADB79E04D46CE479BF02EB06079E808F8885E332D8D` |
| `D:\Job\calculator\index.html` | 16,508 | 235 | 12/19/2026 1:05:45 PM | `CF207967EF0B3BD2C47F5EE02C0038274977EA196D5D5A7D045B3007BE24279C` |
| `D:\Job\calculator\styles.css` | 35,605 | 1,355 | 12/19/2026 1:09:55 PM | `29F288F215EE2D484712F608A24C20C69D9E47CFBA60869562B3E00E12FCEBFA` |
| `D:\Job\calculator\Untitled-1.py` | 448 | 19 | 12/19/2026 1:00:32 PM | `16C6F8075E9B6F426778F2BC912BDB96267826912E10E0D985739F22914A6804` |

- File count (before docs): **4**; directory count: **0**; hidden files/directories: **none**; alternate data streams on files: **none**.
- Reported baseline sizes in the execution order (`28,144`, `16,508`, `35,605`, `448` bytes) matched actual bytes exactly. SHA-256 values were computed from actual content.
- No `package.json`, lockfile, `pom.xml`, Gradle files, `manifest.json`, `sw.js`, tests, `README`, license file, or config files existed.

### 2.1 Git State

| Check | Command | Observed |
|---|---|---|
| Inside work tree | `git rev-parse --is-inside-work-tree` | fatal: not a git repository (or any parent directories) |
| Status/branch | `git status --porcelain=v1 -b` | fatal: not a git repository |
| HEAD | `git rev-parse HEAD` | fatal: not a git repository |
| Remotes | `git remote -v` | fatal: not a git repository |
| Branches | `git branch -avv` | fatal: not a git repository |

**Conclusion:** Git state = `NOT INITIALIZED`; not inside a parent Git repository; no branch, HEAD, remote, or working-tree tracked status exists.

---

## 3. Toolchain and Environment Discovery (No Installation/Change)

| Tool | Availability / path | Version / finding |
|---|---|---|
| Git | `C:\Program Files\Git\cmd\git.exe` | `git version 2.54.0.windows.1` |
| Java (runtime) | `C:\Program Files\Eclipse Adoptium\jdk-17.0.18.8-hotspot\bin\java.exe` | OpenJDK 17.0.18 (Temurin), build 17.0.18+8 (2026-01-20), 64-bit Server VM |
| javac | same JDK `bin` | 17.0.18 |
| Gradle | `gradle` NOT on PATH; `gradlew` not present | Cached wrapper distribution exists: `C:\Users\FskaLony\.gradle\wrapper\dists\gradle-9.4.1-bin\...\gradle-9.4.1\bin\gradle.bat`; not executed |
| Android Studio | `studio64` not on PATH | Installed at `C:\Program Files\Android\Android Studio`; product-info: version `2025.3.4`, build `AI-253.32098.37.2534.15336583` |
| Android SDK | `ANDROID_HOME = D:\Development\Android\Sdk`; `ANDROID_SDK_ROOT = <unset>` | Path exists; SDK dirs include `platforms`, `build-tools`, `platform-tools`, `cmdline-tools`, `emulator`(dir), `ndk`, `cmake`, `licenses`, `sources`, `extras` |
| Platforms | SDK listing | `android-35`, `android-36`, `android-36.1`, `android-37.0` (android-37.0 source.properties: Platform.Version=17, Pkg.Revision=2, API level 37.0, extension 22) |
| Build-tools | SDK listing | `34.0.0`, `35.0.0`, `36.0.0`, `36.1.0`, `37.0.0` |
| ADB | NOT on PATH; present at `D:\Development\Android\Sdk\platform-tools\adb.exe` | Android Debug Bridge 1.0.41, Version 37.0.1-15733141 |
| sdkmanager | NOT on PATH; present at `...\cmdline-tools\latest\bin\sdkmanager.bat` | cmdline-tools Pkg.Revision=23.0 |
| Emulator | `emulator.exe` absent at `D:\Development\Android\Sdk\emulator\emulator.exe` (directory exists) | Emulator binary not available; emulator tests NOT RUN |
| kotlinc | NOT on PATH | Standalone Kotlin compiler not found on PATH |
| Node.js | `C:\Program Files\nodejs\node.exe` | v24.15.0 |
| npm / npx | `npm.ps1` / `npx.ps1` | npm 11.12.1 |
| Python | `C:\Python315\python.exe` | Python 3.15.2; `py` launcher 3.15.2; `python3` resolves to WindowsApps alias |
| pip | `C:\Python315\Scripts\pip.exe` | present (no packages installed; pip not used) |
| GitHub CLI | `C:\Program Files\GitHub CLI\gh.exe` | installed; not used for auth/creation/publication |
| VS Code | `C:\Users\FskaLony\AppData\Local\Programs\Microsoft VS Code\bin\code.cmd` | present; not used |
| Environment | `JAVA_HOME` set to JDK 17 path; `GRADLE_HOME`/`KOTLIN_HOME` unset | No environment modified |

No tool was installed, upgraded, or configured. The Android build toolchain is partially present but unverified for building a future project (Gradle not on PATH, emulator absent, AGP/Kotlin compatibility not tested).

---

## 4. Phase B — Existing Source Audit

### 4.1 `app.js` (28,144 bytes, 974 lines) — Calcura calculator logic

**Architecture:** Single global mutable `State` object (`lines 10-33`) holding `currentInput` as a **string** (displayed text mixed with numeric value), `previousInput`, `expression`, `operator`, `waitingForOperand`, `angleMode`, `memory`, `history`, `theme`, UI flags. `Elements` cached by ID. Functions directly mutate state and re-render DOM. No modules, no parser, no AST, no tests in workspace.

**Feature mechanics:**
- **Input:** `inputNumber(num)` (`363-376`) appends digit strings; replaces on `waitingForOperand`; prevents duplicate decimals; no length limit. `backspace` (`436-445`) trims string; `clearEntry` (`447-451`); `clearAll` (`453-462`) resets calculation state only (not history/theme/memory).
- **Operators:** `OPERATOR_ACTIONS` (`54-61`) add/subtract/multiply/divide/power/modulo. `setOperator` (`378-393`): computes chained op if operator exists and not waiting; stores **formatted display string** of current input as `previousInput`; sets `State.expression` using `formatNumber(inputValue)` computed before calculation. `calculate` (`395-434`): requires `operator` and `!waitingForOperand`; parses `previousInput` and `currentInput` with `parseFloat`; executes action; rejects `!isFinite`/`NaN`; stores result as `formatNumber(result)` **formatted string** in `currentInput`; sets `waitingForOperand=true`. Division by zero throws `Error('Division by zero')` via `throwError` inside `OPERATOR_ACTIONS.divide` (`58`), caught in `calculate` and replaced by generic toast `'Calculation error'` (`410-416`); error auto-clears entire state after 1.5 s (`415`).
- **Scientific functions:** `SCIENTIFIC_FUNCTIONS` (`63-82`): sin/cos/tan (degree-converted via `toRadians`), asin/acos/atan (via `toDegrees`), log10, ln, sqrt, pow (unused), factorial, percent (`x/100`), reciprocal, square, cube, `10^x`, pi, e. `handleScientificFunction` (`326-361`): pi/e set `currentInput = String(Math.PI/E)` and `waitingForOperand=true`; `pow` sets operator `power`; factorial branch skips NaN/finite check and records history even for invalid values; other functions check NaN/Infinity, show `Math error`, set `currentInput='Error'`, schedule `clearAll` in 1.5 s; successful results stored as formatted strings and `waitingForOperand=true` (this flag breaks `=` and chaining for pending binary operations).
- **Memory:** `memoryClear/Recall/Add/Subtract` (`468-503`); persisted in localStorage; `memoryAdd` uses `parseFloat(currentInput) || 0`; `updateMemoryIndicator` only called by memory actions, not on startup after `loadPersistedState`.
- **History:** `addToHistory` (`509-523`) unshifts `{id: Date.now()+Math.random(), expression, result: formatNumber(result), timestamp}`; caps 100. `renderHistory` (`525-548`) builds HTML via `innerHTML`, escapes expression with `escapeHtml` (`div.textContent` → `div.innerHTML`), does **not** escape `entry.result` or `entry.id` (harness T15). Adds click/keydown listeners each render. `useHistoryResult` (`550-559`) loads stored formatted result string into `currentInput`. `clearHistory` (`561-567`) sets empty and persists. `updateHistoryBadge` (`569-577`).
- **UI:** theme toggle (`181-191`, `applyTheme`) sets `data-theme` attribute; persisted theme. History panel toggle/FAB (`579-596`); shortcuts `<dialog>` (`602-615`); toasts (`812-833`) with `role=alert`, `aria-live=polite`, auto-remove on timer + `animationend`; status text with 2 s reset (`867-875`); particles creation (`881-896`: 15/30 divs based on width, random positions/animations); IntersectionObserver toggling body class (`902-912`); `announceReady` (`918-933`) creates hidden live region and announces after 1 s; global error/unhandledrejection listeners (`939-947`) show toast + console error.
- **Keyboard:** `KEYBOARD_MAP` (`84-104`); `handleKeyboard` (`621-647`) routes mapped keys to `handleAction` (or panel toggles), animating key element via `findKeyElement`. Digit values mapped to `'0'..'9'` are passed to `handleAction`, which has no digit cases (broken). `(`/`)` similarly unknown; `^` maps to `'pow'` which `handleAction` does not handle (it uses `'power'`); `'.'` absent from map; `'00'` impossible as a single `event.key`. `findKeyElement` (`649-676`) queries `[data-action=...]`/`[data-func=...]`.
- **Clipboard:** `copyResult`/`copyExpression`/`copyToClipboard` (`779-806`) use async Clipboard API with deprecated `execCommand('copy')` fallback; `copyResult` no-ops silently for `'0'` and `'Error'`.
- **Formatting:** `formatNumber` (`750-767`): returns `'Error'` for null/undefined/NaN; `'∞'`/`'-∞'` for infinite; scientific notation `toExponential(6)` trimmed for `abs>=1e10` or nonzero `<1e-6`; `Math.round(num*1e12)/1e12`; `new Intl.NumberFormat(undefined,{maximumFractionDigits:10,useGrouping:true})`. Harness T13 examples: `-0 → "-0"`, `1234567890.123456 → "1,234,567,890.123456"`, `1/3 → "0.3333333333"`, `1e10 → "1e+10"`, `1e-7 → "1e-7"`.
- **PWA:** registers `/sw.js` on load (`953-959`) with empty catch; file absent.
- **Test export:** `module.exports` block (`965-974`) unreachable in Node without document because top-level `document.addEventListener` (`110`) references `document` (actual require test produced `ReferenceError: document is not defined`).
- **Dead/unused:** `asin/acos/atan` unreachable (no controls/keys); `SCIENTIFIC_FUNCTIONS.pow` unused; `OPERATORS.power` & `.modulo` unused; `KEYBOARD_MAP['00']` unreachable; `State.isAnimating` unused; `isNaN`/`isFinite` globals.

**Security scan of all source files:** no `eval`, `new Function`, string timers, `document.write`, `exec`, `child_process`, `subprocess`, `os.system` matches (`NO_DYNAMIC_EXEC_PATTERNS`). Credential-pattern regex returned only two matches, both Google Fonts URLs (`wght@300`) due to `@` in the font axis syntax; manual full-file review found no secrets. Only runtime network references are the Google Fonts URLs; `app.js` itself has no `fetch`/XHR/WebSocket/import/require/external HTTP calls.

### 4.2 `index.html` (16,508 bytes, 235 lines)

- Static single-page markup: ambient background orbs/grid/noise, particles container, calculator card with header logo SVG, status dot, theme toggle `<div id="themeToggle" aria-label="Toggle theme">` (non-button, not focusable), display (`expressionDisplay`, `resultDisplay` default `0`, memory indicator hidden, angle-mode static span `DEG`, status `Ready`), function bar with 12 buttons (`sin cos tan log ln sqrt pow factorial pi e percent backspace`), keypad grid with 40 buttons (4 memory, AC, CE, backspace, divide; trig/scientific; digits 0–9, `00`, `.`, equals; operator buttons; reciprocal, square, cube, 10^x), history aside with clear button and empty state, FAB history button (no initial `aria-expanded`), toast container, shortcuts hint, shortcuts modal `<dialog>` listing 23 shortcut items (including false claims for `0-9`, `(`, `)`, `^`), script tag `app.js` at end.
- `<html lang="en">`, viewport meta, title `Calcura | Premium Calculator`.
- External resources: `preconnect` to `https://fonts.googleapis.com` and `https://fonts.gstatic.com` (crossorigin), stylesheet link to Google Fonts CSS (Space Grotesk, JetBrains Mono) at lines 7–9, local `styles.css` line 10, local `app.js` line 233. No CSP meta tag, no manifest link, no favicon, no inline `<script>`.
- No `<img>`/foreign remote images; logos are inline SVG.
- Accessibility: several `title`s, `aria-label`s; display divs have aria-label but no live region role; `dialog` lacks `aria-labelledby`; buttons contain two spans (symbol + hint) making accessible names verbose on desktop (hints hidden via CSS at ≤640px but remain in accessible name depending on display:none behavior).

### 4.3 `styles.css` (35,605 bytes, 1,355 lines)

- Line 5: `@import url('https://fonts.googleapis.com/...')` **duplicate** of HTML font request.
- Light theme CSS variables (`:root`, lines 8–68) and dark theme under `[data-theme="dark"]` (lines 71–103) — colors, accents, shadows, radii, transitions, font stacks (`Space Grotesk`, `JetBrains Mono`, system fallbacks).
- Extensive decorative styling: ambient orbs/grid/noise (data-URI SVG turbulence), particles, glassmorphism, glare sweeps, breathing logo, pulse ring; many infinite animations (`orb-float`, `grid-drift`, `noise-shift`, `particle-rise`, `breathe`, `pulse-ring`, `glare-sweep`, `memory-pulse`, `toast-pulse` etc.); key/fab/toast/modal transitions using bounce/elastic cubic-beziers.
- Keypad grid layout, responsive breakpoints `max-width: 640px` and `max-width: 480px` (mobile full-viewport card, compact keys, hidden key hints, bottom-sheet history), high-contrast `prefers-contrast: high`, `prefers-reduced-motion: reduce` (sets animation/transition durations to 0.01 ms, iteration 1), print media hides decorative elements.
- Focus-visible styles exist for `.func-btn`, `.key`, `.fab-history`, likely `.key-memory` etc.; theme toggle unfocusable.
- No local font files, no `@font-face`, no other `url(http...)` besides Google import; data URI used for noise texture; no external images. No CSS comments/metadata indicating authorship/license.
- Visual rendering, contrast ratios, responsiveness, animation behavior: **NOT RUN** (no browser).

### 4.4 `Untitled-1.py` (448 bytes, 19 lines)

- Prompts `float(input(...))` twice, then operator string; supports `+ - * /`; division by zero returns string `"Error: Division by zero"`; unknown op returns `"Invalid operation"`; prints `Result: {result}`.
- No functions, no validation of non-numeric input (raises ValueError traceback), no loops/retry, no scientific features, no relation to web app.
- Syntax `ast.parse` OK. Piped runtime cases (actual; each line is one stdin entry "first number", "second number", "operator"):
  - `2`, `3`, `+` → exit 0, `Result: 5.0`
  - `1`, `0`, `/` → exit 0, `Result: Error: Division by zero`
  - `2`, `3`, `^` → exit 0, `Result: Invalid operation`
  - `7`, `2`, `*` → exit 0, `Result: 14.0`
  - `abc`, `3`, `+` → process exit code 1, traceback `ValueError: could not convert string to float: 'abc'` at line 1.
- Binary float arithmetic only; negative numbers accepted by `float()` at prompts; no unit tests or docs.

---

## 5. Phase C — Behavioral Test Evidence (Node VM Harness + Python)

**Harness method:** `harness.js` (temp) reads `D:\Job\calculator\app.js` (unmodified), executes in `vm.createContext` with stubs for `document` (minimal element stubs), `window`, `localStorage` (Map), timers (captured, not auto-run), `navigator={}` (so no serviceWorker registration), `Intl`/standard built-ins. After load it populates `Elements` stubs and simulates UI action handlers (`inputNumber`, `handleAction`, `handleScientificFunction`, `handleKeyboard`, `renderHistory`, `loadPersistedState`, etc.) exactly as buttons would invoke them. It does not evaluate CSS/DOM layout/browser APIs.

**Command:** `node "C:\Users\FskaLony\AppData\Local\Temp\opencode\calc_audit\harness.js" > results.json` → exit 0; stderr empty; 34 test groups output.

### 5.1 Selected actual harness results (verbatim values)

| Test | Operation | Expected (independent) | Observed | Verdict |
|---|---|---|---|---|
| T1 | `2 + 3 =` | `5` | `5` | PASS |
| T2 | `1000 × 1000 + 1 =` | `1000001` | `2` | FAIL |
| T2b | `1000 × 1000 =` | `1000000` (display may group) | `1,000,000` | PASS display; root cause of C-01 |
| T3 | `2 ÷ 3 =` then `× 3 =` | `2` | first `0.6666666667`, final `2.0000000001` | FAIL |
| T4 | `2 + 5 sin =` | ≈`2.0871557427` | after sin `currentInput=0.0871557427, operator=add, waiting=true, expression="2 + "`; after `=` still `0.0871557427` | FAIL |
| T5 | `2 + π =` | `5.1415926536` (or exact/symbolic) | `3.141592653589793`; `=` ignored | FAIL |
| T5b | `2 + π + 3 =` | `8.1415926536` | `6.1415926536` (left operand 2 lost) | FAIL |
| T6 | DEG `sin 30°`, `cos 90°`, `tan 90°` | `0.5`, `0`, undefined | `0.5`, `6.123234e-17`, `1.633124e+16` | PASS/FAIL/FAIL |
| T7 | `0.1 + 0.2 =` | exact `0.3` | `0.3` (binary double masked by display rounding) | PASS display only |
| T8 | `1 ÷ 0 =` | structured division-by-zero error | currentInput `Error`, 1 toast, no crash | PARTIAL |
| T9 | `5.5!`; `171!`; `170!` | invalid; invalid; finite | `Error` + history `[{expression:"5.5!", result:"Error"}]`; `Error` + history; `170!` → `7.257416e+306` | FAIL invalid handling / PARTIAL valid |
| T10 | Keyboard `^`, `(`, `)`, `+`, `5` | power/parens/digit entry | `console.warn Unknown action: pow/`(`/`)`; `+` sets add; `5` leaves input `0` and warns | FAIL |
| T11 | `200 + 10 % =` | specified percent semantics (e.g. 220) | after `%`: `currentInput=0.1, waiting=true, operator=add`; after `=`: `0.1` | FAIL compound |
| T12 | `50 %` | `0.5` | `0.5` | PASS |
| T13 | `formatNumber` probes | — | `a:1,234,567,890.123456, b:1e+10, c:1e-7, d:-0, e:0.3, f:0.3333333333, g:1,234.5678901235, h:999,999,999.999999, i:0.000001` | Finding (precision/format) |
| T14 | Persist memory 42, reload, add | indicator visible after load | memory loaded `42`, indicator still hidden (`true`); only after `memoryAdd` hidden=false text `M: 42` | FAIL |
| T15 | History result `<img src=x onerror=alert(1)>` rendered | escaped text | raw `<img ...>` inside `.history-result`, `aria-label`, `data` context; expression escaped as `&lt;b&gt;...` | FAIL security |
| T16 | Stored state `{memory:"100", history:"not-an-array"}` | safe validation | load no error; memory type `string`; `addToHistory` throws `TypeError: State.history.unshift is not a function` | FAIL |
| T17 | After `1/0=` press `+` | reject until valid input | state `currentInput=Error, previousInput=Error, operator=add, expression="Error + "` | FAIL |
| T18 | Keyboard `-` at start | unary negative? (shortcut advertised "Subtract") | operator `subtract`, expression `0 − ` | Finding (no negative entry) |
| T19 | Enter 200 digits `9` | bounded/validated | `currentInputLength=200` accepted, no cap | Finding M-08 |
| T22 | `5 − 8 =` then `× 2 =` | `-3`, `-6` | `-3`, `-6` | PASS |
| T24 | DEG `sin 180°` | `0` | `1.224647e-16` | FAIL |
| T25 | `1/x` on 0 | domain error | `Error`, history empty | PARTIAL |
| T26 | `log(-1)`, `ln(0)`, `sqrt(-1)` | domain errors | `Error` each | PARTIAL |
| T27 | Recall history `"1,000,000"` then `+ 1 =` | `1000001` | `2` | FAIL |
| T28 | `2 pow 3 =` | `8` | `8` | PASS |
| T29 | `2 + 3 + 4 =` | `9`; mid expression should show accumulator | result `9`; midExpression `"3 + "`, midPreviousInput `"5"` | PARTIAL |
| T30 | `1000 × 1000` then `+` | expression `1,000,000 + ` | expression `"1,000 + "`, previousInput `"1,000,000"`, currentInput `"1,000,000"` | FAIL |
| T31 | `2 10x`; `4 1/x`; `12 x2`; `2 x3`; `9 sqrt` | `100`, `0.25`, `144`, `8`, `3` | same | PASS |
| T32 | 120 history additions | cap 100, newest kept | length 100, newest `x119`, oldest `x20` | PASS |
| T33 | `9999 + 1 =` then `+ 1 =` | `10001` | first `10,000`, second `11` | FAIL |
| T34 | Keyboard `2`,`*`,`3`,`=`,`s`,`p`,`.` | digits enter | `2`,`3`,`.` inert (warn); `*` sets multiply; `p` loads π; `s` inert on 0 | FAIL |

### 5.2 Python script tests

| Case | Input (lines) | Exit | Observed | Verdict |
|---|---|---|---|---|
| PY-T1 | `2`, `3`, `+` | 0 | `Result: 5.0` | PASS |
| PY-T2 | `1`, `0`, `/` | 0 | `Result: Error: Division by zero` | PASS |
| PY-T3 | `2`, `3`, `^` | 0 | `Result: Invalid operation` | PASS |
| PY-T4 | `7`, `2`, `*` | 0 | `Result: 14.0` | PASS |
| PY-T5 | `abc`, `3`, `+` | 1 | Traceback `ValueError: could not convert string to float: 'abc'` | FAIL robustness |

### 5.3 Other runtime checks

- `node --check app.js` → exit 0 (syntax valid).
- `python -c "import ast; ast.parse(open(...).read())"` → OK.
- `node -e "require('D:/Job/calculator/app.js')"` → `ReferenceError: document is not defined` (test export broken).
- `adb version` (full path, read-only) → 1.0.41 / 37.0.1-15733141. No `adb devices` run; no daemon started intentionally.
- No browser/DOM/CSS/clipboard/font/service-worker execution; no emulator/device tests; no Gradle/Android build; no fuzzing.

---

## 6. Findings Register

Severity: **Critical** = wrong mathematical results/core state corruption in ordinary use; **High** = security-relevant unsafe sink, major advertised functionality broken, or systematic mathematical inaccuracy in core scientific functions; **Medium** = significant reliability/a11y/privacy/process defect with workaround or limited scope; **Low** = minor UX/code/documentation issue.

### Critical

| ID | Finding | Location | Evidence | Impact / Recommendation |
|---|---|---|---|---|
| C-01 | **Formatted display strings are stored as numeric state and re-parsed with `parseFloat`.** Locale grouping commas truncate parse to leading digits; display rounding to ≤10 fraction digits feeds back into later calculations. Results: `1000×1000+1=2`; `9999+1+1=11`; `2÷3×3=2.0000000001`; history/memory recall reproduces errors. | `app.js:355, 379, 384-390, 398-399, 424, 476, 550-554, 750-767` | T2, T3, T13, T27, T30, T33 | Core correctness failure. Never store formatted text as value; use typed values + pure formatter. Replace in P03/P04. |
| C-02 | **Pending binary operation lost or ignored when unary function/constant completes second operand.** Unary/constant handlers set `waitingForOperand=true`; `calculate()` returns early if waiting, and `setOperator()` skips pending calculation; next operator overwrites `previousInput`. Results: `2+5 sin =` does nothing; `2+π =` does nothing; `2+π+3 = 6.1415926536` instead of `8.1415926536`; `200+10% = 0.1`. | `app.js:326-361 (356), 378-393 (381), 395-396, 329-331` | T4, T5, T5b, T11 | Core expression-state failure. Replace state machine with expression/AST or rigorously specified operand accumulator (no boolean flag conflation). |

### High

| ID | Finding | Location | Evidence | Impact / Recommendation |
|---|---|---|---|---|
| H-01 | **Advertised keyboard shortcuts are non-functional.** Digits `0-9` and `.` don't enter numbers; `^` logs `Unknown action: pow`; `(` `)` log `Unknown action`; shortcuts modal lists all as working. Only letters/operators partly work. | `app.js:84-104, 269-324, 621-647`; `index.html:203-228` | T10, T18, T34 | Violates zero-fake-features and blocks keyboard-only use. Remove false claims/implement tested mapping in native P04. |
| H-02 | **Stored DOM XSS sink via unescaped history result + unvalidated localStorage.** `renderHistory` interpolates `entry.result` (and `entry.id`) raw into `innerHTML`/`aria-label`; expression alone is escaped. Corrupt/tampered `calcura-state` history becomes executable markup on render. | `app.js:148-161, 525-548` | T15, T16 | Unsafe sink; must not port. Native Compose text rendering + validated storage eliminates; if web ever published, escape all fields (`textContent`) and/or build DOM nodes, add CSP. |
| H-03 | **Trigonometric special values mathematically misleading.** DEG `tan(90°)` returns finite `1.633124e+16` (should be undefined/singularity), `cos 90°` → `6.123234e-17` (should be 0), `sin 180°` → `1.224647e-16` (should be 0) with no approximation label or tolerance. | `app.js:64-66, 839-845` | T6, T24 | Scientific inaccuracy; implement exact/special-angle handling or explicitly labeled approximation + singularity detection in P04/P05. |
| H-04 | **Compound percent behavior broken/ambiguous.** Percent is only unary `/100`; applying % after binary operator leaves pending operator uncomputed; result `200+10% =` → `0.1`; no additive percentage semantics documented. | `app.js:75, 353-357` | T11, T12 | Define semantics + state handling in P04; test both unary and contextual use. |
| H-05 | **No expression parser, parentheses, operator precedence, or grouping engine exists** despite scientific-calculator positioning and shortcut help claiming parentheses. All evaluation is immediate left-to-right with a single pending operator. | `app.js` entire calc core; `index.html:214-215` | SRC, T10 | Architecture gap; implement bounded parser/AST per ENGINE_CONTRACT in P03; do not advertise grouping before supported. |

### Medium

| ID | Finding | Location | Evidence | Impact / Recommendation |
|---|---|---|---|---|
| M-01 | **Factorial branch omits NaN/finite validation**; invalid factorials (`5.5!`, `171!`) show `Error` without toast/auto-clear and are written to history as `Error` entries. Valid `170!` shown as raw double `7.257416e+306` as if exact. | `app.js:339-343, 855-861` | T9, T9b, T9c | Add domain validation + exact/approx labeling; never pollute history with Error rows. |
| M-02 | **Error state can be used as operand and recovery is destructive.** `"Error"` parsed as NaN; operator sets `Error + `; timers call `clearAll` after 1.5 s, potentially erasing new user entry; error messages generic ("Calculation error") and swallowed detail. | `app.js:346-350, 404-417, 453-462` | T8, T17, T25, T26 | Structured error result + non-destructive recovery; typed guard against operating on errors. |
| M-03 | **Persisted state lacks schema/type validation.** Stored `{memory:"100", history:"not-an-array"}` loads silently; later `addToHistory` throws TypeError; theme/angle arbitrary; storage failure only console.warn. | `app.js:148-175` | T16 | Versioned validated native persistence; reject corrupt records safely. |
| M-04 | **Memory indicator not restored on load; memory recall uses formatted strings.** Persisted memory 42 loads but `M:` indicator remains hidden until next memory action. | `app.js:112-121, 148-161, 468-503` | T14, T27 | Initialize indicator after load; store values not formatted strings. |
| M-05 | **Runtime external network dependency on Google Fonts (duplicated)**; no CSP/SRI; privacy leak/offline degradation. | `index.html:7-10`, `styles.css:5` | SRC, V-08 false-positive URL matches | Bundle verified local fonts/system fonts on Android; no runtime network for core. |
| M-06 | **Precision/format policy unsound:** binary double only; `Math.round(num*1e12)` unsafe at large magnitudes; display capped at 10 fraction digits with no approximation marker; `-0` shown; no significant figures/uncertainty. | `app.js:750-767` | T13, T3 | Implement exact/approximate value kinds + precision metadata; formatting never mutates state. |
| M-07 | **Accessibility defects:** theme toggle is non-focusable `div`; FAB lacks initial `aria-expanded`; results not announced via live region; dialog lacks labelledby/focus return/Escape state sync; history hidden-state focus management unverified; keyboard operation broken (H-01); context menu blocked; TalkBack/browser tests NOT RUN. | `index.html:60-68, 80, 174-180, 191-230`; `app.js:602-615, 918-933`; CSS | SRC; H-01 | Rebuild in Compose with semantics/TalkBack acceptance in P04/P13. |
| M-08 | **No input length/complexity/resource guard.** Accepted 200-digit input; no limits for future parser/engine; single-thread DOM blocking; silent timers reset state. | `app.js:363-376, 350, 415` | T19 | Mandatory budgets/cancellation per ADR-0009/ENGINE_CONTRACT before advanced computation. |
| M-09 | **Service worker placeholder:** registers missing `/sw.js` with empty catch; root-absolute path; no manifest/icons; offline caching absent. | `app.js:949-959` | SRC; file inventory | Remove placeholder or implement under an approved web mission; Android offline is native. |
| M-10 | **No tests and broken Node test export.** `module.exports` present but `require()` fails on top-level DOM access (`ReferenceError: document is not defined`); no `package.json`, lockfile, or test suite. | `app.js:110, 961-974` | Actual require test | Native project must start with pure-JVM tests and CI-ready verification commands per quality standard. |
| M-11 | **i18n/RTL unsupported; locale-dependent formatting hazard.** English hardcoded, `lang="en"`, no `dir`/RTL CSS; `Intl.NumberFormat` locale-specific output is re-parsed by locale-independent `parseFloat` (non-en locales can yield wrong values/NaN). | `index.html:2` & strings; `app.js:750-767, 398-399`; CSS | SRC; T13 | Explicit locale-aware input parsing/output formatting separated from value; Arabic/RTL design in P04/P13. |

### Low

| ID | Finding | Location | Evidence | Impact / Recommendation |
|---|---|---|---|---|
| L-01 | Chained expression display shows wrong left operand (`2+3+` shows `3 + ` even though accumulator is 5; `1000×1000+` shows `1,000 + `). | `app.js:384-390` | T29, T30 | Fix with typed accumulator/expression model. |
| L-02 | Duplicate Google Font loading (HTML link + CSS `@import`); inline styles in JS/templates complicate strict CSP; context menu disabled globally on calculator card. | `index.html:7-9`, `styles.css:5`; `app.js:231, 532, 888-893, 925` | SRC | Clean up in native design; avoid CSP-hostile patterns if web kept. |
| L-03 | History metadata edge cases: float IDs from `Date.now()+Math.random()`; `persistState` uses `slice(-100)` which keeps oldest 100 if >100 records loaded; `clearHistory` leaves panel open; history records Error rows. | `app.js:510-512, 169, 561-567` | T9, T32 | Use stable IDs (UUID/sequence), validated caps, no error records. |
| L-04 | Clipboard fallback uses deprecated `execCommand`; `copyResult` silently ignores `0` and `Error`; no failure feedback if clipboard denied. | `app.js:779-806` | SRC | Native clipboard API with explicit feedback and canonical/display options. |
| L-05 | Theme applied only after DOMContentLoaded (possible flash of wrong theme); no system theme preference follow; no AMOLED mode; toggle not keyboard accessible. | `app.js:112-121, 181-191` | SRC | Native theme handling with persisted/system option. |
| L-06 | Python script crashes on non-numeric input (uncaught ValueError, exit 1); no input validation or tests. | `Untitled-1.py:1-2` | PY-T5 | Preserve as legacy artifact; not part of product; optionally wrap/validate only under separate approval. |
| L-07 | Continuous decorative CSS animations (orbs/grid/noise/particles/glare) may affect battery/performance on low-end devices; reduced-motion CSS exists but timing/animationend toast removal interactions untested. | `styles.css` animations; `app.js:812-833` | SRC; browser NOT RUN | Native design should be restrained and benchmarked; no decorative compromise of clarity/perf. |
| L-08 | Marketing/claims mismatch: title "Calcura | Premium Calculator", subtitle "Precision Engine", comments "Advanced scientific calculator with premium UX/UI" while verified precision/accuracy defects exist. | `index.html:6, 52-54`; `app.js:1-4` | Overall audit | Do not carry unsubstantiated precision/premium claims; ADR-0015. |

### Positive Assurance Items

| ID | Observation | Evidence |
|---|---|---|
| P-01 | No `eval`/`new Function`/dynamic code execution of input. | STATIC-T1, full read (F-031) |
| P-02 | No secrets/credentials found in inspected files. | Full read + credential pattern scan (only Google Fonts URL false positives) |
| P-03 | No third-party JS, analytics, trackers, fetch/XHR/WebSocket in `app.js`. | grep + full read |
| P-04 | Functional UI concept inventory is coherent and useful as design input (key layout, history, light/dark tokens, reduced-motion/high-contrast CSS intent). | Visual source review; runtime rendering NOT RUN |
| P-05 | Static app requires no backend/account; Python script uses standard library only. | File inspection |

---

## 7. Reusable Assets, Disposition, and Migration Inputs

- **Reusable as intent/reference only (after redesign):** visual palette/dual-theme token structure; layout grouping (display, function bar, keypad grid, memory row, history drawer/FAB, status/toast); shortcut discoverability concept; responsive breakpoint ideas; reduced-motion/high-contrast/print accommodations.
- **Do not port:** mutable global state; numeric/string conflation; `parseFloat` on formatted values; `innerHTML` history rendering; localStorage schema; timer-based destructive recovery; keyboard map mismatch; missing-SW placeholder; external network font loading; false shortcut advertising; UI labels claiming unverified precision.
- **Legacy artifacts preserved untouched:** all four files remain in `D:\Job\calculator` root for now. Archiving into `legacy/` requires a separate approved P01/P02 action inside a Git baseline; not executed here.
- **Android target direction:** see `docs/architecture/MASTER_ARCHITECTURE.md` and ADR register.

---

## 8. Evidence Limitations

1. Runtime behavior tests used a Node `vm` stub, not a real browser: DOM mutation APIs, `<dialog>`, CSS, layout, fonts, clipboard permissions, and browser console behavior were not exercised.
2. No fuzzing, penetration testing, or accessibility tooling was run; no dependencies existed to scan.
3. Python tests were limited to five piped cases; no interactive terminal TTY behavior differences were tested.
4. Credential scan is pattern-based plus manual read; no guarantee against hidden encoded data was possible or needed for 4 small plaintext files.
5. Android toolchain versions were inventoried but no build/AGP/Kotlin test was run because no project exists and installing/configuring tools was prohibited.
6. All external framework/standard documents (Android, OWASP, NIST, BIPM, SymPy, Google Play) are references proposed for future verification; none were inspected in this mission.

---

## 9. References (Not Inspected in This Mission)

As listed in the execution order: Android Architecture (`developer.android.com/topic/architecture`), Android Modularization (`developer.android.com/topic/modularization`), OWASP MASVS (`mas.owasp.org/MASVS/`), OWASP MASTG (`mas.owasp.org/MASTG/`), NIST DLMF (`dlmf.nist.gov`), NIST Constants (`physics.nist.gov/cuu/Constants/`), BIPM (`bipm.org`), SymPy docs (`docs.sympy.org`), Google Play Developer Help (`support.google.com/googleplay/android-developer/`). They were not fetched; statements requiring their contents are marked pending verification.

---

## 10. Preservation Verification Summary

The final preservation re-check (performed after all documentation artifacts were written) confirmed:

- All four original files still exist at their original paths with original byte sizes and SHA-256 hashes identical to §2; no original file was edited, renamed, or deleted.
- Only new files under `docs/` were created in the workspace; the audit harness/test outputs live outside the workspace in the OS temp directory.
- Exact final commands/hashes and created artifact list are recorded in `docs/reports/CAL-SOVEREIGN-FOUNDATION-01-REPORT.md` and the continuity document.

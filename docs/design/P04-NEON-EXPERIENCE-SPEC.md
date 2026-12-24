# SuperPower Calculator — P04 native experience specification

- **Mission** CAL-P04-NEON-DESIGN-07A
- **Status** DESIGN PROPOSAL · TOKEN PROPOSAL PENDING DIRECTOR APPROVAL
- **Review** Director and Architecture Authority GPT-6.2
- **Baseline** `798134a922f6f15f0b17419b3074ed04cfccddea` / tree `fea95c4c133cdad032587f703ae4cfe912e6a668`
- **Working title** SuperPower Calculator, under ADR-0015. Product vision “Calculate. Understand. Learn. Teach. Discover.”
- **Execution boundary** Documentation and original static concepts. P04 implementation and release require separate approval.

## 1. Product decision

Give the expression its own editable surface and the result a fixed place directly beneath it. An input error points back to the relevant source text. A successful evaluation shows the exact value first, then the check status. The keypad stays familiar and places the one primary action under the thumb. The same expression, result, and details structure can serve the later scientific, engineering, and learning workspaces.

The default path is open → enter → Calculate → read. No onboarding gate, account, mode picker, empty tab, keypad pages or toolbar of future destinations. The first slice has one top-level calculator destination. Full Result and Check Details are contextual views of a current result. Support ranges from a quick calculation to copying a long exact fraction without losing digits. Engineering college students get editing, predictable precedence and visible limits early. Teachers and researchers can inspect what the check covered while using the same authoritative result.

| Candidate | Mathematical readability | Discoverability | Brand coherence | Accessibility | Build cost |
|---|---|---|---|---|---|
| **Instrument** — warm neutral workspace, ink result panel, mineral green action | Strong separation of draft, value and check, consistent numeric alignment | Standard numeric grid and named action, contextual secondary controls | Distinctive light/dark family with a consistent result surface | Solid colors, plain semantic controls, room for Arabic labels | Low–medium. Compose primitives and one token layer |
| **Notebook** — light editorial sheet with marginal notes and a quieter keypad | Strong for longer expressions and evidence | Useful at medium widths. On a compact phone the entry action competes with annotations | Fits later learning and notebook experiences | Larger text reflows, but short layouts push keypad off-screen | Medium. More layout variants and annotation cases |
| **Console** — graphite panels with a dense operator grid | Stable monospaced grid. Dense symbols raise reading load for everyday use | Fast for experts, harder to discover grouping and editing | Scientific character, weaker fit for teaching and everyday use | Compact symbol-first controls make 200% scaling and spoken labels harder | Medium–high. More keyboard and density adaptations |

**Recommendation** Instrument. Use a simple wordmark, a distinct result surface, tabular math numerals, and a single accent that consistently marks primary actions. The notebook’s margin logic remains a candidate for the future expanded learning workspace. Reserve ornamental motion and density modes for a separately justified need.

![Original light English and dark Arabic compact calculator concepts. Both show an editable 0.1+0.2, an exact 3/10 result, independent check status, format and copy controls, and the supported keypad.](assets/instrument-compact.svg)

*Design concept. The example illustrates the proposed UI and a hand-derived arithmetic result.*

## 2. Native visual tokens

Every color below is opaque Android ARGB. The runtime follows the system Light/Dark choice. Dynamic palette substitution and optional AMOLED are outside this slice. System text uses sans-serif with Arabic fallback. Math uses the system monospace face with tested tabular ASCII glyphs, no substitutions for the displayed signs, dot, slash or caret. System glyph coverage, baseline alignment and contrast at actual rendering are device acceptance items.

| Token | Light ARGB | Dark ARGB | Role |
|---|---|---|---|
| `canvas` | `#FFF3F1EB` | `#FF111A1A` | Window and system-bar background |
| `panel` | `#FFFFFDF8` | `#FF182322` | Editor, dialogs and utility surface |
| `ink` | `#FF182525` | `#FFF2F6F2` | Text, icons, numerals and fraction bar on light surfaces in light mode and neutral surfaces in dark mode |
| `secondary` | `#FF475B56` | `#FFB4C8BF` | Secondary labels and helper text on canvas or panel |
| `line` | `#FF697B72` | `#FF94ABA2` | 1 dp input and key boundary |
| `focus` | `#FF125E56` | `#FFA2EED2` | Focus ring, caret and neutral-surface links |
| `key` | `#FFFFFDF8` | `#FF202F2D` | Digit and editing key |
| `keyPressed` | `#FFE3E9E1` | `#FF344944` | Pressed digit and editing key |
| `op` | `#FFE2ECE5` | `#FF28443F` | Binary operator key |
| `opPressed` | `#FFCFDFD5` | `#FF395952` | Pressed binary operator key |
| `action` | `#FF165C50` | `#FF93E1C5` | Calculate or Cancel container |
| `actionPressed` | `#FF10483F` | `#FF75C4A9` | Pressed Calculate or Cancel |
| `onAction` | `#FFFFFFFF` | `#FF132B26` | Primary action label |
| `disabled` | `#FFE1E6DE` | `#FF2A3937` | Unavailable interaction container |
| `disabledInk` | `#FF4D5C55` | `#FF9AAEA5` | Label on disabled container |
| `well` | `#FF172D2C` | `#FF182A29` | Result surface and long-result viewer |
| `wellInk` | `#FFF4F7F1` | `#FFF4F7F1` | Result numerals, fraction bar and title |
| `wellMuted` | `#FFBDD0C7` | `#FFBDD0C7` | Secondary result labels |
| `wellLink` | `#FFA2EED2` | `#FFA2EED2` | Result controls, focus ring and links |
| `select` | `#FFBEE5D6` | `#FF31564C` | Editor selection fill beneath ink |
| `positiveBg` | `#FFDFF0E6` | `#FF224138` | Completed-check background |
| `positiveInk` | `#FF205941` | `#FFB8F0D1` | Completed-check text and icon |
| `warnBg` | `#FFFFF0D3` | `#FF493C25` | Unchecked, inconclusive or resource message |
| `warnInk` | `#FF704B12` | `#FFFFE0A0` | Warning text and icon |
| `errorBg` | `#FFFCE9E6` | `#FF4B2C2C` | Invalid, undefined or internal-failure message |
| `errorInk` | `#FF872F35` | `#FFFFD0CD` | Error text, icon and diagnostic underline on editor |
| `infoBg` | `#FFE5EEF0` | `#FF263C40` | Busy, running, unavailable or cancelled message |
| `infoInk` | `#FF315860` | `#FFC1E6ED` | Information text and icon |

| Typography role | Size / line height (sp) | Weight and usage |
|---|---|---|
| App title | 22 / 30 | 650 or nearest supported system weight. Wrap, no letter-spacing in Arabic |
| Section label | 14 / 20 | 600. Sentence case and explicit focusable heading where appropriate |
| Expression | 26 / 36 | 500, monospace, start aligned inside LTR math block |
| Exact result | 44 / 52 compact, 52 / 62 medium and up | 600. Fit at full scaled size. A fitted stacked fraction uses 30 / 36 per component and a 2 dp bar |
| Long-result reader | 22 / 32 | 500, monospace |
| Key glyph | 24 / 32 | 600. Arabic surrounding prose does not change key symbols |
| Primary action / state title | 16 / 24 | 650 or nearest system weight |
| Help, status and controls | 14 / 20 with 16 / 24 for diagnostic prose | 500 for labels, 400 for prose. Vertically grow for additional lines |

- Base spacing increments are 4, 8, 12, 16, 24, 32 and 48 dp. Use 8 dp keypad gutters, 12 dp between major blocks, 16 dp compact screen margins, 24 dp in wide layouts and 16 dp result padding. Key radius 12 dp, editor radius 16 dp, result/dialog radius 20 dp, primary action radius 14 dp. Rows and text actions have minimum height 48 dp. Keys are 56 dp nominal and grow to fit scaled type plus 8 dp vertical padding per side (at least 48 dp). Compact short layouts prefer a 48 dp minimum with 6 dp padding where text fits. Touch and semantic bounds for adjacent actions never overlap.
- Surfaces, buttons and cards use 0 dp elevation and no tonal overlays. A full-screen reader uses the same window and surface roles. If a native accessibility dialog supplies Scrim or surface elevation, use the platform default on that transient layer and recheck actual contrast. No blur, gradients or haptics in this slice. Use a 1 dp focus-ring gap and a 2 dp indicator, using `focus` on the surrounding neutral surface or `wellLink` in the result panel. Reserve a clear ring inset so it never overlaps a neighboring action. Selected items, failure, busy and checked states always have readable text or a distinct shape, with color as reinforcement.
- State change is immediate. A press color may settle over 80 ms, and opening existing details may fade over 120 ms. Focus, selection, errors and live status are available at state commit. Never animate digits, reflow, or caret position, and never defer evaluation or input handling for motion. At reduced motion/disabled animator scale, make both transitions 0 ms. Use static “Calculating…” feedback when motion is disabled. Platform settings observation and behavior are pending physical tests.

### Contrast calculations

Static relative luminance uses linearized sRGB (components in [0,1], divide by 12.92 at or below 0.04045, otherwise raise ((c + 0.055)/1.055) to 2.4), weights 0.2126 / 0.7152 / 0.0722, and ratio (lighter + 0.05) / (darker + 0.05). Normal text target ≥4.5:1. Essential outlines, focus and nontext symbols target ≥3:1 against an adjacent surface. Use `ink` or `wellInk` for essential neutral icons. Disabled primary action remains visually distinct, with native disabled semantics and a legible label.

| Pair | Light | Dark |
|---|---:|---:|
| `ink` on `canvas` | 13.98:1 | 16.22:1 |
| `ink` on `panel` | 15.53:1 | 14.77:1 |
| `secondary` on `panel` | 7.13:1 | 9.18:1 |
| `secondary` on `canvas` | 6.41:1 | 10.08:1 |
| `ink` on `key` | 15.53:1 | 12.78:1 |
| `ink` on `keyPressed` | 12.79:1 | 8.82:1 |
| `ink` on `op` | 13.05:1 | 9.67:1 |
| `ink` on `opPressed` | 11.40:1 | 7.06:1 |
| `onAction` on `action` | 7.83:1 | 9.86:1 |
| `onAction` on `actionPressed` | 10.39:1 | 7.30:1 |
| `disabledInk` on `disabled` | 5.57:1 | 5.16:1 |
| `wellInk` on `well` | 13.41:1 | 13.85:1 |
| `wellMuted` on `well` | 8.98:1 | 9.28:1 |
| `wellLink` on `well` | 10.84:1 | 11.20:1 |
| `ink` on `select` | 11.55:1 | 7.50:1 |
| `positiveInk` on `positiveBg` | 6.91:1 | 8.73:1 |
| `warnInk` on `warnBg` | 6.90:1 | 8.39:1 |
| `errorInk` on `errorBg` | 7.21:1 | 8.94:1 |
| `infoInk` on `infoBg` | 6.61:1 | 8.77:1 |
| `line` on `canvas` | 3.98:1 | 7.25:1 |
| `line` on `panel` | 4.42:1 | 6.61:1 |
| `line` on `key` | 4.42:1 | 5.71:1 |
| `line` on `keyPressed` | 3.64:1 | 3.94:1 |
| `line` on `op` | 3.71:1 | 4.33:1 |
| `line` on `opPressed` | 3.24:1 | 3.16:1 |
| `focus` on `canvas` | 6.73:1 | 13.23:1 |
| `focus` on `panel` | 7.48:1 | 12.05:1 |
| `focus` on `key` | 7.48:1 | 10.42:1 |
| `focus` on `op` | 6.29:1 | 7.89:1 |
| `action` on `canvas` | 6.94:1 | 11.65:1 |
| `action` on `panel` | 7.71:1 | 10.61:1 |
| `focus` on `keyPressed` | 6.16:1 | 7.19:1 |
| `focus` on `opPressed` | 5.49:1 | 5.76:1 |
| `focus` on `select` | 5.57:1 | 6.12:1 |
| `errorInk` on `panel` | 8.30:1 | 11.64:1 |
| `errorInk` on `select` | 6.18:1 | 5.91:1 |

State panels use their matching foreground/background or neutral presentation, rather than mixing status colors onto the result surface. The result uses `wellInk`, `wellMuted` and `wellLink`, including for the check disclosure. Editor underline uses `errorInk` against `panel`. Keep it visible on the selection fill too. Native system controls and font antialiasing are outside the calculation and require device review.

## 3. Responsive information architecture and wireframes

All breakpoints apply to **usable width and height after safe drawing insets**, in dp. Apply IME insets once at the editor host. Use actual available constraints after a hinge or cutout. Place the two panes on either side of an obstructing hinge only when safe regions can be determined through already qualified APIs. Otherwise use a single unoccluded pane. No new posture dependency is presumed. Keep the logical sequence across size changes: editor, current answer, input controls, Calculate.

| Layout | Constraint and placement | Overflow and interaction |
|---|---|---|
| Compact portrait | Width <600 dp. 16 dp margins (12 dp if width <360). Column capped at 560 dp. Title min 48 dp, editor with 52 dp math field min, result min 132 dp when populated. Keypad at its full column width. Bottom action 56 dp nominal. | The empty result area collapses. In a short viewport use a single vertical scroll with Calculate reachable at the end and keyboard equivalent. When the content fits, keep action under the pad at bottom. A two-line field uses its own bounded caret-following scroll. |
| Short landscape | Height <480 dp and width ≥540 dp. 16 dp margins and gap. Left/leading readout pane min 240 dp. Trailing keypad min 224 dp, max 344 dp. Calculate is directly below the keypad. | Simple outer vertical scroll, common top alignment, no floating overlay. Position the caret, focused key or action into view. On narrower windows, fall back to the compact stack. |
| Medium | Width 600–839 dp, height ≥480 dp. 24 dp margins and 16 dp pane gap. 52/48 split of remaining width, editor pane ≥260 dp, keypad ≥224 dp. | Editor/result on leading side, keypad and action on trailing side. Preserve order for keyboard traversal. If reflow widths cannot be met, use a centered stack. |
| Expanded | Width ≥840 dp, height ≥480 dp. Center content at max 1120 dp with ≥24 dp margins, 32 dp pane gap. Trailing keypad 320–400 dp. Editor/result take remainder, min 360 dp. | Large result and check view can use the available readout width, with a full-screen reader for long data. No third pane until a real destination is qualified. |
| Large text or narrow pane | At 1.5× and above, or when labels would clip, stack the utility actions and allow heading check rows to wrap. Use four columns only while each cell is ≥48 dp and the glyph fits with padding. Reflow to three, then two or one if needed, preserving item order. Inspect actual glyph and key measures. | Scroll all regions in logical order, stable focus on the edited item, title can wrap. At 200% the math still uses the scaled styles. Move an oversized inline value to the reader. Never compress text or tap targets to save height. |

```text
Compact 392 × 780 concept           Short landscape 720 × 360 concept
┌────────────────────────────┐      ┌──────────────────────────────────────────────────┐
│ SuperPower Calculator      │      │ SuperPower Calculator                           │
│ Input rules                │      ├───────────────────────┬──────────────────────────┤
│ Expression          Clear  │      │ Expression      Clear │ (   )     ^     ⌫        │
│ 0.1+0.2                    │      │ 0.1+0.2               │ 7   8     9     ÷        │
│ ┌────────────────────────┐ │      │ Exact result          │ 4   5     6     ×        │
│ │ Exact result       3/10│ │      │          3/10         │ 1   2     3     −        │
│ │ Checked • view details │ │      │ Checked · Details     │ 0         .     +        │
│ │ Show decimal     Copy  │ │      │ Show decimal · Copy   │ [       Calculate      ] │
│ └────────────────────────┘ │      └───────────────────────┴──────────────────────────┘
│ (     )      ^      ⌫      │      Outer viewport scrolls if row heights exceed usable height.
│ 7     8      9      ÷      │
│ 4     5      6      ×      │
│ 1     2      3      −      │
│ 0            .      +      │
│ [        Calculate       ] │
└────────────────────────────┘
16 dp margin, 8 dp gutters. Labels may wrap.
```

```text
Medium 720 × 880 concept         Expanded 1120 dp content concept      Large text 320 dp concept
┌─────────────────────────┐      ┌───────────────────────────────┐    ┌────────────────────────┐
│ Title · Input rules     │      │ Title · Input rules           │    │ SuperPower             │
├─────────────┬───────────┤      ├───────────────────┬───────────┤    │ Calculator             │
│ Expression  │ Full 4×5  │      │ Expression, Clear │ 320–400dp │    │ Expression             │
│ 0.1+0.2     │ pad       │      │ wider source area │ keypad    │    │ 0.1+0.2                │
│ Exact value │           │      │ Exact value       │           │    │ Clear                  │
│ Check · Copy│ Calculate │      │ Check / Format    │ Calculate │    │ Exact result           │
│ format      │           │      │ Copy or read full │           │    │ Read full result       │
└─────────────┴───────────┘      └───────────────────┴───────────┘    │ Check details          │
24 dp margins, 16 dp gap.        32 dp gap, one task at a time.       │ Format                   │
                                                                       │ Copy result              │
                                                                       │ Pad reflows if needed    │
                                                                       │ [     Calculate      ]   │
                                                                       └────────────────────────┘
```

These wireframes are design concepts. A rotated, split-screen or foldable layout reuses the same immutable state, semantic ordering and controls. Only the placement adapts. Keep focus off decorative containers. Reader and help opened by explicit action have a labelled close/back control, move focus to the heading, and return focus to the opener if the originating result still exists, otherwise to the editor. At launch leave the operating-system keyboard closed and make the in-app keypad usable. Show the system editing surface on editor interaction where appropriate. In IME mode keep the editor, status and Calculate path reachable with the current viewport. Back dismisses the IME/view before leaving the calculator, with no implicit evaluation.

## 4. Editor, keypad, result and locale rules

### Entry and editing

| Control or intent | Behavior |
|---|---|
| Keypad | Fixed math order, including in Arabic. Row 1 `( ) ^ ⌫`, row 2 `7 8 9 ÷`, row 3 `4 5 6 ×`, row 4 `1 2 3 −`, row 5 `0 . +` with zero spanning two cells in the four-column grid. In reflow use single-cell zero. Every symbol inserts exactly the displayed character at selection. Plus/minus are unary or binary per the grammar. |
| Expression | Raw source, native selection/composition, no display grouping, no smart replacements. Preserve exact cursor and selection bounds. Key presses replace the selected range or insert at the caret. Backspace removes the range or the preceding valid code point, never half a surrogate pair. Keep visual caret and selection aligned with the raw UTF-16 buffer. Host IME composition commits before evaluation. Replacing or deleting text invalidates the old result. Moving the caret or resizing the viewport keeps the current result. |
| Clear / backspace | Clear explicitly empties the draft and result, cancels work, places the caret at offset 0 and stays in the current workspace. Backspace at offset 0 is a no-op. Auto-repeat follows platform hardware Backspace behavior. Touch deletion is one action per tap in this slice. No timer clears the draft. |
| Evaluate | Only an explicit Calculate, Editor Done where delivered, Enter/Numpad Enter within the editor or hardware `=` within the editing scope. Pressing Enter on a focused button activates that button through native keyboard behavior. Pasting `=` leaves it literal and the engine rejects it. Evaluation keeps the draft and caret unchanged. A normal new expression uses `FRACTION`, `OPTIONAL` verification, `NONE` trace, and default `Budget`. No auto-evaluate, repeat operator or result-to-input replacement. |
| Clipboard | Native selection copy/cut/paste for the draft, plus visible Copy result for a current exact result. Accept clipboard plain text only. Never open URI or intent items or import HTML. Copy canonical engine text, as plain text, in direct response to the user. Show success only after the operation succeeds, and a localized failure otherwise. No clipboard polling, storage or logging. Demand user-initiated paste, check candidate UTF-16 length before constructing/retaining a merged edit where possible, and bound and reject the entire edit above 4096 units. Protect against bidi formatting and disallowed invisible control characters by explicitly rejecting the entire insertion, with a reason. Preserve input and selection on rejected insertion. |
| Lexical contract | *(Digits: replaced by §11.)* Digits `0–9`, literal `.` with digits on both sides, signs, parentheses, ASCII `+ - * / ^` and documented `− × ÷` aliases. Whitespace is U+0009–U+000D and U+0020. Preserve accepted whitespace and CR/LF offsets. For visible unsupported symbols, preserve the exact text and use typed diagnostics at evaluation. No silent translation of grouping separators, Arabic-Indic digits, comma, exponent notation, fractions encoded as special glyphs, or unsupported operators. |
| Input rules | Short static help view names supported operations, the ASCII digit/decimal convention, integer exponents and working key shortcuts. Distinguish editing from evaluating. No new keyboard bindings beyond supported printable symbols, standard platform editing, Tab/Shift+Tab and native navigation. Escape closes a contextual view through native Back behavior where available, with no claim of global shortcut support. |

### Exact values and representation

Use `MathResult.Exact.value.rational` for the mathematical value and capture the requested canonical `ExactValue.text` off the main thread. An integer is a single numeral, a short noninteger fraction can use a real stacked numerator/bar/denominator, and a finite decimal uses an exact linear value. Use typed numerator and denominator for the stacked presentation. Keep the sign with the numerator, use a true bar, and use one semantic reading for the whole expression. Any form that does not fit without resizing opens **Read full result**, with a visible entry and character count. The editor and reader always expose the full raw/editable text and canonical result independently.

- Under the readout the first line is **Exact result**, and the check label below is **Checked** or **Not checked**. Checked is gated on the current result, `VERIFIED_EXACT`, full-expression scope and a supported version. Check details list the method, scope and specific limitation. Exactness describes the value. Check status describes the evidence for the evaluation. A missed check warrants the visible `Not checked` label and a **Require a check** action. That action runs a new request with `REQUIRED` for the same expression and representation, retaining neither older value nor badge while running.
- **Show decimal** sends a new `DECIMAL` request for the same expression and verification policy. The result is finite and exact or the request returns a typed failure. **Show fraction** sends a new `FRACTION` request. Hide the toggle for an integer whose exact rendering is identical. For a nonterminating decimal, show the reason with a **Show fraction** recovery action. Never compute approximate decimal digits in the UI or change the format on the user's behalf.
- For a long value, replace the inline value with **Read full result** and **Copy result**. Avoid a fragment that could be mistaken for the whole. The reader uses a single logical LTR value with presentation-only line wrapping between code units of canonical ASCII text. Determine line capacity from available width and actual scaled monospace glyph advance. If even one glyph cannot fit, use an accessible horizontal viewport on that line. Keep minus, slash and radix attached to a neighboring digit where width permits. Every rendered range is a non-overlapping view of the full string, and concatenating the ranges reproduces it byte for byte. Use lazy visible lines for large outputs. Any line-by-line voice or selection UI identifies its range. Copy result always copies the complete original canonical text in one operation without soft breaks.
- Result length may reach 8192 UTF-16 units under the engine budget. A signed fraction can reach 4936, beyond the 4096-unit input cap, and a shorter result can exceed 1024 digits in one literal. Paste validates again. Result text never feeds computation implicitly. A structured Ans workflow, memory and result-based chaining await a reviewed value contract.

### English and Arabic

Use resource-backed EN and AR strings with the system locale and locale fallback. Mirror shell margins, navigation, Back affordances and explanatory alignment. Scope the editable source, keypad and exact value to LTR. Preserve key order and native semantic traversal locally. Put formula and translated prose in separate text nodes when possible. Use presentation-only bidi isolation for inline examples and numeric parameters. No direction marks, translated digits, grouping or typography enter the raw expression or canonical copy. In Arabic, make the ASCII convention explicit in Input rules and beside the editor until the user begins entry. P04 localized Arabic-Indic input (F-141) remains a later approved slice *(since implemented at source scope, §11)*. Any future normalizer needs a reversible map between original and normalized UTF-16 boundaries, documented handling of expansion, combining marks, surrogate pairs and ambiguity, and paired source/caret/diagnostic round-trip tests.

| Stable UI label | English | Arabic proposal |
|---|---|---|
| Title | SuperPower Calculator | حاسبة سوبر باور |
| Editor / edit action | Expression / Edit expression | التعبير / عدّل التعبير |
| Empty / rules | Enter an expression / Input rules | أدخل تعبيرًا / قواعد الإدخال |
| Digit guidance | Use digits 0–9 and a decimal point (.) | استخدم الأرقام 0–9 والنقطة العشرية (.) |
| Delete / clear | Delete previous character / Clear | احذف الحرف السابق / مسح |
| Primary / working / cancel | Calculate / Calculating… / Cancel | احسب / جارٍ الحساب… / إلغاء |
| Readout / status | Exact result / Checked / Not checked | نتيجة دقيقة / تم التحقق / لم يتم التحقق |
| Check controls | Check details / Require a check | تفاصيل التحقق / اطلب التحقق |
| Format controls | Show decimal / Show fraction | اعرض كعدد عشري / اعرض ككسر |
| Reader / clipboard | Read full result / Copy result / Result copied | اقرأ النتيجة كاملة / انسخ النتيجة / تم نسخ النتيجة |
| Navigation / retry | Back / Try again | رجوع / حاول مجددًا |

Arabic copy is a design proposal. A fluent math-literate Arabic reviewer must verify phrasing, tokens and spoken diagnostics on the intended device. For symbols use localized spoken names, e.g. “left parenthesis” / “قوس أيسر”, “power” / “أس”, “decimal point” / “نقطة عشرية”, “minus sign” / “إشارة ناقص”. Preserve typed characters under the platform's editable semantics. A separate **Read expression** accessibility action can use deterministic token names and explicit opening/closing parentheses, never infer a missing group or live solution. A short exact fraction is read “numerator [n], denominator [d]” / “البسط [n]، المقام [d]”. Speak long values as discoverable bounded segments with positions. TalkBack, Switch Access and keyboard order is title/input rules → editor → clear → answer or error → eligible details/read/copy/format actions → keypad in row order → Calculate/Cancel. Use one polite status announcement on a committed result, cancellation or error, without automatic focus jumps or per-character app announcements. Focus changes use stable semantic identities and never select a different key after reflow.

## 5. Interaction and response contract

### State transitions

Design concept. `revision` advances on a committed text change. `hostEpoch` advances when an Activity host is replaced, detached or moved to background. `requestId` distinguishes explicit attempts with the same expression and revision. Every worker receives an immutable (session, hostEpoch, revision, requestId, sourceId, raw expression, representation, verification policy) snapshot. The reduction path is main-thread serialized. Copy and details views bind to the same accepted result identity. Clear from any nonempty state returns to Empty, and a committed nonempty edit from any state returns to Editing. Any new dispatch can receive a capacity refusal.

```mermaid
stateDiagram-v2
    [*] --> Empty
    Empty --> Editing: committed text
    Editing --> Empty: clear / delete all
    Editing --> Running: Calculate / admit new snapshot
    Editing --> Limited: worker slots unavailable
    Running --> Checked: current EXACT / full verification
    Running --> Unchecked: current EXACT / optional check incomplete
    Running --> Rejected: current typed failure / no value
    Running --> Cancelled: explicit Cancel / retire request
    Running --> Editing: text edit or host replacement / retire request
    Running --> Empty: clear / retire request
    Checked --> Running: format or repeat / new request
    Unchecked --> Running: require check or format / new request
    Rejected --> Running: explicit supported recovery
    Limited --> Running: Retry and admitted
    Cancelled --> Running: Retry and admitted
    Checked --> Editing: committed edit / clear result
    Unchecked --> Editing: committed edit / clear result
    Rejected --> Editing: committed edit
    Checked --> Checked: caret or reflow / same current result
    Unchecked --> Unchecked: caret or reflow / same current result
    note right of Running
      A stale worker response relinquishes its slot.
      It causes no reducer, focus, clipboard or storage effects.
    end note
```

| UI state | Visible feedback and accepted actions | Required assertion |
|---|---|---|
| Empty | Editable field and input rules. Clear and Calculate disabled. Keypad available. | No result glyph, check status, or queued work. Whitespace-only input when submitted uses `LEX_EMPTY_INPUT`. |
| Editing | Preserve raw draft and selection. Clear enabled for nonempty text. Calculate enabled for a committed nonempty draft. | Caret or composing-span changes without a text change preserve result identity. A rejected local edit preserves the prior draft and shows a distinct editor-only message for that attempted edit. |
| Running | “Calculating…” / “جارٍ الحساب…” and primary Cancel. Keep editor and keypad usable. Clear previous result, copy target and badge when a new request starts. | Exactly one current attempt. Duplicate key/gesture during that attempt does not start another. Edit cancels and clears running status. |
| Exact checked / unchecked | Show the exact value with separate check label. Current check details, copy, eligible representation action, and Require a check for unchecked. | Value, status, copy and disclosure come from the same accepted snapshot. Check label reflects the verifier's actual result. |
| Unsupported / undefined / invalid / limited / inconclusive / internal error | One localized reason and context-specific recovery. Preserve the editable source. Draw visible underline and expose error in accessibility if a supplied range is valid. | No result number, available trace, verified badge, copy action or result history record for failed computation. |
| Cancelled | “Calculation cancelled” / “أُلغي الحساب”. Keep the draft. Retry explicitly. | Clear presentation immediately on user cancellation. A tardy success or engine Cancelled callback cannot add a duplicate message. Background/rotation cancels silently. |
| Stale | No notification, result, focus change or retry driven by stale data. | Test races after edit, clear, format switch, Cancel, stop and Activity replacement. Compare all identity fields, never text alone. |
| Retry | Explicit action retains draft, verification requirement and selected representation from the failure unless the control names a change. | New ID and token, same default budgets. No automatic restart, silent policy downgrade or relaxed guard. |
| Configuration / process change | Rotation or theme/locale change cancels active work and retains transient editor state. An already accepted result for the retained draft may re-render in the new locale. Reopen contextual views only by user action. Process recreation starts with an empty draft. | No late publication from the previous host epoch. Stable committed result provenance survives reformatting the chrome. No persisted result, computation or draft after process death. |

### Domain result mapping

| Contract state | UI handling and recovery |
|---|---|
| `EXACT` | Bind typed Fraction or Decimal. A supported `VERIFIED_EXACT` with `FULL_EXPRESSION` gives Checked. `NOT_CHECKED` gives Exact result + Not checked. A `REQUIRED` request without valid completed verification metadata must fail closed. |
| `UNSUPPORTED` | Separate unsupported operation, exponent type and nonterminating exact decimal. For the last case explain the representation and offer a fresh Fraction request. Other cases return to edit. |
| `UNDEFINED` | Display the actual undefined reason, with applicable span. Keep expression and allow edit. |
| `INCONCLUSIVE` | “The required check could not finish” / “لم يكتمل التحقق المطلوب”. Keep the editor. Offer an explicit repeat of the required check or **Calculate with an optional check** / “احسب مع تحقق اختياري”, through a separately labelled action and fresh request. No unlabelled fallback. |
| `RESOURCE_LIMIT` | Distinguish reason and recovery using the limit mapping below. Show validated budget metadata in Details only. Busy/deadline may expose Retry. Semantic-size limits prioritize edit or format action where it can address the actual failure. |
| `CANCELLED` | If current, show Cancelled. Use typed stage only for bounded diagnostics. Keep draft and offer explicit Retry. |
| `ERROR` | Lexer/parser/ambiguous input failures are editorial. `VERIFY_MISMATCH` or `INTERNAL_ERROR` show a neutral failure and withhold value, proof and steps. On a mismatch require an edit before evaluation and suppress all alternate representations for that failed snapshot. |
| `APPROXIMATE`, `CONDITIONALLY_VALID`, `NO_SOLUTION`, `INFINITE_SOLUTIONS` | Declared future states. In this P03-only adapter report “Result type unavailable in this version” / “نوع النتيجة غير متاح في هذا الإصدار”. Expose no value or fallback. The same guard applies to an unrecognized version tuple. |

Resolve resources using typed code, never engine `fallbackText` or `toString()` in the screen. A valid diagnostic span has the corresponding `sourceId`, `0 ≤ start ≤ end ≤ raw.length`, and valid UTF-16 boundaries. An empty span is shown as an insertion position. If a span is missing, invalid, from another revision, or targets a boundary inside a surrogate, use the unanchored reason. Do not silently move spans. An underline can be larger than a single glyph only when UI geometry makes the true range clear. No diagnostic leaks user text to logs or telemetry. Below, EN/AR strings are representative paired resources for each emitted class, with typed placeholders supplied by the renderer.

| Code or reason | Display / recovery | Arabic proposal |
|---|---|---|
| `LEX_EMPTY_INPUT` | Enter an expression | أدخل تعبيرًا |
| `LEX_UNEXPECTED_CHAR`, `LEX_UNSUPPORTED_UNICODE` | This character is unsupported. Use 0–9 and supported symbols | هذا المحرف غير مدعوم. استخدم الأرقام 0–9 والرموز المدعومة |
| `LEX_INVALID_DECIMAL` | Use digits on both sides of the decimal point | استخدم أرقامًا على جانبي النقطة العشرية |
| `PARSE_UNEXPECTED_TOKEN`, `PARSE_TRAILING_TOKENS` | Revise the highlighted part of the expression | عدّل الجزء المحدد من التعبير |
| `PARSE_UNCLOSED_PAREN` / `PARSE_INCOMPLETE_EXPR` | Close the open parenthesis / Complete the expression | أغلق القوس المفتوح / أكمل التعبير |
| `SEM_AMBIGUOUS_INPUT` | Use a point for decimals and omit digit separators | استخدم نقطة للأعداد العشرية واحذف فواصل تجميع الأرقام |
| `SEM_UNKNOWN_FUNCTION` / `SEM_UNSUPPORTED_OPERATOR` | This function / operator is unavailable | هذه الدالة غير متاحة / هذا العامل غير متاح |
| `SEM_NON_INTEGER_EXPONENT` | Use an integer exponent | استخدم أسًا صحيحًا |
| `SEM_NON_TERMINATING_DECIMAL` | This value has no finite decimal form. Show fraction | ليس لهذه القيمة تمثيل عشري منتهٍ. اعرضها ككسر |
| `ARITH_DIVISION_BY_ZERO` | Division by zero is undefined | القسمة على صفر غير معرّفة |
| `ARITH_ZERO_TO_ZERO` / `ARITH_ZERO_TO_NEG` | Zero to the power zero is undefined here / Zero cannot have a negative exponent | صفر أس صفر غير معرّف هنا / لا يمكن رفع الصفر إلى أس سالب |
| `INPUT_LENGTH` / `DIGITS` / `TOKENS` | Shorten the expression / Shorten the literal / Use fewer symbols | قصّر التعبير / قلّل عدد أرقام العدد / استخدم رموزًا أقل |
| `NESTING` / `AST_DEPTH` / `AST_NODES` | Reduce nested parentheses / Simplify the expression / Use fewer parts | قلّل تداخل الأقواس / بسّط التعبير / استخدم أجزاء أقل |
| `EXPONENT` / `BIT_LENGTH` | Use a smaller exponent / A value exceeds the supported size | استخدم أسًا أصغر / تتجاوز قيمة الحد المدعوم للحجم |
| `OPERATIONS` / `ITERATIONS` | Operation limit reached / Calculation step limit reached | تم بلوغ حد العمليات / تم بلوغ حد خطوات الحساب |
| `RESULT_SIZE` | The requested result exceeds the output limit. Edit, or explicitly request Fraction after a decimal formatting failure | تجاوزت صيغة النتيجة المطلوبة حد العرض |
| `TRACE_STEPS` / `TRACE_PAYLOAD` | Step limit reached / Step data exceeds the limit. Reserved for reviewed trace routes | تم بلوغ حد الخطوات / تجاوزت بيانات الخطوات الحد |
| `DEADLINE` | Calculation timed out. Try again or shorten it | انتهت مهلة الحساب. حاول مجددًا أو قصّر التعبير |
| `MEMORY` | Calculation needs more working space than allowed | يحتاج الحساب إلى مساحة عمل تتجاوز الحد |
| `CONCURRENCY` or scheduler busy | Calculator is busy. Try again shortly | الحاسبة مشغولة. حاول مجددًا بعد قليل |
| `VERIFY_UNAVAILABLE` | Optional: Not checked. Required: The required check could not finish | لم يتم التحقق / لم يكتمل التحقق المطلوب |
| `VERIFY_MISMATCH` | Internal checks disagreed. No answer was produced | اختلفت نتائج التحقق الداخلي. لم تُعرض نتيجة |
| `INTERNAL_ERROR` or unknown response | The calculation could not be completed | تعذّر إكمال الحساب |
| Rejected local paste / copy failure | This insertion contains unsupported formatting controls / Could not copy the result | يحتوي الإدخال على رموز تحكم غير مدعومة / تعذّر نسخ النتيجة |

Engine limit details display `kind` and `stage` in localized terms, the indicated limit, the amount when supplied, and “observed” or “estimated bound” for `PREDICTED`. Rational component limits and working-space units are engine budgets, independent of heap telemetry or arithmetic correctness. For local preflight rejection, label the source “Editor limit” and avoid synthetic engine spans. Declared-but-unused engine diagnostic codes retain typed handling: `ARITH_OVERFLOW_LIMIT` → size problem, `VERIFY_INCONCLUSIVE` → unable to check, `VERIFY_NOT_RUN` → no check, `TRACE_ORIGIN_INVALID` → reject the trace/response safely. Unknown codes fall back to a localized generic failure.

### Check and trace are separate

Checked means the engine validated source correspondence and the current result by independent reimplementation with full scope. Both routes use the platform BigInteger implementation. The Check Details view shows method, scope, supported versions and that limitation. It may summarize qualitative limitations without claiming proof, and never infers verification from a numeric value or DTO assembled by presentation.

The first slice requests `TraceMode.NONE`. There is no Steps or Tutor button. For later reviewed trace routes: `OPTIONAL` can yield exact value and an unavailable or limited trace notice. Use `TRACE_UNAVAILABLE` (“Steps are unavailable” / “الخطوات غير متاحة”) and `TRACE_LIMIT` (“Steps exceeded the trace budget” / “تجاوزت الخطوات حد التتبّع”). `REQUIRED` exhaustion is a resource failure without a value. Render available steps only for the associated accepted snapshot, in engine order, preserving rule ID/version, source spans, earlier producer references, operands, result, conditions, assumptions, method/scope and limitations. Empty real trace is “No transformation steps” when a trace route is approved. It never fabricates an integer literal step or an explanation. Optional or missing trace says nothing about check status.

### Design walk-throughs and expected outcomes

All outcomes below are acceptance fixtures for a future implementation. Normal rows use default budgets and optional verification. Required/mismatch/limit tests use reviewed test seams and no user-facing debug controls.

| Scenario | Expected experience |
|---|---|
| `2/3` then Show decimal | Default `2/3` exact. Explicit decimal returns `SEM_NON_TERMINATING_DECIMAL`, withholds a value and offers Show fraction. |
| `0.1+0.2` then Show decimal | `3/10`, then `0.3` from the decimal request. Both representations are exact. Current badge comes from the matching request only. |
| `-2^2` and `(-2)^2` | `-4` and `4` respectively. The editor keeps the entered grouping and signs. |
| `2^-3` and `2^0.5` | `1/8` exact and noninteger exponent unsupported, respectively. |
| `1/0`, `0^0`, `0^-1` | Distinct undefined reasons and valid ranges. No “Infinity”, invented value, or cleared draft. |
| `sin(1)`, `5%`, `.5`, `1.`, `1,5`, pasted Arabic-Indic `١٢` *(the last is now valid input, §11)* | Unsupported function/operator, unexpected leading point, malformed trailing decimal, ambiguous comma and unsupported Unicode, respectively. No implicit normalization or discarded digit. |
| `-(512^910)/(511^910)` | Exact 4933-character canonical fraction can be read and copied whole. Pasting it into the editor yields a 4096-unit editor refusal and leaves the old input intact. A 1025-digit single literal that fits the editor is refused by the lexer. |
| Cancel then immediate edit | No stale value, verifier label or clipboard action. New input remains editable while a prior worker retires. |
| Two occupied workers / injected concurrency event | Busy state, no queued computation, manual Retry after capacity returns. |
| Injected workspace exhaustion / deadline | Separate working-space and time reasons. Keep source. No presumed hard kill or silent budget raise. |
| Verifier-only budget exhausted | Optional result may be Exact and Not checked. Required returns inconclusive and no value. Actual mismatch returns `VERIFY_MISMATCH` even under OPTIONAL. |

## 6. Native implementation blueprint — proposal

Dependency direction for this slice:

```text
:app
  MainActivity → calculator route → immutable state + intents
  presentation → app-local session controller → typed math contracts
  app-local engine adapter → :math:engine-exact
  presentation → :core:designsystem
:math:engine-exact → :math:parser + :math:contracts
:math:parser → :math:contracts
:core:designsystem → existing Compose primitives
```

- **Design system.** `:core:designsystem` owns role tokens, theme, text styles, outlined key and action primitives, labelled surfaces, and focus/touch metrics. It receives display data and callbacks. It has no math, locale-dependent business strings, navigation or persistence dependency. The existing `MainActivity` already hosts Compose with safe insets. Retain the single Activity; use app-local conditional screens for calculator, input help, long result and check detail. A modular navigation dependency adds no value for this scope.
- **State and editor.** Keep source, UTF-16 selection, transient IME composition, revision, active request identity and the current presentation state in an Activity-scoped `ViewModel` or equivalent retained lifecycle owner using existing AndroidX. Store no expression or result in `SavedStateHandle`, automatic Compose saved state, preferences, or a Bundle. Resource strings and layout directions are resolved from the current configuration rather than stored in results or ViewModel. State has no Android `Context`. Prefer a controlled Compose text field without display transformation. Verify the actual pinned input, semantics and lifecycle APIs before choosing overloads.
- **Application and contract.** One controller accepts intents on main. Only an adapter calls `ExactEngine.evaluate`. The route has explicit project dependencies on `:math:contracts` and `:math:engine-exact`; it need not depend on the parser directly. Recognize the exact grammar/engine/contract tuple from authoritative result metadata (at review, `P03-EBNF-1` / `P03-EXACT-4` / `P03-CONTRACT-4`). Build `ComputationRequest` from a captured raw buffer and a bounded, non-user-content source identifier (≤64 characters). Preserve sane default resource budgets and keep UI context separate. Do not parse in presentation, approximate with floating point, or reconstruct a number from clipboard/display.
- **Execution.** Create one `ExactEngine` and a bounded executor for the calculator session. Example implementation choice is two fixed CPU workers with direct handoff (`SynchronousQueue` and reject policy) and zero queued evaluations, including format work. Never use caller-runs rejection. Admit at most one result-producing request for the current host/revision at once. An older cancelled request may still retire on a worker. If both workers are occupied, expose busy, retain the draft and allow a deliberate retry. The adapter maps an executor capacity refusal as application busy with no fabricated engine `LimitBreach`. Reuse worker capacity after stop, failure and exception. Poll a request-specific cooperative `CancellationToken` via an atomic flag, and check it again after evaluation and after formatting. Let an already-running bounded platform formatting call return. Cancellation invalidates UI authority immediately, even when a worker has yet to stop. No elapsed-time promise beyond measured evidence.
- **Publish once.** Evaluate, obtain lazy Fraction text once, prepare canonical display/semantic slices, and prepare any future opted-in trace work on the CPU worker, with cancellation checkpoints. Return a bounded immutable presentation summary plus the associated typed result. No recomposition invokes the engine or BigInteger conversion. The main reducer compares session, host epoch, revision, request ID and source ID before any completion. Gate opening details, copying and any future history write on the current view binding to that accepted result and revision. On host replacement rebind a previously committed result to the new view without changing its original request provenance. Never rebind an in-flight completion. Drop stale worker completions and release slots without announcements. Process death starts a fresh session and no worker is restored. Activity replacement or foreground stop retires running work on the old epoch, with no automatic restart. A published result can be retained only while its revision and request policy still match. Release the executor on session disposal. Keep logs to bounded state and diagnostic keys in explicitly approved local debug evidence. Exclude source IDs if linked to content, expression/result text, clipboard material and raw exceptions.
- **Dependency evidence.** KGP 2.1.0, Compose BOM `2024.12.01`, Compose UI 1.7.6, Material3 1.3.1, Activity Compose 1.9.3 and JUnit 4.13.2 are the current build context. The app lock includes Lifecycle ViewModel 2.8.7 and coroutine runtime entries transitively. Verify actual usable APIs against the approved offline graph before coding direct calls. A Compose Android library may reuse the existing AGP artifact and Kotlin catalog, subject to a new module graph and marker-resolution check. Keep native basics such as layout constraints, text, semantics, focus management, window insets and local clipboard in the approved platform/artifact set. Compose UI test artifacts, adaptive navigation libraries, benchmark SDKs, persistence engines and notation renderers are unqualified here. Their absence means use verified existing facilities or ask for separately approved adoption. Keep this slice free of JNI, LaTeX, data-store dependencies and new runtime coordinates by default. There is no build qualification in this design.

**Proposed architecture decision for review.** Introduce only `:core:designsystem` for shared primitives with concrete first-slice callers. Keep screen, controller and adapter in `:app` until a second real feature justifies extraction. Compared with keeping all tokens inside `:app`, the module preserves a single owner for future features at the cost of a small qualified library graph. Lifecycle state is in-memory and app-owned, so histories and durable drafts need a later separate schema and privacy gate. Record the accepted module and data-ownership choice under ADR discipline in the implementation mission.

### Full P04 continuation — planned

1. **Edit transactions and undo/redo.** Bound an edit-only stack with transaction grouping for paste and IME composition, retaining selections. Each undo or redo increments the revision and invalidates the calculation. Define keyboard/help parity and memory caps before enabling.
2. **Typed reuse and history.** Maintain explicit records containing validated input, selected mode and representation, domain/context, canonical value and provenance versions. Save only after latest-wins acceptance. Open history as inspectable records. Re-evaluate edited source and distinguish unsupported version replay. Cap retention, support deletion and clear history, and test corruption, process death and migration. Typed structured references for Ans/memory/variables need a reviewed contract. Maintain namespaces and explicit boundaries so reuse cannot sneak identifiers into the current grammar or parse giant display text.
3. **Persistence.** Make storage decisions against ADR-0010. Version schemas with validation of lengths, value fields, assumptions and type tags before loading; atomic writes; private local storage, no backup regression, no arbitrary executable input, no log leakage. Settings, history and variables become visible only once their actions work and are accessible. Preserve local-only privacy, empty/corrupt/full recovery and accessible bulk deletion. No runtime persistence is proposed for the first slice.
4. **Localized input and calculator breadth.** Review reversible normalization with the Architecture Authority before exposing Arabic-Indic entry. Percent, contextual chaining semantics, memory and variables receive separate typed math/UX acceptance; exact functions, named constants and approximate scientific affordances require future engine capabilities. Neither configuration nor profile selection switches to legacy math.

## 7. Future user journeys — roadmap only

Later navigation is progressive. Keep Calculator as the accessible landing route. Expose extra destinations only as usable, approved workspaces emerge. Compact may offer a bounded destination switcher at that time. Medium/expanded may promote qualified peers to a rail or list/detail. Context actions can send a typed calculation to an approved worksheet, graph or notebook without losing provenance. They remain absent until both source and destination contracts are qualified. No reserved empty tabs.

| User and goal | Phase and workspace progression | Mathematical and product guardrail |
|---|---|---|
| Everyday user totals or compares quantities | P04 exact core, then qualified history, edit recall, undo, memory and variables. Later approved simple scientific features join via P05. | Keep typed reuse, precision and explicit percent semantics. Dark/light and Arabic/English affect presentation. |
| University learner changes mode or studies a formula | P05 exact versus approximate modes, domain and branch choices, significant digits, angle units, named constants, log/trig/roots, complex and explicit approximation. P06 symbolic expressions, polynomial tools, systems, inequalities, calculus (derivatives, integrals, limits, series, supported ODEs) and verified derivation foundations. | Preserve exact values. Show approximation basis/rounding and scope, branch/angle assumptions and convergence. Solver missing evidence stays inconclusive. |
| Student or researcher explores a curve | P07 Cartesians first, then qualified parametric/polar/implicit and 3D, pan/zoom, sliders, intersections and extrema, sample/export tools. | Graphs receive bounded typed requests and explicit viewport/sampling limits. Undefined points and uncertain extrema remain visible. Supply keyboard controls and data alternatives. |
| Engineering college student checks units or a lab formula | P08 units, dimensions and conversion, Δ units, Dimensional Guardian, sourced constants, uncertainty, mechanics, electromagnetism and other approved physics scopes, Reverse Physics Solver. P09 engineering labs, matrix/vector/eigen/optimization workflows (registry F-111 targets P08 with ultimate placement per roadmap P08–P09), statistics/probability/Monte Carlo and programmer modes. | Preserve dimensions and validity conditions across typed workflows. Explicit unsupported units, significant figures and physical assumptions. Distinguish measurement uncertainty and numeric precision. Domain restrictions, solver residuals and uncertainty remain inspectable. Scope and safety limitations are visible. |
| Scientist or researcher records reproducible work | P10 local Notebook, structured Calculation Passport, assumptions, precision, representations, original typed results, version-aware replay, What-If Laboratory, dependency graph, validated import/export. P12 further verification posture. | Self-contained provenance accompanies data. Preserve source/version/budget and explain replay divergence. Expose proof only with real proof evidence. Papers and exports contain scoped assumptions, no invented scientific guarantees. |
| Teacher presents or prepares a worksheet | P06 rule trace foundations. P10 verified methods, expandable workspace/timeline, class presentation, worksheet/answer-key generation, difficulty variants, common-mistake guidance, grading within scope, local bank, custom formulas, PDF and interactive demos. | Teacher Mode changes presentation and interaction. Essential assumptions and limitations remain visible. Use vetted answers and content rules, no fabricated alternative or certified instruction. |
| Learner resolves a misconception | P10 Quick Answer, Step-by-Step, Deep Explanation, Interactive Teacher, Hint, Check My Solution, Multiple Methods, Visual Learning, Practice and Exam Practice. Rule-linked bilingual timeline, verified hints, intermediate-step submission, deterministic local progress, summaries and optional offline TTS only after evidence. | Three independent selectors are user profile (Everyday, Student, Teacher, University, Engineer, Scientist, Programmer, Custom), academic level (Elementary, Preparatory/Middle, Secondary, Undergraduate, Postgraduate, Advanced, Custom), explanation preference L0–L6. L0 answer, L1 formula, L2 steps, L3 expanded steps, L4 reasons, L5 guided practice, L6 provenance depth. These vary depth and preserve identical math, domain, conditions, uncertainty and safety limitations. |
| User brings math in from writing or a word problem | P11 local camera/handwriting recognition after feasibility and permission review, bounded recognition confirmation, deterministic local scientific intelligence for supported word problems, hints and practice selection. | Recognition output remains editable untrusted data, with honest supported-scope and confidence evidence. No LLM, external OCR/API, paid backend, trackers or conversational claim. |

The registry remains authoritative for phase and status, including deferred currency conversion under verified dated data, advanced programmer utilities, accessibility/form-factor qualification, and dependencies across P05–P11. Child/student ownership and disclosures are distinct release gates. See [Feature Registry](../features/FEATURE_REGISTRY.md), [Master Roadmap](../roadmap/MASTER_ROADMAP.md), [Tutor Architecture](../architecture/INTELLIGENT_TUTOR_ARCHITECTURE.md) and [Adaptive Experience](../architecture/ADAPTIVE_EXPERIENCE_ARCHITECTURE.md).

## 8. Acceptance and measurement plan — all runtime rows NOT RUN

Acceptance requires native device evidence in both languages using synthetic fixtures. The first device target is the previously authorized HONOR JSN-L22, Android 10/API 29, arm64-v8a. Its current presence and settings are unverified in this mission. Mission 05 smoke predates calculator integration. API 24, a current Android API, tablet/large-window and foldable posture coverage are pending physically available devices. Mark each unavailable row BLOCKED or NOT RUN; keep orientation open until actually tested. The exact window classes at test time come from measured usable constraints, not model names.

| Area | Cases and method after separate authorization | Pass criteria or proposed target |
|---|---|---|
| Workflow and semantics | Fresh session: enter `0.1+0.2`; change selection and replace a digit; redo calculation explicitly; change representation; Copy, Clear and paste. Repeat denial cases in §5 and enter `1000×1000+1` and `2÷3×3`. | Exact value and cursor consistent across actions. No stale labels, inferred operations, automatic clearing, or phantom history. Copy is purposeful, exact and scoped. |
| RTL and translation | EN/AR toggle using safe approved device procedure. Read `-2^2`, `(-2)^2`, `2^-3` and `2/3`, insert next to signs, paste ASCII and Arabic-Indic digits and bidi formatting, check invalid positions, inspect aligned number strings and text. | Same raw ASCII and outcomes across locales for the same input. Correct order and nonmirrored math, native RTL surrounding chrome, comprehensible localized error and check text. Reject unauthorized formatting edits atomically. |
| Touch and large font | At system default, 1.5× and 2×, inspect control rectangles and layouts in compact, landscape, splits and medium/expanded. Test keyboard and gesture insets. | Every actionable target at least 48×48 dp, no overlapping bounds or lost controls. No clipped text, value or focus. Four-column pad only when glyphs/targets fit. Scroll preserves caret visibility and status reachability. |
| Focus and assistive tech | TalkBack traversal in both languages, hardware keyboard, Tab/Shift+Tab, direction keys/activation, Switch Access where available, dismiss/return from the reader, help and details. Test long output and latest-wins races with speech enabled. | Every visible action has role, accessible name and keyboard path. Key order follows the math grid. Fractions read numerator then denominator, signs and powers unambiguous. A state change makes one localized announcement. Reader may speak bounded ranges and Copy remains accessible. |
| Contrast and motion | Check actual colors in both system themes, selected text, pressed/focused/disabled controls, status messages, high-contrast environment and animation duration scale 0. | Text ≥4.5:1, nontext essential boundaries and focus ≥3:1. Errors and selection work without color alone. No animation at scale 0, no delayed feedback. Device font substitution and anti-aliasing are reviewed separately from token calculations. |
| Cold and warm startup | Approved artifact on API 29, offline. Record adb launch timing and trace first editor/keypad usable marker, not just activity start. 20 process-cold and 20 warm starts with known cache conditions. | Proposed p95 ≤1.5 s cold and ≤650 ms warm to usable keypad. Report percentile, run count, build, device, thermal/load state and source of timing. |
| Key latency and frames | At least 100 synthetic operator/digit/selection events during normal edit, while bounded heavy work is active, and separately in a long-reader scroll. Use trace timing between input and first frame showing the change. Report display refresh rate. | Proposed edit-to-visible p95 ≤50 ms. At least 95% of interaction frames within two refresh intervals, no single frame over 100 ms in the normal entry script. No sustained lag while old work retires. |
| Compute and cancellation | 30 repeats of small expressions (2/3, 0.1+0.2, 2^-3), 30 of representative long/exact or budget-limited requests. Measure tap-to-committed state and cancel-to-UI stop, then actual worker exit. Force two workers busy through a bounded JVM fixture. | Proposed p95 ≤150 ms small input to result, ≤50 ms Cancel to visible retirement, ≤250 ms to worker release for representative cancellable inputs. For worst-case bounded primitive work, report observed settlement delay, no hard-time guarantee. Zero stale commits. |
| Memory and retention | Stabilize after cold start, record app total PSS and Java heap separately, repeat 30 long-result cycles then exit reader/clear. Inspect after idle with the same tools, OS and display. Capture counters or timings only, never expressions. | Proposed API 29 total PSS ≤140 MiB idle, sustained growth after cycles ≤8 MiB above stabilized baseline, no OOM/ANR. Report peak and steady separately. Logical engine workspace is independent of these measured targets. |
| Lifecycle and privacy | Rotate during ordinary and near-limit work, background/resume, simulate process loss only under authorized test conditions. Verify screen after relaunch, permissions and app logs. Test arbitrary invalid clipboard input via explicit paste. | Running work loses delivery rights. Clean relaunch has an empty draft, no stored value, no duplicated clipboard message. No raw arguments, exception strings, persisted expressions, or network behavior. |

Use the first-slice test report format in [Verification Standard](../quality/VERIFICATION_STANDARD.md) and the [Physical Device Testing Policy](../quality/PHYSICAL_DEVICE_TESTING_POLICY.md). Identify approved physical targets, build hash, API, ABI, redacted device identifier, locale/font scale, window geometry, OS/thermal constraints, commands, repetitions and timing method. Capture bare app measurements separately from profiles or test probes. Existing ADB, framework tracing and available on-device tools are candidates. Tool gaps and any accessibility setting changes require authorization. Do not fake unavailable markers or use an emulator or continuous integration as a substitute.

## 9. Work breakdown for a separately approved first slice

| Order | Work and proposed path allowlist | Evidence required before moving forward |
|---|---|---|
| 1 | Design system tokens and primitives under `core/designsystem/src/main/kotlin/com/superpowercalculator/designsystem/` (`CalculatorTheme.kt`, `CalculatorTokens.kt`, `CalculatorControls.kt`), with `core/designsystem/build.gradle.kts` and project inclusion in `settings.gradle.kts`. If needed, an empty library `core/designsystem/src/main/AndroidManifest.xml`. | Authority reviews module purpose and direction. Confirm present offline plugin/artifact graph before building. Static token test under module `src/test/kotlin/` and coverage of 48 dp states. |
| 2 | App entry wiring in `app/src/main/java/com/superpowercalculator/app/MainActivity.kt`, existing foundation/theme ownership only as needed. Calculator code confined to `app/src/main/java/com/superpowercalculator/app/calculator/` with focused `CalculatorScreen.kt`, `CalculationSession.kt`, `ExactEngineAdapter.kt`, `ExpressionEdit.kt` and `ResultPresentation.kt`. Locale files `app/src/main/res/values/strings.xml` and `app/src/main/res/values-ar/strings.xml`. `app/build.gradle.kts` may link approved project dependencies only. | Editor and projection tests before UI acceptance. Preserve theme, system-bar/window behavior, existing protected manifest and app identity. No math-module changes expected. |
| 3 | JVM tests under corresponding `app/src/test/java/.../calculator/` with existing JUnit. Update the existing app `ResourceAndThemeContractTest.kt` only where the intentional addition of calculator strings or tokens requires an explicit UI assertion change. Device test sources under matching `app/src/androidTest/` only if explicitly authorized and their pinned graph is already eligible. Otherwise use a documented physical protocol. | Deterministic reducer tests for empty/invalid/exact/checked/unchecked/retry, both verification modes, optional/required trace disposition at mapping boundary, all state families, stale/rotation/cancel/format races, scheduler 0 queue/two slots, no syntax massaging, Unicode/UTF-16 and paste cap, copy identity. Resource parity: stable EN/AR keys, placeholders and plural structure, no RTL overrides in math, meaningful descriptions and no fake controls. |
| 4 | Future evidence report and continuity update. Any required module lock record is proposed separately under the approved offline build workflow, with review of project coordinates and unchanged approved external versions. | Run guarded existing JVM/app manifest checks and offline resolution, compare effective app/runtime graph and manifest, inspect signed internal artifact only under authorization, run device plan. Document blocked dependencies, device limits, critique and rollback trigger. |

Do not broaden the baseline architecture to add implementation convenience. No internet or new permissions, new exported component, backup/storage setting change, signing change, app ID or SDK upgrade belongs in the slice. Compare baseline and merged manifests, permission and dependency deltas, expected Gradle paths and build output hashes. A direct use of a transitive artifact that needs an explicit dependency, a missing plugin marker, newly resolved test library or a verification metadata delta requires prior review. Fail closed if the approved offline graph cannot support the proposed module. Preserve all math source and tests, old mission reports and the four legacy files. Treat an excluded or dishonest control, clipped answer, stale result or unbounded scheduler as a blocker. If implementation must be rolled back under later authorization, use an ordinary reviewed revert of the bounded implementation changes in forward history and retain the design, accepted P03 kernel and evidence.

The later build decision is separate. API 35 remains internal only, and API 36+ toolchain and currently applicable Play rules must be revalidated through their release gates. CVE-2026-53914's D-45 exception has expired. New authorization requires an explicit build-risk disposition with patched tooling or approved scoped mitigation, verified dependency integrity, no untrusted cache, guarded offline flags and cache/processor controls from the accepted evidence. Do not assume the verification-signature gate is closed. Builds, downloads, device execution and release remain outside this order. [Independent acceptance](../reports/PRE-P04-INDEPENDENT-ACCEPTANCE.md) · [Release gates](../release/RELEASE_GATES.md).

## 10. Design decision and evidence record

| Approval required | Proposal for review | Open evidence |
|---|---|---|
| Working title and scope | Use the existing SuperPower Calculator working title. Approve the exact editor, keypad, typed outcome, optional/required check action, finite-decimal request, localized layout and long-result reader as the first slice. | Director and Architecture Authority sign-off pending. No trademark or release identity approval. |
| Design tokens and interaction | Instrument light/dark, result precedence, two-format explicit switch, static rules/help, checked detail, UTF-16 and Arabic handling. | Confirm Arabic copy with a fluent reviewer, check platform glyph metrics and a11y, verify actual pressed/focus colors and the HONOR layout. |
| Lifecycle and dependency boundary | In-memory draft and result, cancel on host replacement, one engine with bounded executor, genuine design-system module and unchanged math. | Check lifecycle callbacks and dependency/plugin feasibility off the approved graph in a later build mission. Privacy and durable state decisions need separate review. |
| Build and device authorization | New mission required after design sign-off. | D-45 renewed disposition, device and artifact approval, approved test tools and language/rotation settings. |

**Design evidence.** The specification, diagrams and compact SVG are original proposals. Local validation recalculated 36 contrast pairs per theme across 28 color tokens, checked coverage of 11 result states and 16 limit kinds against the source enums, and checked local links, diagram fences, and SVG XML, bounds and embedded-only content. Static SVG rendering and app rendering are NOT RUN. Design usability sessions, builds, device tests and performance measurements are NOT RUN. The audit and qualification record remains the accepted scope of [PRE-P04-INDEPENDENT-ACCEPTANCE](../reports/PRE-P04-INDEPENDENT-ACCEPTANCE.md). Source anchors used for this proposal include [the current app host](../../app/src/main/java/com/superpowercalculator/app/MainActivity.kt), [Android build graph](../../app/build.gradle.kts), [request contract](../../math/contracts/src/main/kotlin/com/superpowercalculator/math/contracts/ComputationRequest.kt), [result contract](../../math/contracts/src/main/kotlin/com/superpowercalculator/math/contracts/MathResult.kt), [verification shapes](../../math/contracts/src/main/kotlin/com/superpowercalculator/math/contracts/Verification.kt), [exact representation](../../math/contracts/src/main/kotlin/com/superpowercalculator/math/contracts/ExactValue.kt), [engine entry point](../../math/engine-exact/src/main/kotlin/com/superpowercalculator/math/engine/exact/ExactEngine.kt), [Engine Contract §12](../mathematics/ENGINE_CONTRACT.md#12-p03-implementation-record-p03-ebnf-1-p03-exact-4-p03-contract-4) and the [pre-P04 integration handoff](../reports/CAL-SOVEREIGN-PRE-P04-FINAL-AUDIT-REPORT.md#7-read-only-neon-handoff).

See [canonical continuity](../continuity/CALCULATOR_CONTINUE_CHAT.md) for the next decision. Stop at design review.

## 11. Amendment by the integrated closure — source candidate, 2026-12-24

[ADR-0025](../architecture/ARCHITECTURE_DECISIONS.md) and the [integrated closure contract](../architecture/P04-SOVEREIGN-INTEGRATED-CLOSURE-01-CONTRACT.md) change these points. The visual design, tokens and layout stay as approved.

- **Digits:** the editor accepts `0–9` and `٠–٩`, also mixed in one number. The guidance beside the editor says so. Every other rule of the lexical contract stands, including no silent translation.
- **Raw text:** unchanged by drawing, calculation, history, copy or saving. The rule "no direction marks enter the raw expression or canonical copy" still holds. Expressions with Arabic-Indic digits are only *drawn* with a left-to-right override, because Unicode layout would otherwise reverse the operands.
- **Results:** exact values stay in ASCII digits.
- **Keyboard:** the editor asks for the text keyboard instead of the ASCII keyboard, which would keep Arabic digits out of reach. Autocorrect stays off.
- **History cards:** each card offers Recall and Edit. A card whose calculation used named values explains the difference. A saved card also shows those values and says that their origin is not verified.
- **Saved history:** the enable control has its disclosure directly above it. An older file offers an upgrade with a disclosure and a confirmation.

The Arabic wording still needs a fluent reviewer. Device rendering, keyboards, large text, focus order and TalkBack are `NOT RUN`.

### R1 drawing, accessibility, and saved eligibility

The editor keeps Compose's ordinary input and clipboard integration. When a drawing override is needed, the editor node exposes raw editable text and raw selection bounds. Accessibility selection uses those raw UTF-16 boundaries through the same editor event path. History previews expose the raw preview on the same node as the drawn text. The override keeps CRLF together and both sides of a synthetic mark map to the same raw boundary. Transformed nodes withhold the drawing-relative layout result from raw accessibility consumers. Validate actual traversal, line and page behavior, character geometry, focus, and IME on a device.

Recall restores the draft, options, and authorized captured premises. Calculate evaluates the draft. Edit opens a new draft using live values and preserves the original observation. A separate authorized refresh can update an existing observation. Saved eligibility reflects the same gate that grants new creation permits, including during an ordinary save or a control operation. It describes eligibility at dispatch. IO can still fail and reports that failure explicitly. [R1 report](../reports/CAL-P04-SOVEREIGN-INTEGRATED-CLOSURE-01-R1-REPORT.md)

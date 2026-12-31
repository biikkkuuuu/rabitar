# Rabitar Design System (`DESIGN.md`)

> Warm-dark, editorial, handcrafted monochrome aesthetic (Hopin-inspired). Zero generic AI artifacts.

---

## 1. Color Tokens

| Token | Hex | Usage |
| :--- | :--- | :--- |
| **Background** | `#141414` | Primary warm charcoal canvas (never pure `#000000`) |
| **Card Surface** | `#1E1E1E` | Cards, AI chat bubbles, sheets (with `1.dp` `#2E2E2E` border) |
| **Card Border / Divider** | `#2E2E2E` | Subtle hairline borders and segmented containers |
| **Elevated Surface** | `#262626` | Nested items, tags, chips, tonal buttons |
| **Primary Accent** | `#F2F2ED` | Active pills, primary CTAs, user chat bubble (text: `#141414`) |
| **Text Primary** | `#F5F5F0` | Headlines, card titles, primary copy |
| **Text Secondary** | `#9A9A95` | Subtitles, metadata (`Company · City`), timestamps |
| **Text Muted** | `#6E6E6A` | Placeholders, disabled labels, subtle hints |
| **Success Indicator** | `#34C759` | Tiny status checkmarks ONLY (never for full toggle switches) |

### Strict Negative Constraints
- **NEVER** use bright green/blue toggles, purple/indigo gradients, heavy drop shadows, pure `#000000` backgrounds, nested card clutter, emojis as icons, or blank flat gray banner strips.
- Toggles in modals/settings must use monochrome tokens (`#F2F2ED` active track / `#141414` thumb).

---

## 2. Spacing, Geometry & Edge-to-Edge

- **Grid:** Strict `4.dp / 8.dp` grid
- **Screen Padding:** `16.dp` horizontal
- **Section Gap:** `20.dp`
- **Card Radius:** `20.dp` (`CardShape`)
- **Pill Radius:** `999.dp` (`PillShape`)
- **Touch Targets:** Minimum `48.dp` on all interactive buttons, chips, and icon controls
- **Navigation Back Arrows:** Borderless `48.dp` `IconButton` (no circular pill fill behind back arrows)
- **Edge-to-Edge:** Proper `WindowInsets`, `imePadding()`, `navigationBarsPadding()`, and a soft bottom gradient scrim + bottom `contentPadding` behind floating bottom navigation and chat input bars so scrolled content never clips harshly.

---

## 3. Motion & Haptics Rules

- **Swipe Deck:** Spring-based horizontal drag (`spring(stiffness = Spring.StiffnessMediumLow)`) with subtle peek of the next card on the right (`PaddingValues(end = 24.dp)`).
- **State Transitions:** Wrap chat messages, resume skill expansion, and button label swaps (`Auto apply` → `Filling` with spinner) in `AnimatedContent` or `AnimatedVisibility(fadeIn() + expandVertically())`.
- **Typing Dots:** Infinite 3-dot staggered alpha/scale pulse (`0.3f` to `1.0f`, `600ms`).
- **Skeleton Shimmer:** Smooth horizontal linear gradient sweep (`#262626` → `#333333` → `#262626`).
- **Haptics:**
  - `HapticFeedbackType.TextHandleMove` on chip selection.
  - `HapticFeedbackType.LongPress` on card swipe and primary CTA tap.

---

## 4. Component & Screen Specs

1. **Login Screen:** Top 60% 3-column staggered vertical grid of `20.dp` rounded-square monochrome tiles; bottom 40% overlaid with smooth dark gradient scrim, brand mark, bold 2-line headline, full-width `#F2F2ED` `"Continue with Google"` pill, `#262626` `"Continue with WhatsApp"` pill, and muted `"Sign in with email"` link.
2. **Home Screen & Hero Job Card:** Distinct `Filters (N)` tonal button with filter icon + single active `#F2F2ED` category chip + horizontal edge fade on chip row. Hero card: `120.dp` banner photo (translucent flag top-right) → `48.dp` rounded-square company logo overlapping bottom-left with `2.dp` `#1E1E1E` border → `18.sp` bold title + muted `Company · City` → compact tag pills → 2-line match pitch → equal-height action row (`Auto apply`, `Show link`, `Referral`). Footer: `"1 of N · M more in this batch"` & `"See all N >"`.
3. **Conversational Chat & Resume Card:** Left AI bubble (`#1E1E1E`, `4.dp` bottom-left, `18.dp` others); right User bubble (`#F2F2ED`, `#141414` text, `4.dp` bottom-right). Resume card expands dashed-border `FlowRow` skill pills smoothly after parsing.
4. **Selection / Preferences Sheet:** `FlowRow` multi-select chips (`#1E1E1E` + `1.dp` `#2E2E2E` unselected; `#F2F2ED` selected) + sticky bottom `"Continue"` CTA disabled until required selections are made.
5. **Applications & Referrals:** Compact full-bleed muted architectural/office banner with dark bottom scrim + floating top-left status pill (`Needs you` / `✓ All caught up`), `#1E1E1E` segmented pill tabs (`#2E2E2E` active), crisp 2-line empty states.
6. **AI Referral / Auto-Apply Sheet:** Animated progress header, exact-shape skeleton shimmers, typewriter streaming note, CTA disabled until generation finishes.
7. **Profile & Rabitar Chat Modal:** Compact header card (avatar/initials, name, role badge, edit), aligned 2×2 stats grid, clean outline icons in Preferences, monochrome toggles, eye icon on Gemini API key input.

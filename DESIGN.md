# Rabitar Design System & Global Navigation Rules (`DESIGN.md`)

> Warm-dark, editorial, handcrafted monochrome aesthetic (Hopin-inspired). Locked for ALL future updates and features.

---

## 1. Strict Theme & Color Tokens (Reuse `Theme.kt` & `Type.kt` Everywhere)

Never hardcode random colors, blue/purple Material defaults, or inconsistent fonts. Always pull from `Theme.kt` / `Type.kt`.

### Warm Dark Mode Tokens (Primary)
| Token | Hex | Usage |
| :--- | :--- | :--- |
| **Background** | `#141414` | Primary warm charcoal canvas (never pure `#000000`) |
| **Card / Surface** | `#1E1E1E` | Borderless tonal grouped cards, AI chat bubbles, bottom bars |
| **Elevated / Track Fill** | `#262626` | Segmented tracks, tags, chips, tonal buttons, icon containers |
| **Primary Accent / Active Pill** | `#F2F2ED` | Active pills, primary CTAs, user chat bubble (text: `#141414`) |
| **Text Primary** | `#F5F5F0` | Headlines, card titles, primary copy |
| **Text Secondary** | `#9A9A95` | Subtitles, row labels, metadata (`Company · City`), timestamps |
| **Hairline / Divider** | `#2A2A2A` | Subtle `0.5.dp` dividers inside grouped cards |
| **Success Indicator** | `#34C759` | Tiny status dots/checkmarks ONLY (never for full toggles) |

### Warm Light Mode Tokens
- Background: `#F6F5F0` | Grouped Card: `#ECECE7` (borderless) | Track/Input: `#E3E3DC` | Active Tab: `#FFFFFF` | Hairline: `#E0E0DA` | Icon Box: `#DFDFD9` | Primary Text: `#1A1A18` | Secondary: `#7A7A75` | Accent Button/Chip: `#1C1C1A` (`#FFFFFF` text) | Destructive: `#F5E6E6` box + `#C63D3D` ink.

---

## 2. Shared Component Rules (Reuse First)

Before creating any new button, toggle, card, row, or top bar, check and reuse our existing shared components in `ui/components/`:
- **Borderless Tonal Cards**: Rounded `18.dp`–`20.dp` `#1E1E1E` / `#ECECE7` containers with zero outer borders and `0.5.dp` `#2A2A2A` / `#E0E0DA` internal hairline dividers.
- **Flat Segmented Controls**: Borderless track (`#262626` dark / `#E4E4DD` light, `12.dp` radius) and crisp active segment (`#3A3A3A` dark / `#FFFFFF` light, `10.dp` radius, zero border).
- **Compact Monochrome Pill Toggles**: `44.dp x 26.dp` sleek pill toggles with NO thick borders and NO bright green/blue tracks (`#F2F2ED` active track / `#141414` thumb in dark mode).
- **Thin Outline Icon Containers**: Single thin outline icon style (`18.dp`–`20.dp`) inside soft `36.dp` rounded-square boxes (`10.dp` corner radius, `#262626` dark / `#DFDFD9` light).
- **Typography**: Geometric sans-serif (`Plus Jakarta Sans` in `Type.kt`): `26.sp` `SemiBold` tab titles, `19.sp` `Medium` sub-page top bar titles, `15.sp` `Medium` row values, `13.sp` `Normal` muted labels, `11.sp` `Medium` uppercase section headers.
- **Minimum Touch Targets**: `48.dp` minimum on all interactive controls, with proper `WindowInsets`, `imePadding()`, and `navigationBarsPadding()`.

---

## 3. Pages Only — No Popups / Dialogs / Modals

- Whenever adding any new feature, setting, detail view, form, or edit flow, **ALWAYS** build it as a dedicated full-screen route inside `NavHost` with a clean top bar, left back arrow (`←` calling `navController.popBackStack()`), and NO floating bottom navigation bar.
- **DO NOT** use `AlertDialog`, `ModalBottomSheet`, or floating centered popup cards unless explicitly requested.
- Use smooth horizontal slide transitions (`slideInHorizontally` / `slideOutHorizontally`).

---

## 4. Strict Negative Constraints

- No bright green/blue Material switches, purple/indigo gradients, pure `#000000` backgrounds, heavy card borders, nested card clutter, emojis as icons, or user-facing API key inputs.
- Never duplicate UI primitives that already exist in `ui/components/`.

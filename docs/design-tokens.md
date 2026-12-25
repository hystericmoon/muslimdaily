# Colour tokens

The source is code, so no values are copied here: `design/.../theme/ColorSchemes.kt` (Material
roles), `GlassTokens.kt` and `GlowBackground.kt` (glass), `WaslColors.kt` ("now"), `StatusColors.kt`,
and the app's `AdwamTheme.kt` (`ExtendedColors`). Old palettes and their numbers: `docs/archive/`.

## Themes

16 colour themes from one seed each, plus Wallpaper (Android 12+; Monochrome below it). Monochrome is
the default. The names are stored in settings and never change.

- Each scheme is tonal spot in the seed's hue. `primary` keeps the seed's own chroma (12 or more), so
  red, coral, peach, rose and burgundy stay distinct. Containers use a calmer chroma (16 at most).
- Secondary, tertiary and neutrals keep the same hue: a theme is one colour family.

## Adwam's own colours (`ExtendedColors`)

| Token | Light | Dark | Use |
|---|---|---|---|
| `highlightFill` / `onHighlightFill` | `#FFE08E` / `#241A00` | `#584400` / `#FFE08E` | Phrase being played |
| `highlightIndicator` | `primary` | `#C9A227` | Its underline |
| `completeFill` / `onCompleteFill` | `#C9A227` / `#241A00` | same | Count-complete disc and its check |
| `goldMark` | `#93750F` | `#C9A227` | Small marks: fasting dots, the Ramadan crescent |
| `accent` and its pairs | `tertiary` roles | same | "Happening now" only: `docs/accent.md` |

Raw gold `#C9A227` is a fill or a non-text mark, never text; on a light surface it is below 3:1. The
active phrase is marked by fill, underline and TalkBack state, never by colour alone. The Arabic comma
(،) is drawn in `primary` (`withPauseCommas`), except inside book notes and muted text.

## Text on glass

Floating glass takes text in `onSurface` or `onSurfaceVariant` only. `primary` on glass is for icons
and the selected-state indicator, never for body or label text (owner, 7 Dec 2026).

## Contrast, checked by tests in every seeded theme, light and dark

| Test | Checks |
|---|---|
| `ColorThemeContrastTest` | Material text and outline pairs |
| `GlassContrastTest` (`:design`) | Text and icons on glass, per tier, and glass buttons |
| `GlowContrastTest` | Text over the brightest point of the background glow |
| `StatusContrastTest`, `WaslContrastTest` | Success, warning, error; "now" colours and matched search text |
| `ExtendedColorsContrastTest` (app) | Gold roles, the accent, the coloured comma |
| `GlassContrastTest` (app, widget) | Widget text over its glass |

Wallpaper colours come from the phone, so no test covers them.

# Colour tokens

The Wasl palettes (1.26.0) are generated from `tools/prototype/palettes.json` (`slots[].after`) by `design/tools/color/palettes_to_kotlin.py`; Wasl-only roles (gold, forbidden-time band, time-of-day tints) are `HahoTheme.wasl`.

The palettes live in the `:design` module (its `design/tools/color/generate_scheme.mjs` and
`design/design-tokens.md` are the source; the values below are unchanged). The gold rows are
Adwam's own (`ExtendedColors`) and are checked by `ExtendedColorsContrastTest`. Each palette starts from a seed colour (tonal
spot; the grey Slate seed uses the neutral variant). Teal, the default, keeps the parchment
`#FBF8F1` / soft-dark `#121412` surfaces; the other palettes tint
their surfaces faintly toward their own hue. Container steps come from a low-chroma palette
built on each surface's hue.

| Palette | Seed |
|---|---|
| TEAL | #1F5F5B |
| NAVY | #1E3A5F |
| FOREST | #2F5D3A |
| SLATE | #4A5560 |
| OLIVE | #5F6131 |
| ROSE | #A8436A |
| LAVENDER | #7356A6 |
| PEACH | #C0674A |

Gold `#C9A227` is used only as a fill or non-text indicator (active-phrase fill, count-complete
disc). In light mode the active-phrase underline uses the palette's primary colour, because raw
gold on a light surface is below 3:1. The active phrase is marked by fill + underline + TalkBack
state, never by colour alone.

Small gold marks on a light page or card (the fasting dots and legend, the Ramadan crescent) use
`AdwamTheme.colors.goldMark`: `#93750F` in light mode (3.7:1 or more on every light surface and
container), raw `#C9A227` in dark (5.65:1). `ExtendedColorsContrastTest` checks it at 3:1 in every palette.

The book's comma (،) in Arabic is drawn in the palette's `primary` (`withPauseCommas`, since
1.12.0), except inside book notes and muted text; `ExtendedColorsContrastTest` checks it at 4.5:1
on the surfaces and on `highlightFill` for every palette.

## The third accent (since 1.22.0)

`AdwamTheme.colors.accent`, `onAccent`, `accentContainer` and `onAccentContainer`: one hue per palette
(Teal violet, Navy leaf green, Forest orchid, Slate cyan, Olive pink, Rose sky blue, Lavender mint,
Peach periwinkle), fixed values per palette and mode in `ExtendedColors`, not computed at run time.
With Material You (dynamic colour) they are the system's tertiary roles. Rule, hues and the 16 values:
`docs/accent.md`. `ExtendedColorsContrastTest` checks the accent
at 4.5:1 on the surface, on every container step and on the glass cards (the Next card's tint and a
plain card over the worst backdrop), `onAccent` on the accent at 4.5:1 and `onAccentContainer` on its
container at 7:1, in every palette and mode. Used on Today only so far: the countdown on the Next card,
the "Now" chip and the countdown on the next prayer row.

## Text on the floating layer

Floating glass (`Modifier.glassSurface`, tint alpha 0.78) takes text in `onSurface` or
`onSurfaceVariant` only. `primary` on glass is allowed for icons and the selected-state indicator,
never for body or label text (owner, 7 Dec 2026). `GlassContrastTest` checks the two text roles at
4.5:1 and `primary` at 3:1 (WCAG 1.4.11) over black and white backdrops; sheets and dialogs are
opaque and keep `primary` text at 4.5:1.

## Contrast checks

### TEAL light (seed #1F5F5B)

| Foreground | Background | Ratio | Needs | Use |
|---|---|---|---|---|
| `onSurface` #1c1c18 | `surface` #fbf8f1 | 16.11:1 pass | 4.5:1 | body text |
| `onSurfaceVariant` #3f4947 | `surface` #fbf8f1 | 8.78:1 pass | 4.5:1 | secondary text |
| `onSurfaceVariant` #3f4947 | `surfaceContainerHighest` #e5e2db | 7.20:1 pass | 4.5:1 | secondary text on cards |
| `onSurface` #1c1c18 | `surfaceContainerLow` #f6f3ec | 15.42:1 pass | 4.5:1 | text on dua cards |
| `primary` #006a65 | `surface` #fbf8f1 | 6.09:1 pass | 4.5:1 | text buttons / links |
| `onPrimary` #ffffff | `primary` #006a65 | 6.46:1 pass | 4.5:1 | filled buttons |
| `onPrimaryContainer` #00504c | `primaryContainer` #9df2ea | 7.25:1 pass | 4.5:1 | tonal buttons, badges |
| `onSecondaryContainer` #324b49 | `secondaryContainer` #cce8e5 | 7.26:1 pass | 4.5:1 | selected nav pill, chips |
| `onTertiaryContainer` #304962 | `tertiaryContainer` #d0e4ff | 7.19:1 pass | 4.5:1 | tier badge |
| `onErrorContainer` #93000a | `errorContainer` #ffdad6 | 7.24:1 pass | 4.5:1 | prohibited-time banner |
| `outline` #6f7978 | `surface` #fbf8f1 | 4.23:1 pass | 3:1 | component boundaries |
| `onHighlightFill` #241a00 | `highlightFill` #ffe08e | 13.33:1 pass | 4.5:1 | Arabic text on active-phrase fill |
| `highlightIndicator` #006a65 | `surface` #fbf8f1 | 6.09:1 pass | 3:1 | active-phrase underline |
| `highlightIndicator` #006a65 | `highlightFill` #ffe08e | 5.02:1 pass | 3:1 | underline on its own fill |
| `onCompleteFill` #241a00 | `completeFill` #c9a227 | 7.10:1 pass | 3:1 | check glyph on count-complete fill |

### TEAL dark (seed #1F5F5B)

| Foreground | Background | Ratio | Needs | Use |
|---|---|---|---|---|
| `onSurface` #e2e3df | `surface` #121412 | 14.36:1 pass | 4.5:1 | body text |
| `onSurfaceVariant` #bec9c7 | `surface` #121412 | 10.90:1 pass | 4.5:1 | secondary text |
| `onSurfaceVariant` #bec9c7 | `surfaceContainerHighest` #333533 | 7.29:1 pass | 4.5:1 | secondary text on cards |
| `onSurface` #e2e3df | `surfaceContainerLow` #1a1c1a | 13.30:1 pass | 4.5:1 | text on dua cards |
| `primary` #81d5ce | `surface` #121412 | 10.88:1 pass | 4.5:1 | text buttons / links |
| `onPrimary` #003734 | `primary` #81d5ce | 7.73:1 pass | 4.5:1 | filled buttons |
| `onPrimaryContainer` #9df2ea | `primaryContainer` #00504c | 7.25:1 pass | 4.5:1 | tonal buttons, badges |
| `onSecondaryContainer` #cce8e5 | `secondaryContainer` #324b49 | 7.26:1 pass | 4.5:1 | selected nav pill, chips |
| `onTertiaryContainer` #d0e4ff | `tertiaryContainer` #304962 | 7.19:1 pass | 4.5:1 | tier badge |
| `onErrorContainer` #ffdad6 | `errorContainer` #93000a | 7.24:1 pass | 4.5:1 | prohibited-time banner |
| `outline` #889391 | `surface` #121412 | 5.84:1 pass | 3:1 | component boundaries |
| `onHighlightFill` #ffe08e | `highlightFill` #584400 | 7.27:1 pass | 4.5:1 | Arabic text on active-phrase fill |
| `highlightIndicator` #c9a227 | `surface` #121412 | 7.65:1 pass | 3:1 | active-phrase underline |
| `highlightIndicator` #c9a227 | `highlightFill` #584400 | 3.87:1 pass | 3:1 | underline on its own fill |
| `onCompleteFill` #241a00 | `completeFill` #c9a227 | 7.10:1 pass | 3:1 | check glyph on count-complete fill |

### NAVY light (seed #1E3A5F)

| Foreground | Background | Ratio | Needs | Use |
|---|---|---|---|---|
| `onSurface` #1a1c1e | `surface` #faf9fd | 16.30:1 pass | 4.5:1 | body text |
| `onSurfaceVariant` #43474e | `surface` #faf9fd | 8.90:1 pass | 4.5:1 | secondary text |
| `onSurfaceVariant` #43474e | `surfaceContainerHighest` #e3e2e6 | 7.24:1 pass | 4.5:1 | secondary text on cards |
| `onSurface` #1a1c1e | `surfaceContainerLow` #f4f3f7 | 15.47:1 pass | 4.5:1 | text on dua cards |
| `primary` #3d5f90 | `surface` #faf9fd | 6.19:1 pass | 4.5:1 | text buttons / links |
| `onPrimary` #ffffff | `primary` #3d5f90 | 6.49:1 pass | 4.5:1 | filled buttons |
| `onPrimaryContainer` #234776 | `primaryContainer` #d5e3ff | 7.28:1 pass | 4.5:1 | tonal buttons, badges |
| `onSecondaryContainer` #3d4758 | `secondaryContainer` #d9e3f8 | 7.27:1 pass | 4.5:1 | selected nav pill, chips |
| `onTertiaryContainer` #553f5d | `tertiaryContainer` #f7d8ff | 7.19:1 pass | 4.5:1 | tier badge |
| `onErrorContainer` #93000a | `errorContainer` #ffdad6 | 7.24:1 pass | 4.5:1 | prohibited-time banner |
| `outline` #74777f | `surface` #faf9fd | 4.27:1 pass | 3:1 | component boundaries |
| `onHighlightFill` #241a00 | `highlightFill` #ffe08e | 13.33:1 pass | 4.5:1 | Arabic text on active-phrase fill |
| `highlightIndicator` #3d5f90 | `surface` #faf9fd | 6.19:1 pass | 3:1 | active-phrase underline |
| `highlightIndicator` #3d5f90 | `highlightFill` #ffe08e | 5.04:1 pass | 3:1 | underline on its own fill |
| `onCompleteFill` #241a00 | `completeFill` #c9a227 | 7.10:1 pass | 3:1 | check glyph on count-complete fill |

### NAVY dark (seed #1E3A5F)

| Foreground | Background | Ratio | Needs | Use |
|---|---|---|---|---|
| `onSurface` #e2e2e5 | `surface` #141618 | 14.03:1 pass | 4.5:1 | body text |
| `onSurfaceVariant` #c4c6cf | `surface` #141618 | 10.65:1 pass | 4.5:1 | secondary text |
| `onSurfaceVariant` #c4c6cf | `surfaceContainerHighest` #333537 | 7.23:1 pass | 4.5:1 | secondary text on cards |
| `onSurface` #e2e2e5 | `surfaceContainerLow` #1a1c1e | 13.22:1 pass | 4.5:1 | text on dua cards |
| `primary` #a6c8ff | `surface` #141618 | 10.65:1 pass | 4.5:1 | text buttons / links |
| `onPrimary` #02315e | `primary` #a6c8ff | 7.69:1 pass | 4.5:1 | filled buttons |
| `onPrimaryContainer` #d5e3ff | `primaryContainer` #234776 | 7.28:1 pass | 4.5:1 | tonal buttons, badges |
| `onSecondaryContainer` #d9e3f8 | `secondaryContainer` #3d4758 | 7.27:1 pass | 4.5:1 | selected nav pill, chips |
| `onTertiaryContainer` #f7d8ff | `tertiaryContainer` #553f5d | 7.19:1 pass | 4.5:1 | tier badge |
| `onErrorContainer` #ffdad6 | `errorContainer` #93000a | 7.24:1 pass | 4.5:1 | prohibited-time banner |
| `outline` #8d9199 | `surface` #141618 | 5.74:1 pass | 3:1 | component boundaries |
| `onHighlightFill` #ffe08e | `highlightFill` #584400 | 7.27:1 pass | 4.5:1 | Arabic text on active-phrase fill |
| `highlightIndicator` #c9a227 | `surface` #141618 | 7.50:1 pass | 3:1 | active-phrase underline |
| `highlightIndicator` #c9a227 | `highlightFill` #584400 | 3.87:1 pass | 3:1 | underline on its own fill |
| `onCompleteFill` #241a00 | `completeFill` #c9a227 | 7.10:1 pass | 3:1 | check glyph on count-complete fill |

### FOREST light (seed #2F5D3A)

| Foreground | Background | Ratio | Needs | Use |
|---|---|---|---|---|
| `onSurface` #1a1c19 | `surface` #f9faf4 | 16.35:1 pass | 4.5:1 | body text |
| `onSurfaceVariant` #414941 | `surface` #f9faf4 | 8.88:1 pass | 4.5:1 | secondary text |
| `onSurfaceVariant` #414941 | `surfaceContainerHighest` #e2e3dd | 7.22:1 pass | 4.5:1 | secondary text on cards |
| `onSurface` #1a1c19 | `surfaceContainerLow` #f3f4ee | 15.51:1 pass | 4.5:1 | text on dua cards |
| `primary` #326940 | `surface` #f9faf4 | 6.19:1 pass | 4.5:1 | text buttons / links |
| `onPrimary` #ffffff | `primary` #326940 | 6.50:1 pass | 4.5:1 | filled buttons |
| `onPrimaryContainer` #18512b | `primaryContainer` #b5f1bd | 7.23:1 pass | 4.5:1 | tonal buttons, badges |
| `onSecondaryContainer` #394b3b | `secondaryContainer` #d3e8d2 | 7.24:1 pass | 4.5:1 | selected nav pill, chips |
| `onTertiaryContainer` #204d55 | `tertiaryContainer` #bdeaf4 | 7.20:1 pass | 4.5:1 | tier badge |
| `onErrorContainer` #93000a | `errorContainer` #ffdad6 | 7.24:1 pass | 4.5:1 | prohibited-time banner |
| `outline` #717970 | `surface` #f9faf4 | 4.28:1 pass | 3:1 | component boundaries |
| `onHighlightFill` #241a00 | `highlightFill` #ffe08e | 13.33:1 pass | 4.5:1 | Arabic text on active-phrase fill |
| `highlightIndicator` #326940 | `surface` #f9faf4 | 6.19:1 pass | 3:1 | active-phrase underline |
| `highlightIndicator` #326940 | `highlightFill` #ffe08e | 5.05:1 pass | 3:1 | underline on its own fill |
| `onCompleteFill` #241a00 | `completeFill` #c9a227 | 7.10:1 pass | 3:1 | check glyph on count-complete fill |

### FOREST dark (seed #2F5D3A)

| Foreground | Background | Ratio | Needs | Use |
|---|---|---|---|---|
| `onSurface` #e1e3de | `surface` #131613 | 14.10:1 pass | 4.5:1 | body text |
| `onSurfaceVariant` #c1c9be | `surface` #131613 | 10.74:1 pass | 4.5:1 | secondary text |
| `onSurfaceVariant` #c1c9be | `surfaceContainerHighest` #333632 | 7.21:1 pass | 4.5:1 | secondary text on cards |
| `onSurface` #e1e3de | `surfaceContainerLow` #191c19 | 13.30:1 pass | 4.5:1 | text on dua cards |
| `primary` #99d4a2 | `surface` #131613 | 10.67:1 pass | 4.5:1 | text buttons / links |
| `onPrimary` #003918 | `primary` #99d4a2 | 7.69:1 pass | 4.5:1 | filled buttons |
| `onPrimaryContainer` #b5f1bd | `primaryContainer` #18512b | 7.23:1 pass | 4.5:1 | tonal buttons, badges |
| `onSecondaryContainer` #d3e8d2 | `secondaryContainer` #394b3b | 7.24:1 pass | 4.5:1 | selected nav pill, chips |
| `onTertiaryContainer` #bdeaf4 | `tertiaryContainer` #204d55 | 7.20:1 pass | 4.5:1 | tier badge |
| `onErrorContainer` #ffdad6 | `errorContainer` #93000a | 7.24:1 pass | 4.5:1 | prohibited-time banner |
| `outline` #8b9389 | `surface` #131613 | 5.76:1 pass | 3:1 | component boundaries |
| `onHighlightFill` #ffe08e | `highlightFill` #584400 | 7.27:1 pass | 4.5:1 | Arabic text on active-phrase fill |
| `highlightIndicator` #c9a227 | `surface` #131613 | 7.54:1 pass | 3:1 | active-phrase underline |
| `highlightIndicator` #c9a227 | `highlightFill` #584400 | 3.87:1 pass | 3:1 | underline on its own fill |
| `onCompleteFill` #241a00 | `completeFill` #c9a227 | 7.10:1 pass | 3:1 | check glyph on count-complete fill |

### SLATE light (seed #4A5560)

| Foreground | Background | Ratio | Needs | Use |
|---|---|---|---|---|
| `onSurface` #1a1c1e | `surface` #f9f9fc | 16.26:1 pass | 4.5:1 | body text |
| `onSurfaceVariant` #474748 | `surface` #f9f9fc | 8.83:1 pass | 4.5:1 | secondary text |
| `onSurfaceVariant` #474748 | `surfaceContainerHighest` #e2e2e5 | 7.18:1 pass | 4.5:1 | secondary text on cards |
| `onSurface` #1a1c1e | `surfaceContainerLow` #f3f3f6 | 15.43:1 pass | 4.5:1 | text on dua cards |
| `primary` #555f6a | `surface` #f9f9fc | 6.18:1 pass | 4.5:1 | text buttons / links |
| `onPrimary` #ffffff | `primary` #555f6a | 6.50:1 pass | 4.5:1 | filled buttons |
| `onPrimaryContainer` #3e4852 | `primaryContainer` #d9e4f0 | 7.24:1 pass | 4.5:1 | tonal buttons, badges |
| `onSecondaryContainer` #42474e | `secondaryContainer` #dee3eb | 7.26:1 pass | 4.5:1 | selected nav pill, chips |
| `onTertiaryContainer` #394857 | `tertiaryContainer` #d4e4f6 | 7.25:1 pass | 4.5:1 | tier badge |
| `onErrorContainer` #93000a | `errorContainer` #ffdad6 | 7.24:1 pass | 4.5:1 | prohibited-time banner |
| `outline` #777778 | `surface` #f9f9fc | 4.26:1 pass | 3:1 | component boundaries |
| `onHighlightFill` #241a00 | `highlightFill` #ffe08e | 13.33:1 pass | 4.5:1 | Arabic text on active-phrase fill |
| `highlightIndicator` #555f6a | `surface` #f9f9fc | 6.18:1 pass | 3:1 | active-phrase underline |
| `highlightIndicator` #555f6a | `highlightFill` #ffe08e | 5.05:1 pass | 3:1 | underline on its own fill |
| `onCompleteFill` #241a00 | `completeFill` #c9a227 | 7.10:1 pass | 3:1 | check glyph on count-complete fill |

### SLATE dark (seed #4A5560)

| Foreground | Background | Ratio | Needs | Use |
|---|---|---|---|---|
| `onSurface` #e2e2e5 | `surface` #141618 | 14.03:1 pass | 4.5:1 | body text |
| `onSurfaceVariant` #c8c6c7 | `surface` #141618 | 10.67:1 pass | 4.5:1 | secondary text |
| `onSurfaceVariant` #c8c6c7 | `surfaceContainerHighest` #333537 | 7.25:1 pass | 4.5:1 | secondary text on cards |
| `onSurface` #e2e2e5 | `surfaceContainerLow` #1a1c1e | 13.22:1 pass | 4.5:1 | text on dua cards |
| `primary` #bdc8d4 | `surface` #141618 | 10.69:1 pass | 4.5:1 | text buttons / links |
| `onPrimary` #27313b | `primary` #bdc8d4 | 7.79:1 pass | 4.5:1 | filled buttons |
| `onPrimaryContainer` #d9e4f0 | `primaryContainer` #3e4852 | 7.24:1 pass | 4.5:1 | tonal buttons, badges |
| `onSecondaryContainer` #dee3eb | `secondaryContainer` #42474e | 7.26:1 pass | 4.5:1 | selected nav pill, chips |
| `onTertiaryContainer` #d4e4f6 | `tertiaryContainer` #394857 | 7.25:1 pass | 4.5:1 | tier badge |
| `onErrorContainer` #ffdad6 | `errorContainer` #93000a | 7.24:1 pass | 4.5:1 | prohibited-time banner |
| `outline` #919091 | `surface` #141618 | 5.70:1 pass | 3:1 | component boundaries |
| `onHighlightFill` #ffe08e | `highlightFill` #584400 | 7.27:1 pass | 4.5:1 | Arabic text on active-phrase fill |
| `highlightIndicator` #c9a227 | `surface` #141618 | 7.50:1 pass | 3:1 | active-phrase underline |
| `highlightIndicator` #c9a227 | `highlightFill` #584400 | 3.87:1 pass | 3:1 | underline on its own fill |
| `onCompleteFill` #241a00 | `completeFill` #c9a227 | 7.10:1 pass | 3:1 | check glyph on count-complete fill |

### OLIVE light (seed #5F6131)

| Foreground | Background | Ratio | Needs | Use |
|---|---|---|---|---|
| `onSurface` #1c1c17 | `surface` #fdf9f0 | 16.28:1 pass | 4.5:1 | body text |
| `onSurfaceVariant` #48473b | `surface` #fdf9f0 | 8.92:1 pass | 4.5:1 | secondary text |
| `onSurfaceVariant` #48473b | `surfaceContainerHighest` #e6e2d9 | 7.25:1 pass | 4.5:1 | secondary text on cards |
| `onSurface` #1c1c17 | `surfaceContainerLow` #f7f3ea | 15.44:1 pass | 4.5:1 | text on dua cards |
| `primary` #5f621a | `surface` #fdf9f0 | 6.15:1 pass | 4.5:1 | text buttons / links |
| `onPrimary` #ffffff | `primary` #5f621a | 6.46:1 pass | 4.5:1 | filled buttons |
| `onPrimaryContainer` #474a01 | `primaryContainer` #e5e891 | 7.24:1 pass | 4.5:1 | tonal buttons, badges |
| `onSecondaryContainer` #47482d | `secondaryContainer` #e5e5c0 | 7.30:1 pass | 4.5:1 | selected nav pill, chips |
| `onTertiaryContainer` #244e41 | `tertiaryContainer` #bfecda | 7.24:1 pass | 4.5:1 | tier badge |
| `onErrorContainer` #93000a | `errorContainer` #ffdad6 | 7.24:1 pass | 4.5:1 | prohibited-time banner |
| `outline` #797869 | `surface` #fdf9f0 | 4.25:1 pass | 3:1 | component boundaries |
| `onHighlightFill` #241a00 | `highlightFill` #ffe08e | 13.33:1 pass | 4.5:1 | Arabic text on active-phrase fill |
| `highlightIndicator` #5f621a | `surface` #fdf9f0 | 6.15:1 pass | 3:1 | active-phrase underline |
| `highlightIndicator` #5f621a | `highlightFill` #ffe08e | 5.02:1 pass | 3:1 | underline on its own fill |
| `onCompleteFill` #241a00 | `completeFill` #c9a227 | 7.10:1 pass | 3:1 | check glyph on count-complete fill |

### OLIVE dark (seed #5F6131)

| Foreground | Background | Ratio | Needs | Use |
|---|---|---|---|---|
| `onSurface` #e5e2da | `surface` #161611 | 14.02:1 pass | 4.5:1 | body text |
| `onSurfaceVariant` #c9c7b6 | `surface` #161611 | 10.66:1 pass | 4.5:1 | secondary text |
| `onSurfaceVariant` #c9c7b6 | `surfaceContainerHighest` #35352f | 7.24:1 pass | 4.5:1 | secondary text on cards |
| `onSurface` #e5e2da | `surfaceContainerLow` #1c1c17 | 13.21:1 pass | 4.5:1 | text on dua cards |
| `primary` #c8cc78 | `surface` #161611 | 10.69:1 pass | 4.5:1 | text buttons / links |
| `onPrimary` #313300 | `primary` #c8cc78 | 7.71:1 pass | 4.5:1 | filled buttons |
| `onPrimaryContainer` #e5e891 | `primaryContainer` #474a01 | 7.24:1 pass | 4.5:1 | tonal buttons, badges |
| `onSecondaryContainer` #e5e5c0 | `secondaryContainer` #47482d | 7.30:1 pass | 4.5:1 | selected nav pill, chips |
| `onTertiaryContainer` #bfecda | `tertiaryContainer` #244e41 | 7.24:1 pass | 4.5:1 | tier badge |
| `onErrorContainer` #ffdad6 | `errorContainer` #93000a | 7.24:1 pass | 4.5:1 | prohibited-time banner |
| `outline` #939182 | `surface` #161611 | 5.72:1 pass | 3:1 | component boundaries |
| `onHighlightFill` #ffe08e | `highlightFill` #584400 | 7.27:1 pass | 4.5:1 | Arabic text on active-phrase fill |
| `highlightIndicator` #c9a227 | `surface` #161611 | 7.50:1 pass | 3:1 | active-phrase underline |
| `highlightIndicator` #c9a227 | `highlightFill` #584400 | 3.87:1 pass | 3:1 | underline on its own fill |
| `onCompleteFill` #241a00 | `completeFill` #c9a227 | 7.10:1 pass | 3:1 | check glyph on count-complete fill |

### ROSE light (seed #A8436A)

| Foreground | Background | Ratio | Needs | Use |
|---|---|---|---|---|
| `onSurface` #1e1b1b | `surface` #fff8f8 | 16.32:1 pass | 4.5:1 | body text |
| `onSurfaceVariant` #514347 | `surface` #fff8f8 | 8.93:1 pass | 4.5:1 | secondary text |
| `onSurfaceVariant` #514347 | `surfaceContainerHighest` #e8e1e1 | 7.26:1 pass | 4.5:1 | secondary text on cards |
| `onSurface` #1e1b1b | `surfaceContainerLow` #faf2f2 | 15.51:1 pass | 4.5:1 | text on dua cards |
| `primary` #8c4a60 | `surface` #fff8f8 | 6.14:1 pass | 4.5:1 | text buttons / links |
| `onPrimary` #ffffff | `primary` #8c4a60 | 6.43:1 pass | 4.5:1 | filled buttons |
| `onPrimaryContainer` #703349 | `primaryContainer` #ffd9e2 | 7.21:1 pass | 4.5:1 | tonal buttons, badges |
| `onSecondaryContainer` #5a3f47 | `secondaryContainer` #ffd9e2 | 7.28:1 pass | 4.5:1 | selected nav pill, chips |
| `onTertiaryContainer` #623f20 | `tertiaryContainer` #ffdcc2 | 7.23:1 pass | 4.5:1 | tier badge |
| `onErrorContainer` #93000a | `errorContainer` #ffdad6 | 7.24:1 pass | 4.5:1 | prohibited-time banner |
| `outline` #837377 | `surface` #fff8f8 | 4.28:1 pass | 3:1 | component boundaries |
| `onHighlightFill` #241a00 | `highlightFill` #ffe08e | 13.33:1 pass | 4.5:1 | Arabic text on active-phrase fill |
| `highlightIndicator` #8c4a60 | `surface` #fff8f8 | 6.14:1 pass | 3:1 | active-phrase underline |
| `highlightIndicator` #8c4a60 | `highlightFill` #ffe08e | 5.00:1 pass | 3:1 | underline on its own fill |
| `onCompleteFill` #241a00 | `completeFill` #c9a227 | 7.10:1 pass | 3:1 | check glyph on count-complete fill |

### ROSE dark (seed #A8436A)

| Foreground | Background | Ratio | Needs | Use |
|---|---|---|---|---|
| `onSurface` #ecdfe0 | `surface` #1a1415 | 14.03:1 pass | 4.5:1 | body text |
| `onSurfaceVariant` #d5c2c6 | `surface` #1a1415 | 10.70:1 pass | 4.5:1 | secondary text |
| `onSurfaceVariant` #d5c2c6 | `surfaceContainerHighest` #3a3334 | 7.26:1 pass | 4.5:1 | secondary text on cards |
| `onSurface` #ecdfe0 | `surfaceContainerLow` #201a1b | 13.22:1 pass | 4.5:1 | text on dua cards |
| `primary` #ffb0c8 | `surface` #1a1415 | 10.65:1 pass | 4.5:1 | text buttons / links |
| `onPrimary` #541d32 | `primary` #ffb0c8 | 7.69:1 pass | 4.5:1 | filled buttons |
| `onPrimaryContainer` #ffd9e2 | `primaryContainer` #703349 | 7.21:1 pass | 4.5:1 | tonal buttons, badges |
| `onSecondaryContainer` #ffd9e2 | `secondaryContainer` #5a3f47 | 7.28:1 pass | 4.5:1 | selected nav pill, chips |
| `onTertiaryContainer` #ffdcc2 | `tertiaryContainer` #623f20 | 7.23:1 pass | 4.5:1 | tier badge |
| `onErrorContainer` #ffdad6 | `errorContainer` #93000a | 7.24:1 pass | 4.5:1 | prohibited-time banner |
| `outline` #9e8c90 | `surface` #1a1415 | 5.72:1 pass | 3:1 | component boundaries |
| `onHighlightFill` #ffe08e | `highlightFill` #584400 | 7.27:1 pass | 4.5:1 | Arabic text on active-phrase fill |
| `highlightIndicator` #c9a227 | `surface` #1a1415 | 7.52:1 pass | 3:1 | active-phrase underline |
| `highlightIndicator` #c9a227 | `highlightFill` #584400 | 3.87:1 pass | 3:1 | underline on its own fill |
| `onCompleteFill` #241a00 | `completeFill` #c9a227 | 7.10:1 pass | 3:1 | check glyph on count-complete fill |

### LAVENDER light (seed #7356A6)

| Foreground | Background | Ratio | Needs | Use |
|---|---|---|---|---|
| `onSurface` #1d1b1e | `surface` #fef8fc | 16.33:1 pass | 4.5:1 | body text |
| `onSurfaceVariant` #49454e | `surface` #fef8fc | 8.93:1 pass | 4.5:1 | secondary text |
| `onSurfaceVariant` #49454e | `surfaceContainerHighest` #e6e1e5 | 7.25:1 pass | 4.5:1 | secondary text on cards |
| `onSurface` #1d1b1e | `surfaceContainerLow` #f8f2f6 | 15.49:1 pass | 4.5:1 | text on dua cards |
| `primary` #69548d | `surface` #fef8fc | 6.16:1 pass | 4.5:1 | text buttons / links |
| `onPrimary` #ffffff | `primary` #69548d | 6.45:1 pass | 4.5:1 | filled buttons |
| `onPrimaryContainer` #503c74 | `primaryContainer` #ebdcff | 7.24:1 pass | 4.5:1 | tonal buttons, badges |
| `onSecondaryContainer` #4b4358 | `secondaryContainer` #eadef7 | 7.26:1 pass | 4.5:1 | selected nav pill, chips |
| `onTertiaryContainer` #643b45 | `tertiaryContainer` #ffd9e0 | 7.21:1 pass | 4.5:1 | tier badge |
| `onErrorContainer` #93000a | `errorContainer` #ffdad6 | 7.24:1 pass | 4.5:1 | prohibited-time banner |
| `outline` #7a757f | `surface` #fef8fc | 4.28:1 pass | 3:1 | component boundaries |
| `onHighlightFill` #241a00 | `highlightFill` #ffe08e | 13.33:1 pass | 4.5:1 | Arabic text on active-phrase fill |
| `highlightIndicator` #69548d | `surface` #fef8fc | 6.16:1 pass | 3:1 | active-phrase underline |
| `highlightIndicator` #69548d | `highlightFill` #ffe08e | 5.01:1 pass | 3:1 | underline on its own fill |
| `onCompleteFill` #241a00 | `completeFill` #c9a227 | 7.10:1 pass | 3:1 | check glyph on count-complete fill |

### LAVENDER dark (seed #7356A6)

| Foreground | Background | Ratio | Needs | Use |
|---|---|---|---|---|
| `onSurface` #e7e1e5 | `surface` #171518 | 14.09:1 pass | 4.5:1 | body text |
| `onSurfaceVariant` #cbc4cf | `surface` #171518 | 10.66:1 pass | 4.5:1 | secondary text |
| `onSurfaceVariant` #cbc4cf | `surfaceContainerHighest` #373437 | 7.22:1 pass | 4.5:1 | secondary text on cards |
| `onSurface` #e7e1e5 | `surfaceContainerLow` #1d1b1e | 13.28:1 pass | 4.5:1 | text on dua cards |
| `primary` #d4bbfc | `surface` #171518 | 10.64:1 pass | 4.5:1 | text buttons / links |
| `onPrimary` #39255c | `primary` #d4bbfc | 7.73:1 pass | 4.5:1 | filled buttons |
| `onPrimaryContainer` #ebdcff | `primaryContainer` #503c74 | 7.24:1 pass | 4.5:1 | tonal buttons, badges |
| `onSecondaryContainer` #eadef7 | `secondaryContainer` #4b4358 | 7.26:1 pass | 4.5:1 | selected nav pill, chips |
| `onTertiaryContainer` #ffd9e0 | `tertiaryContainer` #643b45 | 7.21:1 pass | 4.5:1 | tier badge |
| `onErrorContainer` #ffdad6 | `errorContainer` #93000a | 7.24:1 pass | 4.5:1 | prohibited-time banner |
| `outline` #948e99 | `surface` #171518 | 5.69:1 pass | 3:1 | component boundaries |
| `onHighlightFill` #ffe08e | `highlightFill` #584400 | 7.27:1 pass | 4.5:1 | Arabic text on active-phrase fill |
| `highlightIndicator` #c9a227 | `surface` #171518 | 7.50:1 pass | 3:1 | active-phrase underline |
| `highlightIndicator` #c9a227 | `highlightFill` #584400 | 3.87:1 pass | 3:1 | underline on its own fill |
| `onCompleteFill` #241a00 | `completeFill` #c9a227 | 7.10:1 pass | 3:1 | check glyph on count-complete fill |

### PEACH light (seed #C0674A)

| Foreground | Background | Ratio | Needs | Use |
|---|---|---|---|---|
| `onSurface` #1e1b1a | `surface` #fff8f6 | 16.31:1 pass | 4.5:1 | body text |
| `onSurfaceVariant` #53433f | `surface` #fff8f6 | 8.92:1 pass | 4.5:1 | secondary text |
| `onSurfaceVariant` #53433f | `surfaceContainerHighest` #e9e1de | 7.26:1 pass | 4.5:1 | secondary text on cards |
| `onSurface` #1e1b1a | `surfaceContainerLow` #faf2ef | 15.50:1 pass | 4.5:1 | text on dua cards |
| `primary` #8f4c36 | `surface` #fff8f6 | 6.15:1 pass | 4.5:1 | text buttons / links |
| `onPrimary` #ffffff | `primary` #8f4c36 | 6.45:1 pass | 4.5:1 | filled buttons |
| `onPrimaryContainer` #723521 | `primaryContainer` #ffdbd0 | 7.25:1 pass | 4.5:1 | tonal buttons, badges |
| `onSecondaryContainer` #5d4037 | `secondaryContainer` #ffdbd0 | 7.23:1 pass | 4.5:1 | selected nav pill, chips |
| `onTertiaryContainer` #52461a | `tertiaryContainer` #f4e2a7 | 7.24:1 pass | 4.5:1 | tier badge |
| `onErrorContainer` #93000a | `errorContainer` #ffdad6 | 7.24:1 pass | 4.5:1 | prohibited-time banner |
| `outline` #85736e | `surface` #fff8f6 | 4.28:1 pass | 3:1 | component boundaries |
| `onHighlightFill` #241a00 | `highlightFill` #ffe08e | 13.33:1 pass | 4.5:1 | Arabic text on active-phrase fill |
| `highlightIndicator` #8f4c36 | `surface` #fff8f6 | 6.15:1 pass | 3:1 | active-phrase underline |
| `highlightIndicator` #8f4c36 | `highlightFill` #ffe08e | 5.01:1 pass | 3:1 | underline on its own fill |
| `onCompleteFill` #241a00 | `completeFill` #c9a227 | 7.10:1 pass | 3:1 | check glyph on count-complete fill |

### PEACH dark (seed #C0674A)

| Foreground | Background | Ratio | Needs | Use |
|---|---|---|---|---|
| `onSurface` #ede0dc | `surface` #1a1412 | 14.14:1 pass | 4.5:1 | body text |
| `onSurfaceVariant` #d8c2bc | `surface` #1a1412 | 10.72:1 pass | 4.5:1 | secondary text |
| `onSurfaceVariant` #d8c2bc | `surfaceContainerHighest` #3b3331 | 7.26:1 pass | 4.5:1 | secondary text on cards |
| `onSurface` #ede0dc | `surfaceContainerLow` #201a18 | 13.33:1 pass | 4.5:1 | text on dua cards |
| `primary` #ffb59e | `surface` #1a1412 | 10.72:1 pass | 4.5:1 | text buttons / links |
| `onPrimary` #55200d | `primary` #ffb59e | 7.73:1 pass | 4.5:1 | filled buttons |
| `onPrimaryContainer` #ffdbd0 | `primaryContainer` #723521 | 7.25:1 pass | 4.5:1 | tonal buttons, badges |
| `onSecondaryContainer` #ffdbd0 | `secondaryContainer` #5d4037 | 7.23:1 pass | 4.5:1 | selected nav pill, chips |
| `onTertiaryContainer` #f4e2a7 | `tertiaryContainer` #52461a | 7.24:1 pass | 4.5:1 | tier badge |
| `onErrorContainer` #ffdad6 | `errorContainer` #93000a | 7.24:1 pass | 4.5:1 | prohibited-time banner |
| `outline` #a08d87 | `surface` #1a1412 | 5.77:1 pass | 3:1 | component boundaries |
| `onHighlightFill` #ffe08e | `highlightFill` #584400 | 7.27:1 pass | 4.5:1 | Arabic text on active-phrase fill |
| `highlightIndicator` #c9a227 | `surface` #1a1412 | 7.53:1 pass | 3:1 | active-phrase underline |
| `highlightIndicator` #c9a227 | `highlightFill` #584400 | 3.87:1 pass | 3:1 | underline on its own fill |
| `onCompleteFill` #241a00 | `completeFill` #c9a227 | 7.10:1 pass | 3:1 | check glyph on count-complete fill |

## Glow and grain

Behind the app shell (`Modifier.glowBackground`, in `AppRoot`, inside the glass backdrop layer so the glass refracts it) sits a static soft glow of `primary`: one at the top (centre 30% from the left, 120% of the width wide, 55% of the height tall, peak alpha 0.22 dark / 0.14 light) and a weaker one at the bottom (70% from the left, alpha x0.7), plus a fine fixed-seed grey grain (about 4%) against banding. It follows the colour theme and Wallpaper colours. On the SOLID glass tier nothing is drawn. `GlowContrastTest` checks `onSurface` and `onSurfaceVariant` at the glow peak, 4.5:1.

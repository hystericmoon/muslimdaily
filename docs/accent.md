# Third accent colour (the 10 of 60:30:10)

Since 1.30.0 the accent is `colorScheme.tertiary` of the selected `ColorTheme` (with
`onTertiary`, `tertiaryContainer` and `onTertiaryContainer` as its container pair). It is exposed as
`AdwamTheme.colors.accent`, `onAccent`, `accentContainer` and `onAccentContainer`.

- Rule: the accent means "this is happening now" only (the countdown, the Now chip, the current
  prayer). `primary` is for things you tap. Never use it for body or Arabic text, errors or counts.
- In Monochrome it is a grey, so "now" also uses a filled dot and bold text.
- Contrast (WCAG AA, 4.5:1) is checked for every theme in `ExtendedColorsContrastTest`.
- The old per-palette table and `tools/accent_palette.py` are gone (see `docs/history.md`).

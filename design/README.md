# :design module (formerly haho-design)

A Jetpack Compose design system for haho apps: liquid glass over a flat background with a
soft glow, 16 seed colour themes in light and dark plus the phone's wallpaper colours, Google Sans
Flex, pill buttons, outlined chips, large rounded cards, and "Reduce transparency", where every
surface is opaque. Every text pairing is tested to WCAG 2.2 AA.

This is the `:design` module of Adwam. It started as the shared haho-design library (v0.2.0, also used
by Smol) and was copied in on 24 Nov 2026 so Adwam can be redesigned without coordinating a second
repo. It is no longer published and takes no changes from haho-design. The rules for designing
screens with it are in [DESIGN.md](DESIGN.md).

- Package `id.haho.design`, Android library, Kotlin, Compose, Material 3.
- minSdk 26, compileSdk 37. AGP 9.4.1, Kotlin 2.3.21, Compose BOM 2026.09.00 (from `gradle/libs.versions.toml`).
- One runtime dependency besides Compose: `com.materialkolor:material-color-utilities` 4.1.1,
  used to build each theme's scheme from its seed.

## What's inside

| Package | Contents |
|---|---|
| `theme` | `HahoTheme`, `ThemeMode`, `ColorTheme` (16 seeds and Wallpaper), `StatusColors` (`HahoTheme.status`), `WaslColors` (`HahoTheme.wasl`), `colorSchemeFor`, `HahoTypography` / `hahoTypography`, `GoogleSansFlex`, `HahoShapes`, `Spacing`, `Dimens`, `Motion` |
| `glass` | `GlassColors` / `Glass.colors` / `glassColors`, `GlassBackdrop`, `GlassCard`, glass buttons (incl. `GlassOutlinedIconButton`), FAB, bottom sheet, dialog, `DockedBar`, segmented colours, press/enter/pop motion modifiers |
| `component` | `ExpressiveScreen`, `ExpressiveTopBar`, `SectionHeader`, `EmptyState`, `ListGroup` / `ListGroupItem`, `ListRow`, settings rows (navigation, info, switch, radio, stepper, segmented), `CheckRow`, `HahoFilterChip`, `HahoAssistChip`, `HahoOptionChip`, `HahoSegmentTrack` / `HahoSegment`, `HahoTextField`, `OpenSourceNoticesDialog`, `Badge`, `InfoNote`, previews |

## Usage

```kotlin
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HahoTheme(
                colorTheme = ColorTheme.MONOCHROME,
                themeMode = ThemeMode.SYSTEM,
                glass = true,
            ) {
                GlassBackdrop {
                    ExpressiveScreen(title = "Settings", onBack = ::finish) {
                        LazyColumn {
                            item {
                                SectionHeader("Appearance")
                                ListGroup(Modifier.padding(horizontal = 16.dp)) {
                                    item("Colour", supporting = "Teal", onClick = { /* … */ })
                                }
                            }
                            item {
                                GlassCard(Modifier.padding(HahoTheme.dimens.screenGutter)) {
                                    GlassButton(onClick = { /* … */ }) { Text("Save") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
```

## Build and test

```
./gradlew :design:testDebugUnitTest :design:lintDebug
```

- `ColorThemeContrastTest`, `GlassContrastTest`, `GlowContrastTest`, `StatusContrastTest`,
  `WaslContrastTest`: contrast in every seeded theme, light and dark (what each checks:
  `docs/design-tokens.md`).
- `ColorThemeTest`: theme order, names and fallbacks. `TokensTest`: motion stagger, type scale,
  opaque base roles. The rest cover shapes, the dock, sliders and liquid motion.

A theme is one seed in `ColorTheme` (`theme/ColorSchemes.kt`); schemes are built at run time.

## Stays in Adwam

Religion- and Adwam-specific parts are deliberately not in this library:

- `ArabicTypography`, `ArabicFont`, the Arabic font families and `ArabicText`.
- The active-phrase highlight and count-complete colours (`ExtendedColors`: highlightFill,
  onHighlightFill, highlightIndicator, completeFill, onCompleteFill).
- `TierBadge` and the `Tier` model.
- Adwam-only sizes (player main button, completion disc, highlight underline, timeline dot,
  placeholder word height).
- Adwam's strings; the library ships only a few generic strings (English and Indonesian).

## Licences

- Google Sans Flex: SIL Open Font License 1.1 (`res/font/haho_google_sans_flex.ttf`, unmodified).
  Apps that ship it should list the licence in their open-source notices.
- Bundled icons: Material Symbols (Apache 2.0).
- Library code: no licence chosen yet, although the repo is public.

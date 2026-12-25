# Overhaul prototype (design only, not shipped)

Full-size (360 × 780 dp) tappable prototype of the overhaul, "Wasl" direction, light and dark.
Published page: https://claude.ai/artifact/BgbnhzJ244nj1Jiufzr51s

    python3 tools/prototype/build.py . tools/prototype/template.html /tmp/adwam-prototype.html

`template.html` holds the design and holds no religious text. `build.py` injects the Arabic,
translations, transliteration, counts, sources and gradings from `content/duas.json`, the
occasions from `content/taxonomy.json`, the rawatib from `content/rawatib.json`, and the app's
own strings (fasting evidence included) from `app/src/main/res/values/strings.xml`.
Prayer times are computed in the page for Jakarta (approximate, prototype only). The built file
is not committed; republish it to the URL above.

Palettes: `palettes.json` holds the app's eight palette slots (TEAL … PEACH), each with `before` (the app's current tokens) and `after` (the refreshed palette), light and dark, six time-of-day tints. A flat `palettes` list still works.
Check contrast with `python3 tools/prototype/check_palettes.py tools/prototype/palettes.json`.
With slots the build adds the current-vs-updated comparison section, a Palette + Version control, and a colour picker on the phone's Tampilan screen (page: https://claude.ai/artifact/Mr34FA3hXZcEdFxbGQXP8F).

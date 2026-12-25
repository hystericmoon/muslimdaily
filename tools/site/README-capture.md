# Phone screenshots for the old website

Only for `site/` (github.io), which goes away at launch. The new site (`site3d/`) makes its screens without
a phone: `tools/site3d/README.md`.

`capture_phone.py` drives the Adwam app on a real phone over USB and takes the website screenshots:
the main screens in light and dark, and every colour theme in light and dark. It switches the app's
own Mode and Colour in Settings > Display and puts them back at the end.

## One-time setup (Mac)

1. Install Homebrew's Android tools (gives you `adb`):

```bash
brew install --cask android-platform-tools
```

2. On the Galaxy A55: Settings > About phone > Software information, tap **Build number** 7 times.
   Then Settings > Developer options > turn on **USB debugging**.
3. Connect the phone with a USB cable. Unlock it and accept the **Allow USB debugging?** prompt
   (tick "Always allow"). Check that the phone is listed as `device`:

```bash
adb devices
```

4. Download the script:

```bash
curl -O https://raw.githubusercontent.com/hystericmoon/muslimdaily/main/tools/site/capture_phone.py
```

## Before you run

- Install the Adwam app (`id.haho.adwam`). Use the debug build? Add `--package id.haho.adwam.debug`.
- Put the Adwam widget on the home screen (the home-screen shots show it as it is).
- Keep the phone unlocked, screen on, and don't touch it while the script runs.
  Set Settings > Display > Screen timeout to 10 minutes for the run.

## Run

First see what would be shot (touches nothing):

```bash
python3 capture_phone.py --list
```

Then check that every screen can be reached (takes no shots, about a minute):

```bash
python3 capture_phone.py --check
```

Then the full run (about 80 shots, around 15 minutes). Shots go to `~/Desktop/adwam-shots/<date-time>`:

```bash
python3 capture_phone.py
```

Useful options: `--only today,home` (some screens), `--themes green,blue` (some themes),
`--delay 2.5` (slower phone), `--serial <id>` (more than one device connected), `--out <folder>`.

## What to send back

Zip the whole output folder, including `_failed` if it exists (it holds a screenshot and a UI dump
for every shot that failed), and send it with the terminal text of the final summary:

```bash
cd ~/Desktop/adwam-shots && zip -r adwam-shots.zip "$(ls -t | head -1)"
```

If `--check` reports a missing label, send that output instead; nothing else is needed.

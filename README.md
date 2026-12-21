<div align="center">

<img src="docs/logo.png" width="96" alt="Kaze" />

# Kaze

### Breathing practice with Japanese woodblock art and Yuki the fox cub

[Website](https://bigdevwhale.github.io/stillcraft/apps/kaze/) · [Download APK](https://github.com/bigdevwhale/kaze/releases/latest/download/Kaze.apk) · [Русский](README.ru.md) · [Changelog](CHANGELOG.md)

</div>

Kaze is Japanese for "wind". Pick what you need right now: calm down, fall asleep, focus or wake up, and press Start. The picture on screen grows as you breathe in and shrinks as you breathe out, so there are no seconds to count. Every finished practice brings a new ornament to Yuki's garden.

The app is in Russian. No ads, no account, no internet; everything stays on the phone. Android 9 or newer.

<p align="center">
<img src="docs/screenshots/1-home.png" width="160" alt="Home">
<img src="docs/screenshots/2-practices.png" width="160" alt="Practices">
<img src="docs/screenshots/3-practice.png" width="160" alt="A practice">
<img src="docs/screenshots/4-session.png" width="160" alt="A session">
<img src="docs/screenshots/5-garden.png" width="160" alt="Yuki's garden">
<img src="docs/screenshots/6-journal.png" width="160" alt="Journal">
</p>

## What's inside

- **15 ready rhythms.** Box breathing, 4-7-8 for sleep, long exhale, alternate nostril breathing, the physiological sigh and more, each with its own picture and a short explanation.
- **Wim Hof method.** Three guided levels and a manual mode: a series of breaths, a hold after the exhale and a recovery breath. Tap to end a hold early.
- **CO₂ and O₂ tables.** You set the hold and rest times; the app measures nothing.
- **Your own rhythm.** Set the seconds of inhale, hold, exhale and pause, make the exhale twice the inhale or lengthen the cycle each round, and preview it as a chart or a table.
- **Your own pattern.** Draw one stroke with a finger and it becomes a symmetric ornament that breathes with you.
- **Sound.** Two melodies and three nature backgrounds with separate volumes, all offline.
- **Journal.** History, a calendar, 7- and 30-day totals and an optional note on how you feel.
- **Yuki's garden.** Pet the fox cub, play a game of finding signs, and set out ornaments earned by practising. The season and time of day follow the phone's clock.
- **Two styles.** Landscapes as woodblock prints or as paintings.

## Safety

Practise sitting or lying down, without strain. Stop and breathe normally if you feel dizzy or uncomfortable. Never do breath holds or intense breathing while driving or in or near water. Sources for the hints are listed in the [Russian README](README.ru.md#безопасность).

## Build

JDK 17 or 21 (Android Studio's JBR works) and Android SDK 36.

```bash
git clone https://github.com/bigdevwhale/kaze.git
cd kaze
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

`-Prender` runs the Robolectric screen checks and saves images to `app/build/art`; `-Paudit` builds a separate Kaze QA app. Sounds come from `tools/soundscapes.py`; the image prompts are in [ART.md](ART.md).

Bugs and ideas: the StillCraft bot in the app's settings, or [issues](https://github.com/bigdevwhale/kaze/issues). Kaze is part of [Stillcraft](https://bigdevwhale.github.io/stillcraft/). MIT licence; the pictures are painted by a neural network.

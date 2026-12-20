# Aura Daily

A small native Android app (Kotlin) that puts one **teaching-presence metaphor** on your **lock screen** every day.

## What's inside

- **40 teaching metaphors**, each with a short English meaning, a Bangla line and a "Try this in class" tip.
- **15 Quran and 14 Hadith metaphors** with the Arabic text, the reference (e.g. *Quran 14:24*, *Sahih al-Bukhari 79*), an English meaning, a Bangla line and a classroom tip. The Arabic is copied from verified sources (Tanzil Quran text; hadith from the standard collections, numbered as on sunnah.com).
- **Your own metaphors**: add, edit or delete them. Arabic text and a reference are optional; with Arabic text a metaphor gets the Arabic look.

## Lock screen

- Every day at **6:00 AM** (WorkManager) the app draws today's metaphor and sets it as the **lock screen wallpaper only** (`WallpaperManager.FLAG_LOCK`). Your home screen wallpaper is untouched.
- Day 1 is the first day you open the app. Metaphors take turns day by day and loop. In Settings you choose which categories take turns (Teaching, Quran, Hadith, My own) and whether they are mixed.
- **Plan days yourself**: on any metaphor tap **Show this today**, or **Pick a day…** to put it on a future date. **Planned days** lists them; tap one to remove it. A planned day always wins over the rotation.
- **Lock screen text** (Settings): metaphor only, metaphor + Bangla line, or everything.
- **Backgrounds** (Settings), chosen separately for *Teaching & my own* and for *Quran & Hadith*: Chalkboard, Emerald & gold, Midnight & gold, Maroon & cream, Desert sand, Night sky, Deep ocean, Simple black, or **your own photo** (with a "darken" slider). Quran and Hadith are drawn inside a gold arch with an eight-point star pattern. Your own metaphors can also pick their own background.

## Install on your phone

1. On your phone, open this repo's **Releases** page and download `AuraDaily.apk` from the **latest** release.
2. Open the APK. Android will ask you to allow installing from your browser or file manager; allow it.
3. Open **Aura Daily** once. Your lock screen changes immediately.

New builds are signed with the same key (`app/keystore/aura.keystore`), so updates install over the old version.
The release also has `lock-screen-previews.zip`: sample lock screens and app screens rendered by CI.

## Notes

- The "day" rolls over at 6:00 AM, matching the wallpaper job.
- A 3-hourly catch-up job sets the wallpaper later if the phone was off or asleep at 6:00 AM.
- Some battery savers delay background jobs. If the wallpaper doesn't change in the morning, set Aura Daily's battery usage to "Unrestricted".
- On some phones a **live** home wallpaper keeps covering the lock screen picture. If that happens, choose a still picture for the home screen.
- Fonts: Noto Sans Bengali and Amiri, both under the SIL Open Font License (see `FONT_LICENSE_OFL.txt`).

## Build locally

```
./gradlew assembleRelease
```

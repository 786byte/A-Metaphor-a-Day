# Aura Daily

A small native Android app (Kotlin) that puts one **teaching-presence metaphor** on your **lock screen** every day.

- 30 metaphors, one per day. Day 1 is the first day you open the app; it loops after 30.
- Each has a title, a short English meaning, a Bangla line, and a "Try this in class" tip.
- Every day at **6:00 AM** (WorkManager) it draws today's metaphor on a chalkboard-green image and sets it as the **lock screen wallpaper only** (`WallpaperManager.FLAG_LOCK`). Your home screen wallpaper is untouched.
- The lock screen is also set straight away the first time you open the app.
- Main screen: today's metaphor, Prev / Today / Next, "Mark practised", and progress.

## Install on your phone

1. On your phone, open this repo's **Releases** page and download `AuraDaily.apk` from the **latest** release
   (or open **Actions → Build APK → latest run → Artifacts**, which gives a zip containing the APK).
2. Open the APK. Android will ask you to allow installing from your browser / file manager — allow it.
3. Open **Aura Daily** once. Your lock screen changes immediately.

New builds are signed with the same key (`app/keystore/aura.keystore`), so you can install updates over the old version.

## Notes

- The "day" rolls over at 6:00 AM, matching the wallpaper job.
- A 3-hourly catch-up job sets the wallpaper later if the phone was off or in deep sleep at 6:00 AM.
- Some battery savers (Xiaomi, Oppo, Vivo, Huawei, some Samsung modes) delay background jobs. If the wallpaper doesn't change in the morning, set Aura Daily's battery usage to "Unrestricted".
- Bangla text uses the bundled Noto Sans Bengali font (SIL Open Font License, see `FONT_LICENSE_OFL.txt`).

## Build locally

```
./gradlew assembleRelease
```

# Adwam film: English text

The owner recorded the narration on 23 Dec 2026; the final words are in `voice/script_en.py`, not in the
narration column below. The on-screen text is a draft: show it to the owner as stills before rendering.

What the English film needs:
- App recordings: `capture/ZzMotionTest.kt.txt` again with `en-` configs, `TranslationMode.ENGLISH` in `ReadingPrefs`,
  `labelEn` for events and categories, English routine names (the ones the `english` test uses), "Morning adhkar", the
  search word "sleep". Check tap positions: English text wraps differently. `/tmp/film/english` is English already.
- Stills in `img/`: library, poster, share cards, the 16 themes, and the 68 widget pictures `w-*` (their test is
  not in the repo, so write it again).
- `film.html`: a language switch, status bar times as 05:10, and an Indonesian phone beside the English tablet.
- The share card and the routine editor must show the English translation (1.40.0 work, see the handover).


Film: 99.5 s. On-screen rows use the text's own on/off times; narration rows use the scene window from `voice/script.py`. `/` = new line.
Slot = scene window in seconds; (ID n.n) = how long the Indonesian sentence actually takes in the recording. Word limit checked at 2.5 words/s against the ID length.
Religious text (duas, hadith, verses, takbir and their translations) appears only inside the captured screens: **shown by the app, not translated here**.

| # | Time (s) | Indonesian on-screen | English on-screen | Indonesian narration | English narration | Slot s | Words |
|---|---|---|---|---|---|---|---|
| 1 | 0.8–6.5 | | | Sudah adzan belum ya? Coba lihat di Adwam. | Has the adhan been called? Check Adwam. | 5.7 (ID 3.3) | 7 |
| | 3.6–6.4 | Shalat, dzikir, dan doa | Prayer, dhikr and duas | | | | |
| | 6.55–9.75 | Waktu shalat / Lengkap dengan iqamah | Prayer times / Iqamah included | | | | |
| 2 | 6.7–9.7 | | | Waktu sholatnya lengkap, iqamahnya juga ada. | All the prayer times, plus iqamah. | 3.0 (ID 2.7) | 6 |
| 3 | 9.9–14.6 | | | Pasang di layar utama, jadi tidak perlu buka aplikasi. | On your home screen, no opening needed. | 4.7 (ID 3.1) | 7 |
| | 10.2–14.35 | Jadwal di layar utama / Lewat widget, dari Subuh sampai Isya | Prayer times on your home screen / With a widget, from Fajr to Isha | | | | |
| 4 | 14.8–18.4 | | | Adzan dan pengingatnya bisa diatur per sholat. | Set adhan reminders for each prayer. | 3.6 (ID 2.8) | 6 |
| | 14.85–18.2 | Pengingat shalat / Adzan dan iqamah diatur per shalat | Prayer reminders / Adhan and iqamah, set for each prayer | | | | |
| 5 | 18.6–21.7 | | | Jadwal sebulan, kirim saja ke grup keluarga. | Share the month with family. | 3.1 (ID 2.7) | 5 |
| | 18.7–21.6 | Jadwal sebulan / Bisa dikirim ke grup keluarga | A month of prayer times / Send it to the family group | | | | |
| 6 | 21.9–25.6 | | | Lagi di luar kota? Cek dulu arah kiblatnya. | Travelling? Check the qibla first. | 3.7 (ID 2.8) | 5 |
| | 22–25.4 | Arah kiblat | Qibla direction | | | | |
| 7 | 25.8–28.8 | | | Masjid terdekat bisa dicari tanpa internet. | Find a nearby masjid, even offline. | 3.0 (ID 2.6) | 6 |
| | 25.9–28.6 | Masjid terdekat / 75.000 masjid dan mushalla di Indonesia, tanpa internet | Nearby mosques / 75,000 mosques and musallas in Indonesia, offline | | | | |
| 8 | 29.0–32.6 | | | Doanya tiga ratus lebih, semua ada sumbernya. | Over three hundred duas, all sourced. | 3.6 (ID 2.9) | 6 |
| | 29.15–32.3 | 300+ doa dan dzikir / Semua ada sumbernya | 300+ duas and dhikr / Every one with its source | | | | |
| 9 | 32.8–37.2 | | | Dengarkan bacaannya, sepotong demi sepotong. | Hear it recited, phrase by phrase. | 4.4 (ID 2.4) | 6 |
| | 32.85–36.9 | Dengarkan bacaannya / Sepotong demi sepotong, dengan arti dan Latin | Listen to the recitation / Phrase by phrase, with meaning and Latin | | | | |
| 10 | 37.4–41.6 | | | Dzikir pagi petang, ketuk layarnya untuk menghitung. | Morning and evening adhkar: tap to count. ⚠ | 4.2 (ID 2.6) | 7 |
| | 37.45–41.3 | Dzikir pagi dan petang / Ketuk layar untuk menghitung | Morning and evening adhkar / Tap the screen to count | | | | |
| 11 | 41.8–45.2 | | | Target hitungannya bisa dipasang sendiri. | Set your own count target. | 3.4 (ID 2.0) | 5 |
| | 41.85–44.9 | Penghitung dzikir / Targetnya bisa diatur | Dhikr counter / Set your own target | | | | |
| 12 | 45.4–48.8 | | | Doa yang sering dibaca, kumpulkan jadi satu. | Gather your frequent duas in one. | 3.4 (ID 2.5) | 6 |
| | 45.45–48.5 | Kumpulkan doa pilihan / Urutannya bisa diatur | Gather your chosen duas / Put them in your order | | | | |
| 13 | 49.0–54.4 | | | Kalau mau menghafal, dengarkan dulu, lalu coba ingat sendiri. | To memorize, listen first, then try from memory. | 5.4 (ID 3.9) | 8 |
| | 49.05–54.2 | Menghafal sedikit demi sedikit / Dengarkan, ulangi, ingat, lalu cek | Memorize little by little / Listen, repeat, recall, then check | | | | |
| 14 | 54.6–57.6 | | | Cari doa pakai bahasa Arab juga bisa. | Search works in Arabic too. | 3.0 (ID 2.0) | 5 |
| | 54.75–57.3 | Cari doa / Pakai bahasa Arab, Indonesia, atau Inggris | Search duas / In Arabic, Indonesian or English | | | | |
| 15 | 57.8–61.4 | | | Jadwal puasa sunnah sudah tercatat di kalender. | The calendar marks sunnah fasts. | 3.6 (ID 2.3) | 5 |
| | 57.85–61.2 | Kalender puasa sunnah / Tanggal penting Islam juga ada | Sunnah fasting calendar / Key Islamic dates too | | | | |
| | 61.75–65.1 | Panduan Ramadan / Waktu sahur dan berbuka setiap hari | Ramadan guide / Suhur and iftar times, every day | | | | |
| 16 | 61.8–65.2 | | | Masuk Ramadan, ada waktu sahur dan berbuka setiap hari. | In Ramadan, see suhur and iftar daily. | 3.4 (ID 3.2) | 7 |
| 17 | 65.3–69.3 | | | Sepuluh malam terakhir juga ada panduannya. | The last ten nights, guided. | 4.0 (ID 2.3) | 5 |
| | 65.35–67.2 | Sepuluh malam terakhir | The last ten nights | | | | |
| | 67.45–69.3 | Sampai Idulfitri | Through to Eid al-Fitr | | | | |
| 18 | 69.6–73.4 | | | Warnanya ada enam belas, pilih yang paling disuka. | Sixteen colours. Pick your favourite. | 3.8 (ID 2.7) | 5 |
| | 69.75–73.2 | Ada 16 warna | 16 colours | | | | |
| 19 | 73.6–77.6 | | | Kalau malam silau, ganti ke mode gelap. | Glare at night? Switch to dark. ⚠ | 4.0 (ID 1.9) | 6 |
| | 73.75–77.45 | Mode terang dan gelap / Supaya tidak silau di malam hari | Light and dark mode / No glare at night | | | | |
| | 78–82.6 | Tampilan seperti kaca / Ikut bergerak saat digeser | A glass-like look / It moves as you slide | | | | |
| 20 | 78.0–82.6 | | | Coba geser menunya. Kacanya ikut bergerak. | Slide the menu. The glass moves. | 4.6 (ID 2.5) | 6 |
| 21 | 83.0–86.5 | | | Doa yang dibagikan tetap ada sumbernya. | Shared duas keep their sources. | 3.5 (ID 2.2) | 5 |
| | 83.15–86.25 | Bagikan sebagai gambar / Sumbernya ikut tercantum | Share as an image / The source comes with it | | | | |
| 22 | 86.7–90.2 | | | Ada versi tablet, ada juga bahasa Inggrisnya. | Tablet-ready, in English and Indonesian. | 3.5 (ID 2.1) | 5 |
| | 86.75–89.75 | Bahasa Indonesia dan Inggris / Di ponsel dan tablet | English and Indonesian / On phones and tablets | | | | |
| | 90.05–94.45 | Gratis. / Tanpa iklan. / Tidak perlu daftar. / Bisa tanpa internet. | Free. / No ads. / No sign-up. / Works offline. | | | | |
| 23 | 90.4–94.6 | | | Semuanya gratis. Tidak ada iklan, tidak perlu daftar. | It's all free. No ads, no sign-up. | 4.2 (ID 3.7) | 7 |
| 24 | 95.0–99.0 | | | Adwam. Sudah bisa diunduh untuk Android. | Adwam. Download it for Android. | 4.0 (ID 2.3) | 5 |
| | 95.25–99.5 | Unduh untuk Android / hystericmoon.github.io/muslimdaily | Download for Android / hystericmoon.github.io/muslimdaily | | | | |

## Length flags

- Line 10: 7 words, limit 6.4 for the ID speech length: over ID speech length, fits scene window.
- Line 19: 6 words, limit 4.7 for the ID speech length: over ID speech length, fits scene window.

## Screen text that is religious (not translated here)
- Opening, event list, reader, run, memorize, routines, search results, Ramadan takbir and last-ten-nights dua, shared images: shown by the app, not translated here.

## Captions (adapted from captions.md)

**Reels, TikTok, Shorts**

Has the adhan been called? Check Adwam.

Prayer and iqamah times, qibla direction, nearby mosques, 300+ duas and dhikr with their sources, and a Ramadan guide. Free, no ads, no sign-up, and it works offline.

Download for Android: hystericmoon.github.io/muslimdaily

Narration made with an AI voice.

#Adwam #PrayerTimes #Duas #Dhikr #Ramadan

**YouTube.** Title: Adwam: prayer times, duas and dhikr in one app

Adwam is an Android app for checking prayer times, reading duas and dhikr, and getting through Ramadan. Inside: prayer and iqamah times, a home screen widget, a monthly timetable, qibla direction, nearby mosques, duas and dhikr with their sources, memorization, a fasting calendar and a Ramadan guide.

Free. No ads. No sign-up. Works offline.

Download: https://hystericmoon.github.io/muslimdaily

Narration made with an AI voice.

Chapters: 0:00 Prayer times and widget / 0:14 Timetable, qibla, mosques / 0:28 Duas and dhikr / 0:45 Routines, memorizing, fasting / 1:01 Ramadan / 1:12 Appearance, sharing, tablet


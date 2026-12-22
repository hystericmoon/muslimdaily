# Film copy, second version (draft, waiting for the owner)

The owner found the first copy odd (22 Dec 2026). It read like English ad copy translated word for
word: slogans that fit any app ("Hari Anda, tertata", "Teman setia hari Anda"), literal
translations ("Kaca yang hidup", "bangun" for "build", "dalam urutan Anda"), and "Anda" in nearly
every line. **Nothing here is recorded or rendered yet.**

Rules used: `alvinindra/bahasa-skills` (MIT, the owner's find; commit f049e70b), its `bahasa-inti`
and `bahasa-marketing` guides, read only. Its checker script was not run and the skill is not
installed. In short: say what the product does, write as you would speak to a friend, one form of
address (here: none), no slogan a competitor could use, no sentence shape repeated three times.

The voice says "sholat"; the screen keeps "shalat". Lines must fit their scene (the times are in
`voice/script.py`); the fit is estimated, not measured.

| # | Voice | On screen: title / subtitle |
|---|---|---|
| 1 | Sudah adzan belum, ya? Coba lihat di Adwam. | Shalat, dzikir, dan doa |
| 2 | Waktu sholatnya lengkap, iqamahnya juga ada. | Waktu shalat / Lengkap dengan iqamah |
| 3 | Pasang di layar utama, jadi tidak perlu buka aplikasi. | Jadwal di layar utama / Lewat widget, dari Subuh sampai Isya |
| 4 | Adzan dan pengingatnya bisa diatur per sholat. | Pengingat shalat / Adzan dan iqamah diatur per shalat |
| 5 | Jadwal sebulan, kirim saja ke grup keluarga. | Jadwal sebulan / Bisa dikirim ke grup keluarga |
| 6 | Lagi di luar kota? Cek dulu arah kiblatnya. | Arah kiblat |
| 7 | Masjid terdekat bisa dicari tanpa internet. | Masjid terdekat / 75.000 masjid dan mushalla di Indonesia, tanpa internet |
| 8 | Doanya tiga ratus lebih, semua ada sumbernya. | 300+ doa dan dzikir / Semua ada sumbernya |
| 9 | Dengarkan bacaannya, sepotong demi sepotong. | Dengarkan bacaannya / Sepotong demi sepotong, dengan arti dan Latin |
| 10 | Dzikir pagi petang, ketuk layarnya untuk menghitung. | Dzikir pagi dan petang / Ketuk layar untuk menghitung |
| 11 | Target hitungannya bisa dipasang sendiri. | Penghitung dzikir / Targetnya bisa diatur |
| 12 | Doa yang sering dibaca, kumpulkan jadi satu. | Kumpulkan doa pilihan / Urutannya bisa diatur |
| 13 | Kalau mau menghafal, dengarkan dulu, lalu coba ingat sendiri. | Menghafal sedikit demi sedikit / Dengarkan, ulangi, ingat, lalu cek |
| 14 | Cari doa pakai bahasa Arab juga bisa. | Cari doa / Pakai bahasa Arab, Indonesia, atau Inggris |
| 15 | Jadwal puasa sunnah sudah tercatat di kalender. | Kalender puasa sunnah / Tanggal penting Islam juga ada |
| 16 | Masuk Ramadan, ada waktu sahur dan berbuka setiap hari. Sepuluh malam terakhir juga ada panduannya. | Panduan Ramadan / Waktu sahur dan berbuka setiap hari; then "Sepuluh malam terakhir"; then "Sampai Idulfitri" |
| 17 | Warnanya ada enam belas, pilih yang paling disuka. | Ada 16 warna |
| 18 | Kalau malam silau, ganti ke mode gelap. | Mode terang dan gelap / Supaya tidak silau di malam hari |
| 19 | Coba geser menunya. Kacanya ikut bergerak. | Tampilan seperti kaca / Ikut bergerak saat digeser |
| 20 | Doa yang dibagikan tetap ada sumbernya. | Bagikan sebagai gambar / Sumbernya ikut tercantum |
| 21 | Ada versi tablet, ada juga bahasa Inggrisnya. | Bahasa Indonesia dan Inggris / Di ponsel dan tablet |
| 22 | Semuanya gratis. Tidak ada iklan, tidak perlu daftar. | Gratis. / Tanpa iklan. / Tidak perlu daftar. / Bisa tanpa internet. |
| 23 | Adwam. Sudah bisa diunduh untuk Android. | (logo) Unduh untuk Android |

## Choices for the owner

Opening: **A (recommended)** line 1 above. B "Adzan sebentar lagi. Masih sempat wudu?" (livelier, but
the screen shows Dzuhur almost 7 hours away, so the shot must change). C "Waktu sholat hari ini?
Buka saja Adwam."

Closing: **A (recommended)** line 23 above. B "Namanya Adwam. Silakan dicoba." C keep "Adwam. Teman
setia hari Anda." (a slogan type the guide lists as empty).

## Captions

Reels, TikTok, Shorts:

> Sudah adzan belum, ya? Coba lihat di Adwam.
>
> Ada waktu shalat dan iqamah, arah kiblat, masjid terdekat, 300 lebih doa dan dzikir dengan
> sumbernya, dan panduan Ramadan. Gratis, tanpa iklan, tidak perlu daftar, dan bisa dipakai tanpa
> internet.
>
> Unduh untuk Android: hystericmoon.github.io/muslimdaily
>
> Narasi dibuat dengan suara AI.
>
> #Adwam #WaktuShalat #DoaHarian #Dzikir #Ramadan

YouTube title: "Adwam: waktu shalat, doa, dan dzikir dalam satu aplikasi". First line of the
description: "Adwam adalah aplikasi Android untuk melihat waktu shalat, membaca doa dan dzikir, dan
menjalani Ramadan." The rest stays as in `captions.md`, with "Tanpa akun" as "Tidak perlu daftar".

## When the owner says yes

1. Put the titles in `film.html`, the sentences in `voice/script.py`, the captions in `captions.md`.
2. Render, record with Pakde, mix and check as in `README.md`; send both formats.
3. Delete this file.

Also found in the app: `memorize_step_build` = "Bangun" (`values/strings.xml`) is the same literal
translation; "Ulangi" or "Susun" reads better. The month poster says "Jadwal salat" where the rest
of the app writes "shalat".

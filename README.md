# Laju by Axelia

Android 10+ • Versi 25.0 Stable (source release) • GPL-3.0-only

**v25.0 Stable — rilis kode sumber:** RC1 telah diuji oleh pemilik proyek dan build penuh Gradle berhasil. Kode stabil siap di `main`; publikasi APK dan ZIP APK masih ditahan karena dependensi pihak ketiga belum lolos audit distribusi. Lihat [catatan rilis](RELEASE_NOTES_v25.0.md), [hasil audit](audit/v25.0/DISTRIBUTION_DECISION.md) dan [rencana migrasi, build dan uji perangkat](BROWSER_V25.md).

Aplikasi Android untuk mengunduh, menjelajah web, mengonversi dan mengelola file.

## Kredit

- **Fathullah Munadi** — pencetus, pemilik dan pengelola proyek.
- **Axelia (ChatGPT)** — asisten AI untuk pengembangan, desain dan pengujian.
- Terima kasih kepada para pengembang komponen pihak ketiga.

## Lisensi

Kontribusi asli proyek Laju tersedia dengan lisensi [GNU GPL versi 3](LICENSE) (GPL-3.0-only). Hak dan lisensi komponen pihak ketiga tetap berlaku. Lihat [audit dan atribusi dependensi](THIRD_PARTY_NOTICES.md). Kontribusi komunitas melalui issue dan pull request dipersilakan.

## Yang baru di 24.3

- Halaman Tentang aplikasi di Pengaturan memuat kredit, versi, tautan GitHub dan lisensi.
- Lisensi proyek dan atribusi dependensi tersedia dalam kode sumber dan aplikasi.
- APK untuk pengujian lokal bisa dibangun. Rilis biner publik ditunda sampai sumber yang sesuai dengan seluruh biner FFmpeg terverifikasi.


## Pemasangan
Untuk v25.0, jeda unduhan aktif dan instal APK di atas RC1 yang memiliki sertifikat sama. Paket aplikasi v25 memakai `id.munadi.laju.axelia.v21.b007` dan kode versi 41. Jangan hapus aplikasi lama sebelum mencadangkan data penting.

Jeda unduhan aktif. Buka APK 24.3 yang ditandatangani dengan sertifikat distribusi yang sama untuk memperbarui versi 24.2. Paket dan sertifikat sama dengan 21.0. Versi 20.2 dan yang lebih lama memakai identitas berbeda. Jangan hapus versi lama sebelum mencadangkan data penting.

## Yang baru di 24.2

• Animasi A dan Laju by Axelia muncul pada peluncuran awal aplikasi dari ikon. Matikan di Pengaturan bila diperlukan. Animasi mengikuti izin animasi sistem.
• Gunakan ikon roda gigi untuk mencari pengaturan. JavaScript berlaku pada WebView baru. Izin membuka pasangan situs dan aturan AdBlock bisa direset dari sini.
• Di Konversi, ekspor atau kompres PDF menampilkan jumlah halaman yang selesai dan persentase. Selama tahap lain indikator bergerak tanpa persentase. Tunggu pesan penyimpanan sebelum menutup.
• Untuk mengecek unduhan, gunakan panah kiri atas browser, buka Unduhan lalu ketuk Browser. Selama Android mempertahankan aktivitas, halaman aktif tetap berada di memori. Setelah proses dihentikan hanya alamat HTTPS biasa dan posisi gulir yang diupayakan untuk dipulihkan. Formulir, parameter URL dan sesi privat tidak ikut disimpan. Tekan lama entri riwayat untuk menyalin alamat atau membuka tab baru.
• Pada unduhan langsung, HTTP 429 memicu paling banyak tiga percobaan ulang. Laju mengikuti Retry-After atau menunggu 15, 30, lalu 60 detik bila tidak diberikan. Jika server meminta lebih dari 15 menit, lanjutkan manual setelah waktu yang disarankan. Setelah pembatasan koneksi, percobaan berikut memakai satu koneksi. Berkas 128 MiB atau lebih memakai satu koneksi setelah pemeriksaan awal. HTTP 403 dan 404 tidak dicoba ulang otomatis. Ketuk tombol lanjut pada tugas untuk memperbarui alamat atau mencoba lagi. Pembatasan atau file yang dihapus di server tidak bisa diselesaikan oleh aplikasi.

Video

• Buka Pratinjau media dari tautan atau putar file dari menu hasil unduhan. Ketuk layar untuk memunculkan kontrol. Gunakan tombol roda gigi untuk audio, kecepatan 0,25–3×, ukuran video, PiP dan kunci sentuh. Tekan lama untuk membuka kunci. Pilih Kualitas untuk varian HLS yang terdeteksi. File MP4 tunggal hanya menyediakan satu kualitas. Pemilihan manual mengikuti kemampuan parser HLS TS dengan audio gabungan. Mengubah varian dapat memuat ulang video.
• CC menampilkan trek internal yang dikenali perangkat. Untuk subtitle eksternal pilih SRT, VTT, ASS atau SSA berupa teks UTF-8 hingga 3 MB. Format ASS dan SSA dibaca sebagai teks dasar tanpa efek. Ukuran, warna, posisi dan waktu bisa diubah untuk teks eksternal. Dukungan codec, subtitle internal, kecepatan dan PiP bergantung pada Android.
• Ketuk dua kali di kiri atau kanan untuk mundur atau maju 10 detik. Geser mendatar untuk mencari posisi, vertikal kiri untuk cahaya, kanan untuk volume. Cubit untuk zoom dan tekan lama untuk 2× sementara. Posisi tontonan disimpan lokal jika diaktifkan.

Browser
• Tekan lama tautan HTTPS untuk membuka tab baru, menyalin alamat atau mengunduh tautan. Gambar bertautan menggunakan alamat tujuan bila tersedia. Batas 12 tab berlaku per sesi.
• Buka Browser dan ketik alamat HTTPS atau kata kunci. Tekan tombol cari di keyboard. Kata kunci dikirim ke Google. Ikon mikrofon memakai layanan pengenalan suara perangkat bila ada.
• Ketuk Edit untuk mengganti empat favorit. Ketuk ikon jam untuk riwayat atau menghapusnya. Riwayat lokal berisi maksimal 200 alamat berbeda, tanpa parameter kueri dan fragmen. Bagian jalur URL masih bisa mengandung informasi sensitif.
• Gunakan panah atas kiri untuk keluar dari browser. Ikon rumah menampilkan beranda browser. Geser naik ke bagian atas halaman untuk memunculkan kembali toolbar.
• Ikon angka membuka tampilan tab. Tambah atau tutup tab di sana. Batas 12 tab per sesi, satu halaman aktif. Tab yang dipulihkan bisa dimuat ulang dan isian formulir dapat hilang. Geser kartu ke samping untuk menutup. Pulihkan membuka kembali URL terakhir yang ditutup dalam sesi ini. Saat browser berhenti, alamat tab biasa disimpan tanpa parameter kueri dan fragmen. Pemulihan otomatis aktif secara default. Jika dimatikan, pilih Pulihkan sesi terakhir atau tekan × untuk membuang sesi. Mode privat tidak menyimpan sesi. Menghapus riwayat juga membuang sesi tersimpan dan menonaktifkan penyimpanan sesi hingga browser dibuka kembali.
• Favicon favorit disimpan ketika situs tersebut memberikan ikon kepada WebView. Bila ikon belum ada, Laju memakai inisial.
• Standar memblokir iklan dan pop-up. Ketat menambahkan konfirmasi antarhost. Maksimal juga menahan perubahan alamat dalam host yang sama dan dapat mengganggu tautan normal. Ketuk Terapkan setelah memilih mode.
• Ketuk ikon perisai di samping alamat situs. Aktifkan Lindungi situs ini, Blokir iklan, Cegah pengalihan dan Blokir pop-up, lalu Terapkan. Halaman akan dimuat ulang. Jika pindah domain ditahan, tinjau alamat sebelum memilih Buka sekali. Sebagian iklan dan pengalihan dalam domain yang sama masih bisa lolos. Menu Kunci halaman memperketat navigasi.
• Saat pemblokiran pop-up aktif, tautan HTTPS yang diketuk untuk membuka tab baru perlu konfirmasi kecuali sudah diizinkan. Pop-up otomatis tetap dibatasi.
• Jika tidak terlihat tombol unduh, buka menu tiga titik → Cari file di halaman. Tidak semua situs menyediakan tautan langsung.
• Mode privat tidak menambahkan riwayat Laju. Unduhan tetap tersimpan dan penyedia jaringan atau mesin pencari masih bisa melihat aktivitas yang dikirim kepadanya.
Pilih ikon roda gigi di Beranda untuk Alat dan Pengaturan, termasuk tema gelap. Gunakan + di Unduhan untuk menambah tautan dan menu tiga titik di atas untuk antrean atau unduh massal. Ketuk nama unduhan aktif untuk membuka opsi, atau gunakan kontrol di kanan untuk jeda dan lanjut. Ketuk file selesai untuk membuka dan pilih tiga titik untuk tindakan lainnya. Pratinjau bergantung pada kemampuan perangkat dan izin baca.


Beranda menampilkan aktivitas dan pintasan. Browser memuat situs. Unduhan mengelola antrean dan menyediakan pilihan Konversi untuk hasil unduhan.
Di Konversi, ketuk Pilih file, pilih format tujuan dan mulai konversi. Gunakan file lokal untuk bekerja tanpa internet. Laju memproses konversi di perangkat. Penyedia penyimpanan cloud mungkin perlu mengunduh sumber terlebih dahulu.
File Saya menampilkan hasil Laju. Cari hasil konversi di Download/Laju/Convert. Sisakan ruang untuk salinan sementara dan hasil akhir.

DOCX ke PDF • Buka Konversi → Dokumen → pilih DOCX → PDF → Mulai. Proses berjalan di perangkat tanpa aplikasi Word atau layanan konversi online. Buka hasil di File Saya. File DOC lama belum didukung.
Laju membaca ukuran halaman, margin, gaya teks, tabel sederhana dan gambar biasa. Periksa hasil sebelum membagikan. Font pengganti, daftar bernomor, spasi, kolom, objek mengambang, catatan, header, footer, dan tabel kompleks dapat berbeda atau hilang. Pemenggalan halaman dapat berubah. Maksimal 300 halaman dan ada batas sumber daya untuk gambar serta dokumen kompleks.
Untuk TXT dari DOCX serta konversi XLSX dan PPTX diambil teksnya saja. Tabel, gambar, dan tata letak bisa hilang. Kompresi PDF mengubah halaman menjadi gambar sehingga teks tidak bisa dicari atau disalin. Simpan dokumen asli. Ukuran hasil dapat lebih besar. Dukungan format media bergantung pada trek dan kodek sumber.
Kompres menampilkan perubahan ukuran dibandingkan berkas asli, juga di File Saya untuk hasil baru. Persen kualitas berbeda dari persen penghematan.
## Diagnostik
Pilih Alat → Diagnostik. Pemeriksaan ini berjalan di perangkat. Tidak ada hasil tes yang dikirim otomatis.
- AdBlock menghitung daftar awal bawaan dan menguji aturan contoh untuk tautan normal serta pengalihan. Untuk menguji situs tertentu, buka dari Browser lalu lihat indikator AdBlock. Saat iklan muncul, catat domain dan apakah halaman utama ikut berpindah.
- Uji autentikasi memakai dialog Android yang sama dengan Ruang privat. Jika Android menawarkan PIN, keberhasilan dengan PIN hanya memverifikasi kunci perangkat. Untuk menguji sidik jari, pilih biometrik di dialog Android. Aplikasi tidak membaca data sidik jari atau PIN.
- Atur volume media rendah. Tekan Putar nada 15 detik lalu tekan Home. Setelah nada selesai, buka kembali Alat → Diagnostik. Status pemutaran adalah laporan dari pemutar Android. Untuk memastikan keluaran speaker, dengarkan nadanya. Tes ini menggantikan audio lain yang sedang diputar oleh Laju.

## Mulai cepat
1. Gunakan kolom Unduh dari tautan di Beranda dan pilih Lanjut. Tempel URL HTTPS langsung. Analisis memeriksa jenis, ukuran jika tersedia dan pilihan kualitas. Lewati analisis untuk URL sekali pakai. Pratinjau memakai pemutar Android dan bisa menghabiskan kuota.
2. Tekan Browser untuk membuka situs. Putar video yang boleh diunduh, lalu tekan ikon panah atau menu Cari file di halaman. Tekan lama ikon mengambang untuk menyembunyikannya. Tab menyimpan sampai 12 riwayat dengan satu WebView aktif. Tab yang dipulihkan dapat memuat ulang halaman.
3. Massal menerima hingga 30 tautan per masukan. Antrean mengatur satu hingga tiga tugas biasa. Pengaturan mengatur jumlah maksimum koneksi per file, batas laju, tema, Wi-Fi, nama subfolder Download dan pemulihan otomatis.
4. Menu ••• tersedia pada setiap tugas. File selesai dapat dibuka, dibagikan, diputar, diperiksa dengan SHA-256 dari penerbit, atau disalin ke ruang privat. Ketuk Alat untuk statistik, cadangan dan tombol penghenti audio. Izinkan notifikasi untuk mengakses kontrol audio di luar aplikasi.
5. Cari menyaring jenis, nama dan domain. Daftar menampilkan 15 file per halaman. Statistik harian dan bulanan hanya menghitung ukuran file yang selesai sejak v18 dan masih tercantum dalam riwayat. Statistik tidak mewakili tagihan kuota internet.

## Pemulihan dan batas transfer
Koneksi paralel memerlukan berkas minimal 1 MiB dan kurang dari 128 MiB, HTTP Range dan ETag kuat. Mesin memulai dengan maksimum empat koneksi, lalu menyesuaikan jumlah pekerja menurut pengukuran kecepatan hingga batas yang dipilih (maksimal 4). Server yang menolak Range dapat mengirim seluruh isi dari awal. Untuk URL kedaluwarsa, jeda dan pilih Ganti tautan. Laju memakai data lama jika host, jalur, ukuran dan ETag kuat cocok. Periksa SHA-256 untuk memastikan file cocok dengan nilai penerbit.
Jika jaringan putus, Laju dapat menjadwalkan ulang melalui Android saat Lanjut otomatis aktif. Setelah reboot, Android dapat menjalankan kembali jadwal yang tersimpan dan Laju mencoba menjadwalkan hingga 30 tugas yang sebelumnya aktif atau mengantre. Waktu aktual bergantung pada Android, baterai dan jaringan. Setelah paksa berhenti atau kegagalan lain, tekan Lanjut bila diperlukan. Wi-Fi mengikat koneksi transfer baru ke jaringan Wi-Fi. Pengaturan ini tidak mencakup browser, pembaruan filter, analisis atau pratinjau. Untuk mengganti jaringan, jeda dan lanjutkan.
Berkas sementara disalin ke Download saat selesai. Sisakan ruang sekitar dua kali ukuran berkas. Jika penyalinan gagal karena kapasitas, kosongkan penyimpanan lalu tekan Lanjut. Data lengkap yang masih tersedia dapat disimpan ulang tanpa transfer baru.
HLS mendukung playlist .m3u8 VOD HTTPS tanpa enkripsi, satu jalur MPEG-TS dengan audio gabungan. Pilih kualitas melalui Analisis. Segmen selesai dicatat untuk melanjutkan jika urutan URL tidak berubah. Perubahan URL dapat menyebabkan pengulangan. Belum mendukung live, DRM, fMP4 HLS, audio terpisah, DASH atau sesi login otomatis. Gunakan hanya untuk media yang diizinkan.

## AdBlock dan privasi
Ketuk indikator AdBlock untuk mengaktifkan atau menonaktifkan filter per host. Menu menyediakan daftar domain, penyaring banner, kunci halaman dan pembaruan filter. Jika tombol pemutar hilang, matikan penyaring banner dan muat ulang. Filter tidak dapat menjamin setiap iklan hilang.
Daftar awal AdAway disertakan di aplikasi. Pembaruan diambil dari https://adaway.org/hosts.txt saat membuka browser jika salinan lokal berusia lebih dari satu hari. Atribusi AdAway oleh Kicelo, Dominik Schuermann dan kontributor di https://github.com/AdAway/adaway.github.io • CC BY 3.0 https://creativecommons.org/licenses/by/3.0/ • Laju mengekstrak nama domain.
Mode privat menggunakan proses WebView terpisah dengan cookie dinonaktifkan. Permintaan pembersihan cache dijalankan saat menutup browser. Mode ini tidak menyembunyikan IP. Pengaturan filter dan unduhan tetap dapat tersimpan.
Ruang privat memerlukan autentikasi perangkat untuk menyimpan atau mengekspor salinan. Data ditempatkan dalam penyimpanan internal aplikasi tanpa lapisan enkripsi tambahan dari Laju. File asli di Download tetap dapat diakses. Ekspor salinan yang diperlukan sebelum menghapus aplikasi atau datanya.
Ekspor JSON menyimpan URL lengkap, termasuk kemungkinan token, serta preferensi utama tanpa isi berkas, bookmark, metadata progres atau salinan privat. Jaga file ini tetap pribadi. Impor menambahkan tautan baru sebagai tugas dijeda dan mengganti pengaturan yang disertakan. Batas 4 MB.

## Membangun aplikasi
Untuk branch beta ini gunakan Android SDK 37.2, JDK 17+ dan Gradle 9.6.0 (lihat BROWSER_V25.md). Jalankan gradle assembleDebug pada root proyek. Paket sumber tidak memuat kunci pribadi penandatangan atau Gradle wrapper. APK yang dibangun sendiri perlu kunci yang sama untuk mengganti APK distribusi. Gunakan perangkat uji terpisah atau applicationId berbeda untuk pengembangan.

## Uji JVM
Jalankan bash verify.sh dengan JDK 17. Jika ingin menguji parser daftar domain secara lokal, tambahkan lokasi hosts.txt AdAway sebagai argumen. TestMedia dapat dijalankan dengan direktori berisi test.m3u8 dan potongan MPEG-TS lokal. TestMedia menulis merged.ts di direktori tersebut. TestEighteen memeriksa pengaturan jendela koneksi adaptif dan pemulihan segmen HLS yang terputus. Pengujian JVM memakai server loopback atau koneksi simulasi. Tes ini tidak menguji perilaku seluruh sistem Android.

## Komponen pihak ketiga
Lihat src/main/assets/NOTICE.txt dan lisensi yang disertakan. Periksa kewajiban distribusi FFmpeg GPL sebelum rilis publik. Sumber pengujian instrumentasi terpisah tersedia di qa20, qa24 dan qaplay. Gunakan aset qa20/assets untuk qaplay.

# FloatTools — Informasi Privasi dan Izin

FloatTools adalah aplikasi utilitas Android. Aplikasi tidak memiliki server sendiri dan daftar dependensi proyek saat ini tidak menyertakan SDK iklan atau analitik.

## Data yang diproses

- Kunci API AI disimpan secara lokal di SharedPreferences aplikasi. Kunci dikirim ke endpoint AI yang dipilih pengguna ketika pengguna mengirim pertanyaan.
- Pertanyaan AI dikirim ke endpoint yang pengguna masukkan. Secara default endpoint adalah Groq. Pengguna perlu memeriksa kebijakan privasi penyedia endpoint tersebut.
- Gambar layar dapat ditangkap setelah pengguna menyetujui dialog Android untuk berbagi layar. Jika tangkapan layar tersedia dan pengguna menekan tombol untuk mengirim pertanyaan AI, gambar layar terbaru ikut dikirim ke endpoint AI bersama pertanyaan.
- Kamera dipakai ketika pengguna membuka pemindai QR/dokumen atau menyalakan senter.
- File dipilih melalui pemilih dokumen Android; aplikasi tidak meminta akses luas ke seluruh penyimpanan.
- Penerjemahan/OCR/QR memakai pustaka ML Kit. Model mungkin memerlukan unduhan awal.

## Izin khusus

- Tampil di atas aplikasi lain diperlukan untuk panel mengambang dan lapisan gambar.
- Berbagi layar (MediaProjection) hanya dimulai setelah pengguna menyetujui dialog sistem Android. Notifikasi status ditampilkan selama sesi aktif.
- Kamera hanya diminta saat fitur kamera/senter digunakan.
- Notifikasi dipakai untuk status berbagi layar dan alarm.
- Alarm tepat waktu dipakai untuk fitur alarm pengguna.
- Accessibility Service hanya terdapat pada varian full. Layanan ini untuk aksi Back/Home/Recent Apps, panel sistem, dan gesture auto-clicker setelah pengguna mengaktifkannya. Konfigurasi tidak mengizinkan layanan membaca isi jendela aplikasi (canRetrieveWindowContent=false). Varian sideload tidak mendaftarkan atau menyertakan implementasi Accessibility Service.

## Kontrol pengguna

Izin dapat dicabut melalui pengaturan Android. Pengguna dapat mengganti endpoint AI atau menghapus kunci dengan menghapus data aplikasi. Pengguna harus mengakhiri sesi berbagi layar ketika tidak lagi diperlukan.

Terakhir diperbarui: 10 Desember 2026.

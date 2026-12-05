SISTEM MANAJEMEN CO-WORKING SPACE & RENTAL PC GAMING  (CoWork Hub)
===================================================================

Struktur folder
  src/
    gui/        LoginForm, MainForm (+ MainFormCore/Navigasi/  (tampilan & event)
                Sesi/Komputer/Member/Riwayat/Rekap/Components),
                InvoiceDialog, DialogBayar
    operasi/    Fasilitas, PCReguler, PCVip, MeetingRoom,    (model & logika bisnis)
                Sesi, Member, Invoice, Topup, Rekap, Pembayaran
    database/   KoneksiDB, OperatorDAO, KomputerDAO,         (akses database / DAO)
                SesiDAO, MemberDAO, Migrasi
  database.sql             skrip pembuatan database lengkap

Kebutuhan
- JDK 8 atau lebih baru
- MySQL / MariaDB (misalnya lewat XAMPP)
- MySQL Connector/J (file mysql-connector-j-xxx.jar)

Cara menjalankan
1. Jalankan MySQL, lalu import database.sql (phpMyAdmin > tab SQL > tempel isinya > Go).
   Sudah punya database versi lama? Tidak perlu import ulang. Saat aplikasi dibuka,
   database/Migrasi.java otomatis menambah kolom baru (termasuk metode_bayar) dan mengubah
   saldo member lama (menit) menjadi rupiah. Sebaiknya backup database dulu sebelum pertama
   kali dibuka.
2. Jika password MySQL root tidak kosong, ubah PASS di src/database/KoneksiDB.java.
3. Compile & jalankan dari folder ini (ganti path jar connector sesuai lokasi di komputer kamu):

   Windows (PowerShell):
     javac -encoding UTF-8 -d bin (Get-ChildItem -Recurse src -Filter *.java).FullName
     java -cp "bin;mysql-connector-j.jar" gui.LoginForm

   Mac/Linux:
     javac -encoding UTF-8 -d bin $(find src -name "*.java")
     java -cp "bin:mysql-connector-j.jar" gui.LoginForm

   Atau buka folder ini di NetBeans/IntelliJ/VS Code, jadikan "src" sebagai source folder,
   tambahkan jar connector ke library, lalu Run gui/LoginForm.java.

Login awal: admin / admin123

Tarif per jam
- PC Reguler   : Rp 5.000
- PC VIP       : Rp 8.000
- Meeting Room : Rp 25.000

Halaman aplikasi
- Sesi Aktif   : peta unit berupa kartu (tersedia / berjalan / rusak) dengan timer langsung.
                 Klik kartu unit yang berjalan -> "Tambah billing" atau "Selesai".
                 Arahkan mouse ke kartu untuk penjelasan. Cari unit/pelanggan (Ctrl+K).
- Unit         : tambah / ubah / tandai rusak / hapus unit, filter per jenis, pemakaian hari ini.
- Member       : satu jenis member, saldo dalam rupiah (berkurang langsung saat member sedang
                 sesi), filter Semua / Sedang sesi / Saldo menipis, top-up saldo.
- Riwayat      : sesi selesai + top-up member, kolom metode bayar (Tunai / QRIS / Saldo member),
                 filter tanggal & jenis transaksi, pratinjau invoice / struk (cetak atau PNG).
- Rekap Bulanan: grafik pendapatan harian INTERAKTIF (arahkan mouse ke batang -> detail hari itu),
                 pendapatan per jenis & per metode bayar (arahkan mouse -> penjelasan),
                 rincian per hari, ekspor CSV.

Pembayaran (Tunai / QRIS)
- Setiap pembayaran memunculkan dialog bayar: pilih Tunai (boleh isi uang diterima,
  kembalian dihitung otomatis) atau QRIS (pelanggan scan QRIS kasir, operator konfirmasi).
- Dipakai saat: bayar billing di muka, tambah billing, selesai sesi waktu bebas, top-up saldo.
- Tambahan billing dibayar dengan metode yang sama seperti billing awal sesi itu.

Sesi berhenti otomatis
- Non-member dengan billing: sesi berhenti sendiri saat billing habis.
- Member: sesi berhenti sendiri saat saldo habis.
- 1 menit sebelum berhenti ada bunyi peringatan; saat berhenti unit kembali tersedia dan
  invoice langsung muncul. Kalau aplikasi sempat ditutup, waktu selesai dipotong tepat di
  batasnya (pelanggan tidak ditagih lebih).
- Non-member waktu "Bebas" tidak berhenti otomatis; bayar saat sesi diselesaikan.

Non-member (billing)
- Saat mulai sesi pilih billing: Bebas, 30 menit, 1 jam, 2 jam, atau 3 jam.
- Billing dibayar di muka (Tunai / QRIS) dan bisa ditambah (+15m / +30m / +1 jam / +2 jam).
- Sisa billing tampil di kartu unit. Kurang dari 5 menit kartu menjadi kuning.

Member
- Hanya satu jenis member. Saldo berupa UANG (rupiah) dan ditampilkan dalam rupiah saja.
- Top-up saldo: pilih paket nominal (Rp 10.000 / 20.000 / 30.000 / 50.000 / 75.000 / 100.000)
  atau isi nominal lain (minimal Rp 1.000), lalu bayar Tunai / QRIS.
- Saldo bisa dipakai di unit mana saja. Selama sesi, saldo berkurang sesuai tarif unit
  (terlihat langsung di halaman Member); saat sesi selesai saldo dipotong di database.
- Member hanya bisa mulai sesi kalau saldonya cukup minimal 1 menit di unit yang dipilih.

Pendapatan
- Pendapatan = pembayaran sesi non-member (Tunai + QRIS) + top-up saldo member.
- Sesi member yang dibayar pakai saldo tidak dihitung dua kali (uangnya sudah masuk saat top-up).

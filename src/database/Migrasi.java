package database;

import operasi.Fasilitas;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Migrasi otomatis struktur database.
 *
 * Penjelasan gampangnya: database lama belum punya kolom-kolom baru yang dibutuhkan fitur
 * "member 3 jenis", "billing non-member", dan "saldo berupa uang". Supaya user nggak perlu
 * jalanin SQL manual, setiap aplikasi dibuka kita cek dulu ke information_schema (katalog
 * bawaan MySQL berisi daftar kolom semua tabel). Kalau kolomnya belum ada -> ALTER TABLE.
 * Kalau sudah ada -> tidak melakukan apa-apa. Jadi aman dijalankan berkali-kali.
 */
public class Migrasi {
    public static void jalankan() throws SQLException {
        try (Connection c = KoneksiDB.getConnection()) {
            // Jenis member: REGULER / VIP / MEETING. Member lama otomatis jadi REGULER.
            tambahKolom(c, "member", "jenis", "ENUM('REGULER','VIP','MEETING') NOT NULL DEFAULT 'REGULER' AFTER no_hp");

            // Saldo member dalam RUPIAH. Kalau kolom ini baru dibuat, saldo lama (menit) dikonversi
            // jadi uang: saldo = menit x tarif jenis member / 60. Contoh 60 menit Reguler -> Rp 5.000.
            if (tambahKolom(c, "member", "saldo", "INT NOT NULL DEFAULT 0 AFTER jenis")) {
                konversiSaldoLama(c);
            }

            // Billing (paket waktu) sesi non-member dalam menit. NULL = waktu bebas.
            tambahKolom(c, "sesi", "target_menit", "INT NULL AFTER waktu_mulai");

            // Potongan saldo & sisa saldo member per sesi, dalam rupiah (kolom lama saldo_terpakai &
            // sisa_saldo berisi menit, dibiarkan untuk data invoice lama).
            tambahKolom(c, "sesi", "potong_saldo", "INT NULL");
            tambahKolom(c, "sesi", "sisa_saldo_rp", "INT NULL");

            // Metode pembayaran: TUNAI / QRIS (sesi member yang lunas pakai saldo = SALDO).
            // Transaksi lama dibiarkan NULL dan ditampilkan sebagai Tunai.
            tambahKolom(c, "sesi", "metode_bayar", "VARCHAR(10) NULL");
            tambahKolom(c, "topup", "metode_bayar", "VARCHAR(10) NOT NULL DEFAULT 'TUNAI'");
        }
    }

    /** Tambah kolom kalau belum ada. Mengembalikan true kalau kolom BARU saja dibuat. */
    private static boolean tambahKolom(Connection c, String tabel, String kolom, String definisi) throws SQLException {
        String cek = "SELECT COUNT(*) FROM information_schema.COLUMNS "
                   + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?";
        try (PreparedStatement ps = c.prepareStatement(cek)) {
            ps.setString(1, tabel);
            ps.setString(2, kolom);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) return false;      // kolom sudah ada
            }
        }
        try (Statement st = c.createStatement()) {
            st.executeUpdate("ALTER TABLE " + tabel + " ADD COLUMN " + kolom + " " + definisi);
        }
        return true;
    }

    /** Ubah saldo menit lama jadi rupiah sesuai tarif jenis masing-masing member (sekali saja). */
    private static void konversiSaldoLama(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id_member, jenis, sisa_menit FROM member");
             ResultSet rs = ps.executeQuery();
             PreparedStatement up = c.prepareStatement("UPDATE member SET saldo = ? WHERE id_member = ?")) {
            while (rs.next()) {
                int tarif = Fasilitas.tarifUntuk(rs.getString("jenis"));
                up.setInt(1, (int) Math.round(rs.getInt("sisa_menit") * tarif / 60.0));
                up.setInt(2, rs.getInt("id_member"));
                up.executeUpdate();
            }
        }
    }
}

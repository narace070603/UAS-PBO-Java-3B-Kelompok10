package database;

import operasi.*;

import java.sql.*;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SesiDAO {
    /** Durasi dibulatkan ke atas per menit, minimal 1 menit. */
    public static int hitungMenit(LocalDateTime mulai, LocalDateTime akhir) {
        long detik = Duration.between(mulai, akhir).getSeconds();
        return (int) Math.max(1, Math.ceil(detik / 60.0));
    }

    /** Biaya sesuai jenis unit — tarif diambil dari subclass Fasilitas (polymorphism). */
    public static int hitungBiaya(int menit, String jenis) {
        return Fasilitas.buat(0, "", "", jenis).hitungBiaya(menit);
    }

    /**
     * Biaya sesi dengan aturan billing:
     * - Tanpa billing (waktu bebas) -> bayar sesuai waktu pakai.
     * - Dengan billing (paket non-member) -> billing itu sudah "dibeli", jadi minimal bayar
     *   sebesar billing. Kalau kelewatan, kelebihannya ikut dihitung per menit.
     *   Rumus: biaya = tarif x max(menit pakai, menit billing).
     */
    public static int hitungBiaya(int menit, String jenis, Integer targetMenit) {
        int dihitung = targetMenit == null ? menit : Math.max(menit, targetMenit);
        return hitungBiaya(dihitung, jenis);
    }

    /**
     * Berapa menit saldo member cukup dipakai di unit jenis tertentu (dibulatkan ke bawah).
     * Contoh: saldo Rp 10.000 di PC Reguler (Rp 5.000/jam) = 120 menit.
     * Sesi member otomatis berhenti setelah waktu ini habis.
     */
    public static int batasMenitSaldo(int saldo, String jenis) {
        return Member.menitDari(saldo, Fasilitas.tarifUntuk(jenis));
    }

    /**
     * Mulai sesi: unit jadi DIPAKAI dan baris sesi dibuat (satu transaksi).
     * idMember boleh null untuk pelanggan non-member.
     * targetMenit = billing awal non-member (mis. 60 = 1 jam), null = waktu bebas.
     * metode = cara bayar billing di muka (TUNAI / QRIS), SALDO untuk member,
     *          null untuk waktu bebas (dibayar saat selesai).
     */
    public void mulai(int idPc, String pelanggan, Integer idMember, Integer targetMenit, String metode) throws SQLException {
        try (Connection c = KoneksiDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                if (idMember != null) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "SELECT COUNT(*) FROM sesi WHERE id_member = ? AND waktu_selesai IS NULL")) {
                        ps.setInt(1, idMember);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next() && rs.getInt(1) > 0) {
                                throw new SQLException("Member ini masih punya sesi yang berjalan.");
                            }
                        }
                    }
                    // Saldo harus cukup minimal 1 menit di unit ini, kalau tidak sesi langsung berhenti
                    try (PreparedStatement ps = c.prepareStatement(
                            "SELECT m.saldo, k.jenis FROM member m, komputer k WHERE m.id_member = ? AND k.id_pc = ?")) {
                        ps.setInt(1, idMember);
                        ps.setInt(2, idPc);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next() && batasMenitSaldo(rs.getInt("saldo"), rs.getString("jenis")) < 1) {
                                throw new SQLException("Saldo member tidak cukup. Lakukan top-up saldo dulu.");
                            }
                        }
                    }
                }
                try (PreparedStatement up = c.prepareStatement(
                        "UPDATE komputer SET status = 'DIPAKAI' WHERE id_pc = ? AND status = 'TERSEDIA'")) {
                    up.setInt(1, idPc);
                    if (up.executeUpdate() != 1) {
                        throw new SQLException("Unit tidak tersedia (mungkin sudah dipakai).");
                    }
                }
                try (PreparedStatement ins = c.prepareStatement(
                        "INSERT INTO sesi (id_pc, pelanggan, id_member, waktu_mulai, target_menit, metode_bayar) "
                      + "VALUES (?, ?, ?, ?, ?, ?)")) {
                    ins.setInt(1, idPc);
                    ins.setString(2, pelanggan);
                    if (idMember == null) ins.setNull(3, Types.INTEGER); else ins.setInt(3, idMember);
                    ins.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
                    if (targetMenit == null || targetMenit <= 0) ins.setNull(5, Types.INTEGER); else ins.setInt(5, targetMenit);
                    if (metode == null) ins.setNull(6, Types.VARCHAR); else ins.setString(6, metode);
                    ins.executeUpdate();
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /**
     * Tambah billing sesi yang MASIH BERJALAN (sebelum / sesudah waktunya habis).
     * Kalau sebelumnya waktu bebas (NULL), billing dihitung dari 0 + tambahan.
     * Syarat "waktu_selesai IS NULL" mencegah menambah billing ke sesi yang sudah selesai.
     * metode hanya dipakai kalau sesi belum punya metode bayar (sesi waktu bebas).
     */
    public void tambahBilling(int idSesi, int tambahMenit, String metode) throws SQLException {
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE sesi SET target_menit = COALESCE(target_menit, 0) + ?, "
                   + "metode_bayar = COALESCE(metode_bayar, ?) "
                   + "WHERE id_sesi = ? AND waktu_selesai IS NULL AND id_member IS NULL")) {
            ps.setInt(1, tambahMenit);
            ps.setString(2, metode);
            ps.setInt(3, idSesi);
            if (ps.executeUpdate() != 1) throw new SQLException("Sesi sudah selesai atau milik member.");
        }
    }

    /** Selesai manual sekarang, tanpa memilih metode bayar. */
    public Invoice selesai(int idSesi, String operator) throws SQLException {
        return selesai(idSesi, operator, null, null, false);
    }

    /**
     * Selesaikan sesi: hitung biaya, potong saldo member (jika ada), bebaskan unit.
     * Mengembalikan Invoice untuk ditampilkan/dicetak.
     *
     * @param metode    TUNAI / QRIS untuk sesi waktu bebas yang dibayar sekarang.
     *                  null = pakai metode yang sudah tersimpan (billing dibayar di muka / member).
     * @param akhir     waktu selesai (null = sekarang). Dipakai supaya biaya yang tampil di dialog
     *                  bayar sama persis dengan yang disimpan.
     * @param otomatis  true kalau sesi dihentikan otomatis karena billing / saldo habis.
     *                  Waktu selesai dipotong tepat di batasnya, jadi pelanggan tidak ditagih
     *                  lebih walaupun aplikasi sempat ditutup saat waktunya habis.
     */
    public Invoice selesai(int idSesi, String operator, String metode, LocalDateTime akhir, boolean otomatis)
            throws SQLException {
        try (Connection c = KoneksiDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                int idPc;
                String jenis;
                LocalDateTime mulai;
                Integer idMember, target;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT s.id_pc, s.waktu_mulai, s.id_member, s.target_menit, k.jenis FROM sesi s "
                      + "JOIN komputer k ON s.id_pc = k.id_pc "
                      + "WHERE s.id_sesi = ? AND s.waktu_selesai IS NULL FOR UPDATE")) {
                    ps.setInt(1, idSesi);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Sesi tidak ditemukan atau sudah selesai.");
                        idPc = rs.getInt("id_pc");
                        mulai = rs.getTimestamp("waktu_mulai").toLocalDateTime();
                        int m = rs.getInt("id_member");
                        idMember = rs.wasNull() ? null : m;
                        int t = rs.getInt("target_menit");
                        target = rs.wasNull() ? null : t;
                        jenis = rs.getString("jenis");
                    }
                }

                Fasilitas f = Fasilitas.buat(0, "", "", jenis);
                if (akhir == null) akhir = LocalDateTime.now();

                int saldo = 0;
                if (idMember != null) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "SELECT saldo FROM member WHERE id_member = ? FOR UPDATE")) {
                        ps.setInt(1, idMember);
                        try (ResultSet rs = ps.executeQuery()) {
                            saldo = rs.next() ? rs.getInt(1) : 0;
                        }
                    }
                }

                // Berhenti otomatis -> waktu selesai = tepat saat billing / saldo habis
                if (otomatis) {
                    LocalDateTime batas = null;
                    if (idMember != null) batas = mulai.plusMinutes(Math.max(1, batasMenitSaldo(saldo, jenis)));
                    else if (target != null) batas = mulai.plusMinutes(target);
                    if (batas != null && akhir.isAfter(batas)) akhir = batas;
                }

                int menit = hitungMenit(mulai, akhir);
                // Non-member dengan billing: minimal bayar sebesar billing (lihat hitungBiaya di atas)
                int biayaNormal = idMember == null ? hitungBiaya(menit, jenis, target) : f.hitungBiaya(menit);
                int bayar = biayaNormal;
                Integer saldoTerpakai = null, sisaSaldo = null;

                if (idMember != null) {
                    // Saldo member berupa UANG -> tinggal dipotong sebesar biaya sesi.
                    // Sesi berhenti otomatis saat saldo habis, jadi biasanya saldo selalu cukup.
                    int pakai = Math.max(0, Math.min(saldo, biayaNormal));   // dibayar pakai saldo
                    bayar = biayaNormal - pakai;                               // sisanya tunai
                    saldoTerpakai = pakai;
                    sisaSaldo = saldo - pakai;
                    try (PreparedStatement up = c.prepareStatement(
                            "UPDATE member SET saldo = ? WHERE id_member = ?")) {
                        up.setInt(1, sisaSaldo);
                        up.setInt(2, idMember);
                        up.executeUpdate();
                    }
                    // Member: lunas pakai saldo. Kalau masih ada kekurangan (jarang), dibayar tunai.
                    if (metode == null) metode = bayar > 0 ? Pembayaran.TUNAI : Pembayaran.SALDO;
                }

                try (PreparedStatement up = c.prepareStatement(
                        "UPDATE sesi SET waktu_selesai = ?, durasi_menit = ?, total_biaya = ?, biaya_normal = ?, "
                      + "potong_saldo = ?, sisa_saldo_rp = ?, operator = ?, "
                      + "metode_bayar = COALESCE(?, metode_bayar) WHERE id_sesi = ?")) {
                    up.setTimestamp(1, Timestamp.valueOf(akhir));
                    up.setInt(2, menit);
                    up.setInt(3, bayar);
                    up.setInt(4, biayaNormal);
                    if (saldoTerpakai == null) up.setNull(5, Types.INTEGER); else up.setInt(5, saldoTerpakai);
                    if (sisaSaldo == null) up.setNull(6, Types.INTEGER); else up.setInt(6, sisaSaldo);
                    up.setString(7, operator);
                    up.setString(8, metode);
                    up.setInt(9, idSesi);
                    up.executeUpdate();
                }
                try (PreparedStatement up = c.prepareStatement(
                        "UPDATE komputer SET status = 'TERSEDIA' WHERE id_pc = ?")) {
                    up.setInt(1, idPc);
                    up.executeUpdate();
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
        return invoice(idSesi);
    }

    /** Ambil data invoice sesi yang sudah selesai (untuk ditampilkan / dicetak ulang). */
    public Invoice invoice(int idSesi) throws SQLException {
        String sql = "SELECT s.*, k.nama_pc, k.jenis, m.nama AS nama_member, m.no_hp FROM sesi s "
                   + "JOIN komputer k ON s.id_pc = k.id_pc LEFT JOIN member m ON s.id_member = m.id_member "
                   + "WHERE s.id_sesi = ? AND s.waktu_selesai IS NOT NULL";
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idSesi);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Invoice untuk sesi ini tidak ditemukan.");
                int total = rs.getInt("total_biaya");
                int normal = rs.getInt("biaya_normal");
                if (rs.wasNull()) normal = total;                  // data lama sebelum fitur member
                boolean member = rs.getObject("id_member") != null;
                // Sesi baru menyimpan saldo dalam rupiah (potong_saldo); sesi lama masih menit (saldo_terpakai)
                boolean rupiah = rs.getObject("potong_saldo") != null;
                return new Invoice(idSesi, rs.getString("operator"), rs.getString("pelanggan"),
                        member ? rs.getString("nama_member") : null, member ? rs.getString("no_hp") : null,
                        rs.getString("nama_pc"), Fasilitas.buat(0, "", "", rs.getString("jenis")),
                        rs.getTimestamp("waktu_mulai").toLocalDateTime(),
                        rs.getTimestamp("waktu_selesai").toLocalDateTime(),
                        rs.getInt("durasi_menit"), normal,
                        rupiah ? rs.getInt("potong_saldo") : rs.getInt("saldo_terpakai"),
                        rupiah ? rs.getInt("sisa_saldo_rp") : rs.getInt("sisa_saldo"), total, rupiah,
                        rs.getString("metode_bayar"));
            }
        }
    }

    public List<Sesi> aktif() throws SQLException {
        return ambil(SELECT + "WHERE s.waktu_selesai IS NULL ORDER BY s.waktu_mulai");
    }

    public List<Sesi> riwayat() throws SQLException {
        return ambil(SELECT + "WHERE s.waktu_selesai IS NOT NULL ORDER BY s.waktu_selesai DESC LIMIT 200");
    }

    private static final String SELECT =
            "SELECT s.id_sesi, k.nama_pc, k.jenis, s.pelanggan, s.id_member, s.waktu_mulai, s.waktu_selesai, "
          + "s.durasi_menit, s.total_biaya, s.target_menit, s.metode_bayar FROM sesi s JOIN komputer k ON s.id_pc = k.id_pc ";

    private List<Sesi> ambil(String sql) throws SQLException {
        List<Sesi> daftar = new ArrayList<>();
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Timestamp sel = rs.getTimestamp("waktu_selesai");
                int durasi = rs.getInt("durasi_menit");
                boolean durasiNull = rs.wasNull();
                int biaya = rs.getInt("total_biaya");
                boolean biayaNull = rs.wasNull();
                int idM = rs.getInt("id_member");
                boolean memberNull = rs.wasNull();
                int target = rs.getInt("target_menit");
                boolean targetNull = rs.wasNull();
                daftar.add(new Sesi(
                    rs.getInt("id_sesi"), rs.getString("nama_pc"), rs.getString("jenis"), rs.getString("pelanggan"),
                    rs.getTimestamp("waktu_mulai").toLocalDateTime(),
                    sel == null ? null : sel.toLocalDateTime(),
                    durasiNull ? null : durasi, biayaNull ? null : biaya,
                    memberNull ? null : idM, targetNull ? null : target, rs.getString("metode_bayar")));
            }
        }
        return daftar;
    }

    // ===================== Rekap bulanan =====================
    // Pendapatan = pembayaran tunai sesi + penjualan top-up member.

    /** Rekap satu bulan dikelompokkan per jenis unit, ditambah baris TOPUP. */
    public List<Rekap> rekapPerJenis(int tahun, int bulan) throws SQLException {
        return rekap("SELECT kunci, SUM(jml) AS jml, SUM(menit) AS menit, SUM(total) AS total FROM ("
                   + " SELECT k.jenis AS kunci, COUNT(*) AS jml, COALESCE(SUM(s.durasi_menit),0) AS menit,"
                   + " COALESCE(SUM(s.total_biaya),0) AS total FROM sesi s JOIN komputer k ON s.id_pc = k.id_pc"
                   + " WHERE s.waktu_selesai >= ? AND s.waktu_selesai < ? GROUP BY k.jenis"
                   + " UNION ALL"
                   + " SELECT 'TOPUP', COUNT(*), 0, COALESCE(SUM(harga),0) FROM topup"
                   + " WHERE waktu >= ? AND waktu < ? HAVING COUNT(*) > 0"
                   + ") x GROUP BY kunci ORDER BY total DESC",
                tahun, bulan);
    }

    /** Rekap satu bulan dikelompokkan per tanggal (sesi + top-up). */
    public List<Rekap> rekapPerHari(int tahun, int bulan) throws SQLException {
        return rekap("SELECT kunci, SUM(jml) AS jml, SUM(menit) AS menit, SUM(total) AS total FROM ("
                   + " SELECT DATE(waktu_selesai) AS kunci, COUNT(*) AS jml, COALESCE(SUM(durasi_menit),0) AS menit,"
                   + " COALESCE(SUM(total_biaya),0) AS total FROM sesi"
                   + " WHERE waktu_selesai >= ? AND waktu_selesai < ? GROUP BY DATE(waktu_selesai)"
                   + " UNION ALL"
                   + " SELECT DATE(waktu), 0, 0, SUM(harga) FROM topup"
                   + " WHERE waktu >= ? AND waktu < ? GROUP BY DATE(waktu)"
                   + ") x GROUP BY kunci ORDER BY kunci",
                tahun, bulan);
    }

    /**
     * Rekap satu bulan per metode pembayaran (TUNAI / QRIS): uang sesi + top-up.
     * Sesi member yang lunas pakai saldo (total_biaya 0) tidak ikut, karena uangnya sudah
     * dihitung waktu top-up. Data lama tanpa metode dianggap tunai.
     */
    public List<Rekap> rekapPerMetode(int tahun, int bulan) throws SQLException {
        return rekap("SELECT kunci, SUM(jml) AS jml, 0 AS menit, SUM(total) AS total FROM ("
                   + " SELECT CASE WHEN metode_bayar = 'QRIS' THEN 'QRIS' ELSE 'TUNAI' END AS kunci,"
                   + " COUNT(*) AS jml, SUM(total_biaya) AS total FROM sesi"
                   + " WHERE waktu_selesai >= ? AND waktu_selesai < ? AND total_biaya > 0"
                   + " GROUP BY CASE WHEN metode_bayar = 'QRIS' THEN 'QRIS' ELSE 'TUNAI' END"
                   + " UNION ALL"
                   + " SELECT CASE WHEN metode_bayar = 'QRIS' THEN 'QRIS' ELSE 'TUNAI' END,"
                   + " COUNT(*), SUM(harga) FROM topup"
                   + " WHERE waktu >= ? AND waktu < ?"
                   + " GROUP BY CASE WHEN metode_bayar = 'QRIS' THEN 'QRIS' ELSE 'TUNAI' END"
                   + ") x GROUP BY kunci ORDER BY total DESC",
                tahun, bulan);
    }

    private List<Rekap> rekap(String sql, int tahun, int bulan) throws SQLException {
        LocalDate awal = LocalDate.of(tahun, bulan, 1);
        Timestamp dari = Timestamp.valueOf(awal.atStartOfDay());
        Timestamp sampai = Timestamp.valueOf(awal.plusMonths(1).atStartOfDay());
        List<Rekap> daftar = new ArrayList<>();
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, dari);
            ps.setTimestamp(2, sampai);
            ps.setTimestamp(3, dari);
            ps.setTimestamp(4, sampai);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    daftar.add(new Rekap(rs.getString("kunci"), rs.getInt("jml"),
                            rs.getInt("menit"), rs.getInt("total")));
                }
            }
        }
        return daftar;
    }

    /** Pendapatan hari ini = pembayaran sesi + top-up member. */
    public int pendapatanHariIni() throws SQLException {
        String sql = "SELECT (SELECT COALESCE(SUM(total_biaya),0) FROM sesi WHERE DATE(waktu_selesai) = ?)"
                   + " + (SELECT COALESCE(SUM(harga),0) FROM topup WHERE DATE(waktu) = ?)";
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            Date hariIni = Date.valueOf(LocalDate.now());
            ps.setDate(1, hariIni);
            ps.setDate(2, hariIni);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }
}

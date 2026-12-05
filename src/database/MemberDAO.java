package database;

import operasi.*;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO tabel member & topup.
 *
 * Member hanya SATU jenis. Saldo member berupa UANG (kolom member.saldo, rupiah).
 * Top-up = saldo + nominal yang dibayar (tunai atau QRIS).
 * (Kolom lama member.jenis & member.sisa_menit dibiarkan di database tapi tidak dipakai lagi.)
 */
public class MemberDAO {
    public List<Member> semua() throws SQLException {
        List<Member> daftar = new ArrayList<>();
        String sql = "SELECT id_member, nama, no_hp, saldo, tgl_daftar FROM member ORDER BY nama";
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                daftar.add(new Member(rs.getInt("id_member"), rs.getString("nama"), rs.getString("no_hp"),
                        rs.getInt("saldo"), rs.getTimestamp("tgl_daftar").toLocalDateTime()));
            }
        }
        return daftar;
    }

    public void tambah(String nama, String noHp) throws SQLException {
        String sql = "INSERT INTO member (nama, no_hp, saldo, sisa_menit, tgl_daftar) VALUES (?, ?, 0, 0, ?)";
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nama);
            ps.setString(2, noHp);
            ps.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();
        }
    }

    public void ubah(int id, String nama, String noHp) throws SQLException {
        String sql = "UPDATE member SET nama = ?, no_hp = ? WHERE id_member = ?";
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nama);
            ps.setString(2, noHp);
            ps.setInt(3, id);
            ps.executeUpdate();
        }
    }

    public void hapus(int id) throws SQLException {
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM member WHERE id_member = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    /** Riwayat transaksi top-up (terbaru dulu), digabung dengan nama member-nya. */
    public List<Topup> riwayatTopup() throws SQLException {
        List<Topup> daftar = new ArrayList<>();
        String sql = "SELECT t.id_topup, t.harga, t.waktu, t.metode_bayar, m.nama FROM topup t "
                   + "JOIN member m ON t.id_member = m.id_member ORDER BY t.waktu DESC LIMIT 200";
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                daftar.add(new Topup(rs.getInt("id_topup"), rs.getString("nama"), rs.getInt("harga"),
                        rs.getTimestamp("waktu").toLocalDateTime(), rs.getString("metode_bayar")));
            }
        }
        return daftar;
    }

    /**
     * Top-up saldo: catat transaksi di tabel topup lalu tambah saldo member sebesar nominalnya.
     * metode = TUNAI atau QRIS. Kolom lama topup.menit diisi 0 (tidak dipakai lagi).
     * Dua query dibungkus satu transaksi (commit/rollback) supaya tidak setengah jalan.
     */
    public void topup(int idMember, int rupiah, String metode) throws SQLException {
        try (Connection c = KoneksiDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ins = c.prepareStatement(
                        "INSERT INTO topup (id_member, menit, harga, waktu, metode_bayar) VALUES (?, 0, ?, ?, ?)")) {
                    ins.setInt(1, idMember);
                    ins.setInt(2, rupiah);
                    ins.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now()));
                    ins.setString(4, metode);
                    ins.executeUpdate();
                }
                try (PreparedStatement up = c.prepareStatement(
                        "UPDATE member SET saldo = saldo + ? WHERE id_member = ?")) {
                    up.setInt(1, rupiah);
                    up.setInt(2, idMember);
                    up.executeUpdate();
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }
}

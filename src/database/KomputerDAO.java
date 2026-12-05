package database;

import operasi.*;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** DAO untuk tabel `komputer` (berisi semua unit fasilitas: PC Reguler, PC VIP, Meeting Room). */
public class KomputerDAO {
    private static final String KOLOM = "SELECT id_pc, nama_pc, status, jenis FROM komputer ";

    public List<Fasilitas> semua() throws SQLException {
        return ambil(KOLOM + "ORDER BY jenis, nama_pc");
    }

    public List<Fasilitas> tersedia() throws SQLException {
        return ambil(KOLOM + "WHERE status = 'TERSEDIA' ORDER BY jenis, nama_pc");
    }

    private List<Fasilitas> ambil(String sql) throws SQLException {
        List<Fasilitas> daftar = new ArrayList<>();
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                daftar.add(Fasilitas.buat(rs.getInt("id_pc"), rs.getString("nama_pc"),
                        rs.getString("status"), rs.getString("jenis")));
            }
        }
        return daftar;
    }

    public void tambah(String nama, String jenis) throws SQLException {
        String sql = "INSERT INTO komputer (nama_pc, jenis) VALUES (?, ?)";
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nama);
            ps.setString(2, jenis);
            ps.executeUpdate();
        }
    }

    public void ubah(int id, String nama, String status, String jenis) throws SQLException {
        String sql = "UPDATE komputer SET nama_pc = ?, status = ?, jenis = ? WHERE id_pc = ?";
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nama);
            ps.setString(2, status);
            ps.setString(3, jenis);
            ps.setInt(4, id);
            ps.executeUpdate();
        }
    }

    /** Ubah status saja (TERSEDIA <-> RUSAK). Unit yang sedang DIPAKAI tidak diubah. */
    public boolean ubahStatus(int id, String status) throws SQLException {
        String sql = "UPDATE komputer SET status = ? WHERE id_pc = ? AND status <> 'DIPAKAI'";
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, id);
            return ps.executeUpdate() == 1;
        }
    }

    public void hapus(int id) throws SQLException {
        String sql = "DELETE FROM komputer WHERE id_pc = ?";
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}

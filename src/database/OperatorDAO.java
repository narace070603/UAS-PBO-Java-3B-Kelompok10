package database;

import operasi.*;

import java.sql.*;

public class OperatorDAO {
    /** Mengembalikan nama operator jika login benar, atau null jika salah. */
    public String login(String username, String password) throws SQLException {
        String sql = "SELECT nama FROM operator WHERE username = ? AND password = SHA2(?, 256)";
        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("nama") : null;
            }
        }
    }
}

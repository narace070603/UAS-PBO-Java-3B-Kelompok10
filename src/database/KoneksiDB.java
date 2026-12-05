package database;

import operasi.*;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class KoneksiDB {
    private static final String URL  = "jdbc:mysql://localhost:3306/db_warnet";
    private static final String USER = "root";
    private static final String PASS = "";   // sesuaikan dengan password MySQL kamu

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }
}

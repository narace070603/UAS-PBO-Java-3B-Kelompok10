package gui;

import operasi.*;
import database.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumn;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Jendela utama aplikasi. Implementasi halaman dipisahkan ke kelas-kelas induk. */
public class MainForm extends MainFormRekap {
    /**
     * Constructor: dipanggil sekali waktu jendela dibuat.
     * Urutannya: atur ukuran jendela -> bikin 5 halaman -> masukin ke CardLayout ->
     * susun sidebar + header + konten -> muat data -> nyalain Timer 1 detik.
     */
    public MainForm(String namaOperator) {
        this.namaOperator = namaOperator;
        setTitle("CoWork Hub — Operator Co-Working & PC Gaming");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1300, 800);
        setMinimumSize(new Dimension(1180, 680));
        setLocationRelativeTo(null);
        setExtendedState(MAXIMIZED_BOTH);   // langsung dibuka layar penuh biar peta unit lega

        // Tooltip (penjelasan saat mouse diarahkan) dibuat gelap, rapi, dan cepat muncul
        UIManager.put("ToolTip.background", new Color(15, 23, 42));
        UIManager.put("ToolTip.foreground", Color.WHITE);
        UIManager.put("ToolTip.font", new Font("Segoe UI", Font.PLAIN, 12));
        UIManager.put("ToolTip.border", BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(51, 65, 85)), new EmptyBorder(6, 9, 6, 9)));
        ToolTipManager.sharedInstance().setInitialDelay(250);
        ToolTipManager.sharedInstance().setDismissDelay(20_000);

        // Pastikan kolom database untuk fitur baru (billing, saldo rupiah, metode bayar) sudah ada
        try {
            Migrasi.jalankan();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Gagal menyiapkan struktur database:\n" + ex.getMessage(),
                    "Migrasi database", JOptionPane.WARNING_MESSAGE);
        }

        konten.setOpaque(false);
        konten.add(buatHalamanSesi(), "0");
        konten.add(buatHalamanKomputer(), "1");
        konten.add(buatHalamanMember(), "2");
        konten.add(buatHalamanRiwayat(), "3");
        konten.add(gulir(buatHalamanRekap()), "4");

        JPanel kanan = new JPanel(new BorderLayout());
        kanan.setBackground(BG);
        kanan.add(buatHeader(), BorderLayout.NORTH);
        kanan.add(konten, BorderLayout.CENTER);

        JPanel root = new JPanel(new BorderLayout());
        root.add(buatSidebar(), BorderLayout.WEST);
        root.add(kanan, BorderLayout.CENTER);
        setContentPane(root);

        // Shortcut Ctrl+K = langsung fokus ke kotak cari di halaman yang sedang dibuka
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_K, InputEvent.CTRL_DOWN_MASK), "cari");
        root.getActionMap().put("cari", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                if (kolomCari[halamanAktif] != null) kolomCari[halamanAktif].requestFocusInWindow();
            }
        });

        bukaHalaman(0);   // buka halaman pertama (Sesi Aktif), sekaligus memuat data
        detik();
        // javax.swing.Timer = "alarm" yang jalan di thread UI. Tiap 1000 ms (1 detik)
        // dia manggil detik() buat update jam di header dan timer di kartu unit.
        new javax.swing.Timer(1_000, e -> detik()).start();
    }
}

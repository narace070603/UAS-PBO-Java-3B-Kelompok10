package gui;

import database.*;
import operasi.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.prefs.Preferences;

/*
 * =========================================================================
 *  LoginForm = jendela pertama yang muncul. Operator harus login dulu
 *  sebelum bisa masuk ke MainForm.
 *
 *  Tampilannya dibagi 2 kolom (GridLayout 1 baris 2 kolom, tapi kiri dibuat
 *  lebih kecil pakai BorderLayout):
 *  - Kiri  : panel gradien ungu -> biru, judul besar, tagline, dan miniatur
 *            status unit (diambil langsung dari database kalau bisa).
 *  - Kanan : form login (username, password + tombol lihat, ingat saya, Masuk).
 *
 *  Alur login: tombol Masuk -> validasi kosong -> OperatorDAO.login() cek ke
 *  database -> kalau cocok buka MainForm dan tutup jendela login.
 * =========================================================================
 */
public class LoginForm extends JFrame {
    // Palet warna (sama dengan MainForm)
    private static final Color AKSEN_1    = new Color(99, 102, 241);  // ungu
    private static final Color AKSEN_2    = new Color(14, 165, 233);  // biru langit
    private static final Color BIRU       = new Color(59, 130, 246);
    private static final Color TEKS       = new Color(15, 23, 42);
    private static final Color TEKS_2     = new Color(51, 65, 85);
    private static final Color TEKS_PUDAR = new Color(100, 116, 139);
    private static final Color GARIS      = new Color(203, 213, 225);

    private final FieldIkon txtUser = new FieldIkon(new JTextField(), "user", "Masukkan username");
    private final JPasswordField pass = new JPasswordField();
    private final FieldIkon txtPass = new FieldIkon(pass, "kunci", "Masukkan password");
    private final JCheckBox cbIngat = new JCheckBox("Ingat saya");
    private final JPanel gridUnit = new JPanel(new GridLayout(2, 4, 10, 10));
    private final OperatorDAO dao = new OperatorDAO();
    // Preferences = tempat simpan setting kecil milik aplikasi di komputer (dipakai fitur "Ingat saya")
    private final Preferences pref = Preferences.userNodeForPackage(LoginForm.class);

    public LoginForm() {
        setTitle("Login Operator — CoWork Hub");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1040, 640);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout());
        JPanel kiri = buatPanelBrand();
        kiri.setPreferredSize(new Dimension(500, 0));
        root.add(kiri, BorderLayout.WEST);
        root.add(buatPanelForm(), BorderLayout.CENTER);
        setContentPane(root);
        setLocationRelativeTo(null);

        // Kalau sebelumnya centang "Ingat saya", username langsung terisi
        String tersimpan = pref.get("username", "");
        txtUser.field.setText(tersimpan);
        cbIngat.setSelected(!tersimpan.isEmpty());
        SwingUtilities.invokeLater(() -> (tersimpan.isEmpty() ? txtUser.field : pass).requestFocusInWindow());

        muatMiniUnit();
    }

    // =====================================================================
    //  Panel kiri: gradien + branding + miniatur unit
    // =====================================================================
    private JPanel buatPanelBrand() {
        // Panel ini menggambar latarnya sendiri: gradien diagonal + 2 lingkaran transparan
        JPanel p = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new LinearGradientPaint(0, 0, getWidth(), getHeight(),
                        new float[]{0f, 0.5f, 1f}, new Color[]{AKSEN_1, BIRU, AKSEN_2}));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(255, 255, 255, 26));
                g2.fill(new Ellipse2D.Float(getWidth() - 240, -120, 360, 360));
                g2.setColor(new Color(255, 255, 255, 20));
                g2.fill(new Ellipse2D.Float(-90, getHeight() - 190, 280, 280));
                g2.dispose();
            }
        };
        p.setBorder(new EmptyBorder(44, 52, 44, 52));

        JLabel logo = new JLabel("⬢  CoWork Hub");
        logo.setFont(new Font("Segoe UI Symbol", Font.BOLD, 20));
        logo.setForeground(Color.WHITE);

        JLabel judul = new JLabel("<html>Co-Working<br>&amp; PC Gaming</html>");
        judul.setFont(new Font("Segoe UI", Font.BOLD, 44));
        judul.setForeground(Color.WHITE);

        JLabel sub = new JLabel("<html><div style='width:290px'>Kelola meja, ruang meeting, dan unit PC gaming "
                + "dalam satu aplikasi.</div></html>");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        sub.setForeground(new Color(238, 242, 255));

        JPanel tengah = new JPanel();
        tengah.setOpaque(false);
        tengah.setLayout(new BoxLayout(tengah, BoxLayout.Y_AXIS));
        for (JComponent c : new JComponent[]{judul, sub}) c.setAlignmentX(LEFT_ALIGNMENT);
        tengah.add(Box.createVerticalStrut(64));
        tengah.add(judul);
        tengah.add(Box.createVerticalStrut(18));
        tengah.add(sub);

        gridUnit.setOpaque(false);
        gridUnit.setVisible(false);    // baru muncul kalau data unit berhasil dimuat

        p.add(logo, BorderLayout.NORTH);
        p.add(tengah, BorderLayout.CENTER);
        p.add(gridUnit, BorderLayout.SOUTH);
        return p;
    }

    /**
     * Ambil daftar unit untuk miniatur di panel kiri. Dijalankan di thread terpisah
     * supaya jendela login tidak "nge-freeze" kalau database lambat / mati.
     * Hasilnya ditempel ke layar lewat SwingUtilities.invokeLater (wajib, karena komponen
     * Swing hanya boleh diubah dari thread UI / Event Dispatch Thread).
     */
    private void muatMiniUnit() {
        new Thread(() -> {
            try {
                List<Fasilitas> unit = new KomputerDAO().semua();
                SwingUtilities.invokeLater(() -> {
                    gridUnit.removeAll();
                    for (int i = 0; i < Math.min(8, unit.size()); i++) gridUnit.add(new MiniUnit(unit.get(i)));
                    gridUnit.setVisible(!unit.isEmpty());
                    gridUnit.revalidate();
                });
            } catch (SQLException ignored) {
                // database belum nyala: miniatur tidak ditampilkan, login tetap bisa dicoba
            }
        }, "muat-mini-unit").start();
    }

    /** Kotak kecil transparan: nama unit + titik warna status (hijau/kuning/merah). */
    private static class MiniUnit extends JComponent {
        private final String nama;
        private final Color titik;
        MiniUnit(Fasilitas f) {
            nama = f.getNama();
            titik = f.getStatus().equals("TERSEDIA") ? new Color(134, 239, 172)
                  : f.getStatus().equals("RUSAK") ? new Color(252, 165, 165) : new Color(253, 230, 138);
            setPreferredSize(new Dimension(90, 60));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            RoundRectangle2D r = new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g2.setColor(new Color(255, 255, 255, 36));
            g2.fill(r);
            g2.setColor(new Color(255, 255, 255, 72));
            g2.draw(r);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Consolas", Font.BOLD, 12));
            g2.drawString(nama, 10, 20);
            g2.setColor(titik);
            g2.fill(new Ellipse2D.Float(10, getHeight() - 18, 8, 8));
            g2.dispose();
        }
    }

    // =====================================================================
    //  Panel kanan: form login
    // =====================================================================
    private JPanel buatPanelForm() {
        JPanel p = new JPanel(new GridBagLayout());   // GridBag tanpa constraint = isinya di tengah
        p.setBackground(Color.WHITE);

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setPreferredSize(new Dimension(380, 440));

        JLabel judul = new JLabel("Selamat datang");
        judul.setFont(new Font("Segoe UI", Font.BOLD, 30));
        judul.setForeground(TEKS);
        JLabel sub = new JLabel("Masuk sebagai operator untuk melanjutkan.");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        sub.setForeground(TEKS_PUDAR);

        // Tombol mata di dalam kolom password: klik -> password terlihat / tersembunyi
        pass.setEchoChar('•');
        JButton mata = new JButton() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(TEKS_PUDAR);
                g2.setStroke(new BasicStroke(1.8f));
                int cx = getWidth() / 2, cy = getHeight() / 2;
                g2.drawArc(cx - 10, cy - 7, 20, 18, 20, 140);
                g2.drawArc(cx - 10, cy - 11, 20, 18, 200, 140);
                g2.draw(new Ellipse2D.Float(cx - 3, cy - 3, 6, 6));
                if (pass.getEchoChar() == 0) g2.drawLine(cx - 9, cy + 8, cx + 9, cy - 8);
                g2.dispose();
            }
        };
        mata.setContentAreaFilled(false);
        mata.setBorderPainted(false);
        mata.setFocusPainted(false);
        mata.setPreferredSize(new Dimension(34, 34));
        mata.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        mata.setToolTipText("Tampilkan / sembunyikan password");
        mata.addActionListener(e -> {
            pass.setEchoChar(pass.getEchoChar() == 0 ? '•' : (char) 0);
            mata.repaint();
        });
        txtPass.add(mata, BorderLayout.EAST);

        cbIngat.setOpaque(false);
        cbIngat.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        cbIngat.setForeground(TEKS_2);
        cbIngat.setFocusPainted(false);
        JLabel tanggal = new JLabel(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMM yyyy",
                Locale.forLanguageTag("id-ID"))));
        tanggal.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tanggal.setForeground(TEKS_PUDAR);
        JPanel baris = new JPanel(new BorderLayout());
        baris.setOpaque(false);
        baris.add(cbIngat, BorderLayout.WEST);
        baris.add(tanggal, BorderLayout.EAST);

        TombolGradient btnLogin = new TombolGradient("Masuk  →");
        btnLogin.addActionListener(e -> login());
        getRootPane().setDefaultButton(btnLogin);   // tombol Enter = Masuk

        JLabel versi = new JLabel("CoWork Hub · v2.0", SwingConstants.CENTER);
        versi.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        versi.setForeground(TEKS_PUDAR);

        // Semua komponen dibuat rata kiri & selebar form
        JComponent[] semua = {judul, sub, label("Username"), txtUser, label("Password"), txtPass, baris, btnLogin, versi};
        for (JComponent c : semua) {
            c.setAlignmentX(LEFT_ALIGNMENT);
            c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        }
        versi.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));

        form.add(judul);
        form.add(Box.createVerticalStrut(6));
        form.add(sub);
        form.add(Box.createVerticalStrut(32));
        form.add(semua[2]);
        form.add(Box.createVerticalStrut(8));
        form.add(txtUser);
        form.add(Box.createVerticalStrut(18));
        form.add(semua[4]);
        form.add(Box.createVerticalStrut(8));
        form.add(txtPass);
        form.add(Box.createVerticalStrut(16));
        form.add(baris);
        form.add(Box.createVerticalStrut(24));
        form.add(btnLogin);
        form.add(Box.createVerticalStrut(18));
        form.add(versi);

        p.add(form);
        return p;
    }

    private JLabel label(String teks) {
        JLabel l = new JLabel(teks);
        l.setFont(new Font("Segoe UI", Font.BOLD, 13));
        l.setForeground(TEKS);
        return l;
    }

    /**
     * Kolom input dengan ikon di kiri, sudut bulat, dan garis ungu + glow waktu fokus.
     * Isinya JTextField / JPasswordField biasa yang dibuat transparan, lalu "bingkainya"
     * kita gambar sendiri di panel pembungkus ini.
     */
    private static class FieldIkon extends JPanel {
        final JTextField field;
        private final String ikon, placeholder;
        FieldIkon(JTextField field, String ikon, String placeholder) {
            super(new BorderLayout(8, 0));
            this.field = field;
            this.ikon = ikon;
            this.placeholder = placeholder;
            setOpaque(false);
            setBorder(new EmptyBorder(4, 42, 4, 8));
            setPreferredSize(new Dimension(380, 50));
            field.setOpaque(false);
            field.setBorder(null);
            field.setFont(new Font("Segoe UI", Font.PLAIN, 15));
            field.setForeground(TEKS);
            field.setCaretColor(AKSEN_1);
            field.addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { repaint(); }
                @Override public void focusLost(FocusEvent e)   { repaint(); }
            });
            field.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
                @Override public void insertUpdate(javax.swing.event.DocumentEvent e)  { repaint(); }
                @Override public void removeUpdate(javax.swing.event.DocumentEvent e)  { repaint(); }
                @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { repaint(); }
            });
            add(field, BorderLayout.CENTER);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            boolean fokus = field.hasFocus();
            RoundRectangle2D r = new RoundRectangle2D.Float(2, 2, getWidth() - 5, getHeight() - 5, 12, 12);
            g2.setColor(Color.WHITE);
            g2.fill(r);
            if (fokus) {
                g2.setColor(new Color(99, 102, 241, 45));
                g2.setStroke(new BasicStroke(5f));
                g2.draw(r);
            }
            g2.setStroke(new BasicStroke(fokus ? 1.6f : 1f));
            g2.setColor(fokus ? AKSEN_1 : GARIS);
            g2.draw(r);
            gambarIkon(g2, ikon, 14, (getHeight() - 18) / 2);
            if (field.getText().isEmpty() && !fokus) {
                g2.setFont(field.getFont());
                g2.setColor(new Color(148, 163, 184));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(placeholder, 42, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            }
            g2.dispose();
        }
        /** Ikon orang (username) atau gembok (password), digambar dengan garis sederhana. */
        private static void gambarIkon(Graphics2D g, String ikon, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(TEKS_PUDAR);
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (ikon.equals("user")) {
                g2.draw(new Ellipse2D.Float(x + 5, y, 8, 8));
                g2.drawArc(x + 1, y + 10, 16, 14, 0, 180);
            } else {
                g2.draw(new RoundRectangle2D.Float(x + 2, y + 8, 14, 10, 3, 3));
                g2.drawArc(x + 5, y + 1, 8, 12, 0, 180);
            }
            g2.dispose();
        }
    }

    /** Tombol dengan background gradien ungu -> biru + efek hover (menggelap). */
    private static class TombolGradient extends JButton {
        private boolean hover;
        TombolGradient(String teks) {
            super(teks);
            setFont(new Font("Segoe UI Symbol", Font.BOLD, 15));
            setForeground(Color.WHITE);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(380, 52));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
            });
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(59, 130, 246, 40));                       // bayangan lembut
            g2.fill(new RoundRectangle2D.Float(4, 6, getWidth() - 8, getHeight() - 6, 12, 12));
            Color a = hover ? AKSEN_1.darker() : AKSEN_1;
            Color b = hover ? AKSEN_2.darker() : AKSEN_2;
            g2.setPaint(new GradientPaint(0, 0, a, getWidth(), 0, b));
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight() - 4, 12, 12));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Proses login. Validasi dulu (tidak boleh kosong), lalu cek ke database lewat
     * OperatorDAO.login(). Kalau benar -> simpan username (kalau "Ingat saya" dicentang),
     * buka MainForm, tutup jendela login. Kalau salah -> tampilkan pesan & kosongkan password.
     */
    private void login() {
        String user = txtUser.field.getText().trim();
        String password = new String(pass.getPassword());
        if (user.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Username dan password wajib diisi.");
            return;
        }
        try {
            String nama = dao.login(user, password);
            if (nama == null) {
                JOptionPane.showMessageDialog(this, "Username atau password salah.",
                        "Login gagal", JOptionPane.ERROR_MESSAGE);
                pass.setText("");
                return;
            }
            if (cbIngat.isSelected()) pref.put("username", user);
            else pref.remove("username");
            new MainForm(nama).setVisible(true);
            dispose();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Tidak bisa terhubung ke database:\n" + ex.getMessage(),
                    "Kesalahan koneksi", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
        catch (Exception ignored) { }
        SwingUtilities.invokeLater(() -> new LoginForm().setVisible(true));
    }
}

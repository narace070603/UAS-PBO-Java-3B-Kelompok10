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

/** Navigasi, sidebar, header, dan pergantian halaman. */
abstract class MainFormNavigasi extends MainFormCore {
    protected JPanel buatSidebar() {
        JPanel p = new JPanel();
        p.setBackground(SIDEBAR);
        p.setPreferredSize(new Dimension(232, 0));
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(22, 14, 18, 14));

        JLabel logo = new JLabel("⬢  CoWork Hub");
        logo.setFont(new Font("Segoe UI Symbol", Font.BOLD, 19));
        logo.setForeground(Color.WHITE);
        logo.setAlignmentX(LEFT_ALIGNMENT);
        logo.setBorder(new EmptyBorder(2, 10, 0, 0));
        p.add(logo);
        p.add(Box.createVerticalStrut(30));

        String[][] item = {{"▶", "Sesi Aktif"}, {"▭", "Unit / Komputer"}, {"☺", "Member"},
                {"☰", "Riwayat & Pendapatan"}, {"▥", "Rekap Bulanan"}};
        // Loop bikin tombol menu. idx dibuat final supaya bisa dipakai di dalam lambda.
        for (int i = 0; i < item.length; i++) {
            if (i == 0) p.add(judulMenu("OPERASIONAL"));
            if (i == 3) { p.add(Box.createVerticalStrut(18)); p.add(judulMenu("LAPORAN")); }
            final int idx = i;
            TombolMenu b = new TombolMenu(item[i][0], item[i][1]);
            b.addActionListener(e -> bukaHalaman(idx));
            menu.add(b);
            p.add(b);
            p.add(Box.createVerticalStrut(2));
        }
        p.add(Box.createVerticalGlue());

        // Kartu operator di bawah: avatar bulat biru + nama + jam login + tombol keluar
        JPanel op = new PanelBulat(SIDEBAR_HV, new Color(51, 65, 85), 12);
        op.setLayout(new BorderLayout(10, 0));
        op.setBorder(new EmptyBorder(12, 12, 12, 12));
        op.setAlignmentX(LEFT_ALIGNMENT);
        op.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        op.add(new Avatar(inisial(namaOperator), true, new Color(59, 130, 246), 36), BorderLayout.WEST);
        JLabel nama = new JLabel("<html><b>" + namaOperator + "</b><br><span style='color:#94a3b8'>Masuk "
                + waktuLogin.format(FMT_JAM) + "</span></html>");
        nama.setFont(F_KECIL);
        nama.setForeground(Color.WHITE);
        op.add(nama, BorderLayout.CENTER);
        TombolIkon keluar = new TombolIkon("keluar", SIDEBAR, new Color(51, 65, 85), new Color(203, 213, 225));
        keluar.setToolTipText("Keluar");
        keluar.addActionListener(e -> {
            int ok = JOptionPane.showConfirmDialog(this, "Keluar dari aplikasi?", "Konfirmasi",
                    JOptionPane.YES_NO_OPTION);
            if (ok == JOptionPane.YES_OPTION) {
                dispose();
                new LoginForm().setVisible(true);
            }
        });
        JPanel bungkusKeluar = new JPanel(new GridBagLayout());
        bungkusKeluar.setOpaque(false);
        bungkusKeluar.add(keluar);
        op.add(bungkusKeluar, BorderLayout.EAST);
        p.add(op);
        return p;
    }

    protected JLabel judulMenu(String t) {
        JLabel cap = new JLabel(t);
        cap.setFont(new Font("Segoe UI", Font.BOLD, 11));
        cap.setForeground(new Color(148, 163, 184));
        cap.setBorder(new EmptyBorder(0, 12, 8, 0));
        cap.setAlignmentX(LEFT_ALIGNMENT);
        return cap;
    }

    /**
     * Header putih di atas. Kiri = judul + subjudul. Kanan = CardLayout lagi, karena
     * tiap halaman punya isi header kanan sendiri (persis seperti di mockup):
     *  Sesi    -> kotak cari + jam      Unit   -> kotak cari + tombol Tambah unit
     *  Member  -> kotak cari + tombol   Riwayat-> 3 angka statistik
     *  Rekap   -> navigasi bulan + Ekspor
     */
    protected JPanel buatHeader() {
        JPanel h = new JPanel(new BorderLayout());
        h.setBackground(KARTU);
        h.setPreferredSize(new Dimension(0, 74));
        h.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, GARIS), new EmptyBorder(0, 28, 0, 28)));

        lblJudulHalaman.setFont(new Font("Segoe UI", Font.BOLD, 22));
        lblJudulHalaman.setForeground(TEKS);
        lblSubJudul.setFont(F_BIASA);
        lblSubJudul.setForeground(TEKS_PUDAR);
        JPanel judul = new JPanel();
        judul.setOpaque(false);
        judul.setLayout(new BoxLayout(judul, BoxLayout.Y_AXIS));
        judul.add(lblJudulHalaman);
        judul.add(lblSubJudul);
        JPanel kiri = new JPanel(new GridBagLayout());
        kiri.setOpaque(false);
        kiri.add(judul);
        h.add(kiri, BorderLayout.WEST);

        headerKanan.setOpaque(false);
        headerKanan.add(headerSesi(), "0");
        headerKanan.add(headerCariTombol(1, "Cari nama unit", "Tambah unit", e -> modeUnitBaru()), "1");
        headerKanan.add(headerCariTombol(2, "Cari nama atau no. HP", "Daftar member", e -> dialogMember(null)), "2");
        headerKanan.add(headerRiwayat(), "3");
        headerKanan.add(headerRekap(), "4");
        h.add(headerKanan, BorderLayout.EAST);
        return h;
    }

    /** Header halaman Sesi: kotak cari (filter kartu unit) + jam yang jalan. */
    protected JPanel headerSesi() {
        Kolom cari = new Kolom("Cari unit atau pelanggan", "cari");
        cari.setPetunjukKanan("Ctrl K");
        cari.setPreferredSize(new Dimension(280, 38));
        cari.getDocument().addDocumentListener(ubahTeks(this::bangunPeta));
        kolomCari[0] = cari;

        lblJam.setFont(new Font("Consolas", Font.BOLD, 15));
        lblJam.setForeground(TEKS);
        JLabel titik = new JLabel("●");
        titik.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 12));
        titik.setForeground(HIJAU);
        JPanel jam = new PanelBulat(HALUS, GARIS, 10);
        jam.setLayout(new FlowLayout(FlowLayout.CENTER, 8, 9));
        jam.add(titik);
        jam.add(lblJam);
        jam.setPreferredSize(new Dimension(96, 38));
        return barisKanan(cari, jam);
    }

    /** Header berisi kotak cari + satu tombol utama (dipakai halaman Unit dan Member). */
    protected JPanel headerCariTombol(int halaman, String petunjuk, String teksTombol, ActionListener aksi) {
        Kolom cari = new Kolom(petunjuk, "cari");
        cari.setPreferredSize(new Dimension(250, 38));
        kolomCari[halaman] = cari;
        cari.getDocument().addDocumentListener(ubahTeks(() -> {
            if (halaman == 1) terapkanFilterUnit();
            else terapkanFilterMember();
        }));
        Tombol t = new Tombol("+  " + teksTombol, AKSEN_1);
        t.addActionListener(aksi);
        return barisKanan(cari, t);
    }

    /** Header Riwayat: tiga angka statistik dipisah garis tipis. */
    protected JPanel headerRiwayat() {
        rwPendapatan.setForeground(AKSEN_1);
        return barisKanan(0,
                statHeader("Pendapatan hari ini", rwPendapatan, true),
                statHeader("Transaksi", rwTransaksi, true),
                statHeader("Total pemakaian", rwPemakaian, false));
    }

    protected JPanel statHeader(String label, JLabel nilai, boolean garisKanan) {
        JLabel l = new JLabel(label);
        l.setFont(F_KECIL);
        l.setForeground(TEKS_PUDAR);
        nilai.setFont(new Font("Segoe UI", Font.BOLD, 19));
        if (nilai.getForeground() != AKSEN_1) nilai.setForeground(TEKS);
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.add(l);
        p.add(nilai);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, garisKanan ? 1 : 0, GARIS),
                new EmptyBorder(0, 20, 0, 20)));
        return p;
    }

    /** Header Rekap: tombol bulan sebelum ‹, nama bulan, tombol sesudah ›, dan Ekspor. */
    protected JPanel headerRekap() {
        TombolIkon sebelum = new TombolIkon("kiri", KARTU, GARIS_TEBAL, TEKS_2);
        TombolIkon sesudah = new TombolIkon("kanan", KARTU, GARIS_TEBAL, TEKS_2);
        sebelum.setToolTipText("Bulan sebelumnya");
        sesudah.setToolTipText("Bulan berikutnya");
        sebelum.addActionListener(e -> { bulanRekap = bulanRekap.minusMonths(1); muatRekap(); });
        sesudah.addActionListener(e -> { bulanRekap = bulanRekap.plusMonths(1); muatRekap(); });

        lblBulan.setFont(F_TEBAL);
        lblBulan.setForeground(TEKS);
        lblBulan.setHorizontalAlignment(SwingConstants.CENTER);
        JPanel bulan = new PanelBulat(KARTU, GARIS, 10);
        bulan.setLayout(new BorderLayout());
        bulan.add(lblBulan);
        bulan.setPreferredSize(new Dimension(160, 38));

        Tombol ekspor = Tombol.ghost("⭳  Ekspor");
        ekspor.addActionListener(e -> eksporRekap());
        return barisKanan(sebelum, bulan, sesudah, Box.createHorizontalStrut(6), ekspor);
    }

    /**
     * Menyusun beberapa komponen berjajar ke kanan (FlowLayout), lalu dibungkus GridBagLayout
     * supaya posisinya pas di tengah secara vertikal di dalam header.
     */
    protected JPanel barisKanan(Component... isi) { return barisKanan(10, isi); }

    protected JPanel barisKanan(int jarak, Component... isi) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, jarak, 0));
        p.setOpaque(false);
        for (Component c : isi) p.add(c);
        JPanel bungkus = new JPanel(new GridBagLayout());
        bungkus.setOpaque(false);
        bungkus.add(p);
        return bungkus;
    }

    /**
     * Pindah halaman. CardLayout itu kayak tumpukan kartu: semua halaman sudah dibuat,
     * kita tinggal bilang "tunjukin kartu nomor X". Habis itu judul diganti, tombol menu
     * yang aktif disorot, header kanan ikut ganti, lalu datanya dimuat ulang dari database.
     */
    protected void bukaHalaman(int idx) {
        String[] judul = {"Sesi Aktif", "Unit / Komputer", "Member", "Riwayat & Pendapatan", "Rekap Bulanan"};
        halamanAktif = idx;
        kartu.show(konten, String.valueOf(idx));
        kartuHeader.show(headerKanan, String.valueOf(idx));
        lblJudulHalaman.setText(judul[idx]);
        for (int i = 0; i < menu.size(); i++) menu.get(i).setAktif(i == idx);
        if (idx == 4) muatRekap();
        else muatSemua();
        lblSubJudul.setText(subJudul[idx]);
    }

    /** Dipanggil tiap detik: jam di header + timer & estimasi biaya di kartu unit. */
    protected void detik() {
        LocalDateTime now = LocalDateTime.now();
        lblJam.setText(now.format(FMT_JAM));
        subJudul[0] = kapital(now.format(FMT_HARI));
        if (halamanAktif == 0) lblSubJudul.setText(subJudul[0]);
        cekAutoStop();          // sesi yang billing / saldonya habis langsung dihentikan
        perbaruiEstimasi();
        perbaruiSaldoLive();    // saldo member yang sedang sesi berkurang di halaman Member
    }

    // =====================================================================
}

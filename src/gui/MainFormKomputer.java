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

/** Halaman dan operasi pengelolaan komputer/unit. */
abstract class MainFormKomputer extends MainFormSesi {
    protected JPanel buatHalamanKomputer() {
        JPanel p = halaman();

        // Chip filter. Chip "Rusak" ditaruh di kanan dengan gaya merah.
        JPanel chips = new JPanel(new BorderLayout());
        chips.setOpaque(false);
        JPanel kiriChip = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        kiriChip.setOpaque(false);
        ButtonGroup grup = new ButtonGroup();
        for (int i = 0; i < chipUnit.length; i++) {
            final int idx = i;
            chipUnit[i] = new Chip(LABEL_CHIP_UNIT[i]);
            chipUnit[i].setSelected(i == 0);
            if (i == 4) chipUnit[i].setBahaya();
            chipUnit[i].addActionListener(e -> { filterUnitIdx = idx; terapkanFilterUnit(); });
            grup.add(chipUnit[i]);
            if (i < 4) kiriChip.add(chipUnit[i]);
        }
        chips.add(kiriChip, BorderLayout.WEST);
        chips.add(chipUnit[4], BorderLayout.EAST);
        chips.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, GARIS), new EmptyBorder(16, 16, 14, 16)));

        gayaTabel(tPc, 52);
        tPc.setRowSorter(sorterPc);
        for (int i = 0; i < mPc.getColumnCount(); i++) sorterPc.setSortable(i, false);
        tPc.getColumn("Unit").setCellRenderer(new RendererTeks(new Font("Segoe UI", Font.BOLD, 15), TEKS, SwingConstants.LEFT));
        tPc.getColumn("Jenis").setCellRenderer(new RendererPill(true));
        tPc.getColumn("Tarif / jam").setCellRenderer(new RendererTeks(F_MONO, TEKS, SwingConstants.LEFT));
        tPc.getColumn("Status").setCellRenderer(new RendererPill(false));
        tPc.getColumn("Dipakai hari ini").setCellRenderer(new RendererTeks(F_MONO, TEKS_PUDAR, SwingConstants.LEFT) {
            @Override protected Object ubah(Object v) { return v instanceof Integer && (Integer) v > 0 ? durasiPendek((Integer) v) : "—"; }
        });
        tPc.getColumn("Aksi").setCellRenderer(new RendererAksi());
        tPc.getColumn("Aksi").setMaxWidth(70);
        tPc.removeColumn(tPc.getColumn("ID"));    // ID tetap ada di model (dipakai DAO), cuma disembunyikan
        tPc.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) isiPanelUnit();
        });

        JPanel kiri = new PanelBulat(KARTU, GARIS, 14);
        kiri.setLayout(new BorderLayout());
        kiri.add(chips, BorderLayout.NORTH);
        kiri.add(scrollTabel(tPc), BorderLayout.CENTER);

        // ---- Panel kanan "Ubah unit" ----
        lblModeUnit.setFont(F_KECIL);
        lblModeUnit.setForeground(TEKS_PUDAR);
        lblNamaUnit.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lblNamaUnit.setForeground(TEKS);
        JPanel judul = new JPanel(new GridLayout(2, 1));
        judul.setOpaque(false);
        judul.add(lblModeUnit);
        judul.add(lblNamaUnit);
        TombolIkon tutup = new TombolIkon("x", new Color(241, 245, 249), GARIS_TEBAL, TEKS_2);
        tutup.setToolTipText("Tutup / unit baru");
        tutup.addActionListener(e -> modeUnitBaru());
        JPanel atasForm = new JPanel(new BorderLayout());
        atasForm.setOpaque(false);
        atasForm.add(judul, BorderLayout.WEST);
        JPanel bTutup = new JPanel(new GridBagLayout());
        bTutup.setOpaque(false);
        bTutup.add(tutup);
        atasForm.add(bTutup, BorderLayout.EAST);

        // Pilihan jenis berupa 3 kotak (Opsi) yang saling eksklusif lewat ButtonGroup
        JPanel pilihan = new JPanel(new GridLayout(3, 1, 0, 8));
        pilihan.setOpaque(false);
        ButtonGroup gJenis = new ButtonGroup();
        for (int i = 0; i < 3; i++) {
            opsiJenis[i] = new Opsi(JENIS[i].getLabelJenis(), rupiah(JENIS[i].getTarifPerJam()));
            opsiJenis[i].setSelected(i == 0);
            gJenis.add(opsiJenis[i]);
            pilihan.add(opsiJenis[i]);
        }

        btnSimpanUnit.addActionListener(e -> { if (barisPc() < 0) tambahPc(); else ubahPc(); });
        btnRusak.addActionListener(e -> toggleRusak());
        btnHapusUnit.addActionListener(e -> hapusPc());
        barisAksiUnit.setOpaque(false);
        barisAksiUnit.add(btnRusak);
        barisAksiUnit.add(btnHapusUnit);

        JPanel form = panelSamping();
        form.add(penuh(atasForm, 48));
        form.add(Box.createVerticalStrut(16));
        form.add(blokField("Nama unit", txtNamaPc));
        form.add(Box.createVerticalStrut(14));
        form.add(blokField("Jenis & tarif", pilihan));
        form.add(Box.createVerticalStrut(20));
        form.add(penuh(btnSimpanUnit, 40));
        form.add(Box.createVerticalStrut(8));
        form.add(penuh(barisAksiUnit, 40));

        JPanel tengah = new JPanel(new BorderLayout(18, 0));
        tengah.setOpaque(false);
        tengah.add(kiri, BorderLayout.CENTER);
        tengah.add(kolomKanan(form, 330), BorderLayout.EAST);
        p.add(tengah, BorderLayout.CENTER);
        modeUnitBaru();
        return p;
    }

    /**
     * Baris terpilih di tabel unit, dikonversi ke indeks model.
     * Kenapa perlu konversi? Karena tabel bisa difilter/dicari. Misal filter "PC VIP" aktif,
     * baris ke-0 di LAYAR belum tentu baris ke-0 di DATA. convertRowIndexToModel()
     * menerjemahkan nomor baris tampilan -> nomor baris data yang asli.
     */
    protected int barisPc() {
        int b = tPc.getSelectedRow();
        return b < 0 ? -1 : tPc.convertRowIndexToModel(b);
    }

    /** Panel kanan diisi data unit yang dipilih di tabel (mode "Ubah unit"). */
    protected void isiPanelUnit() {
        int b = barisPc();
        if (b < 0) return;
        String nama = mPc.getValueAt(b, 1).toString();
        String st = mPc.getValueAt(b, 4).toString();
        lblModeUnit.setText("Ubah unit");
        lblNamaUnit.setText(nama);
        txtNamaPc.setText(nama);
        for (int i = 0; i < 3; i++) if (JENIS[i].getLabelJenis().equals(mPc.getValueAt(b, 2))) opsiJenis[i].setSelected(true);
        btnSimpanUnit.setText("Simpan perubahan");
        btnRusak.setText(st.equals("RUSAK") ? "Sudah diperbaiki" : "Tandai rusak");
        barisAksiUnit.setVisible(true);
    }

    /** Mode "Unit baru": kosongkan pilihan tabel & form, tombol utama jadi "Tambah unit". */
    protected void modeUnitBaru() {
        tPc.clearSelection();
        lblModeUnit.setText("Tambah unit");
        lblNamaUnit.setText("Unit baru");
        txtNamaPc.setText("");
        opsiJenis[0].setSelected(true);
        btnSimpanUnit.setText("Tambah unit");
        barisAksiUnit.setVisible(false);
        txtNamaPc.requestFocusInWindow();
    }

    /**
     * Filter tabel unit = gabungan chip jenis/status + kotak cari nama.
     * RowFilter.regexFilter mencocokkan teks; "^...$" artinya harus sama persis.
     * Beberapa syarat digabung pakai RowFilter.andFilter (harus lolos semuanya).
     */
    protected void terapkanFilterUnit() {
        List<RowFilter<DefaultTableModel, Integer>> f = new ArrayList<>();
        if (filterUnitIdx == 4) f.add(RowFilter.regexFilter("^RUSAK$", 4));
        else if (filterUnitIdx > 0) f.add(RowFilter.regexFilter("^" + java.util.regex.Pattern.quote(LABEL_CHIP_UNIT[filterUnitIdx]) + "$", 2));
        String q = kolomCari[1] == null ? "" : kolomCari[1].getText().trim();
        if (!q.isEmpty()) f.add(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(q), 1));
        sorterPc.setRowFilter(f.isEmpty() ? null : RowFilter.andFilter(f));
    }

    protected String jenisDipilih() {
        for (int i = 0; i < 3; i++) if (opsiJenis[i].isSelected()) return JENIS[i].getJenis();
        return JENIS[0].getJenis();
    }

    protected void tambahPc() {
        String nama = txtNamaPc.getText().trim();
        if (nama.isEmpty()) { info("Nama unit wajib diisi."); return; }
        try {
            komputerDAO.tambah(nama, jenisDipilih());
            muatSemua();
            modeUnitBaru();
            info("Unit " + nama + " berhasil ditambahkan.");
        } catch (SQLException ex) {
            error(ex);
        }
    }

    protected void ubahPc() {
        int b = barisPc();
        if (b < 0) { info("Pilih unit pada tabel dahulu."); return; }
        String st = mPc.getValueAt(b, 4).toString();
        if (st.equals("DIPAKAI")) { info("Unit sedang dipakai. Selesaikan sesinya terlebih dahulu."); return; }
        String nama = txtNamaPc.getText().trim();
        if (nama.isEmpty()) { info("Nama unit wajib diisi."); return; }
        try {
            komputerDAO.ubah((int) mPc.getValueAt(b, 0), nama, st, jenisDipilih());   // status tidak berubah
            muatSemua();
            info("Data unit " + nama + " berhasil diperbarui.");
        } catch (SQLException ex) {
            error(ex);
        }
    }

    /** Tombol cepat: TERSEDIA -> RUSAK, atau RUSAK -> TERSEDIA (sudah diperbaiki). */
    protected void toggleRusak() {
        int b = barisPc();
        if (b < 0) { info("Pilih unit pada tabel dahulu."); return; }
        String nama = mPc.getValueAt(b, 1).toString();
        String st = mPc.getValueAt(b, 4).toString();
        if (st.equals("DIPAKAI")) { info(nama + " sedang dipakai. Selesaikan sesinya terlebih dahulu."); return; }
        String baru = st.equals("RUSAK") ? "TERSEDIA" : "RUSAK";
        String tanya = baru.equals("RUSAK")
                ? "Tandai " + nama + " sebagai RUSAK?\nUnit tidak akan bisa dipakai untuk sesi baru."
                : "Tandai " + nama + " sudah diperbaiki (TERSEDIA)?";
        if (JOptionPane.showConfirmDialog(this, tanya, "Konfirmasi", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            if (!komputerDAO.ubahStatus((int) mPc.getValueAt(b, 0), baru))
                info("Status " + nama + " gagal diubah (mungkin baru saja dipakai).");
            muatSemua();
        } catch (SQLException ex) {
            error(ex);
        }
    }

    protected void hapusPc() {
        int b = barisPc();
        if (b < 0) { info("Pilih unit pada tabel dahulu."); return; }
        if (mPc.getValueAt(b, 4).toString().equals("DIPAKAI")) { info("Unit sedang dipakai dan tidak bisa dihapus."); return; }
        if (JOptionPane.showConfirmDialog(this, "Hapus " + mPc.getValueAt(b, 1) + "?", "Konfirmasi",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            komputerDAO.hapus((int) mPc.getValueAt(b, 0));
            muatSemua();
            modeUnitBaru();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Unit gagal dihapus (kemungkinan sudah punya riwayat sesi).\n"
                    + "Tandai sebagai rusak saja.\n\nDetail: " + ex.getMessage(), "Gagal", JOptionPane.ERROR_MESSAGE);
        }
    }

    // =====================================================================
    //  HALAMAN MEMBER
    // =====================================================================

    /**
     * Halaman Member. Member dibagi 3 jenis: Reguler, VIP, dan Meeting Room.
     * Atas  : 4 kartu statistik (jumlah semua member + jumlah per jenis).
     * Kiri  : chip filter per jenis + tabel member. Kolom "Jenis" berupa pil berwarna,
     *         kolom "Sisa saldo" pakai bar warna (merah < 30 menit, kuning < 1 jam, hijau aman).
     * Kanan : kartu member terpilih + top-up. Harga top-up mengikuti jenis member:
     *         Reguler Rp 5.000/jam, VIP Rp 8.000/jam, Meeting Room Rp 25.000/jam.
     * Daftar member baru lewat tombol di header, ubah lewat ikon pensil / link "Ubah data".
     */
}

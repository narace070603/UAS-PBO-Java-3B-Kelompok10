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

/** Halaman riwayat transaksi dan invoice. */
abstract class MainFormRiwayat extends MainFormMember {
    protected JPanel buatHalamanRiwayat() {
        JPanel p = halaman();

        // Toolbar: chip rentang (kiri) + kotak cari (kanan)
        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        chips.setOpaque(false);
        String[] rentang = {"Hari ini", "7 hari", "Bulan ini", "Semua"};
        ButtonGroup grup = new ButtonGroup();
        for (int i = 0; i < rentang.length; i++) {
            final int idx = i;
            Chip c = new Chip(rentang[i]);
            c.setSelected(i == rentangRiwayat);
            c.addActionListener(e -> { rentangRiwayat = idx; filterRiwayat(); pilihBarisPertama(); });
            grup.add(c);
            chips.add(c);
        }
        // Garis pemisah tipis, lalu chip jenis transaksi: Semua / Sesi / Top-up member
        JPanel pemisah = new JPanel();
        pemisah.setBackground(GARIS_TEBAL);
        pemisah.setPreferredSize(new Dimension(1, 24));
        chips.add(Box.createHorizontalStrut(4));
        chips.add(pemisah);
        chips.add(Box.createHorizontalStrut(4));
        String[] tipe = {"Semua", "Sesi", "Top-up member"};
        ButtonGroup grupTipe = new ButtonGroup();
        for (int i = 0; i < tipe.length; i++) {
            final int idx = i;
            Chip c = new Chip(tipe[i]);
            c.setSelected(i == 0);
            c.addActionListener(e -> { tipeRiwayat = idx; filterRiwayat(); pilihBarisPertama(); });
            grupTipe.add(c);
            chips.add(c);
        }
        Kolom cari = new Kolom("Cari ID, unit, pelanggan", "cari");
        cari.setPreferredSize(new Dimension(200, 36));
        cari.setToolTipText("Ketik ID (mis. 12), nomor invoice (INV-...-0012), nama pelanggan, atau unit");
        cari.getDocument().addDocumentListener(ubahTeks(this::filterRiwayat));
        kolomCari[3] = cari;
        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        toolbar.add(chips, BorderLayout.WEST);
        toolbar.add(cari, BorderLayout.EAST);
        toolbar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, GARIS), new EmptyBorder(14, 14, 14, 14)));

        // Tabel. Renderer diambil dari identitas kolom DULU, baru kolom Jenis & Selesai disembunyikan.
        gayaTabel(tRiwayat, 52);
        tRiwayat.setRowSorter(sorterRiwayat);
        TableColumn kId = tRiwayat.getColumn("ID"), kUnit = tRiwayat.getColumn("Unit"),
                kMulai = tRiwayat.getColumn("Mulai"), kDurasi = tRiwayat.getColumn("Durasi"),
                kBiaya = tRiwayat.getColumn("Biaya"), kPlg = tRiwayat.getColumn("Pelanggan");
        kId.setCellRenderer(new RendererTeks(F_MONO, TEKS_PUDAR, SwingConstants.LEFT) {
            // ID negatif = top-up -> tampil "#T0012", ID positif = sesi -> "#0012"
            @Override protected Object ubah(Object v) {
                int id = (Integer) v;
                return id < 0 ? "#T" + String.format("%04d", -id) : "#" + String.format("%04d", id);
            }
        });
        kId.setMaxWidth(80);
        kUnit.setCellRenderer(new RendererUnitRiwayat());
        kPlg.setCellRenderer(new RendererTeks(F_SIMBOL, TEKS, SwingConstants.LEFT));
        kMulai.setCellRenderer(new RendererWaktu());
        kMulai.setHeaderValue("Waktu");
        kMulai.setPreferredWidth(110);
        kPlg.setPreferredWidth(160);
        kUnit.setPreferredWidth(120);
        kDurasi.setCellRenderer(new RendererTeks(F_MONO, TEKS, SwingConstants.LEFT) {
            @Override protected Object ubah(Object v) { return (Integer) v <= 0 ? "—" : durasiPendek((Integer) v); }
        });
        kBiaya.setCellRenderer(new RendererTeks(F_MONO, TEKS, SwingConstants.RIGHT));
        TableColumn kBayar = tRiwayat.getColumn("Bayar");
        kBayar.setCellRenderer(new RendererMetode());
        kBayar.setPreferredWidth(120);
        tRiwayat.removeColumn(tRiwayat.getColumn("Jenis"));
        tRiwayat.removeColumn(tRiwayat.getColumn("Selesai"));

        // Sorting: klik judul kolom. Kolom tanggal & rupiah butuh pembanding (Comparator) khusus.
        java.util.Comparator<Object> banding = java.util.Comparator.comparing(o -> (Comparable) o);
        sorterRiwayat.setComparator(0, banding);
        sorterRiwayat.setComparator(6, banding);
        java.util.Comparator<Object> tanggal = java.util.Comparator.comparing(o -> LocalDateTime.parse(o.toString(), FMT));
        sorterRiwayat.setComparator(4, tanggal);
        sorterRiwayat.setComparator(5, tanggal);
        sorterRiwayat.setComparator(7, java.util.Comparator.comparingLong(
                o -> Long.parseLong(o.toString().replaceAll("[^0-9]", ""))));
        sorterRiwayat.addRowSorterListener(e -> perbaruiStatRiwayat());
        tRiwayat.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) muatInvoiceTerpilih();
        });
        tRiwayat.addMouseListener(new MouseAdapter() {      // dobel-klik baris = buka invoice besar
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && invoiceDipilih != null) new InvoiceDialog((MainForm) SwingUtilities.getWindowAncestor(tRiwayat), invoiceDipilih).setVisible(true);
            }
        });

        JPanel kiri = new PanelBulat(KARTU, GARIS, 14);
        kiri.setLayout(new BorderLayout());
        kiri.add(toolbar, BorderLayout.NORTH);
        kiri.add(scrollTabel(tRiwayat), BorderLayout.CENTER);

        // ---- Pratinjau invoice (kanan) ----
        JLabel judulInv = new JLabel("Invoice");
        judulInv.setFont(new Font("Segoe UI", Font.BOLD, 16));
        judulInv.setForeground(TEKS);
        lblNoInvoice.setFont(new Font("Consolas", Font.PLAIN, 12));
        lblNoInvoice.setForeground(TEKS_PUDAR);
        JPanel atasInv = new JPanel(new BorderLayout());
        atasInv.setOpaque(false);
        atasInv.add(judulInv, BorderLayout.WEST);
        atasInv.add(lblNoInvoice, BorderLayout.EAST);

        strukIsi.setOpaque(false);
        strukIsi.setLayout(new BoxLayout(strukIsi, BoxLayout.Y_AXIS));
        JPanel struk = new PanelBulat(KARTU, GARIS, 12);
        struk.setLayout(new BorderLayout());
        struk.setBorder(new EmptyBorder(20, 20, 20, 20));
        struk.add(strukIsi, BorderLayout.NORTH);
        strukPanel = struk;

        // Sesi -> cetak/simpan lewat InvoiceDialog. Top-up -> cetak/simpan langsung panel struk ini.
        Tombol cetak = Tombol.ghost("⎙  Cetak");
        Tombol simpan = new Tombol("⭳  Simpan PNG", HIJAU);
        cetak.addActionListener(e -> {
            if (topupDipilih != null) cetakKomponen(strukPanel, nomorTopup(topupDipilih));
            else if (cekInvoice()) new InvoiceDialog(this, invoiceDipilih).cetak();
        });
        simpan.addActionListener(e -> {
            if (topupDipilih != null) simpanKomponen(strukPanel, nomorTopup(topupDipilih));
            else if (cekInvoice()) new InvoiceDialog(this, invoiceDipilih).simpanPng();
        });
        JPanel tombol = new JPanel(new GridLayout(1, 2, 8, 0));
        tombol.setOpaque(false);
        tombol.add(cetak);
        tombol.add(simpan);

        JPanel samping = new JPanel();
        samping.setOpaque(false);
        samping.setLayout(new BoxLayout(samping, BoxLayout.Y_AXIS));
        samping.add(penuh(atasInv, 26));
        samping.add(Box.createVerticalStrut(10));
        struk.setAlignmentX(LEFT_ALIGNMENT);
        samping.add(struk);
        samping.add(Box.createVerticalStrut(12));
        samping.add(penuh(tombol, 40));

        JPanel tengah = new JPanel(new BorderLayout(18, 0));
        tengah.setOpaque(false);
        tengah.add(kiri, BorderLayout.CENTER);
        tengah.add(kolomKanan(samping, 320), BorderLayout.EAST);
        p.add(tengah, BorderLayout.CENTER);
        isiStruk();
        return p;
    }

    protected boolean cekInvoice() {
        if (invoiceDipilih == null) info("Pilih transaksi pada tabel riwayat dahulu.");
        return invoiceDipilih != null;
    }

    /**
     * Baris riwayat dipilih -> siapkan struknya.
     * ID positif = sesi -> ambil Invoice lengkap dari database.
     * ID negatif = top-up -> ambil dari topupMap (datanya sudah dimuat bersama tabel).
     */
    protected void muatInvoiceTerpilih() {
        int b = tRiwayat.getSelectedRow();
        invoiceDipilih = null;
        topupDipilih = null;
        if (b >= 0) {
            int id = (int) mRiwayat.getValueAt(tRiwayat.convertRowIndexToModel(b), 0);
            if (id < 0) {
                topupDipilih = topupMap.get(-id);
            } else {
                try {
                    invoiceDipilih = sesiDAO.invoice(id);
                } catch (SQLException ex) {
                    error(ex);
                }
            }
        }
        isiStruk();
    }

    protected static String nomorTopup(Topup t) {
        return "TOP-" + t.getWaktu().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-" + String.format("%04d", t.getIdTopup());
    }

    /** Cetak sebuah panel (dipakai untuk struk top-up). PrinterJob = fitur cetak bawaan Java. */
    protected void cetakKomponen(JComponent k, String nama) {
        java.awt.print.PrinterJob job = java.awt.print.PrinterJob.getPrinterJob();
        job.setJobName(nama);
        job.setPrintable((g, pf, hal) -> {
            if (hal > 0) return java.awt.print.Printable.NO_SUCH_PAGE;
            Graphics2D g2 = (Graphics2D) g;
            g2.translate(pf.getImageableX(), pf.getImageableY());
            double s = Math.min(1.0, pf.getImageableWidth() / k.getWidth());
            g2.scale(s, s);
            k.printAll(g2);
            return java.awt.print.Printable.PAGE_EXISTS;
        });
        if (job.printDialog()) {
            try { job.print(); } catch (java.awt.print.PrinterException ex) { info("Gagal mencetak: " + ex.getMessage()); }
        }
    }

    /** Simpan sebuah panel sebagai gambar PNG (2x lebih tajam). */
    protected void simpanKomponen(JComponent k, String nama) {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(nama + ".png"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith(".png")) f = new File(f.getPath() + ".png");
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(k.getWidth() * 2, k.getHeight() * 2,
                java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.scale(2, 2);
        k.printAll(g);
        g.dispose();
        try {
            javax.imageio.ImageIO.write(img, "png", f);
            info("Struk disimpan ke:\n" + f.getAbsolutePath());
        } catch (Exception ex) {
            info("Gagal menyimpan: " + ex.getMessage());
        }
    }

    /**
     * Menyusun isi struk pratinjau. Bentuknya meniru struk kasir:
     * logo + tanggal/operator, garis putus-putus, rincian, garis putus-putus, total, ucapan.
     * Isinya dibangun ulang (removeAll lalu add) setiap ganti transaksi.
     */
    protected void isiStruk() {
        strukIsi.removeAll();
        Invoice inv = invoiceDipilih;
        if (topupDipilih != null) {
            isiStrukTopup(topupDipilih);
        } else if (inv == null) {
            lblNoInvoice.setText("");
            JLabel kosong = new JLabel("<html><center>Pilih transaksi di tabel<br>untuk melihat invoice</center></html>");
            kosong.setFont(F_BIASA);
            kosong.setForeground(TEKS_PUDAR);
            strukIsi.add(penuh(kosong, 60));
        } else {
            lblNoInvoice.setText(inv.getNomor());
            JLabel logo = new JLabel("⬢  CoWork Hub");
            logo.setFont(new Font("Segoe UI Symbol", Font.BOLD, 16));
            logo.setForeground(TEKS);
            JLabel tgl = new JLabel(inv.getSelesai().format(FMT_TGL_PENDEK) + " · " + inv.getOperator());
            tgl.setFont(F_KECIL);
            tgl.setForeground(TEKS_PUDAR);
            strukIsi.add(penuh(logo, 24));
            strukIsi.add(penuh(tgl, 18));
            strukIsi.add(Box.createVerticalStrut(10));
            strukIsi.add(penuh(new GarisPutus(), 10));
            strukIsi.add(Box.createVerticalStrut(6));
            strukIsi.add(barisStruk("Pelanggan", inv.getPelanggan()));
            strukIsi.add(barisStruk("Unit", inv.getUnit() + " · " + inv.getFasilitas().getLabelJenis()));
            strukIsi.add(barisStruk("Mulai", inv.getMulai().format(FMT_JAM)));
            strukIsi.add(barisStruk("Selesai", inv.getSelesai().format(FMT_JAM)));
            strukIsi.add(barisStruk("Durasi", durasiPendek(inv.getDurasiMenit())));
            strukIsi.add(barisStruk("Tarif", rupiah(inv.getFasilitas().getTarifPerJam()) + " / jam"));
            if (inv.isMember() && inv.getPotongan() > 0) {
                strukIsi.add(barisStruk("Potongan saldo", "- " + rupiah(inv.getPotongan())));
            }
            strukIsi.add(barisStruk("Pembayaran", inv.getLabelMetode()));
            strukIsi.add(Box.createVerticalStrut(6));
            strukIsi.add(penuh(new GarisPutus(), 10));
            strukIsi.add(Box.createVerticalStrut(6));
            JLabel total = new JLabel(rupiah(inv.getTotalBayar()));
            total.setFont(new Font("Consolas", Font.BOLD, 20));
            total.setForeground(TEKS);
            JLabel lTotal = new JLabel("Total");
            lTotal.setFont(new Font("Segoe UI", Font.BOLD, 15));
            lTotal.setForeground(TEKS);
            JPanel bTotal = new JPanel(new BorderLayout());
            bTotal.setOpaque(false);
            bTotal.add(lTotal, BorderLayout.WEST);
            bTotal.add(total, BorderLayout.EAST);
            strukIsi.add(penuh(bTotal, 32));
            strukIsi.add(Box.createVerticalStrut(8));
            JLabel terima = new JLabel("Terima kasih sudah berkunjung", SwingConstants.CENTER);
            terima.setFont(F_KECIL);
            terima.setForeground(TEKS_PUDAR);
            strukIsi.add(penuh(terima, 18));
        }
        strukIsi.revalidate();
        strukIsi.repaint();
    }

    /** Struk top-up member: bentuknya sama dengan struk sesi, isinya nominal top-up. */
    protected void isiStrukTopup(Topup t) {
        lblNoInvoice.setText(nomorTopup(t));
        JLabel logo = new JLabel("⬢  CoWork Hub");
        logo.setFont(new Font("Segoe UI Symbol", Font.BOLD, 16));
        logo.setForeground(TEKS);
        JLabel tgl = new JLabel(t.getWaktu().format(FMT_TGL_PENDEK) + " · Top-up saldo member");
        tgl.setFont(F_KECIL);
        tgl.setForeground(TEKS_PUDAR);
        strukIsi.add(penuh(logo, 24));
        strukIsi.add(penuh(tgl, 18));
        strukIsi.add(Box.createVerticalStrut(10));
        strukIsi.add(penuh(new GarisPutus(), 10));
        strukIsi.add(Box.createVerticalStrut(6));
        strukIsi.add(barisStruk("Member", t.getNamaMember()));
        strukIsi.add(barisStruk("Waktu", t.getWaktu().format(FMT_JAM)));
        strukIsi.add(barisStruk("Saldo masuk", "+ " + rupiah(t.getHarga())));
        strukIsi.add(barisStruk("Pembayaran", Pembayaran.label(t.getMetodeBayar())));
        strukIsi.add(Box.createVerticalStrut(6));
        strukIsi.add(penuh(new GarisPutus(), 10));
        strukIsi.add(Box.createVerticalStrut(6));
        JLabel total = new JLabel(rupiah(t.getHarga()));
        total.setFont(new Font("Consolas", Font.BOLD, 20));
        total.setForeground(TEKS);
        JLabel lTotal = new JLabel("Total");
        lTotal.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lTotal.setForeground(TEKS);
        JPanel bTotal = new JPanel(new BorderLayout());
        bTotal.setOpaque(false);
        bTotal.add(lTotal, BorderLayout.WEST);
        bTotal.add(total, BorderLayout.EAST);
        strukIsi.add(penuh(bTotal, 32));
        strukIsi.add(Box.createVerticalStrut(8));
        JLabel terima = new JLabel("Terima kasih sudah top-up", SwingConstants.CENTER);
        terima.setFont(F_KECIL);
        terima.setForeground(TEKS_PUDAR);
        strukIsi.add(penuh(terima, 18));
    }

    protected JPanel barisStruk(String kunci, String nilai) {
        JLabel k = new JLabel(kunci);
        k.setFont(F_BIASA);
        k.setForeground(TEKS_2);
        JLabel n = new JLabel(nilai);
        n.setFont(new Font("Segoe UI Symbol", Font.BOLD, 13));
        n.setForeground(TEKS);
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setOpaque(false);
        p.add(k, BorderLayout.WEST);
        p.add(n, BorderLayout.EAST);
        return penuh(p, 26);
    }

    /**
     * Filter tabel riwayat sesuai rentang tanggal DAN isi kotak cari.
     * Tiap syarat dibikin jadi satu RowFilter, dikumpulin di List, lalu digabung pakai
     * RowFilter.andFilter() -> baris cuma tampil kalau lolos SEMUA syarat.
     */
    protected void filterRiwayat() {
        List<RowFilter<DefaultTableModel, Integer>> filter = new ArrayList<>();
        if (tipeRiwayat > 0) {                 // 1 = sesi (ID positif), 2 = top-up (ID negatif)
            final boolean sesiSaja = tipeRiwayat == 1;
            filter.add(new RowFilter<DefaultTableModel, Integer>() {
                @Override public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> e) {
                    return ((Integer) e.getValue(0) > 0) == sesiSaja;
                }
            });
        }
        if (rentangRiwayat < 3) {
            final LocalDate hariIni = LocalDate.now();
            final int rentang = rentangRiwayat;
            filter.add(new RowFilter<DefaultTableModel, Integer>() {
                @Override public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> e) {
                    LocalDate d = LocalDateTime.parse(e.getStringValue(5), FMT).toLocalDate();
                    if (rentang == 0) return d.equals(hariIni);
                    if (rentang == 1) return !d.isBefore(hariIni.minusDays(6));
                    return d.getYear() == hariIni.getYear() && d.getMonthValue() == hariIni.getMonthValue();
                }
            });
        }
        String q = kolomCari[3] == null ? "" : kolomCari[3].getText().trim();
        if (!q.isEmpty()) {
            // "12", "#12", "#0012" atau "INV-20261119-0012" -> cari ID sesi persis
            String angka = q.toUpperCase().startsWith("INV-") ? q.substring(q.lastIndexOf('-') + 1)
                         : q.startsWith("#") ? q.substring(1) : q;
            if (angka.matches("\\d+")) {
                int id = Integer.parseInt(angka);
                filter.add(new RowFilter<DefaultTableModel, Integer>() {
                    @Override public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> e) {
                        return ((Integer) e.getValue(0)) == id;
                    }
                });
            } else {
                filter.add(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(q), 1, 2, 3));
            }
        }
        sorterRiwayat.setRowFilter(filter.isEmpty() ? null : RowFilter.andFilter(filter));
        perbaruiStatRiwayat();
    }

    /** Kalau belum ada yang dipilih, pilih baris pertama supaya pratinjau invoice langsung terisi. */
    protected void pilihBarisPertama() {
        if (tRiwayat.getSelectedRow() < 0 && tRiwayat.getRowCount() > 0) tRiwayat.setRowSelectionInterval(0, 0);
        else if (tRiwayat.getRowCount() == 0) { invoiceDipilih = null; isiStruk(); }
    }

    /** Hitung jumlah transaksi & total pemakaian dari baris yang SEDANG TAMPIL saja (ikut filter). */
    protected void perbaruiStatRiwayat() {
        int tampil = tRiwayat.getRowCount(), menit = 0;
        for (int i = 0; i < tampil; i++) menit += (Integer) mRiwayat.getValueAt(tRiwayat.convertRowIndexToModel(i), 6);
        rwTransaksi.setText(String.valueOf(tampil));
        rwPemakaian.setText(durasiPendek(menit));
    }

    // =====================================================================
    //  HALAMAN REKAP BULANAN
    // =====================================================================

    /**
     * Halaman Rekap Bulanan. Bulan dipilih lewat tombol ‹ › di header.
     * Isinya: 4 kartu statistik, grafik batang pendapatan harian, lalu dua kartu
     * berdampingan: "Pendapatan per jenis" (bar horizontal) dan "Rincian per hari" (tabel).
     */
}

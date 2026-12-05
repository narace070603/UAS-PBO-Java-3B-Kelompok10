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

/** Halaman rekap bulanan dan pemuatan data. */
class MainFormRekap extends MainFormRiwayat {
    protected JPanel buatHalamanRekap() {
        JPanel p = halaman();

        JPanel stat = new JPanel(new GridLayout(1, 4, 16, 0));
        stat.setOpaque(false);
        stat.add(kartuStat("Total pendapatan", rkPendapatan, HIJAU,
                "<html>Uang yang benar-benar diterima bulan ini (Tunai + QRIS):<br>"
                        + "pembayaran sesi non-member + top-up saldo member.<br>"
                        + "Sesi member yang dibayar pakai saldo tidak dihitung lagi.</html>"));
        stat.add(kartuStat("Jumlah sesi", rkSesi, AKSEN_1, "Banyaknya sesi yang selesai bulan ini (member & non-member)"));
        stat.add(kartuStat("Total pemakaian", rkJam, AKSEN_2, "Total jam semua unit dipakai bulan ini"));
        stat.add(kartuStat("Rata-rata per hari", rkRata, KUNING,
                "<html>Total pendapatan dibagi jumlah hari.<br>Untuk bulan berjalan, dibagi hari yang sudah lewat saja.</html>"));
        rkPendapatan.setForeground(AKSEN_1);

        // Kartu grafik: judul kiri, legenda kanan
        lblLegendaMaks.setFont(F_KECIL);
        lblLegendaMaks.setForeground(TEKS_2);
        JLabel lgHariIni = new JLabel("<html><span style='color:#0369a1'>■</span> Hari ini</html>");
        lgHariIni.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 12));
        lgHariIni.setForeground(TEKS_2);
        JLabel petunjuk = new JLabel("Arahkan mouse ke batang untuk detail");
        petunjuk.setFont(F_KECIL);
        petunjuk.setForeground(TEKS_PUDAR);
        JPanel legenda = new JPanel(new FlowLayout(FlowLayout.RIGHT, 16, 0));
        legenda.setOpaque(false);
        legenda.add(petunjuk);
        legenda.add(lblLegendaMaks);
        legenda.add(lgHariIni);
        JPanel atasGrafik = new JPanel(new BorderLayout());
        atasGrafik.setOpaque(false);
        atasGrafik.add(judulKartu("Pendapatan harian"), BorderLayout.WEST);
        atasGrafik.add(legenda, BorderLayout.EAST);
        JPanel kGrafik = new PanelBulat(KARTU, GARIS, 14);
        kGrafik.setLayout(new BorderLayout(0, 12));
        kGrafik.setBorder(new EmptyBorder(16, 20, 14, 20));
        kGrafik.add(atasGrafik, BorderLayout.NORTH);
        grafik.setPreferredSize(new Dimension(0, 200));
        kGrafik.add(grafik, BorderLayout.CENTER);

        // Kartu pendapatan per jenis (diisi dinamis di muatRekap)
        panelJenis.setOpaque(false);
        panelJenis.setLayout(new BoxLayout(panelJenis, BoxLayout.Y_AXIS));
        JPanel kJenis = new PanelBulat(KARTU, GARIS, 14);
        kJenis.setLayout(new BorderLayout(0, 14));
        kJenis.setBorder(new EmptyBorder(16, 20, 16, 20));
        kJenis.add(judulKartu("Pendapatan per jenis"), BorderLayout.NORTH);
        kJenis.add(panelJenis, BorderLayout.CENTER);

        // Kartu rincian per hari
        gayaTabel(tRkHari, 34);
        tRkHari.getColumn("Tanggal").setCellRenderer(new RendererTeks(F_BIASA, TEKS, SwingConstants.LEFT));
        tRkHari.getColumn("Sesi").setCellRenderer(new RendererTeks(F_MONO, TEKS, SwingConstants.LEFT));
        tRkHari.getColumn("Total jam").setCellRenderer(new RendererTeks(F_MONO, TEKS, SwingConstants.LEFT));
        tRkHari.getColumn("Pendapatan").setCellRenderer(new RendererTeks(F_MONO, TEKS, SwingConstants.RIGHT));
        tRkHari.getColumn("Tanggal").setPreferredWidth(130);
        tRkHari.getColumn("Sesi").setPreferredWidth(50);
        tRkHari.getColumn("Total jam").setPreferredWidth(80);
        tRkHari.getColumn("Pendapatan").setPreferredWidth(120);
        JButton lihat = tautan("Lihat semua");
        lihat.addActionListener(e -> bukaHalaman(3));
        JPanel atasHari = new JPanel(new BorderLayout());
        atasHari.setOpaque(false);
        atasHari.add(judulKartu("Rincian per hari"), BorderLayout.WEST);
        atasHari.add(lihat, BorderLayout.EAST);
        JScrollPane spHari = new JScrollPane(tRkHari);
        spHari.setBorder(null);
        spHari.getViewport().setBackground(KARTU);
        spHari.setPreferredSize(new Dimension(0, 200));
        JPanel kHari = new PanelBulat(KARTU, GARIS, 14);
        kHari.setLayout(new BorderLayout(0, 10));
        kHari.setBorder(new EmptyBorder(16, 20, 16, 20));
        kHari.add(atasHari, BorderLayout.NORTH);
        kHari.add(spHari, BorderLayout.CENTER);

        JPanel bawah = new JPanel(new GridLayout(1, 2, 16, 0));
        bawah.setOpaque(false);
        bawah.add(kJenis);
        bawah.add(kHari);

        JPanel isi = new JPanel(new BorderLayout(0, 16));
        isi.setOpaque(false);
        isi.add(kGrafik, BorderLayout.NORTH);
        isi.add(bawah, BorderLayout.CENTER);

        p.add(stat, BorderLayout.NORTH);
        p.add(isi, BorderLayout.CENTER);
        return p;
    }

    /**
     * Ambil data rekap bulan yang dipilih: per jenis unit (+ top-up) dan per hari.
     * Hasilnya dipakai buat isi kartu statistik, grafik, bar per jenis, dan tabel per hari.
     * Rata-rata per hari: kalau bulan berjalan, dibagi jumlah hari yang SUDAH lewat saja.
     */
    protected void muatRekap() {
        YearMonth ym = bulanRekap;
        lblBulan.setText(kapital(ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", ID))));
        LocalDate hariIni = LocalDate.now();
        subJudul[4] = "Data sampai " + (ym.equals(YearMonth.from(hariIni)) ? hariIni : ym.atEndOfMonth()).format(FMT_TGL);
        if (halamanAktif == 4) lblSubJudul.setText(subJudul[4]);
        try {
            int totalSesi = 0, totalMenit = 0, totalUang = 0;
            rekapJenisTerakhir = sesiDAO.rekapPerJenis(ym.getYear(), ym.getMonthValue());
            for (Rekap r : rekapJenisTerakhir) {
                totalUang += r.getPendapatan();
                if (r.getKunci().equals("TOPUP")) continue;
                totalSesi += r.getJumlahSesi();
                totalMenit += r.getTotalMenit();
            }
            rekapMetodeTerakhir = sesiDAO.rekapPerMetode(ym.getYear(), ym.getMonthValue());
            isiPanelJenis(totalUang);

            List<Rekap> perHari = sesiDAO.rekapPerHari(ym.getYear(), ym.getMonthValue());
            mRkHari.setRowCount(0);
            for (int i = perHari.size() - 1; i >= 0; i--) {          // terbaru di atas
                Rekap r = perHari.get(i);
                LocalDate tgl = LocalDate.parse(r.getKunci());
                String teks = tgl.format(DateTimeFormatter.ofPattern("d MMM", ID)) + (tgl.equals(hariIni) ? "  · hari ini" : "");
                mRkHari.addRow(new Object[]{teks, r.getJumlahSesi(), jam(r.getTotalMenit()), rupiah(r.getPendapatan())});
            }
            int hariIniIdx = YearMonth.from(hariIni).equals(ym) ? hariIni.getDayOfMonth() - 1 : -1;
            grafik.setData(perHari, ym, hariIniIdx);
            int maksTgl = grafik.tanggalMaks();
            lblLegendaMaks.setText(maksTgl > 0 ? "<html><span style='color:#6366f1'>■</span> Tertinggi · " + maksTgl + " "
                    + ym.format(DateTimeFormatter.ofPattern("MMM", ID)) + "</html>" : "");

            int jumlahHari = hariIniIdx >= 0 ? hariIniIdx + 1 : ym.isAfter(YearMonth.from(hariIni)) ? 1 : ym.lengthOfMonth();
            rkPendapatan.setText(rupiah(totalUang));
            rkSesi.setText(angka(String.valueOf(totalSesi), "sesi"));
            rkJam.setText(angka(jamBulat(totalMenit), "jam"));
            rkRata.setText(rupiah(totalUang / jumlahHari));
        } catch (SQLException ex) {
            error(ex);
        }
    }

    /** Bar horizontal per jenis, diurutkan dari pendapatan terbesar. */
    protected void isiPanelJenis(int total) {
        panelJenis.removeAll();
        List<Rekap> urut = new ArrayList<>(rekapJenisTerakhir);
        urut.sort((a, b) -> b.getPendapatan() - a.getPendapatan());
        Color[] warna = {AKSEN_1, BIRU_TUA, KUNING_TUA, TEKS_PUDAR};
        int i = 0;
        for (Rekap r : urut) {
            boolean topup = r.getKunci().equals("TOPUP");
            String nama = topup ? "Top-up member" : labelJenis(r.getKunci());
            int persen = total == 0 ? 0 : (int) Math.round(r.getPendapatan() * 100.0 / total);
            JLabel n = new JLabel(nama);
            n.setFont(F_TEBAL);
            n.setForeground(TEKS);
            JLabel v = new JLabel("<html><span style='font-family:Consolas'>" + rupiah(r.getPendapatan())
                    + "</span> <span style='color:#64748b'>· " + persen + "%</span></html>");
            v.setFont(F_BIASA);
            v.setForeground(TEKS);
            JPanel baris = new JPanel(new BorderLayout());
            baris.setOpaque(false);
            baris.add(n, BorderLayout.WEST);
            baris.add(v, BorderLayout.EAST);
            Bar bar = new Bar();
            bar.setTinggi(8);
            bar.set(persen / 100.0, warna[Math.min(i, warna.length - 1)]);
            JLabel ket = new JLabel(topup ? r.getJumlahSesi() + " transaksi top-up"
                    : r.getJumlahSesi() + " sesi · " + jamBulat(r.getTotalMenit()) + " jam");
            ket.setFont(F_KECIL);
            ket.setForeground(TEKS_PUDAR);
            String penjelasan = topup
                    ? "<html><b>Top-up saldo member</b><br>" + r.getJumlahSesi() + " transaksi, total " + rupiah(r.getPendapatan())
                      + "<br>" + persen + "% dari total pendapatan bulan ini.<br>Uang top-up dihitung saat member mengisi saldo.</html>"
                    : "<html><b>" + nama + "</b> · tarif " + rupiah(Fasilitas.tarifUntuk(r.getKunci())) + "/jam<br>"
                      + r.getJumlahSesi() + " sesi selesai, dipakai " + jamBulat(r.getTotalMenit()) + " jam<br>"
                      + "Pendapatan " + rupiah(r.getPendapatan()) + " (" + persen + "% dari total)<br>"
                      + "Sesi member yang dibayar pakai saldo tidak ikut dihitung di sini.</html>";
            tambahBarisBar(baris, bar, ket, penjelasan);
            i++;
        }
        if (urut.isEmpty()) {
            JLabel k = new JLabel("Belum ada transaksi di bulan ini");
            k.setFont(F_BIASA);
            k.setForeground(TEKS_PUDAR);
            panelJenis.add(k);
        } else {
            isiPanelMetode(total);
        }
        panelJenis.revalidate();
        panelJenis.repaint();
    }

    /** Bagian "Metode pembayaran": bar Tunai vs QRIS di bawah pendapatan per jenis. */
    protected void isiPanelMetode(int total) {
        if (rekapMetodeTerakhir.isEmpty()) return;
        panelJenis.add(Box.createVerticalStrut(4));
        panelJenis.add(penuh(new GarisPutus(), 8));
        panelJenis.add(Box.createVerticalStrut(10));
        panelJenis.add(judulKecil("METODE PEMBAYARAN"));
        panelJenis.add(Box.createVerticalStrut(10));
        for (Rekap r : rekapMetodeTerakhir) {
            boolean qris = r.getKunci().equals(Pembayaran.QRIS);
            String nama = Pembayaran.label(r.getKunci());
            int persen = total == 0 ? 0 : (int) Math.round(r.getPendapatan() * 100.0 / total);
            JLabel n = new JLabel(nama);
            n.setFont(F_TEBAL);
            n.setForeground(TEKS);
            JLabel v = new JLabel("<html><span style='font-family:Consolas'>" + rupiah(r.getPendapatan())
                    + "</span> <span style='color:#64748b'>· " + persen + "%</span></html>");
            v.setFont(F_BIASA);
            JPanel baris = new JPanel(new BorderLayout());
            baris.setOpaque(false);
            baris.add(n, BorderLayout.WEST);
            baris.add(v, BorderLayout.EAST);
            Bar bar = new Bar();
            bar.setTinggi(8);
            bar.set(persen / 100.0, qris ? AKSEN_1 : HIJAU);
            JLabel ket = new JLabel(r.getJumlahSesi() + " transaksi (sesi + top-up)");
            ket.setFont(F_KECIL);
            ket.setForeground(TEKS_PUDAR);
            tambahBarisBar(baris, bar, ket, "<html><b>Dibayar " + nama + "</b><br>" + r.getJumlahSesi()
                    + " transaksi, total " + rupiah(r.getPendapatan()) + " (" + persen + "% dari total)<br>"
                    + (qris ? "Pastikan jumlahnya cocok dengan mutasi QRIS." : "Pastikan jumlahnya cocok dengan uang di laci kasir.")
                    + "</html>");
        }
    }

    /**
     * Satu baris bar (nama+nilai, bar, keterangan) dibungkus satu panel supaya penjelasannya
     * (tooltip) muncul di mana pun mouse diarahkan pada baris itu, dan barisnya disorot saat hover.
     */
    protected void tambahBarisBar(JPanel baris, Bar bar, JLabel ket, String penjelasan) {
        JPanel blok = new JPanel() {
            boolean hover;
            {
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                    @Override public void mouseExited(MouseEvent e) {
                        if (!contains(e.getPoint())) { hover = false; repaint(); }
                    }
                });
            }
            @Override protected void paintComponent(Graphics g) {
                if (hover) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(HALUS);
                    g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 10, 10));
                    g2.dispose();
                }
            }
        };
        blok.setOpaque(false);
        blok.setLayout(new BoxLayout(blok, BoxLayout.Y_AXIS));
        blok.setBorder(new EmptyBorder(6, 8, 6, 8));
        blok.add(penuh(baris, 20));
        blok.add(Box.createVerticalStrut(6));
        blok.add(penuh(bar, 8));
        blok.add(Box.createVerticalStrut(4));
        blok.add(penuh(ket, 16));
        blok.setToolTipText(penjelasan);
        blok.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        panelJenis.add(penuh(blok, 66));
        panelJenis.add(Box.createVerticalStrut(4));
    }

    /** Tombol "Ekspor": simpan rekap bulan ini ke file CSV (bisa dibuka di Excel). */
    protected void eksporRekap() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("rekap-" + bulanRekap + ".csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith(".csv")) f = new File(f.getPath() + ".csv");
        try (PrintWriter w = new PrintWriter(f, StandardCharsets.UTF_8.name())) {
            w.println("Rekap " + lblBulan.getText());
            w.println();
            w.println("Jenis;Transaksi;Total menit;Pendapatan");
            for (Rekap r : rekapJenisTerakhir) {
                w.println((r.getKunci().equals("TOPUP") ? "Top-up member" : labelJenis(r.getKunci())) + ";"
                        + r.getJumlahSesi() + ";" + r.getTotalMenit() + ";" + r.getPendapatan());
            }
            w.println();
            w.println("Metode bayar;Transaksi;Pendapatan");
            for (Rekap r : rekapMetodeTerakhir) {
                w.println(Pembayaran.label(r.getKunci()) + ";" + r.getJumlahSesi() + ";" + r.getPendapatan());
            }
            w.println();
            w.println("Tanggal;Sesi;Total jam;Pendapatan");
            for (int i = mRkHari.getRowCount() - 1; i >= 0; i--) {
                w.println(mRkHari.getValueAt(i, 0) + ";" + mRkHari.getValueAt(i, 1) + ";"
                        + mRkHari.getValueAt(i, 2) + ";" + mRkHari.getValueAt(i, 3));
            }
            info("Rekap disimpan ke:\n" + f.getAbsolutePath());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal menyimpan: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // =====================================================================
    //  MEMUAT DATA DARI DATABASE
    // =====================================================================

    /**
     * "Refresh" besar: ambil ulang SEMUA data dari database lalu isi ke semua halaman
     * (panel mulai sesi, peta unit, tabel unit, tabel member, riwayat, kartu statistik).
     * Dipanggil setiap habis tambah/ubah/hapus, biar tampilan selalu sinkron dengan database.
     * Pilihan user (unit/member/transaksi yang lagi dipilih) diingat dulu, lalu dipilih lagi.
     */
    protected void muatSemua() {
        try {
            // --- Unit tersedia untuk sesi baru ---
            int idUnitLama = unitDipilih == null ? -1 : unitDipilih.getId();
            unitTersedia = komputerDAO.tersedia();
            Fasilitas pilih = unitTersedia.isEmpty() ? null : unitTersedia.get(0);
            for (Fasilitas f : unitTersedia) if (f.getId() == idUnitLama) pilih = f;
            pilihUnit(pilih);

            // --- Sesi aktif (dimuat duluan karena saldo member yang sedang sesi ikut berkurang) ---
            aktifList = sesiDAO.aktif();
            sesiMember.clear();
            for (Sesi s : aktifList) if (s.isMember()) sesiMember.put(s.getIdMember(), s);
            List<Sesi> riwayat = sesiDAO.riwayat();

            // --- Member (satu jenis, saldo dalam rupiah) ---
            int idMemberLama = barisMember() >= 0 ? (int) mMember.getValueAt(barisMember(), 0) : -1;
            Member memberCombo = (Member) cmbMember.getSelectedItem();
            semuaMember = memberDAO.semua();
            memberMap.clear();
            for (Member m : semuaMember) memberMap.put(m.getId(), m);
            cmbMember.removeAllItems();
            mMember.setRowCount(0);
            DateTimeFormatter fmtTgl = DateTimeFormatter.ofPattern("d MMM yyyy", ID);
            for (Member m : semuaMember) {
                cmbMember.addItem(m);
                if (memberCombo != null && memberCombo.getId() == m.getId()) cmbMember.setSelectedItem(m);
                mMember.addRow(new Object[]{m.getId(), m.getNama(), m.getNoHp(), saldoLive(m),
                        m.getTglDaftar().format(fmtTgl), ""});
            }
            if (idMemberLama >= 0) pilihBarisMember(idMemberLama);
            else if (tMember.getRowCount() > 0) tMember.setRowSelectionInterval(0, 0);
            hitungStatMember();
            terapkanFilterMember();
            perbaruiTopup();
            perbaruiInfoMulai();
            LocalDate hariIni = LocalDate.now();
            Map<String, Integer> pakaiHariIni = new HashMap<>();     // nama unit -> menit dipakai hari ini
            for (Sesi s : riwayat) {
                if (s.getSelesai().toLocalDate().equals(hariIni)) pakaiHariIni.merge(s.getNamaPc(), s.getDurasiMenit(), Integer::sum);
            }
            for (Sesi s : aktifList) {
                LocalDateTime awal = s.getMulai().toLocalDate().equals(hariIni) ? s.getMulai() : hariIni.atStartOfDay();
                pakaiHariIni.merge(s.getNamaPc(), SesiDAO.hitungMenit(awal, LocalDateTime.now()), Integer::sum);
            }

            // --- Unit: tabel + jumlah per chip + peta ---
            semuaUnit = komputerDAO.semua();
            int idPcLama = barisPc() >= 0 ? (int) mPc.getValueAt(barisPc(), 0) : -1;
            int[] hitung = new int[5];
            int rusak = 0;
            mPc.setRowCount(0);
            for (Fasilitas f : semuaUnit) {
                mPc.addRow(new Object[]{f.getId(), f.getNama(), f.getLabelJenis(), rupiah(f.getTarifPerJam()),
                        f.getStatus(), pakaiHariIni.getOrDefault(f.getNama(), 0), ""});
                hitung[0]++;
                for (int i = 1; i <= 3; i++) if (LABEL_CHIP_UNIT[i].equals(f.getLabelJenis())) hitung[i]++;
                if (f.getStatus().equals("RUSAK")) { hitung[4]++; rusak++; }
            }
            for (int i = 0; i < chipUnit.length; i++) chipUnit[i].setJumlah(hitung[i]);
            if (idPcLama >= 0) {
                for (int i = 0; i < tPc.getRowCount(); i++) {
                    if ((int) mPc.getValueAt(tPc.convertRowIndexToModel(i), 0) == idPcLama) tPc.setRowSelectionInterval(i, i);
                }
            }
            subJudul[1] = semuaUnit.size() + " unit terdaftar · " + rusak + " perlu perbaikan";
            subJudul[2] = "Saldo member berupa uang · berkurang selama sesi berjalan";
            subJudul[3] = "Sesi yang sudah selesai & top-up saldo member";
            bangunPeta();

            // --- Riwayat ---
            // Riwayat = gabungan SESI selesai + TOP-UP member, diurutkan dari yang terbaru.
            // Baris top-up: ID negatif, unit "Top-up saldo", durasi 0, biaya = nominal top-up.
            int idRwLama = tRiwayat.getSelectedRow() >= 0
                    ? (int) mRiwayat.getValueAt(tRiwayat.convertRowIndexToModel(tRiwayat.getSelectedRow()), 0) : Integer.MIN_VALUE;
            List<Object[]> baris = new ArrayList<>();
            List<LocalDateTime> waktuBaris = new ArrayList<>();
            for (Sesi s : riwayat) {
                String bayar = s.isMember() && s.getTotalBiaya() == 0 ? Pembayaran.label(Pembayaran.SALDO)
                        : Pembayaran.label(s.getMetodeBayar());
                baris.add(new Object[]{s.getIdSesi(), s.getNamaPc(), labelJenis(s.getJenis()),
                        s.isMember() ? "★ " + s.getPelanggan() : s.getPelanggan(),
                        s.getMulai().format(FMT), s.getSelesai().format(FMT),
                        s.getDurasiMenit(), rupiah(s.getTotalBiaya()), bayar});
                waktuBaris.add(s.getSelesai());
            }
            topupMap.clear();
            for (Topup t : memberDAO.riwayatTopup()) {
                topupMap.put(t.getIdTopup(), t);
                String w = t.getWaktu().format(FMT);
                baris.add(new Object[]{-t.getIdTopup(), "Top-up saldo", "Member",
                        "★ " + t.getNamaMember(), w, w, 0, rupiah(t.getHarga()), Pembayaran.label(t.getMetodeBayar())});
                waktuBaris.add(t.getWaktu());
            }
            Integer[] urut = new Integer[baris.size()];
            for (int i = 0; i < urut.length; i++) urut[i] = i;
            java.util.Arrays.sort(urut, (a, b2) -> waktuBaris.get(b2).compareTo(waktuBaris.get(a)));
            mRiwayat.setRowCount(0);
            for (int i : urut) mRiwayat.addRow(baris.get(i));
            filterRiwayat();
            for (int i = 0; i < tRiwayat.getRowCount(); i++) {
                if ((int) mRiwayat.getValueAt(tRiwayat.convertRowIndexToModel(i), 0) == idRwLama) tRiwayat.setRowSelectionInterval(i, i);
            }
            pilihBarisPertama();

            // --- Statistik ---
            String pendapatan = rupiah(sesiDAO.pendapatanHariIni());
            rwPendapatan.setText(pendapatan);
            statPendapatan.setText(pendapatan);
            statTersedia.setText(angka(String.valueOf(unitTersedia.size()), "/ " + semuaUnit.size() + " unit"));
            statAktif.setText(angka(String.valueOf(aktifList.size()), "sesi"));
            statRusak.setText(angka(String.valueOf(rusak), "unit rusak"));
            menu.get(0).setBadge(aktifList.size());
            lblSubJudul.setText(subJudul[halamanAktif] == null ? "" : subJudul[halamanAktif]);
        } catch (SQLException ex) {
            error(ex);
        }
    }
}

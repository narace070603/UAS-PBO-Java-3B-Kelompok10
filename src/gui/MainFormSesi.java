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

/** Halaman sesi aktif dan komponen kartu unit. */
abstract class MainFormSesi extends MainFormNavigasi {
    protected final List<KartuUnit> kartuUnit = new ArrayList<>();
    protected JPanel buatHalamanSesi() {
        JPanel p = halaman();

        JPanel stat = new JPanel(new GridLayout(1, 4, 16, 0));
        stat.setOpaque(false);
        stat.add(kartuStat("Unit tersedia", statTersedia, HIJAU));
        stat.add(kartuStat("Sesi berjalan", statAktif, AKSEN_1));
        stat.add(kartuStat("Pendapatan hari ini", statPendapatan, AKSEN_2));
        stat.add(kartuStat("Perlu perhatian", statRusak, KUNING));

        // ---- Kartu "Peta unit" (kiri) ----
        // ButtonGroup bikin chip saling eksklusif: pilih satu, yang lain otomatis lepas
        // (kayak radio button). Klik chip -> simpan jenisnya di filterPeta -> gambar ulang peta.
        JPanel chips = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        chips.setOpaque(false);
        String[] label = {"Semua", "PC Reguler", "PC VIP", "Meeting"};
        String[] jenis = {null, JENIS[0].getJenis(), JENIS[1].getJenis(), JENIS[2].getJenis()};
        ButtonGroup grup = new ButtonGroup();
        for (int i = 0; i < label.length; i++) {
            final String j = jenis[i];
            Chip c = new Chip(label[i]);
            c.setSelected(i == 0);
            c.addActionListener(e -> { filterPeta = j; bangunPeta(); });
            grup.add(c);
            chips.add(c);
        }
        JPanel atasPeta = new JPanel(new BorderLayout());
        atasPeta.setOpaque(false);
        atasPeta.add(judulKartu("Peta unit"), BorderLayout.WEST);
        atasPeta.add(chips, BorderLayout.EAST);

        gridUnit.setOpaque(false);
        JPanel bungkus = new JPanel(new BorderLayout());
        bungkus.setOpaque(false);
        bungkus.add(gridUnit, BorderLayout.NORTH);
        JScrollPane spPeta = new JScrollPane(bungkus);
        spPeta.setBorder(null);
        spPeta.setOpaque(false);
        spPeta.getViewport().setOpaque(false);
        spPeta.getVerticalScrollBar().setUnitIncrement(16);
        spPeta.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        // Grid responsif: jumlah kolom dihitung dari lebar area (tiap kartu minimal ~200px).
        // Layar lebar -> 4 kolom seperti mockup, layar sempit -> 3 kolom supaya teks tidak bertumpuk.
        spPeta.getViewport().addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) {
                int lebar = spPeta.getViewport().getWidth();
                int kolom = Math.max(2, Math.min(4, (lebar + 12) / (165 + 12)));
                if (((GridLayout) gridUnit.getLayout()).getColumns() != kolom) {
                    gridUnit.setLayout(new GridLayout(0, kolom, 12, 12));
                    gridUnit.revalidate();
                }
            }
        });

        JPanel peta = new PanelBulat(KARTU, GARIS, 14);
        peta.setLayout(new BorderLayout(0, 16));
        peta.setBorder(new EmptyBorder(18, 20, 18, 20));
        peta.add(atasPeta, BorderLayout.NORTH);
        peta.add(spPeta, BorderLayout.CENTER);

        // ---- Panel kanan ----
        JPanel samping = new JPanel(new BorderLayout(0, 16));
        samping.setOpaque(false);
        samping.add(buatPanelMulaiSesi(), BorderLayout.NORTH);
        samping.add(buatKartuTarif(), BorderLayout.CENTER);

        // BorderLayout: peta unit di tengah (melebar), panel form di kanan (EAST, lebar tetap)
        JPanel tengah = new JPanel(new BorderLayout(18, 0));
        tengah.setOpaque(false);
        tengah.add(peta, BorderLayout.CENTER);
        tengah.add(kolomKanan(samping, 320), BorderLayout.EAST);

        p.add(stat, BorderLayout.NORTH);
        p.add(tengah, BorderLayout.CENTER);
        return p;
    }

    /**
     * Panel "Mulai sesi baru" (persis mockup):
     * 1. Kotak unit terpilih (avatar inisial + nama + jenis/tarif + tombol "Ganti").
     * 2. Segmen "Non-member | Member". Perpindahannya pakai CardLayout kecil (panelPelanggan).
     *    - Non-member -> isi nama + pilih BILLING (Bebas / 30m / 1 / 2 / 3 jam).
     *      Billing = paket waktu yang dibayar di muka; nanti bisa ditambah sebelum habis.
     *    - Member -> pilih member; tampil jenis member (Reguler/VIP/Meeting) & saldonya.
     * 3. Tombol "Mulai sesi".
     */
    protected JPanel buatPanelMulaiSesi() {
        JPanel form = panelSamping();
        form.add(judulKartu("Mulai sesi baru"));
        form.add(Box.createVerticalStrut(14));

        // 1. Kotak unit terpilih
        lblUnitNama.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblUnitNama.setForeground(TEKS);
        lblUnitInfo.setFont(F_KECIL);
        lblUnitInfo.setForeground(TEKS_PUDAR);
        JPanel teks = new JPanel(new GridLayout(2, 1));
        teks.setOpaque(false);
        teks.add(lblUnitNama);
        teks.add(lblUnitInfo);
        Chip ganti = new Chip("Ganti");
        ganti.setKecil();
        ganti.addActionListener(e -> {
            ganti.setSelected(false);
            menuGantiUnit(ganti);
        });
        JPanel kotakUnit = new PanelBulat(HALUS, AKSEN_1, 10);
        kotakUnit.setLayout(new BorderLayout(12, 0));
        kotakUnit.setBorder(new EmptyBorder(11, 12, 11, 12));
        kotakUnit.add(avUnit, BorderLayout.WEST);
        kotakUnit.add(teks, BorderLayout.CENTER);
        JPanel bGanti = new JPanel(new GridBagLayout());
        bGanti.setOpaque(false);
        bGanti.add(ganti);
        kotakUnit.add(bGanti, BorderLayout.EAST);
        form.add(penuh(kotakUnit, 64));
        form.add(Box.createVerticalStrut(14));

        // 2. Jenis pelanggan -> isi kartu bawahnya beda (CardLayout):
        //    kartu "0" Non-member = nama + pilihan billing, kartu "1" Member = pilih member + info saldo.
        gayaCombo(cmbMember);
        cmbMember.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                Member m = (Member) v;
                String t = m == null ? "Belum ada member" : m.getNama() + "  ·  saldo " + rupiah(m.getSaldo())
                        + (sesiMember.containsKey(m.getId()) ? "  ·  sedang sesi" : "");
                Component c = super.getListCellRendererComponent(l, t, i, s, f);
                ((JLabel) c).setBorder(new EmptyBorder(4, 8, 4, 8));
                return c;
            }
        });
        cmbMember.addActionListener(e -> perbaruiInfoMulai());

        // Pilihan billing (paket waktu non-member)
        JPanel durasi = new JPanel(new GridLayout(1, 5, 4, 0));
        durasi.setOpaque(false);
        String[] lblDurasi = {"Bebas", "30m", "1 jam", "2 jam", "3 jam"};
        ButtonGroup grup = new ButtonGroup();
        for (int i = 0; i < chipDurasi.length; i++) {
            chipDurasi[i] = new Chip(lblDurasi[i]);
            chipDurasi[i].setKecil();
            chipDurasi[i].setBorder(new EmptyBorder(6, 2, 6, 2));
            chipDurasi[i].setSelected(i == 0);
            chipDurasi[i].addActionListener(e -> perbaruiInfoMulai());
            grup.add(chipDurasi[i]);
            durasi.add(chipDurasi[i]);
        }
        lblInfoBilling.setFont(F_KECIL);
        lblInfoMember.setFont(F_KECIL);
        lblInfoMember.setForeground(TEKS_PUDAR);

        JPanel kartuNon = new JPanel();
        kartuNon.setOpaque(false);
        kartuNon.setLayout(new BoxLayout(kartuNon, BoxLayout.Y_AXIS));
        kartuNon.add(blokField("Nama pelanggan", txtPelanggan));
        kartuNon.add(Box.createVerticalStrut(10));
        kartuNon.add(blokField("Billing", durasi));
        kartuNon.add(Box.createVerticalStrut(4));
        kartuNon.add(penuh(lblInfoBilling, 18));

        JPanel kartuMem = new JPanel();
        kartuMem.setOpaque(false);
        kartuMem.setLayout(new BoxLayout(kartuMem, BoxLayout.Y_AXIS));
        kartuMem.add(blokField("Member", cmbMember));
        kartuMem.add(Box.createVerticalStrut(8));
        kartuMem.add(penuh(lblInfoMember, 54));

        panelPelanggan.setOpaque(false);
        panelPelanggan.add(kartuNon, "0");
        panelPelanggan.add(kartuMem, "1");
        segPelanggan.setAksi(idx -> {
            kartuPelanggan.show(panelPelanggan, String.valueOf(idx));
            perbaruiInfoMulai();
        });
        form.add(blokField("Jenis pelanggan", segPelanggan));
        form.add(Box.createVerticalStrut(12));
        form.add(penuh(panelPelanggan, 154));
        form.add(Box.createVerticalStrut(14));

        // 4. Tombol mulai
        Tombol btnMulai = new Tombol("▶  Mulai sesi", AKSEN_1);
        btnMulai.addActionListener(e -> mulaiSesi());
        form.add(penuh(btnMulai, 44));
        return form;
    }

    protected JPanel buatKartuTarif() {
        JPanel tarif = panelSamping();
        tarif.add(judulKecil("TARIF PER JAM"));
        tarif.add(Box.createVerticalStrut(10));
        tarif.add(barisInfo("PC Reguler", rupiah(PCReguler.TARIF), true));
        tarif.add(Box.createVerticalStrut(8));
        tarif.add(barisInfo("PC VIP", rupiah(PCVip.TARIF), true));
        tarif.add(Box.createVerticalStrut(8));
        tarif.add(barisInfo("Meeting Room", rupiah(MeetingRoom.TARIF), true));
        JPanel atas = new JPanel(new BorderLayout());
        atas.setOpaque(false);
        atas.add(tarif, BorderLayout.NORTH);
        return atas;
    }

    /** Tombol "Ganti" -> muncul menu popup berisi semua unit yang masih tersedia. */
    protected void menuGantiUnit(Component asal) {
        JPopupMenu pm = new JPopupMenu();
        if (unitTersedia.isEmpty()) pm.add(new JMenuItem("Tidak ada unit tersedia")).setEnabled(false);
        for (Fasilitas f : unitTersedia) {
            JMenuItem it = new JMenuItem(f.getNama() + "   ·   " + f.getLabelJenis() + " · " + rupiah(f.getTarifPerJam()) + "/jam");
            it.setFont(F_BIASA);
            it.addActionListener(e -> pilihUnit(f));
            pm.add(it);
        }
        pm.show(asal, 0, asal.getHeight() + 4);
    }

    /** Memilih unit untuk sesi baru: isi kotak unit di panel kanan & sorot kartunya di peta. */
    protected void pilihUnit(Fasilitas f) {
        unitDipilih = f;
        if (f == null) {
            avUnit.setTeks("–");
            lblUnitNama.setText("Tidak ada unit tersedia");
            lblUnitInfo.setText("Semua unit sedang dipakai / rusak");
        } else {
            avUnit.setTeks(inisialUnit(f.getNama()));
            lblUnitNama.setText(f.getNama());
            lblUnitInfo.setText(f.getLabelJenis() + " · " + rupiah(f.getTarifPerJam()) + "/jam");
        }
        gridUnit.repaint();
        perbaruiInfoMulai();
    }

    /** Menit billing yang dipilih di chip (0 = bebas). */
    protected int billingDipilih() {
        for (int i = 0; i < chipDurasi.length; i++) if (chipDurasi[i] != null && chipDurasi[i].isSelected()) return DURASI_MENIT[i];
        return 0;
    }

    /**
     * Update teks info kecil di panel "Mulai sesi baru":
     * - Non-member: berapa yang harus dibayar di muka untuk billing yang dipilih.
     * - Member: jenis member, saldo, dan konversi saldo kalau jenis unit beda dengan jenis member.
     */
    protected void perbaruiInfoMulai() {
        int billing = billingDipilih();
        if (unitDipilih == null) {
            lblInfoBilling.setText(" ");
        } else if (billing == 0) {
            lblInfoBilling.setText("Waktu bebas · bayar saat selesai");
            lblInfoBilling.setForeground(TEKS_PUDAR);
        } else {
            lblInfoBilling.setText("Bayar di muka " + rupiah(SesiDAO.hitungBiaya(billing, unitDipilih.getJenis()))
                    + " · berhenti otomatis");
            lblInfoBilling.setForeground(AKSEN_1);
        }

        Member m = (Member) cmbMember.getSelectedItem();
        if (m == null) {
            lblInfoMember.setText("Belum ada member. Daftarkan di halaman Member.");
            return;
        }
        // Saldo ditampilkan dalam rupiah saja. Cek saldonya cukup minimal 1 menit di unit ini.
        String info = "<html>Saldo <b style='color:#0f172a'>" + rupiah(m.getSaldo()) + "</b>";
        if (sesiMember.containsKey(m.getId())) {
            info += "<br><span style='color:#b45309'>Member ini sedang sesi di " + sesiMember.get(m.getId()).getNamaPc() + "</span>";
        } else if (unitDipilih != null && SesiDAO.batasMenitSaldo(m.getSaldo(), unitDipilih.getJenis()) < 1) {
            info += "<br><span style='color:#dc2626'>Saldo tidak cukup, top-up saldo dulu</span>";
        } else {
            info += "<br>Saldo berkurang selama sesi. Sesi berhenti otomatis saat saldo habis.";
        }
        lblInfoMember.setText(info + "</html>");
    }

    /**
     * Menyusun ulang kartu-kartu unit sesuai data terbaru + filter jenis + kotak cari.
     * Caranya: bikin HashMap namaUnit -> sesi aktif, jadi untuk tiap unit kita bisa cek
     * "unit ini lagi dipakai siapa?" tanpa loop berkali-kali. Tiap unit dibikinin satu
     * KartuUnit, ditambah satu kartu putus-putus "+ Tambah unit" di akhir.
     */
    protected void bangunPeta() {
        Map<String, Sesi> sesiPerUnit = new HashMap<>();
        for (Sesi s : aktifList) sesiPerUnit.put(s.getNamaPc(), s);
        String cari = kolomCari[0] == null ? "" : kolomCari[0].getText().trim().toLowerCase();

        gridUnit.removeAll();
        kartuUnit.clear();
        for (Fasilitas f : semuaUnit) {
            if (filterPeta != null && !f.getJenis().equals(filterPeta)) continue;
            Sesi s = sesiPerUnit.get(f.getNama());
            if (!cari.isEmpty() && !f.getNama().toLowerCase().contains(cari)
                    && (s == null || !s.getPelanggan().toLowerCase().contains(cari))) continue;
            KartuUnit k = new KartuUnit(f, s);
            kartuUnit.add(k);
            gridUnit.add(k);
        }
        gridUnit.add(new KartuTambah());
        gridUnit.revalidate();
        gridUnit.repaint();
        perbaruiEstimasi();
    }

    /**
     * Tombol "Mulai sesi": validasi input dulu (unit ada? nama diisi? saldo member cukup?),
     * baru simpan ke database lewat sesiDAO.mulai(). Untuk non-member, billing yang dipilih
     * ikut disimpan (kolom target_menit). Kalau sukses, data dimuat ulang supaya kartu
     * unitnya langsung berubah jadi "Berjalan".
     */
    protected void mulaiSesi() {
        Fasilitas pc = unitDipilih;
        boolean pakaiMember = segPelanggan.getPilihan() == 1;
        Member member = pakaiMember ? (Member) cmbMember.getSelectedItem() : null;
        String pelanggan = pakaiMember ? (member == null ? "" : member.getNama()) : txtPelanggan.getText().trim();
        if (pc == null) { info("Tidak ada unit yang tersedia."); return; }
        if (pakaiMember && member == null) { info("Pilih member terlebih dahulu."); return; }
        if (pelanggan.isEmpty()) { info("Nama pelanggan wajib diisi."); return; }
        if (member != null && SesiDAO.batasMenitSaldo(member.getSaldo(), pc.getJenis()) < 1) {
            info("Saldo " + member.getNama() + " tidak cukup (" + rupiah(member.getSaldo()) + ").\n"
                    + "Lakukan top-up saldo di halaman Member dulu.");
            return;
        }
        Integer billing = pakaiMember || billingDipilih() == 0 ? null : billingDipilih();
        String metode = pakaiMember ? Pembayaran.SALDO : null;      // waktu bebas: dibayar saat selesai
        if (billing != null) {
            // Billing dibayar di muka -> pilih Tunai / QRIS
            metode = DialogBayar.tampil(this, "Bayar billing",
                    "Billing <b>" + Member.formatWaktu(billing) + "</b> di " + pc.getNama() + " · " + pelanggan
                            + "\nSesi berhenti otomatis saat billing habis.",
                    SesiDAO.hitungBiaya(billing, pc.getJenis()));
            if (metode == null) return;
        }
        try {
            sesiDAO.mulai(pc.getId(), pelanggan, member == null ? null : member.getId(), billing, metode);
            txtPelanggan.setText("");
            chipDurasi[0].setSelected(true);
            unitDipilih = null;
            muatSemua();
        } catch (SQLException ex) {
            error(ex);
        }
    }

    /**
     * Klik kartu unit yang sedang berjalan -> muncul menu:
     *  - (non-member) "Tambah billing" +15m / +30m / +1 jam / +2 jam, beserta harganya.
     *  - "Selesai & hitung biaya".
     * JPopupMenu = menu kecil yang muncul di posisi mouse.
     */
    protected void menuSesi(Sesi s, Component asal, int x, int y) {
        JPopupMenu pm = new JPopupMenu();
        if (!s.isMember()) {
            JMenuItem judul = new JMenuItem("Tambah billing");
            judul.setEnabled(false);
            judul.setFont(F_TEBAL);
            pm.add(judul);
            for (int tambah : TAMBAH_BILLING) {
                JMenuItem it = new JMenuItem("   + " + Member.formatWaktu(tambah) + "   ·   "
                        + rupiah(SesiDAO.hitungBiaya(tambah, s.getJenis())));
                it.setFont(F_BIASA);
                it.addActionListener(e -> tambahBilling(s, tambah));
                pm.add(it);
            }
            pm.addSeparator();
        }
        JMenuItem selesai = new JMenuItem("Selesai & hitung biaya");
        selesai.setFont(F_TEBAL);
        selesai.addActionListener(e -> selesaiSesi(s));
        pm.add(selesai);
        pm.show(asal, x, y);
    }

    /**
     * Tambah billing sesi non-member yang masih berjalan. Kalau sebelumnya "Bebas", billing dimulai
     * dari waktu yang SUDAH terpakai + tambahan (biar adil: yang sudah dipakai tetap dihitung).
     */
    protected void tambahBilling(Sesi s, int tambah) {
        int sudah = SesiDAO.hitungMenit(s.getMulai(), LocalDateTime.now());
        int lama = s.adaBilling() ? s.getTargetMenit() : 0;
        int dasar = s.adaBilling() ? 0 : sudah;                  // sesi bebas -> mulai dari waktu terpakai
        int baru = lama + dasar + tambah;
        // Billing lama sudah dibayar di muka -> bayar selisihnya saja.
        // Sesi bebas belum bayar apa-apa -> bayar semua (waktu terpakai + tambahan).
        int bayar = SesiDAO.hitungBiaya(baru, s.getJenis()) - (s.adaBilling() ? SesiDAO.hitungBiaya(lama, s.getJenis()) : 0);
        String ket = "Tambah <b>" + Member.formatWaktu(tambah) + "</b> untuk " + s.getPelanggan() + " di " + s.getNamaPc()
                + "\nBilling jadi " + Member.formatWaktu(baru);
        String metode = s.getMetodeBayar();
        if (metode == null) {
            // Sesi waktu bebas belum punya metode bayar -> pilih sekarang
            metode = DialogBayar.tampil(this, "Tambah billing", ket, bayar);
            if (metode == null) return;
        } else {
            // Billing sebelumnya sudah dibayar -> tambahan pakai metode yang sama
            int ok = JOptionPane.showConfirmDialog(this, ket.replace("<b>", "").replace("</b>", "")
                            + "\nTambahan bayar: " + rupiah(bayar) + " (" + Pembayaran.label(metode) + ")\n\nLanjutkan?",
                    "Tambah billing", JOptionPane.YES_NO_OPTION);
            if (ok != JOptionPane.YES_OPTION) return;
        }
        try {
            sesiDAO.tambahBilling(s.getIdSesi(), dasar + tambah, metode);
            sudahBunyi.remove(s.getIdSesi());       // waktunya bertambah -> peringatan bisa bunyi lagi nanti
            muatSemua();
        } catch (SQLException ex) {
            error(ex);
        }
    }

    /**
     * Klik kartu unit yang sedang "Berjalan" -> selesaikan sesi.
     * sesiDAO.selesai() menghitung durasi & biaya, menyimpan ke riwayat, dan mengembalikan
     * objek Invoice yang langsung ditampilkan di InvoiceDialog.
     */
    protected void selesaiSesi(Sesi s) {
        LocalDateTime akhir = LocalDateTime.now();               // dikunci supaya biaya di dialog = biaya tersimpan
        int menit = SesiDAO.hitungMenit(s.getMulai(), akhir);
        int biaya = SesiDAO.hitungBiaya(menit, s.getJenis(), s.getTargetMenit());
        String metode = null;
        if (!s.isMember() && !s.adaBilling()) {
            // Waktu bebas: dibayar sekarang -> pilih Tunai / QRIS
            metode = DialogBayar.tampil(this, "Selesai & bayar",
                    "Sesi " + s.getNamaPc() + " · " + s.getPelanggan()
                            + "\nDurasi " + durasiPendek(menit) + " · " + rupiah(Fasilitas.tarifUntuk(s.getJenis())) + "/jam",
                    biaya);
            if (metode == null) return;
        } else {
            Member m = s.isMember() ? memberMap.get(s.getIdMember()) : null;
            String bayar = m != null
                    ? "Dipotong dari saldo: " + rupiah(Math.min(biaya, m.getSaldo()))
                      + "\nSisa saldo: " + rupiah(Math.max(0, m.getSaldo() - biaya))
                    : "Billing " + Member.formatWaktu(s.getTargetMenit()) + " sudah dibayar di muka ("
                      + Pembayaran.label(s.getMetodeBayar()) + ")";
            int ok = JOptionPane.showConfirmDialog(this, "Selesaikan sesi di " + s.getNamaPc() + " (" + s.getPelanggan()
                            + ")?\nDurasi " + durasiPendek(menit) + "\nBiaya " + rupiah(biaya) + "\n" + bayar,
                    "Selesai sesi", JOptionPane.YES_NO_OPTION);
            if (ok != JOptionPane.YES_OPTION) return;
        }
        try {
            Invoice inv = sesiDAO.selesai(s.getIdSesi(), namaOperator, metode, akhir, false);
            sudahBunyi.remove(s.getIdSesi());
            muatSemua();
            new InvoiceDialog(this, inv).setVisible(true);
        } catch (SQLException ex) {
            error(ex);
        }
    }

    // =====================================================================
    //  SESI BERHENTI OTOMATIS
    // =====================================================================

    /**
     * Sisa waktu sesi dalam DETIK sebelum berhenti otomatis, atau null kalau sesinya tidak punya batas.
     * - Member      : batas = saldo cukup berapa menit di unit ini (saldo x 60 / tarif).
     * - Non-member  : batas = billing yang sudah dibayar. Waktu bebas = tidak ada batas.
     */
    protected Long sisaDetik(Sesi s, LocalDateTime sekarang) {
        long jalan = Math.max(0, Duration.between(s.getMulai(), sekarang).getSeconds());
        if (s.isMember()) {
            Member m = memberMap.get(s.getIdMember());
            if (m == null) return null;
            return SesiDAO.batasMenitSaldo(m.getSaldo(), s.getJenis()) * 60L - jalan;
        }
        if (s.adaBilling()) return s.getTargetMenit() * 60L - jalan;
        return null;
    }

    /** Biaya yang sudah terpakai sampai sekarang (member: tidak lebih dari saldonya). */
    protected int biayaBerjalan(Sesi s, LocalDateTime sekarang) {
        int biaya = SesiDAO.hitungBiaya(SesiDAO.hitungMenit(s.getMulai(), sekarang), s.getJenis());
        Member m = s.isMember() ? memberMap.get(s.getIdMember()) : null;
        return m == null ? biaya : Math.min(biaya, Math.max(0, m.getSaldo()));
    }

    /**
     * Dipanggil tiap detik. Sesi yang billing / saldonya sudah habis langsung diselesaikan:
     * unit kembali tersedia, saldo dipotong, invoice dibuat. Lalu muncul bunyi + invoice-nya
     * (jendela invoice tidak "mengunci" aplikasi, jadi operator tetap bisa kerja).
     * sedangAutoStop mencegah proses ini jalan dobel kalau Timer berdetak lagi di tengah proses.
     */
    protected void cekAutoStop() {
        if (sedangAutoStop || !isShowing()) return;
        LocalDateTime sekarang = LocalDateTime.now();
        List<Sesi> habis = new ArrayList<>();
        for (Sesi s : aktifList) {
            Long sisa = sisaDetik(s, sekarang);
            if (sisa != null && sisa <= 0 && !gagalAutoStop.contains(s.getIdSesi())) habis.add(s);
        }
        if (habis.isEmpty()) return;
        sedangAutoStop = true;
        try {
            List<Invoice> invoice = new ArrayList<>();
            for (Sesi s : habis) {
                try {
                    invoice.add(sesiDAO.selesai(s.getIdSesi(), namaOperator, null, null, true));
                    sudahBunyi.remove(s.getIdSesi());
                } catch (SQLException ex) {
                    gagalAutoStop.add(s.getIdSesi());
                    info("Sesi " + s.getNamaPc() + " gagal dihentikan otomatis:\n" + ex.getMessage()
                            + "\n\nSelesaikan sesi ini secara manual.");
                }
            }
            if (invoice.isEmpty()) return;
            Toolkit.getDefaultToolkit().beep();
            muatSemua();
            for (Invoice inv : invoice) {
                InvoiceDialog d = new InvoiceDialog(this, inv);
                d.setModalityType(Dialog.ModalityType.MODELESS);
                d.setTitle("Sesi " + inv.getUnit() + " berhenti otomatis · " + (inv.isMember() ? "saldo habis" : "billing habis"));
                d.setVisible(true);
            }
        } finally {
            sedangAutoStop = false;
        }
    }

    /** Tombol "Tandai sudah diperbaiki" di kartu unit yang rusak. */
    protected void tandaiDiperbaiki(Fasilitas f) {
        if (JOptionPane.showConfirmDialog(this, "Tandai " + f.getNama() + " sudah diperbaiki (TERSEDIA)?",
                "Konfirmasi", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            komputerDAO.ubahStatus(f.getId(), "TERSEDIA");
            muatSemua();
        } catch (SQLException ex) {
            error(ex);
        }
    }

    /** Dipanggil tiap detik oleh Timer: suruh setiap kartu unit update timer & estimasi biayanya. */
    protected void perbaruiEstimasi() {
        LocalDateTime sekarang = LocalDateTime.now();
        for (KartuUnit k : kartuUnit) k.perbarui(sekarang);
    }

    /**
     * Kartu satu unit di peta. Ini inner class (class di dalam class) yang extends JPanel,
     * jadi dia bisa langsung manggil method milik MainForm seperti selesaiSesi().
     *
     * Isi kartu beda-beda tergantung status (pakai if-else):
     *  - DIPAKAI  -> timer jalan, nama pelanggan, progress bar, sisa saldo/billing, estimasi biaya.
     *                Klik kartunya = muncul menu "Tambah billing" (non-member) & "Selesai".
     *                1 menit sebelum billing / saldo habis -> bunyi "beep" sekali,
     *                lalu sesi berhenti otomatis (lihat cekAutoStop).
     *  - TERSEDIA -> pil jenis, tarif, tombol "Mulai sesi" (atau "Dipilih" kalau sedang dipilih).
     *  - RUSAK    -> latar bergaris, keterangan rusak, tombol "Tandai sudah diperbaiki".
     */
    protected class KartuUnit extends JPanel {
        protected final Fasilitas unit;
        protected final Sesi sesi;
        protected final String status;
        protected JLabel lblTimer, lblKiri, lblBiaya;
        protected Bar bar;
        protected Tombol tombol;
        protected boolean hover, habis;

        KartuUnit(Fasilitas unit, Sesi sesi) {
            this.unit = unit;
            this.sesi = sesi;
            this.status = sesi != null ? "DIPAKAI" : unit.getStatus().equals("RUSAK") ? "RUSAK" : "TERSEDIA";
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(new EmptyBorder(14, 14, 14, 14));
            setPreferredSize(new Dimension(0, 172));

            // Baris 1: nama unit + pil status
            JLabel nama = new JLabel(unit.getNama());
            nama.setFont(new Font("Segoe UI", Font.BOLD, 16));
            nama.setForeground(status.equals("RUSAK") ? TEKS_2 : TEKS);
            Color[] w = warnaStatus(status);
            Pill pill = new Pill(status.equals("DIPAKAI") ? "● Berjalan" : status.equals("RUSAK") ? "● Rusak" : "● Tersedia", w);
            JPanel atas = new JPanel(new BorderLayout());
            atas.setOpaque(false);
            atas.add(nama, BorderLayout.WEST);
            atas.add(pill, BorderLayout.EAST);
            tambah(atas, 24);
            add(Box.createVerticalStrut(10));

            if (sesi != null) {
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                setToolTipText(sesi.isMember() ? "Klik untuk menyelesaikan sesi"
                        : "Klik untuk tambah billing atau menyelesaikan sesi");
                lblTimer = new JLabel("00:00:00");
                lblTimer.setFont(new Font("Consolas", Font.BOLD, 24));
                lblTimer.setForeground(BIRU_TUA);
                tambah(lblTimer, 28);
                add(Box.createVerticalStrut(8));
                Member m = sesi.isMember() ? memberMap.get(sesi.getIdMember()) : null;
                JLabel plg = new JLabel(sesi.getPelanggan() + "  ·  " + (m != null ? "Member" : "Non-member"));
                plg.setFont(F_BIASA);
                plg.setForeground(TEKS_2);
                tambah(plg, 18);
                add(Box.createVerticalStrut(10));
                bar = new Bar();
                tambah(bar, 5);
                add(Box.createVerticalStrut(10));
                lblKiri = new JLabel(" ");
                lblKiri.setFont(F_KECIL);
                lblBiaya = new JLabel("Rp 0");
                lblBiaya.setFont(F_MONO);
                lblBiaya.setForeground(TEKS);
                JPanel bawah = new JPanel(new BorderLayout());
                bawah.setOpaque(false);
                bawah.add(lblKiri, BorderLayout.CENTER);   // CENTER: kalau kepanjangan otomatis jadi "..."
                bawah.add(lblBiaya, BorderLayout.EAST);
                tambah(bawah, 18);
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseClicked(MouseEvent e) { menuSesi(sesi, KartuUnit.this, e.getX(), e.getY()); }
                    @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                    @Override public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
                });
            } else {
                JPanel pilJenis = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
                pilJenis.setOpaque(false);
                pilJenis.add(new Pill(unit.getLabelJenis(), ST_JENIS));
                tambah(pilJenis, 22);
                add(Box.createVerticalStrut(10));
                if (status.equals("RUSAK")) {
                    JLabel ket = new JLabel("Tidak bisa dipakai sementara");
                    ket.setFont(F_BIASA);
                    ket.setForeground(MERAH);
                    tambah(ket, 18);
                    add(Box.createVerticalGlue());
                    tombol = Tombol.ghost("Tandai sudah diperbaiki");
                    tombol.addActionListener(e -> tandaiDiperbaiki(unit));
                } else {
                    JLabel tarif = new JLabel("<html><span style='font-family:Consolas'><b>" + rupiah(unit.getTarifPerJam())
                            + "</b></span> <span style='color:#64748b'>/ jam</span></html>");
                    tarif.setFont(F_BIASA);
                    tarif.setForeground(TEKS);
                    tambah(tarif, 18);
                    add(Box.createVerticalGlue());
                    boolean dipilih = unitDipilih != null && unitDipilih.getId() == unit.getId();
                    tombol = dipilih ? new Tombol("Dipilih", AKSEN_1) : Tombol.ghost("Mulai sesi");
                    tombol.addActionListener(e -> {
                        pilihUnit(unit);
                        bangunPeta();
                        if (segPelanggan.getPilihan() == 0) txtPelanggan.requestFocusInWindow();
                    });
                    addMouseListener(new MouseAdapter() {
                        @Override public void mouseClicked(MouseEvent e) { pilihUnit(unit); bangunPeta(); }
                    });
                    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                }
                tombol.setKecil();
                tambah(tombol, 34);
            }
        }

        /** Tambah komponen ke kartu dengan lebar penuh & tinggi tetap (biar BoxLayout rapi). */
        protected void tambah(JComponent c, int tinggi) {
            c.setAlignmentX(LEFT_ALIGNMENT);
            c.setMaximumSize(new Dimension(Integer.MAX_VALUE, tinggi));
            c.setPreferredSize(new Dimension(10, tinggi));
            add(c);
        }

        /**
         * Update isi kartu tiap detik. Duration.between() ngitung selisih waktu mulai s/d sekarang,
         * lalu diformat jadi jam:menit:detik. Biaya dihitung pakai rumus yang sama dengan waktu sesi
         * diselesaikan (SesiDAO.hitungBiaya), jadi angkanya konsisten.
         * Progress bar: member = persen saldo terpakai; non-member billing = persen billing terpakai.
         */
        void perbarui(LocalDateTime sekarang) {
            if (sesi == null) return;
            long detik = Math.max(0, Duration.between(sesi.getMulai(), sekarang).getSeconds());
            lblTimer.setText(String.format("%02d:%02d:%02d", detik / 3600, (detik / 60) % 60, detik % 60));
            int menit = SesiDAO.hitungMenit(sesi.getMulai(), sekarang);

            Member m = sesi.isMember() ? memberMap.get(sesi.getIdMember()) : null;
            Long sisaDetik = sisaDetik(sesi, sekarang);
            boolean habisSekarang = sisaDetik != null && sisaDetik <= 0;
            boolean mepet = sisaDetik != null && sisaDetik < 5 * 60;
            // Bunyi peringatan sekali, 1 menit sebelum sesi berhenti otomatis
            if (sisaDetik != null && sisaDetik <= 60 && sudahBunyi.add(sesi.getIdSesi())) Toolkit.getDefaultToolkit().beep();
            if (m != null) {
                // Saldo member berupa uang: sisa = saldo - biaya berjalan, berkurang tiap menit.
                int terpakai = biayaBerjalan(sesi, sekarang);
                int sisa = Math.max(0, m.getSaldo() - terpakai);
                lblBiaya.setText(rupiah(terpakai));
                bar.set(m.getSaldo() <= 0 ? 1 : terpakai / (double) m.getSaldo(), mepet ? KUNING : AKSEN_2);
                lblKiri.setText("Sisa saldo " + rupiah(sisa));
                lblKiri.setForeground(mepet ? KUNING_TUA : TEKS_PUDAR);
                setToolTipText("<html>Member · saldo awal " + rupiah(m.getSaldo()) + ", terpakai " + rupiah(terpakai)
                        + "<br>Sesi berhenti otomatis saat saldo habis.<br>Klik untuk menyelesaikan sesi.</html>");
            } else if (sesi.adaBilling()) {
                int target = sesi.getTargetMenit();
                lblBiaya.setText(rupiah(SesiDAO.hitungBiaya(target, sesi.getJenis())));
                bar.set(detik / (target * 60.0), habisSekarang ? MERAH : mepet ? KUNING : AKSEN_2);
                lblKiri.setText(habisSekarang ? "Billing habis" : "Sisa billing " + durasiPendek((int) Math.ceil(sisaDetik / 60.0)));
                lblKiri.setForeground(habisSekarang ? MERAH : mepet ? KUNING_TUA : TEKS_PUDAR);
                setToolTipText("<html>Billing " + Member.formatWaktu(target) + " sudah dibayar ("
                        + Pembayaran.label(sesi.getMetodeBayar()) + ")<br>Sesi berhenti otomatis saat billing habis."
                        + "<br>Klik untuk tambah billing atau menyelesaikan sesi.</html>");
            } else {
                lblBiaya.setText(rupiah(SesiDAO.hitungBiaya(menit, sesi.getJenis())));
                bar.set(1, GARIS_TEBAL);
                lblKiri.setText("Waktu bebas");
                lblKiri.setForeground(TEKS_PUDAR);
                setToolTipText("<html>Waktu bebas · dibayar saat selesai (Tunai / QRIS)"
                        + "<br>Klik untuk tambah billing atau menyelesaikan sesi.</html>");
            }
            if (habisSekarang != habis) { habis = habisSekarang; repaint(); }
        }

        /**
         * Override paintComponent = kita gambar sendiri latar kartunya pakai Graphics2D.
         * Warna latar & garis tepi ikut status. Unit rusak diberi latar garis-garis miring.
         * Unit yang sedang dipilih diberi garis ungu + "glow". Antialiasing biar sudutnya halus.
         */
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean dipilih = status.equals("TERSEDIA") && unitDipilih != null && unitDipilih.getId() == unit.getId();
            RoundRectangle2D bentuk = new RoundRectangle2D.Float(2, 2, getWidth() - 5, getHeight() - 5, 12, 12);
            Color latar = habis ? new Color(254, 242, 242)
                    : status.equals("DIPAKAI") ? (hover ? new Color(224, 242, 254) : new Color(240, 249, 255)) : KARTU;
            g2.setColor(latar);
            g2.fill(bentuk);
            if (status.equals("RUSAK")) {          // garis-garis miring untuk unit rusak
                g2.setClip(bentuk);
                g2.setColor(new Color(254, 242, 242));
                g2.setStroke(new BasicStroke(10f));
                for (int x = -getHeight(); x < getWidth(); x += 20) g2.drawLine(x, getHeight(), x + getHeight(), 0);
                g2.setClip(null);
            }
            if (dipilih) {
                g2.setColor(new Color(99, 102, 241, 40));
                g2.setStroke(new BasicStroke(6f));
                g2.draw(bentuk);
            }
            g2.setColor(habis ? MERAH : dipilih ? AKSEN_1 : status.equals("DIPAKAI") ? new Color(186, 230, 253)
                    : status.equals("RUSAK") ? new Color(254, 202, 202) : GARIS);
            g2.setStroke(new BasicStroke(dipilih ? 1.6f : 1f));
            g2.draw(bentuk);
            g2.dispose();
        }
    }

    /** Kartu terakhir di peta: garis putus-putus "+ Tambah unit" -> loncat ke halaman Unit. */
    protected class KartuTambah extends JButton {
        protected boolean hover;
        KartuTambah() {
            super("<html><center><span style='font-size:18px'>+</span><br>Tambah unit</center></html>");
            setFont(F_BIASA);
            setForeground(TEKS_PUDAR);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(0, 172));
            addActionListener(e -> { bukaHalaman(1); modeUnitBaru(); });
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
            });
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (hover) {
                g2.setColor(HALUS);
                g2.fill(new RoundRectangle2D.Float(2, 2, getWidth() - 5, getHeight() - 5, 12, 12));
            }
            g2.setColor(hover ? AKSEN_1 : GARIS_TEBAL);
            g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{6f, 5f}, 0f));
            g2.draw(new RoundRectangle2D.Float(2, 2, getWidth() - 5, getHeight() - 5, 12, 12));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // =====================================================================
    //  HALAMAN UNIT / KOMPUTER
    // =====================================================================

    /**
     * Halaman Unit / Komputer.
     * Kiri  : chip filter (dengan jumlahnya) + tabel unit. Kolom "Dipakai hari ini"
     *         dihitung dari riwayat sesi hari ini + sesi yang masih berjalan.
     * Kanan : panel "Ubah unit". Klik baris tabel -> datanya masuk ke panel.
     *         Tombol "+ Tambah unit" di header -> panel berubah jadi mode "Unit baru".
     */
}

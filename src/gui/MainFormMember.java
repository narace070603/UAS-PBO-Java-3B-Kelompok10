package gui;

import operasi.*;
import database.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Halaman dan operasi pengelolaan member.
 * Member hanya SATU jenis. Saldo berupa uang dan ditampilkan dalam rupiah saja.
 * Saat member sedang sesi, sisa saldo di tabel ikut berkurang tiap menit.
 */
abstract class MainFormMember extends MainFormKomputer {
    protected JPanel buatHalamanMember() {
        JPanel p = halaman();

        JPanel stat = new JPanel(new GridLayout(1, 4, 16, 0));
        stat.setOpaque(false);
        stat.add(kartuStat("Jumlah member", statMember, AKSEN_1, "Jumlah member yang terdaftar"));
        stat.add(kartuStat("Total saldo member", statTotalSaldo, HIJAU,
                "Jumlah semua saldo member yang belum terpakai (uang titipan member)"));
        stat.add(kartuStat("Sedang sesi", statMemberSesi, AKSEN_2,
                "Member yang sedang memakai unit. Saldonya berkurang selama sesi berjalan"));
        stat.add(kartuStat("Saldo menipis", statSaldoTipis, KUNING,
                "Member dengan saldo di bawah " + rupiah(SALDO_TIPIS) + ", sebaiknya ditawari top-up"));

        // Chip filter: Semua / Sedang sesi / Saldo menipis (+ jumlahnya)
        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        chips.setOpaque(false);
        String[] lblChip = {"Semua", "Sedang sesi", "Saldo menipis"};
        ButtonGroup grupChip = new ButtonGroup();
        for (int i = 0; i < chipMember.length; i++) {
            final int idx = i;
            chipMember[i] = new Chip(lblChip[i]);
            chipMember[i].setSelected(i == 0);
            chipMember[i].addActionListener(e -> { filterMemberIdx = idx; terapkanFilterMember(); });
            grupChip.add(chipMember[i]);
            chips.add(chipMember[i]);
        }
        chips.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, GARIS), new EmptyBorder(16, 16, 14, 16)));

        gayaTabel(tMember, 54);
        tMember.setRowSorter(sorterMember);
        for (int i = 0; i < mMember.getColumnCount(); i++) sorterMember.setSortable(i, false);
        tMember.getColumn("Member").setCellRenderer(new RendererMember());
        tMember.getColumn("No. HP").setCellRenderer(new RendererTeks(F_MONO, TEKS_PUDAR, SwingConstants.LEFT));
        tMember.getColumn("Sisa saldo").setCellRenderer(new RendererSaldo());
        tMember.getColumn("Terdaftar").setCellRenderer(new RendererTeks(F_BIASA, TEKS_PUDAR, SwingConstants.LEFT));
        tMember.getColumn("Aksi").setCellRenderer(new RendererAksi());
        tMember.getColumn("Aksi").setMaxWidth(70);
        tMember.getColumn("Member").setPreferredWidth(190);
        tMember.getColumn("No. HP").setPreferredWidth(140);
        tMember.getColumn("Sisa saldo").setPreferredWidth(220);
        tMember.removeColumn(tMember.getColumn("ID"));
        tMember.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) perbaruiTopup();
        });
        // Klik ikon pensil (kolom terakhir) -> buka dialog ubah data member
        tMember.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int kol = tMember.columnAtPoint(e.getPoint());
                if (kol == tMember.getColumnCount() - 1 && barisMember() >= 0) ubahMemberTerpilih();
            }
        });

        JPanel kiri = new PanelBulat(KARTU, GARIS, 14);
        kiri.setLayout(new BorderLayout());
        kiri.add(chips, BorderLayout.NORTH);
        kiri.add(scrollTabel(tMember), BorderLayout.CENTER);

        // ---- Panel kanan: kartu member + top-up saldo ----
        lblMemberNama.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblMemberNama.setForeground(TEKS);
        lblMemberSaldo.setFont(F_KECIL);
        lblMemberSaldo.setForeground(TEKS_PUDAR);
        JPanel teks = new JPanel(new GridLayout(2, 1));
        teks.setOpaque(false);
        teks.add(lblMemberNama);
        teks.add(lblMemberSaldo);
        JPanel kartuMember = new JPanel(new BorderLayout(12, 0));
        kartuMember.setOpaque(false);
        kartuMember.add(avMember, BorderLayout.WEST);
        kartuMember.add(teks, BorderLayout.CENTER);

        JButton linkUbah = tautan("Ubah data");
        JButton linkHapus = tautan("Hapus member");
        linkHapus.setForeground(MERAH);
        linkUbah.addActionListener(e -> ubahMemberTerpilih());
        linkHapus.addActionListener(e -> hapusMember());
        JPanel link = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        link.setOpaque(false);
        link.add(linkUbah);
        link.add(Box.createHorizontalStrut(16));
        link.add(linkHapus);

        // Paket nominal top-up 3x2 (JToggleButton dalam ButtonGroup). Klik paket -> kolom nominal dikosongkan.
        JPanel paket = new JPanel(new GridLayout(2, 3, 8, 8));
        paket.setOpaque(false);
        for (int nominal : NOMINAL_TOPUP) {
            Paket pk = new Paket(rupiah(nominal), "isi saldo");
            pk.nominal = nominal;
            daftarPaket.add(pk);
            pk.setSelected(nominal == nominalTopup);
            pk.addActionListener(e -> {
                nominalTopup = nominal;
                txtNominal.setText("");
                perbaruiTopup();
            });
            grupPaket.add(pk);
            paket.add(pk);
        }

        // Kolom nominal saldo. DocumentFilter = "satpam" yang cuma mengizinkan angka masuk.
        // Begitu ada angka diketik, pilihan paket dilepas (clearSelection) supaya jelas mana yang dipakai.
        ((javax.swing.text.AbstractDocument) txtNominal.getDocument()).setDocumentFilter(new javax.swing.text.DocumentFilter() {
            @Override public void insertString(FilterBypass fb, int off, String s, javax.swing.text.AttributeSet a)
                    throws javax.swing.text.BadLocationException {
                String angka = s.replaceAll("[^0-9]", "");
                if (fb.getDocument().getLength() + angka.length() <= 7) super.insertString(fb, off, angka, a);
            }
            @Override public void replace(FilterBypass fb, int off, int len, String s, javax.swing.text.AttributeSet a)
                    throws javax.swing.text.BadLocationException {
                String angka = s == null ? "" : s.replaceAll("[^0-9]", "");
                if (fb.getDocument().getLength() - len + angka.length() <= 7) super.replace(fb, off, len, angka, a);
            }
        });
        txtNominal.getDocument().addDocumentListener(ubahTeks(() -> {
            if (!txtNominal.getText().isEmpty()) grupPaket.clearSelection();
            perbaruiTopup();
        }));
        lblKonversi.setFont(F_KECIL);
        lblKonversi.setForeground(TEKS_PUDAR);

        // Kotak ringkasan (latar abu tipis): semuanya dalam rupiah
        lblTopupTotal.setFont(new Font("Consolas", Font.BOLD, 16));
        lblTopupTotal.setForeground(TEKS);
        lblSaldoSekarang.setFont(F_MONO);
        lblSaldoSekarang.setForeground(TEKS);
        lblTopupSetelah.setFont(F_MONO);
        lblTopupSetelah.setForeground(AKSEN_1);
        JPanel ringkas = new PanelBulat(HALUS, GARIS, 10);
        ringkas.setLayout(new GridLayout(3, 1, 0, 6));
        ringkas.setBorder(new EmptyBorder(12, 14, 12, 14));
        ringkas.add(barisInfo("Total bayar", lblTopupTotal));
        ringkas.add(barisInfo("Saldo sekarang", lblSaldoSekarang));
        ringkas.add(barisInfo("Saldo setelah top-up", lblTopupSetelah));

        JLabel catatan = lblCatatanTopup;
        catatan.setFont(F_KECIL);
        catatan.setForeground(TEKS_PUDAR);
        catatan.setText("<html>Saldo bisa dipakai di semua unit. Selama sesi saldo berkurang sesuai tarif unit, "
                + "dan sesi berhenti otomatis saat saldo habis.</html>");

        Tombol btnTopup = new Tombol("Top-up saldo", HIJAU);
        btnTopup.addActionListener(e -> topupMember());

        JPanel panel = panelSamping();
        panel.add(penuh(kartuMember, 48));
        panel.add(Box.createVerticalStrut(6));
        panel.add(penuh(link, 22));
        panel.add(Box.createVerticalStrut(14));
        panel.add(judulKecil("TOP-UP SALDO"));
        panel.add(Box.createVerticalStrut(8));
        panel.add(penuh(paket, 120));
        panel.add(Box.createVerticalStrut(12));
        panel.add(blokField("Atau isi nominal lain (Rp)", txtNominal));
        panel.add(Box.createVerticalStrut(4));
        panel.add(penuh(lblKonversi, 16));
        panel.add(Box.createVerticalStrut(10));
        panel.add(penuh(ringkas, 98));
        panel.add(Box.createVerticalStrut(12));
        panel.add(penuh(catatan, 52));
        panel.add(Box.createVerticalStrut(14));
        panel.add(penuh(btnTopup, 44));

        JPanel tengah = new JPanel(new BorderLayout(18, 0));
        tengah.setOpaque(false);
        tengah.add(kiri, BorderLayout.CENTER);
        tengah.add(kolomKanan(panel, 330), BorderLayout.EAST);

        p.add(stat, BorderLayout.NORTH);
        p.add(tengah, BorderLayout.CENTER);
        perbaruiTopup();
        return p;
    }

    /** Baris member terpilih dalam indeks model (perlu konversi karena tabel bisa dicari). */
    protected int barisMember() {
        int b = tMember.getSelectedRow();
        return b < 0 ? -1 : tMember.convertRowIndexToModel(b);
    }

    /** Objek Member dari baris yang dipilih di tabel (null kalau belum ada yang dipilih). */
    protected Member memberTerpilih() {
        int b = barisMember();
        return b < 0 ? null : memberMap.get((Integer) mMember.getValueAt(b, 0));
    }

    /**
     * Saldo member saat ini: saldo di database dikurangi biaya sesi yang sedang berjalan.
     * (Saldo di database baru benar-benar dipotong saat sesinya selesai.)
     */
    protected int saldoLive(Member m) {
        Sesi s = sesiMember.get(m.getId());
        return s == null ? m.getSaldo() : Math.max(0, m.getSaldo() - biayaBerjalan(s, LocalDateTime.now()));
    }

    /** Filter tabel member = chip (semua / sedang sesi / saldo menipis) + kotak cari nama / no. HP. */
    protected void terapkanFilterMember() {
        List<RowFilter<DefaultTableModel, Integer>> f = new ArrayList<>();
        if (filterMemberIdx > 0) {
            final int idx = filterMemberIdx;
            f.add(new RowFilter<DefaultTableModel, Integer>() {
                @Override public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> e) {
                    int id = (Integer) e.getValue(0);
                    if (idx == 1) return sesiMember.containsKey(id);
                    return (Integer) e.getValue(KOL_SALDO) < SALDO_TIPIS;
                }
            });
        }
        String q = kolomCari[2] == null ? "" : kolomCari[2].getText().trim();
        if (!q.isEmpty()) f.add(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(q), 1, 2));
        sorterMember.setRowFilter(f.isEmpty() ? null : RowFilter.andFilter(f));
    }

    /**
     * Dipanggil tiap detik: saldo member yang sedang sesi di tabel ikut berkurang.
     * Nilai di tabel cuma diganti kalau memang berubah (biaya naik per menit), jadi ringan.
     */
    protected void perbaruiSaldoLive() {
        if (sesiMember.isEmpty()) return;
        boolean berubah = false;
        for (int r = 0; r < mMember.getRowCount(); r++) {
            int id = (Integer) mMember.getValueAt(r, 0);
            Member m = memberMap.get(id);
            if (m == null || !sesiMember.containsKey(id)) continue;
            int live = saldoLive(m);
            if ((Integer) mMember.getValueAt(r, KOL_SALDO) != live) {
                mMember.setValueAt(live, r, KOL_SALDO);
                berubah = true;
            }
        }
        if (berubah) {
            hitungStatMember();
            perbaruiTopup();
        }
    }

    /** Isi kartu statistik & angka di chip halaman Member (pakai saldo live). */
    protected void hitungStatMember() {
        int total = 0, tipis = 0;
        for (Member m : semuaMember) {
            int s = saldoLive(m);
            total += s;
            if (s < SALDO_TIPIS) tipis++;
        }
        statMember.setText(angka(String.valueOf(semuaMember.size()), "orang"));
        statTotalSaldo.setText(rupiah(total));
        statMemberSesi.setText(angka(String.valueOf(sesiMember.size()), "orang"));
        statSaldoTipis.setText(angka(String.valueOf(tipis), "orang"));
        chipMember[0].setJumlah(semuaMember.size());
        chipMember[1].setJumlah(sesiMember.size());
        chipMember[2].setJumlah(tipis);
    }

    /** Nominal top-up yang sedang dipilih: dari kolom nominal kalau diisi, kalau tidak dari paket. */
    protected int hitungTopup() {
        String t = txtNominal.getText().trim();
        return t.isEmpty() ? nominalTopup : Integer.parseInt(t);
    }

    /**
     * Update panel kanan setiap ganti member, ganti paket, atau mengetik nominal:
     * total bayar, saldo sekarang, dan saldo setelah top-up.
     */
    protected void perbaruiTopup() {
        Member m = memberTerpilih();
        int nominal = hitungTopup();
        lblTopupTotal.setText(rupiah(nominal));

        if (txtNominal.getText().trim().isEmpty()) {
            lblKonversi.setText("Kosongkan untuk memakai paket di atas");
            lblKonversi.setForeground(TEKS_PUDAR);
        } else if (nominal < 1000) {
            lblKonversi.setText("Minimal top-up Rp 1.000");
            lblKonversi.setForeground(MERAH);
        } else {
            lblKonversi.setText("Saldo bertambah " + rupiah(nominal));
            lblKonversi.setForeground(HIJAU);
        }

        if (m == null) {
            avMember.setTeks("?");
            lblMemberNama.setText("Pilih member");
            lblMemberSaldo.setText("Klik salah satu baris di tabel");
            lblSaldoSekarang.setText("-");
            lblTopupSetelah.setText("-");
            return;
        }
        int saldo = saldoLive(m);
        Sesi s = sesiMember.get(m.getId());
        avMember.setTeks(inisial(m.getNama()));
        lblMemberNama.setText(m.getNama());
        lblMemberSaldo.setText("<html>Saldo <b style='color:#0f172a'>" + rupiah(saldo) + "</b>"
                + (s != null ? " · <span style='color:#0369a1'>sedang sesi di " + s.getNamaPc() + "</span>" : "")
                + "</html>");
        lblSaldoSekarang.setText(rupiah(saldo));
        lblTopupSetelah.setText(rupiah(saldo + nominal));
    }

    /**
     * Dialog isi data member (dipakai untuk daftar baru DAN ubah).
     * Kalau parameter m == null berarti daftar baru, kalau ada isinya berarti ubah.
     */
    protected void dialogMember(Member m) {
        JTextField nama = new JTextField(m == null ? "" : m.getNama(), 20);
        JTextField hp = new JTextField(m == null ? "" : m.getNoHp(), 20);
        nama.setFont(F_BIASA);
        hp.setFont(F_BIASA);
        JPanel isi = new JPanel(new GridLayout(4, 1, 0, 4));
        isi.add(new JLabel("Nama"));
        isi.add(nama);
        isi.add(new JLabel("No. HP"));
        isi.add(hp);
        int ok = JOptionPane.showConfirmDialog(this, isi, m == null ? "Daftar member baru" : "Ubah data member",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) return;
        String n = nama.getText().trim(), h = hp.getText().trim();
        if (n.isEmpty() || h.isEmpty()) { info("Nama dan No. HP wajib diisi."); return; }
        if (!h.matches("[0-9+]{8,15}")) { info("No. HP hanya boleh angka (8–15 digit)."); return; }
        try {
            if (m == null) {
                memberDAO.tambah(n, h);
                muatSemua();
                info("Member " + n + " berhasil didaftarkan.\nLakukan top-up saldo agar member bisa mulai sesi.");
            } else {
                memberDAO.ubah(m.getId(), n, h);
                muatSemua();
                info("Data member berhasil diperbarui.");
            }
        } catch (SQLException ex) {
            info("Gagal menyimpan: No. HP mungkin sudah terdaftar.\n\nDetail: " + ex.getMessage());
        }
    }

    protected void ubahMemberTerpilih() {
        int b = barisMember();
        if (b < 0) { info("Pilih member pada tabel dahulu."); return; }
        dialogMember(memberMap.get((Integer) mMember.getValueAt(b, 0)));
    }

    /**
     * Proses top-up saldo: ambil nominal dari paket ATAU kolom nominal, pilih bayar Tunai / QRIS,
     * lalu simpan via DAO. memberDAO.topup() mencatat transaksi dan menambah saldo member.
     */
    protected void topupMember() {
        Member mt = memberTerpilih();
        if (mt == null) { info("Pilih member yang akan di-top-up."); return; }
        int nominal = hitungTopup();
        if (nominal < 1000) { info("Minimal top-up Rp 1.000."); return; }
        int saldo = saldoLive(mt);
        String metode = DialogBayar.tampil(this, "Top-up saldo",
                "Member <b>" + mt.getNama() + "</b>\nSaldo sekarang " + rupiah(saldo)
                        + " → jadi <b>" + rupiah(saldo + nominal) + "</b>",
                nominal);
        if (metode == null) return;
        try {
            memberDAO.topup(mt.getId(), nominal, metode);
            txtNominal.setText("");
            muatSemua();
            info("Top-up berhasil (" + Pembayaran.label(metode) + ").\nSaldo " + mt.getNama() + " bertambah "
                    + rupiah(nominal) + ".");
        } catch (SQLException ex) {
            error(ex);
        }
    }

    protected void hapusMember() {
        int b = barisMember();
        if (b < 0) { info("Pilih member pada tabel dahulu."); return; }
        String nama = mMember.getValueAt(b, 1).toString();
        if (JOptionPane.showConfirmDialog(this, "Hapus member " + nama + "?", "Konfirmasi",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            memberDAO.hapus((int) mMember.getValueAt(b, 0));
            muatSemua();
        } catch (SQLException ex) {
            info("Member tidak bisa dihapus karena sudah punya riwayat sesi atau top-up.\n\nDetail: " + ex.getMessage());
        }
    }

    /** Pilih ulang baris member berdasarkan id (dipakai setelah data dimuat ulang). */
    protected void pilihBarisMember(int id) {
        for (int i = 0; i < tMember.getRowCount(); i++) {
            if ((int) mMember.getValueAt(tMember.convertRowIndexToModel(i), 0) == id) {
                tMember.setRowSelectionInterval(i, i);
                return;
            }
        }
    }
}

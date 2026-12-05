package gui;

import operasi.Pembayaran;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.KeyEvent;

import static gui.MainForm.*;

/**
 * Dialog pembayaran: pilih TUNAI atau QRIS.
 *
 * - Tunai : boleh isi "uang diterima", kembalian dihitung otomatis.
 * - QRIS  : pelanggan scan kode QRIS kasir, operator cek uangnya sudah masuk lalu konfirmasi.
 *
 * Pemakaian:  String metode = DialogBayar.tampil(this, "Bayar billing", "keterangan", 5000);
 * Hasilnya Pembayaran.TUNAI / Pembayaran.QRIS, atau null kalau dibatalkan.
 */
class DialogBayar extends JDialog {
    private final int total;
    private String hasil = null;
    private final Opsi opsiTunai = new Opsi("Tunai", "cash");
    private final Opsi opsiQris = new Opsi("QRIS", "scan kode");
    private final CardLayout kartu = new CardLayout();
    private final JPanel panelMetode = new JPanel(kartu);
    private final Kolom txtTerima = new Kolom("Kosongkan kalau uang pas", null);
    private final JLabel lblKembalian = new JLabel(" ");

    private DialogBayar(Window owner, String judul, String keterangan, int total) {
        super(owner, judul, ModalityType.APPLICATION_MODAL);
        this.total = total;

        JPanel isi = new JPanel();
        isi.setBackground(KARTU);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        isi.setBorder(new EmptyBorder(20, 22, 18, 22));

        JLabel lJudul = new JLabel(judul);
        lJudul.setFont(new Font("Segoe UI", Font.BOLD, 17));
        lJudul.setForeground(TEKS);
        tambah(isi, lJudul, 24);
        if (keterangan != null && !keterangan.isEmpty()) {
            JLabel ket = new JLabel("<html>" + keterangan.replace("\n", "<br>") + "</html>");
            ket.setFont(F_BIASA);
            ket.setForeground(TEKS_2);
            isi.add(Box.createVerticalStrut(4));
            tambah(isi, ket, ket.getPreferredSize().height + 2);
        }
        isi.add(Box.createVerticalStrut(14));

        // Total besar
        JPanel kotakTotal = new PanelBulat(HALUS, GARIS, 12);
        kotakTotal.setLayout(new BorderLayout());
        kotakTotal.setBorder(new EmptyBorder(12, 16, 12, 16));
        JLabel lTotal = new JLabel("TOTAL BAYAR");
        lTotal.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lTotal.setForeground(TEKS_PUDAR);
        JLabel vTotal = new JLabel(rupiah(total));
        vTotal.setFont(new Font("Consolas", Font.BOLD, 22));
        vTotal.setForeground(TEKS);
        kotakTotal.add(lTotal, BorderLayout.WEST);
        kotakTotal.add(vTotal, BorderLayout.EAST);
        tambah(isi, kotakTotal, 54);
        isi.add(Box.createVerticalStrut(14));

        // Pilihan metode
        JLabel lMetode = new JLabel("Metode pembayaran");
        lMetode.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lMetode.setForeground(TEKS_2);
        tambah(isi, lMetode, 18);
        isi.add(Box.createVerticalStrut(6));
        JPanel pilihan = new JPanel(new GridLayout(1, 2, 8, 0));
        pilihan.setOpaque(false);
        ButtonGroup grup = new ButtonGroup();
        grup.add(opsiTunai);
        grup.add(opsiQris);
        pilihan.add(opsiTunai);
        pilihan.add(opsiQris);
        opsiTunai.setSelected(true);
        opsiTunai.addActionListener(e -> gantiMetode());
        opsiQris.addActionListener(e -> gantiMetode());
        tambah(isi, pilihan, 46);
        isi.add(Box.createVerticalStrut(12));

        // Kartu Tunai: uang diterima + kembalian
        JPanel tunai = new JPanel();
        tunai.setOpaque(false);
        tunai.setLayout(new BoxLayout(tunai, BoxLayout.Y_AXIS));
        JLabel lTerima = new JLabel("Uang diterima (Rp)");
        lTerima.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lTerima.setForeground(TEKS_2);
        tambah(tunai, lTerima, 18);
        tunai.add(Box.createVerticalStrut(6));
        ((javax.swing.text.AbstractDocument) txtTerima.getDocument()).setDocumentFilter(new javax.swing.text.DocumentFilter() {
            @Override public void insertString(FilterBypass fb, int off, String s, javax.swing.text.AttributeSet a)
                    throws javax.swing.text.BadLocationException {
                String angka = s.replaceAll("[^0-9]", "");
                if (fb.getDocument().getLength() + angka.length() <= 9) super.insertString(fb, off, angka, a);
            }
            @Override public void replace(FilterBypass fb, int off, int len, String s, javax.swing.text.AttributeSet a)
                    throws javax.swing.text.BadLocationException {
                String angka = s == null ? "" : s.replaceAll("[^0-9]", "");
                if (fb.getDocument().getLength() - len + angka.length() <= 9) super.replace(fb, off, len, angka, a);
            }
        });
        txtTerima.getDocument().addDocumentListener(ubahTeks(this::hitungKembalian));
        tambah(tunai, txtTerima, 40);
        tunai.add(Box.createVerticalStrut(6));
        lblKembalian.setFont(F_TEBAL);
        tambah(tunai, lblKembalian, 20);

        // Kartu QRIS: petunjuk
        JLabel petunjuk = new JLabel("<html>1. Minta pelanggan scan <b>QRIS</b> di meja kasir.<br>"
                + "2. Pastikan nominal <b>" + rupiah(total) + "</b> sudah masuk.<br>"
                + "3. Klik <b>Konfirmasi bayar</b>.</html>");
        petunjuk.setFont(F_BIASA);
        petunjuk.setForeground(TEKS_2);
        JPanel qris = new PanelBulat(new Color(238, 242, 255), new Color(199, 210, 254), 10);
        qris.setLayout(new BorderLayout());
        qris.setBorder(new EmptyBorder(10, 14, 10, 14));
        qris.add(petunjuk);

        panelMetode.setOpaque(false);
        panelMetode.add(tunai, Pembayaran.TUNAI);
        panelMetode.add(qris, Pembayaran.QRIS);
        tambah(isi, panelMetode, 88);
        isi.add(Box.createVerticalStrut(16));

        // Tombol
        Tombol batal = Tombol.ghost("Batal");
        batal.addActionListener(e -> dispose());
        Tombol ok = new Tombol("✔  Konfirmasi bayar", HIJAU);
        ok.addActionListener(e -> konfirmasi());
        JPanel tombol = new JPanel(new GridLayout(1, 2, 8, 0));
        tombol.setOpaque(false);
        tombol.add(batal);
        tombol.add(ok);
        tambah(isi, tombol, 42);

        setContentPane(isi);
        getRootPane().setDefaultButton(ok);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        hitungKembalian();
        pack();
        setSize(400, getHeight());
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    /**
     * Tampilkan dialog dan tunggu operator memilih.
     * @return Pembayaran.TUNAI / Pembayaran.QRIS, atau null kalau dibatalkan.
     */
    static String tampil(Component induk, String judul, String keterangan, int total) {
        Window w = induk instanceof Window ? (Window) induk : SwingUtilities.getWindowAncestor(induk);
        DialogBayar d = new DialogBayar(w, judul, keterangan, total);
        d.setVisible(true);          // modal: baris berikutnya baru jalan setelah dialog ditutup
        return d.hasil;
    }

    private void gantiMetode() {
        kartu.show(panelMetode, opsiQris.isSelected() ? Pembayaran.QRIS : Pembayaran.TUNAI);
        if (opsiTunai.isSelected()) txtTerima.requestFocusInWindow();
    }

    private int uangDiterima() {
        String t = txtTerima.getText().trim();
        return t.isEmpty() ? -1 : Integer.parseInt(t);
    }

    private void hitungKembalian() {
        int terima = uangDiterima();
        if (terima < 0) {
            lblKembalian.setText("Uang pas");
            lblKembalian.setForeground(TEKS_PUDAR);
        } else if (terima < total) {
            lblKembalian.setText("Kurang " + rupiah(total - terima));
            lblKembalian.setForeground(MERAH);
        } else {
            lblKembalian.setText("Kembalian " + rupiah(terima - total));
            lblKembalian.setForeground(HIJAU);
        }
    }

    private void konfirmasi() {
        if (opsiTunai.isSelected()) {
            int terima = uangDiterima();
            if (terima >= 0 && terima < total) {
                JOptionPane.showMessageDialog(this, "Uang yang diterima kurang " + rupiah(total - terima) + ".");
                return;
            }
            hasil = Pembayaran.TUNAI;
        } else {
            hasil = Pembayaran.QRIS;
        }
        dispose();
    }

    private static void tambah(JPanel p, JComponent c, int tinggi) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, tinggi));
        c.setPreferredSize(new Dimension(10, tinggi));
        p.add(c);
    }
}

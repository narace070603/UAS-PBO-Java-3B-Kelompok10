package gui;

import operasi.*;
import database.*;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.awt.print.*;
import java.io.File;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Jendela invoice: tampilan struk modern yang bisa dicetak atau disimpan sebagai PNG. */
public class InvoiceDialog extends JDialog {
    private static final Color AKSEN_1    = new Color(99, 102, 241);
    private static final Color AKSEN_2    = new Color(14, 165, 233);
    private static final Color TEKS       = new Color(15, 23, 42);
    private static final Color TEKS_PUDAR = new Color(100, 116, 139);
    private static final Color GARIS      = new Color(226, 232, 240);
    private static final Color HIJAU      = new Color(22, 163, 74);
    private static final Color LATAR      = new Color(241, 245, 249);
    private static final Locale ID = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter TGL = DateTimeFormatter.ofPattern("dd MMMM yyyy, HH:mm", ID);
    private static final DateTimeFormatter JAM = DateTimeFormatter.ofPattern("HH:mm", ID);
    private static final int LEBAR = 400;

    private final Invoice inv;
    private final JPanel struk;

    public InvoiceDialog(Window owner, Invoice inv) {
        super(owner, "Invoice " + inv.getNomor(), ModalityType.APPLICATION_MODAL);
        this.inv = inv;
        this.struk = buatStruk();

        JPanel latar = new JPanel(new GridBagLayout());
        latar.setBackground(LATAR);
        latar.setBorder(new EmptyBorder(20, 24, 12, 24));
        latar.add(struk);

        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        tombol.setBackground(LATAR);
        tombol.setBorder(new EmptyBorder(0, 0, 18, 0));
        tombol.add(tombol("⎙  Cetak", AKSEN_1, e -> cetak()));
        tombol.add(tombol("⭳  Simpan PNG", AKSEN_2, e -> simpanPng()));
        tombol.add(tombol("Tutup", new Color(100, 116, 139), e -> dispose()));

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(LATAR);
        root.add(latar, BorderLayout.CENTER);
        root.add(tombol, BorderLayout.SOUTH);
        setContentPane(root);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    // =====================================================================
    //  Isi struk
    // =====================================================================
    private JPanel buatStruk() {
        JPanel s = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 18, 18));
                g2.dispose();
            }
        };
        s.setOpaque(false);
        s.setLayout(new BoxLayout(s, BoxLayout.Y_AXIS));

        s.add(header());

        JPanel isi = new JPanel();
        isi.setOpaque(false);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        isi.setBorder(new EmptyBorder(16, 24, 20, 24));

        // Info transaksi
        isi.add(baris("Tanggal", inv.getSelesai().format(TGL), false));
        isi.add(baris("Kasir", inv.getOperator() == null ? "-" : inv.getOperator(), false));
        isi.add(baris("Pelanggan", inv.getPelanggan(), true));
        if (inv.isMember()) isi.add(baris("Member", "★ " + inv.getNoHp(), false));
        isi.add(baris("Pembayaran", inv.getLabelMetode(), true));
        isi.add(Box.createVerticalStrut(10));
        isi.add(new GarisPutus());
        isi.add(Box.createVerticalStrut(12));

        // Rincian item
        isi.add(itemUnit());
        isi.add(Box.createVerticalStrut(12));
        isi.add(new GarisPutus());
        isi.add(Box.createVerticalStrut(10));

        // Perhitungan
        isi.add(baris("Subtotal", rupiah(inv.getBiayaNormal()), false));
        if (inv.isMember()) {
            isi.add(barisWarna("Potongan saldo member",
                    "− " + rupiah(inv.getPotongan()), HIJAU));
            // Invoice baru: saldo berupa uang. Invoice lama (sebelum perubahan): saldo dalam menit.
            isi.add(barisKecil("Saldo terpakai: " + (inv.isSaldoRupiah()
                    ? rupiah(inv.getSaldoTerpakai()) : Member.formatWaktu(inv.getSaldoTerpakai()))));
        }
        isi.add(Box.createVerticalStrut(12));
        isi.add(kotakTotal());

        if (inv.isMember()) {
            isi.add(Box.createVerticalStrut(10));
            isi.add(sisaSaldo());
        }

        isi.add(Box.createVerticalStrut(16));
        JLabel terima = new JLabel("Terima kasih telah berkunjung!", SwingConstants.CENTER);
        terima.setFont(new Font("Segoe UI", Font.BOLD, 12));
        terima.setForeground(TEKS);
        JLabel kecil = new JLabel("Simpan invoice ini sebagai bukti pembayaran yang sah.", SwingConstants.CENTER);
        kecil.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        kecil.setForeground(TEKS_PUDAR);
        for (JLabel l : new JLabel[]{terima, kecil}) {
            l.setAlignmentX(Component.LEFT_ALIGNMENT);
            l.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));
            isi.add(l);
        }

        s.add(isi);
        s.setPreferredSize(new Dimension(LEBAR, s.getPreferredSize().height));
        return s;
    }

    /** Pita gradient berisi brand, judul INVOICE, nomor, dan cap LUNAS. */
    private JComponent header() {
        JPanel h = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, AKSEN_1, getWidth(), getHeight(), AKSEN_2));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight() + 18, 18, 18));
                g2.setColor(new Color(255, 255, 255, 28));
                g2.fillOval(getWidth() - 90, -40, 140, 140);
                g2.fillOval(-30, getHeight() - 30, 80, 80);
                g2.dispose();
            }
        };
        h.setOpaque(false);
        h.setBorder(new EmptyBorder(18, 24, 18, 24));
        h.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel brand = new JLabel("<html><span style='font-size:13px'><b>⬢ CoWork Hub</b></span><br>"
                + "<span style='font-size:9px'>Co-Working Space &amp; Rental PC Gaming</span></html>");
        brand.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 12));
        brand.setForeground(Color.WHITE);

        JLabel judul = new JLabel("<html><div style='text-align:right'><span style='font-size:15px'><b>INVOICE</b></span><br>"
                + "<span style='font-size:9px'>" + inv.getNomor() + "</span></div></html>");
        judul.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        judul.setForeground(Color.WHITE);

        h.add(brand, BorderLayout.WEST);
        h.add(judul, BorderLayout.EAST);

        JPanel bungkus = new JPanel(new BorderLayout());
        bungkus.setOpaque(false);
        bungkus.setAlignmentX(Component.LEFT_ALIGNMENT);
        bungkus.add(h, BorderLayout.CENTER);
        bungkus.add(new CapLunas(), BorderLayout.SOUTH);
        return bungkus;
    }

    private JComponent itemUnit() {
        JPanel k = new JPanel(new BorderLayout(10, 4)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(248, 250, 252));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                g2.setColor(GARIS);
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 12, 12));
                g2.dispose();
            }
        };
        k.setOpaque(false);
        k.setBorder(new EmptyBorder(12, 14, 12, 14));
        k.setAlignmentX(Component.LEFT_ALIGNMENT);

        Fasilitas f = inv.getFasilitas();
        JLabel kiri = new JLabel("<html><b style='font-size:11px'>" + inv.getUnit() + "</b>"
                + "&nbsp;<span style='color:#6366f1;font-size:8px'>" + f.getLabelJenis().toUpperCase() + "</span><br>"
                + "<span style='color:#64748b;font-size:9px'>" + inv.getMulai().format(JAM) + " – "
                + inv.getSelesai().format(JAM) + "  •  " + Member.formatWaktu(inv.getDurasiMenit()) + "<br>"
                + rupiah(f.getTarifPerJam()) + " / jam</span></html>");
        kiri.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        kiri.setForeground(TEKS);

        JLabel kanan = new JLabel(rupiah(inv.getBiayaNormal()));
        kanan.setFont(new Font("Segoe UI", Font.BOLD, 13));
        kanan.setForeground(TEKS);
        kanan.setVerticalAlignment(SwingConstants.TOP);

        k.add(kiri, BorderLayout.CENTER);
        k.add(kanan, BorderLayout.EAST);
        k.setMaximumSize(new Dimension(Integer.MAX_VALUE, k.getPreferredSize().height));
        return k;
    }

    private JComponent kotakTotal() {
        JPanel k = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(15, 23, 42));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                g2.dispose();
            }
        };
        k.setOpaque(false);
        k.setBorder(new EmptyBorder(12, 16, 12, 16));
        k.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel l = new JLabel("TOTAL BAYAR");
        l.setFont(new Font("Segoe UI", Font.BOLD, 11));
        l.setForeground(new Color(148, 163, 184));
        JLabel v = new JLabel(rupiah(inv.getTotalBayar()));
        v.setFont(new Font("Segoe UI", Font.BOLD, 22));
        v.setForeground(Color.WHITE);
        k.add(l, BorderLayout.WEST);
        k.add(v, BorderLayout.EAST);
        k.setMaximumSize(new Dimension(Integer.MAX_VALUE, k.getPreferredSize().height));
        return k;
    }

    private JComponent sisaSaldo() {
        JPanel k = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(240, 253, 244));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                g2.setColor(new Color(187, 247, 208));
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 12, 12));
                g2.dispose();
            }
        };
        k.setOpaque(false);
        k.setBorder(new EmptyBorder(9, 14, 9, 14));
        k.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel l = new JLabel((inv.isSaldoRupiah() ? "Sisa saldo " : "⏱  Sisa saldo waktu ") + inv.getNamaMember());
        l.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 11));
        l.setForeground(new Color(21, 128, 61));
        JLabel v = new JLabel(inv.isSaldoRupiah() ? rupiah(inv.getSisaSaldo()) : Member.formatWaktu(inv.getSisaSaldo()));
        v.setFont(new Font("Segoe UI", Font.BOLD, 12));
        v.setForeground(new Color(21, 128, 61));
        k.add(l, BorderLayout.WEST);
        k.add(v, BorderLayout.EAST);
        k.setMaximumSize(new Dimension(Integer.MAX_VALUE, k.getPreferredSize().height));
        return k;
    }

    private JComponent baris(String label, String nilai, boolean tebal) {
        return barisWarna(label, nilai, TEKS, tebal);
    }

    private JComponent barisWarna(String label, String nilai, Color warna) {
        return barisWarna(label, nilai, warna, true);
    }

    private JComponent barisWarna(String label, String nilai, Color warna, boolean tebal) {
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(3, 0, 3, 0));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel l = new JLabel(label);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        l.setForeground(TEKS_PUDAR);
        JLabel v = new JLabel(nilai);
        v.setFont(new Font("Segoe UI Symbol", tebal ? Font.BOLD : Font.PLAIN, 12));
        v.setForeground(warna);
        p.add(l, BorderLayout.WEST);
        p.add(v, BorderLayout.EAST);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
        return p;
    }

    private JComponent barisKecil(String teks) {
        JLabel l = new JLabel(teks, SwingConstants.RIGHT);
        l.setFont(new Font("Segoe UI", Font.ITALIC, 10));
        l.setForeground(TEKS_PUDAR);
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(l, BorderLayout.EAST);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
        return p;
    }

    private JButton tombol(String teks, Color warna, ActionListener aksi) {
        JButton b = new JButton(teks) {
            private boolean hover;
            {
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                    @Override public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
                });
            }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(hover ? warna.darker() : warna);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 10, 10));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setFont(new Font("Segoe UI Symbol", Font.BOLD, 13));
        b.setForeground(Color.WHITE);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(9, 18, 9, 18));
        b.addActionListener(aksi);
        return b;
    }

    // =====================================================================
    //  Cetak & simpan
    // =====================================================================
    private BufferedImage gambarStruk(int skala) {
        BufferedImage img = new BufferedImage(struk.getWidth() * skala, struk.getHeight() * skala,
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.scale(skala, skala);
        struk.printAll(g);
        g.dispose();
        return img;
    }

    /** Dibuat package-private (tanpa "private") supaya bisa dipanggil dari panel invoice di MainForm. */
    void simpanPng() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(inv.getNomor() + ".png"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith(".png")) f = new File(f.getPath() + ".png");
        try {
            ImageIO.write(gambarStruk(2), "png", f);
            JOptionPane.showMessageDialog(this, "Invoice disimpan ke:\n" + f.getAbsolutePath());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal menyimpan: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Dibuat package-private supaya tombol "Cetak" di halaman Riwayat bisa langsung mencetak. */
    void cetak() {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName(inv.getNomor());
        job.setPrintable((g, pf, halaman) -> {
            if (halaman > 0) return Printable.NO_SUCH_PAGE;
            Graphics2D g2 = (Graphics2D) g;
            g2.translate(pf.getImageableX(), pf.getImageableY());
            double s = Math.min(1.0, Math.min(pf.getImageableWidth() / struk.getWidth(),
                                              pf.getImageableHeight() / struk.getHeight()));
            g2.translate((pf.getImageableWidth() - struk.getWidth() * s) / 2, 0);
            g2.scale(s, s);
            struk.printAll(g2);
            return Printable.PAGE_EXISTS;
        });
        if (job.printDialog()) {
            try {
                job.print();
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(this, "Gagal mencetak: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private static String rupiah(int nilai) {
        return String.format("Rp %,d", nilai).replace(',', '.');
    }

    // =====================================================================
    //  Komponen gambar kecil
    // =====================================================================
    /** Garis putus-putus pemisah ala struk. */
    private static class GarisPutus extends JComponent {
        GarisPutus() {
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setPreferredSize(new Dimension(10, 2));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 2));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(new Color(203, 213, 225));
            g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{5, 4}, 0));
            g2.drawLine(0, 1, getWidth(), 1);
            g2.dispose();
        }
    }

    /** Cap "LUNAS" hijau di bawah header. */
    private static class CapLunas extends JComponent {
        CapLunas() { setPreferredSize(new Dimension(10, 30)); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(new Font("Segoe UI Symbol", Font.BOLD, 11));
            String t = "✔ LUNAS";
            FontMetrics fm = g2.getFontMetrics();
            int w = fm.stringWidth(t) + 24, h = 22, x = 24, y = 8;
            g2.setColor(new Color(220, 252, 231));
            g2.fill(new RoundRectangle2D.Float(x, y, w, h, h, h));
            g2.setColor(HIJAU);
            g2.drawString(t, x + 12, y + (h + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }
}

package gui;

import static gui.MainForm.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import operasi.Rekap;


// ===== Kelas Avatar (dipindahkan tanpa mengubah isi kelas) =====
class Avatar extends JComponent {
        private String teks;
        private final boolean bulat;
        private final Color warna;
        Avatar(String teks, boolean bulat, Color warna, int ukuran) {
            this.teks = teks; this.bulat = bulat; this.warna = warna;
            setPreferredSize(new Dimension(ukuran, ukuran));
            setMinimumSize(new Dimension(ukuran, ukuran));
        }
        void setTeks(String t) { teks = t; repaint(); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int s = Math.min(getWidth(), getHeight()), y = (getHeight() - s) / 2;
            g2.setColor(warna);
            if (bulat) g2.fill(new Ellipse2D.Float(0, y, s, s));
            else g2.fill(new RoundRectangle2D.Float(0, y, s, s, 10, 10));
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Segoe UI", Font.BOLD, Math.max(12, s / 3)));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(teks, (s - fm.stringWidth(teks)) / 2, y + (s + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }

// ===== Kelas Bar (dipindahkan tanpa mengubah isi kelas) =====
class Bar extends JComponent {
        private double nilai;
        private Color warna = AKSEN_2;
        private int tinggi = 5;
        void set(double nilai, Color warna) { this.nilai = Math.max(0, Math.min(1, nilai)); this.warna = warna; repaint(); }
        void setTinggi(int t) { tinggi = t; }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int y = (getHeight() - tinggi) / 2;
            g2.setColor(GARIS);
            g2.fill(new RoundRectangle2D.Float(0, y, getWidth(), tinggi, tinggi, tinggi));
            int isi = (int) Math.round(getWidth() * nilai);
            if (isi > 0) {
                g2.setColor(warna);
                g2.fill(new RoundRectangle2D.Float(0, y, Math.max(tinggi, isi), tinggi, tinggi, tinggi));
            }
            g2.dispose();
        }
    }

// ===== Kelas Chip (dipindahkan tanpa mengubah isi kelas) =====
class Chip extends JToggleButton {
        private final String label;
        private boolean hover, bahaya;
        private int jumlah = -1;
        Chip(String teks) {
            super(teks);
            label = teks;
            setFont(new Font("Segoe UI", Font.BOLD, 12));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(7, 12, 7, 12));
            addItemListener(e -> warnaTeks());
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
            });
            warnaTeks();
        }
        void setBahaya() { bahaya = true; warnaTeks(); }
        void setKecil() { setBorder(new EmptyBorder(5, 10, 5, 10)); }
        void setJumlah(int n) {
            jumlah = n;
            String warnaAngka = isSelected() ? "#e0e7ff" : bahaya ? "#ef4444" : "#94a3b8";
            setText("<html>" + label + " &nbsp;<span style='font-family:Consolas;color:" + warnaAngka + "'>" + n + "</span></html>");
        }
        private void warnaTeks() {
            setForeground(isSelected() ? Color.WHITE : bahaya ? MERAH : TEKS_2);
            if (jumlah >= 0) setJumlah(jumlah);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            RoundRectangle2D bentuk = new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 9, 9);
            if (isSelected()) {
                g2.setColor(bahaya ? MERAH : AKSEN_1);
                g2.fill(bentuk);
            } else {
                g2.setColor(hover ? HALUS : Color.WHITE);
                g2.fill(bentuk);
                g2.setColor(bahaya ? new Color(254, 202, 202) : GARIS_TEBAL);
                g2.draw(bentuk);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

// ===== Kelas GarisPutus (dipindahkan tanpa mengubah isi kelas) =====
class GarisPutus extends JComponent {
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(GARIS_TEBAL);
            g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{4f, 4f}, 0f));
            g2.drawLine(0, getHeight() / 2, getWidth(), getHeight() / 2);
            g2.dispose();
        }
    }

// ===== Kelas GrafikBatang =====
/**
 * Grafik batang pendapatan harian yang INTERAKTIF.
 * Arahkan mouse ke sebuah batang -> batangnya disorot dan muncul kotak penjelasan:
 * tanggal, pendapatan hari itu, jumlah sesi, total jam pemakaian, dan porsinya dari total bulan.
 * Caranya: MouseMotionListener mencatat indeks batang di bawah mouse (hover), lalu repaint()
 * dan paintComponent menggambar kotak penjelasan di atas batang tersebut.
 */
class GrafikBatang extends JComponent {
        private static final int KIRI = 54;            // ruang untuk label sumbu Y
        private int[] nilai = new int[0];
        private Rekap[] detail = new Rekap[0];        // data lengkap per tanggal (boleh null = tidak ada transaksi)
        private java.time.YearMonth bulan = java.time.YearMonth.now();
        private int hariIni = -1;
        private int hover = -1;                        // indeks batang di bawah mouse, -1 = tidak ada

        GrafikBatang() {
            MouseAdapter m = new MouseAdapter() {
                @Override public void mouseMoved(MouseEvent e) {
                    int i = indeksDi(e.getX());
                    if (i != hover) {
                        hover = i;
                        setCursor(Cursor.getPredefinedCursor(i >= 0 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                        repaint();
                    }
                }
                @Override public void mouseExited(MouseEvent e) {
                    hover = -1;
                    repaint();
                }
            };
            addMouseListener(m);
            addMouseMotionListener(m);
        }

        void setData(List<Rekap> data, java.time.YearMonth ym, int hariIni) {
            bulan = ym;
            nilai = new int[ym.lengthOfMonth()];
            detail = new Rekap[nilai.length];
            this.hariIni = hariIni;
            hover = -1;
            for (Rekap r : data) {
                int i = Integer.parseInt(r.getKunci().substring(8, 10)) - 1;
                nilai[i] = r.getPendapatan();
                detail[i] = r;
            }
            repaint();
        }

        /** Batang nomor berapa yang ada di posisi x (atau -1 kalau di luar area grafik). */
        private int indeksDi(int x) {
            if (nilai.length == 0 || x < KIRI) return -1;
            double lebar = (double) (getWidth() - KIRI) / nilai.length;
            int i = (int) ((x - KIRI) / lebar);
            return i >= 0 && i < nilai.length ? i : -1;
        }

        /** Tanggal (1..31) dengan pendapatan tertinggi, 0 kalau belum ada data. */
        int tanggalMaks() {
            int maks = 0, tgl = 0;
            for (int i = 0; i < nilai.length; i++) if (nilai[i] > maks) { maks = nilai[i]; tgl = i + 1; }
            return tgl;
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int kiri = KIRI, w = getWidth(), h = getHeight(), bawah = h - 22, atas = 8;
            int maks = 0;
            for (int v : nilai) maks = Math.max(maks, v);
            g2.setFont(new Font("Consolas", Font.PLAIN, 11));
            FontMetrics fm = g2.getFontMetrics();
            if (maks == 0) {
                g2.setColor(GARIS);
                g2.drawLine(0, bawah, w, bawah);
                g2.setFont(F_BIASA);
                g2.setColor(TEKS_PUDAR);
                g2.drawString("Belum ada transaksi di bulan ini", 8, bawah / 2);
                g2.dispose();
                return;
            }
            // Garis bantu horizontal + label sumbu Y (0, 1/3, 2/3, maks)
            for (int i = 0; i <= 3; i++) {
                int y = bawah - (bawah - atas) * i / 3;
                g2.setColor(i == 0 ? GARIS_TEBAL : new Color(238, 242, 246));
                g2.drawLine(kiri, y, w, y);
                String lbl = ringkas(maks * i / 3);
                g2.setColor(TEKS_PUDAR);
                g2.drawString(lbl, kiri - 10 - fm.stringWidth(lbl), y + 4);
            }
            double lebar = (double) (w - kiri) / nilai.length;
            // Kolom yang di-hover diberi latar tipis supaya jelas tanggal mana yang ditunjuk
            if (hover >= 0) {
                g2.setColor(new Color(99, 102, 241, 22));
                g2.fill(new RoundRectangle2D.Double(kiri + hover * lebar, atas, lebar, bawah - atas + 18, 6, 6));
            }
            for (int i = 0; i < nilai.length; i++) {
                int tinggi = (int) Math.round((bawah - atas) * (nilai[i] / (double) maks));
                int x = (int) Math.round(kiri + i * lebar + lebar * 0.16);
                int bw = Math.max(2, (int) Math.round(lebar * 0.68));
                if (tinggi > 0) {
                    Color warna = nilai[i] == maks ? AKSEN_1 : i == hariIni ? BIRU_TUA : GARIS_TEBAL;
                    if (i == hover) warna = nilai[i] == maks || i == hariIni ? warna.darker() : AKSEN_2;
                    g2.setColor(warna);
                    g2.fill(new RoundRectangle2D.Float(x, bawah - tinggi, bw, tinggi + 4, 6, 6));
                    g2.setColor(KARTU);
                    g2.fillRect(x, bawah + 1, bw, 4);
                }
                String t = String.valueOf(i + 1);
                g2.setColor(i == hover ? AKSEN_1 : i == hariIni ? BIRU_TUA : TEKS_PUDAR);
                g2.drawString(t, x + (bw - fm.stringWidth(t)) / 2, h - 4);
            }
            if (hover >= 0) gambarPenjelasan(g2, hover, maks, lebar, bawah);
            g2.dispose();
        }

        /** Kotak penjelasan gelap di atas batang yang di-hover. */
        private void gambarPenjelasan(Graphics2D g2, int i, int maks, double lebar, int bawah) {
            java.time.LocalDate tgl = bulan.atDay(i + 1);
            int total = 0;
            for (int v : nilai) total += v;
            Rekap r = detail[i];
            List<String> baris = new java.util.ArrayList<>();
            String judul = kapital(tgl.format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMMM", ID)));
            if (i == hariIni) judul += "  · hari ini";
            if (r == null || nilai[i] == 0) {
                baris.add("Belum ada transaksi");
            } else {
                baris.add("Pendapatan   " + rupiah(nilai[i]));
                baris.add("Sesi selesai " + r.getJumlahSesi() + " sesi");
                baris.add("Pemakaian    " + jam(r.getTotalMenit()) + " jam");
                int persen = total == 0 ? 0 : (int) Math.round(nilai[i] * 100.0 / total);
                baris.add("Porsi bulan  " + persen + "% dari " + rupiah(total));
                if (nilai[i] == maks) baris.add("★ Pendapatan tertinggi bulan ini");
            }

            Font fJudul = new Font("Segoe UI", Font.BOLD, 12);
            Font fIsi = new Font("Consolas", Font.PLAIN, 12);
            Font fSimbol = new Font("Segoe UI Symbol", Font.PLAIN, 12);
            int lebarKotak = g2.getFontMetrics(fJudul).stringWidth(judul);
            for (String b : baris) lebarKotak = Math.max(lebarKotak, g2.getFontMetrics(fIsi).stringWidth(b));
            lebarKotak += 24;
            int tinggiKotak = 14 + 18 + baris.size() * 17 + 6;

            // Posisi: di samping batang, dijepit supaya tidak keluar dari area komponen
            int xBatang = (int) Math.round(KIRI + i * lebar + lebar / 2);
            int x = xBatang + 14;
            if (x + lebarKotak > getWidth() - 4) x = xBatang - 14 - lebarKotak;
            x = Math.max(KIRI, x);
            int y = Math.max(2, Math.min(8, bawah - tinggiKotak));

            g2.setColor(new Color(15, 23, 42, 40));
            g2.fill(new RoundRectangle2D.Float(x + 2, y + 3, lebarKotak, tinggiKotak, 10, 10));
            g2.setColor(new Color(15, 23, 42));
            g2.fill(new RoundRectangle2D.Float(x, y, lebarKotak, tinggiKotak, 10, 10));
            g2.setFont(fJudul);
            g2.setColor(Color.WHITE);
            g2.drawString(judul, x + 12, y + 22);
            int yb = y + 22 + 19;
            for (String b : baris) {
                boolean bintang = b.startsWith("★");
                g2.setFont(bintang ? fSimbol : fIsi);
                g2.setColor(bintang ? new Color(165, 180, 252) : new Color(203, 213, 225));
                g2.drawString(b, x + 12, yb);
                yb += 17;
            }
        }

        private static String ringkas(int v) {
            if (v >= 1_000_000) return String.format("%.1fjt", v / 1_000_000.0).replace('.', ',');
            if (v >= 1_000) return (v / 1_000) + "rb";
            return String.valueOf(v);
        }
    }

// ===== Kelas Ikon (dipindahkan tanpa mengubah isi kelas) =====
class Ikon {
        static void gambar(Graphics2D g, String nama, int x, int y, int s, Color warna) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(warna);
            g2.setStroke(new BasicStroke(Math.max(1.6f, s / 9f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.translate(x, y);
            g2.scale(s / 24.0, s / 24.0);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (nama) {
                case "cari":
                    g2.draw(new Ellipse2D.Float(4, 4, 14, 14));
                    g2.draw(new Line2D.Float(20, 20, 16.5f, 16.5f));
                    break;
                case "pensil":
                    g2.drawPolygon(new int[]{4, 8, 19, 15, 4}, new int[]{20, 20, 9, 5, 16}, 5);
                    break;
                case "x":
                    g2.draw(new Line2D.Float(6, 6, 18, 18));
                    g2.draw(new Line2D.Float(18, 6, 6, 18));
                    break;
                case "kiri":
                    g2.drawPolyline(new int[]{15, 9, 15}, new int[]{6, 12, 18}, 3);
                    break;
                case "kanan":
                    g2.drawPolyline(new int[]{9, 15, 9}, new int[]{6, 12, 18}, 3);
                    break;
                case "keluar":
                    g2.drawPolyline(new int[]{15, 19, 19, 15}, new int[]{4, 4, 20, 20}, 4);
                    g2.drawPolyline(new int[]{10, 6, 10}, new int[]{8, 12, 16}, 3);
                    g2.draw(new Line2D.Float(6, 12, 16, 12));
                    break;
                default:
                    break;
            }
            g2.dispose();
        }
    }

// ===== Kelas Kolom (dipindahkan tanpa mengubah isi kelas) =====
class Kolom extends JTextField {
        private final String placeholder, ikon;
        private String petunjukKanan;
        Kolom(String placeholder, String ikon) {
            this.placeholder = placeholder;
            this.ikon = ikon;
            setFont(F_BIASA);
            setForeground(TEKS);
            setCaretColor(AKSEN_1);
            setOpaque(false);
            setBorder(new EmptyBorder(0, ikon == null ? 12 : 36, 0, 12));
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { repaint(); }
                @Override public void focusLost(FocusEvent e)   { repaint(); }
            });
        }
        void setPetunjukKanan(String t) {
            petunjukKanan = t;
            setBorder(new EmptyBorder(0, ikon == null ? 12 : 36, 0, 60));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            boolean fokus = hasFocus();
            g2.setColor(isEnabled() ? Color.WHITE : HALUS);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 10, 10));
            if (ikon != null) Ikon.gambar(g2, ikon, 12, (getHeight() - 16) / 2, 16, TEKS_PUDAR);
            if (getText().isEmpty()) {
                g2.setFont(getFont());
                g2.setColor(new Color(148, 163, 184));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(placeholder, getInsets().left, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            }
            if (petunjukKanan != null) {
                g2.setFont(new Font("Consolas", Font.BOLD, 11));
                FontMetrics fm = g2.getFontMetrics();
                int w = fm.stringWidth(petunjukKanan) + 10, x = getWidth() - w - 10, y = (getHeight() - 20) / 2;
                g2.setColor(GARIS_TEBAL);
                g2.draw(new RoundRectangle2D.Float(x, y, w, 20, 6, 6));
                g2.setColor(TEKS_PUDAR);
                g2.drawString(petunjukKanan, x + 5, y + 14);
            }
            g2.dispose();
            super.paintComponent(g);
            Graphics2D g3 = (Graphics2D) g.create();
            g3.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (fokus) {
                g3.setColor(new Color(99, 102, 241, 45));
                g3.setStroke(new BasicStroke(3f));
                g3.draw(new RoundRectangle2D.Float(1.5f, 1.5f, getWidth() - 4, getHeight() - 4, 10, 10));
            }
            g3.setColor(fokus ? AKSEN_1 : GARIS_TEBAL);
            g3.setStroke(new BasicStroke(1f));
            g3.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 10, 10));
            g3.dispose();
        }
    }

// ===== Kelas Opsi (dipindahkan tanpa mengubah isi kelas) =====
class Opsi extends JToggleButton {
        private final String kiri, kanan;
        Opsi(String kiri, String kanan) {
            this.kiri = kiri; this.kanan = kanan;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(10, 44));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            boolean on = isSelected();
            RoundRectangle2D r = new RoundRectangle2D.Float(2, 2, getWidth() - 5, getHeight() - 5, 10, 10);
            g2.setColor(HALUS);
            g2.fill(r);
            if (on) {
                g2.setColor(new Color(99, 102, 241, 35));
                g2.setStroke(new BasicStroke(5f));
                g2.draw(r);
            }
            g2.setStroke(new BasicStroke(1f));
            g2.setColor(on ? AKSEN_1 : GARIS_TEBAL);
            g2.draw(r);
            int base = (getHeight() + 9) / 2;
            g2.setFont(on ? F_TEBAL : F_BIASA);
            g2.setColor(TEKS);
            g2.drawString(kiri, 14, base);
            g2.setFont(F_MONO);
            g2.setColor(on ? AKSEN_1 : TEKS_PUDAR);
            g2.drawString(kanan, getWidth() - 14 - g2.getFontMetrics().stringWidth(kanan), base);
            g2.dispose();
        }
    }

// ===== Kelas Paket (dipindahkan tanpa mengubah isi kelas) =====
class Paket extends JToggleButton {
        private final String judul;
        private String harga;
        int nominal;      // nominal top-up (Rp) yang diwakili tombol ini
        void setHarga(String h) { harga = h; repaint(); }
        Paket(String judul, String harga) {
            this.judul = judul; this.harga = harga;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            boolean on = isSelected();
            RoundRectangle2D r = new RoundRectangle2D.Float(2, 2, getWidth() - 5, getHeight() - 5, 10, 10);
            g2.setColor(HALUS);
            g2.fill(r);
            if (on) {
                g2.setColor(new Color(99, 102, 241, 35));
                g2.setStroke(new BasicStroke(5f));
                g2.draw(r);
            }
            g2.setStroke(new BasicStroke(1f));
            g2.setColor(on ? AKSEN_1 : GARIS_TEBAL);
            g2.draw(r);
            g2.setFont(F_TEBAL);
            g2.setColor(TEKS);
            g2.drawString(judul, 14, getHeight() / 2 - 2);
            g2.setFont(new Font("Consolas", Font.PLAIN, 12));
            g2.setColor(on ? AKSEN_1 : TEKS_PUDAR);
            g2.drawString(harga, 14, getHeight() / 2 + 15);
            g2.dispose();
        }
    }

// ===== Kelas PanelBulat (dipindahkan tanpa mengubah isi kelas) =====
class PanelBulat extends JPanel {
        private final Color warna, garis;
        private final int radius;
        PanelBulat(Color warna, Color garis, int radius) {
            this.warna = warna; this.garis = garis; this.radius = radius;
            setOpaque(false);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(warna);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, radius, radius));
            g2.setColor(garis);
            g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, radius, radius));
            g2.dispose();
        }
    }

// ===== Kelas Pill (dipindahkan tanpa mengubah isi kelas) =====
class Pill extends JLabel {
        private final Color[] w;
        Pill(String t, Color[] w) {
            super(t);
            this.w = w;
            setFont(new Font("Segoe UI Symbol", Font.BOLD, 11));
            setPreferredSize(new Dimension(getFontMetrics(getFont()).stringWidth(t) + 20, 22));
        }
        @Override protected void paintComponent(Graphics g) { gambarPill(g, this, getText(), w, 0); }
    }

// ===== Kelas Segmen (dipindahkan tanpa mengubah isi kelas) =====
class Segmen extends PanelBulat {
        private final JToggleButton[] tombol = new JToggleButton[2];
        private java.util.function.IntConsumer aksi = i -> { };
        Segmen(String a, String b) {
            super(HALUS, GARIS_TEBAL, 10);
            setLayout(new GridLayout(1, 2, 3, 0));
            setBorder(new EmptyBorder(3, 3, 3, 3));
            ButtonGroup g = new ButtonGroup();
            String[] teks = {a, b};
            for (int i = 0; i < 2; i++) {
                final int idx = i;
                tombol[i] = new JToggleButton(teks[i]) {
                    @Override protected void paintComponent(Graphics gr) {
                        if (isSelected()) {
                            Graphics2D g2 = (Graphics2D) gr.create();
                            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                            g2.setColor(AKSEN_1);
                            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 8, 8));
                            g2.dispose();
                        }
                        super.paintComponent(gr);
                    }
                };
                tombol[i].setFont(new Font("Segoe UI", Font.BOLD, 13));
                tombol[i].setContentAreaFilled(false);
                tombol[i].setBorderPainted(false);
                tombol[i].setFocusPainted(false);
                tombol[i].setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                tombol[i].addItemListener(e -> {
                    for (JToggleButton t : tombol) if (t != null) t.setForeground(t.isSelected() ? Color.WHITE : TEKS_2);
                });
                tombol[i].addActionListener(e -> aksi.accept(idx));
                g.add(tombol[i]);
                add(tombol[i]);
            }
            tombol[0].setSelected(true);
            tombol[1].setForeground(TEKS_2);
        }
        void setAksi(java.util.function.IntConsumer a) { aksi = a; }
        int getPilihan() { return tombol[1].isSelected() ? 1 : 0; }
    }

// ===== Kelas Tombol (dipindahkan tanpa mengubah isi kelas) =====
class Tombol extends JButton {
        private final Color warna;
        private final boolean ghost;
        private boolean hover;
        Tombol(String teks, Color warna) { this(teks, warna, false); }
        private Tombol(String teks, Color warna, boolean ghost) {
            super(teks);
            this.warna = warna;
            this.ghost = ghost;
            setFont(new Font("Segoe UI Symbol", Font.BOLD, 13));
            setForeground(ghost ? TEKS : Color.WHITE);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(9, 16, 9, 16));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
            });
        }
        static Tombol ghost(String teks) { return new Tombol(teks, new Color(241, 245, 249), true); }
        void setKecil() { setFont(new Font("Segoe UI Symbol", Font.BOLD, 12)); setBorder(new EmptyBorder(6, 10, 6, 10)); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            RoundRectangle2D r = new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g2.setColor(ghost ? (hover ? new Color(226, 232, 240) : warna) : (hover ? warna.darker() : warna));
            g2.fill(r);
            if (ghost) {
                g2.setColor(GARIS_TEBAL);
                g2.draw(r);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

// ===== Kelas TombolIkon (dipindahkan tanpa mengubah isi kelas) =====
class TombolIkon extends JButton {
        private final String ikon;
        private final Color latar, garis, warnaIkon;
        private boolean hover;
        TombolIkon(String ikon, Color latar, Color garis, Color warnaIkon) {
            this.ikon = ikon; this.latar = latar; this.garis = garis; this.warnaIkon = warnaIkon;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(36, 36));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
            });
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            RoundRectangle2D r = new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 9, 9);
            g2.setColor(hover ? latar.brighter() : latar);
            g2.fill(r);
            g2.setColor(garis);
            g2.draw(r);
            Ikon.gambar(g2, ikon, (getWidth() - 16) / 2, (getHeight() - 16) / 2, 16, warnaIkon);
            g2.dispose();
        }
    }

// ===== Kelas TombolMenu (dipindahkan tanpa mengubah isi kelas) =====
class TombolMenu extends JButton {
        private boolean hover, aktif;
        private int badge;
        TombolMenu(String ikon, String teks) {
            super(ikon + "    " + teks);
            setFont(new Font("Segoe UI Symbol", Font.PLAIN, 14));
            setForeground(new Color(203, 213, 225));
            setHorizontalAlignment(SwingConstants.LEFT);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(11, 14, 11, 14));
            setAlignmentX(LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
            });
        }
        void setAktif(boolean a) {
            aktif = a;
            setForeground(a || hover ? Color.WHITE : new Color(203, 213, 225));
            setFont(getFont().deriveFont(a ? Font.BOLD : Font.PLAIN));
            repaint();
        }
        void setBadge(int n) { badge = n; repaint(); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (aktif) {
                g2.setColor(new Color(14, 165, 233, 50));          // bayangan halus di bawah
                g2.fill(new RoundRectangle2D.Float(2, 4, getWidth() - 4, getHeight() - 2, 10, 10));
                g2.setPaint(new GradientPaint(0, 0, AKSEN_1, getWidth(), 0, AKSEN_2));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight() - 2, 10, 10));
            } else if (hover) {
                g2.setColor(SIDEBAR_HV);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight() - 2, 10, 10));
            }
            g2.dispose();
            super.paintComponent(g);
            if (badge > 0) {
                Graphics2D b = (Graphics2D) g.create();
                b.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                b.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                b.setFont(new Font("Consolas", Font.BOLD, 11));
                FontMetrics fm = b.getFontMetrics();
                String t = String.valueOf(badge);
                int bw = Math.max(24, fm.stringWidth(t) + 14), bh = 20;
                int x = getWidth() - bw - 10, y = (getHeight() - 2 - bh) / 2;
                b.setColor(Color.WHITE);
                b.fill(new RoundRectangle2D.Float(x, y, bw, bh, bh, bh));
                b.setColor(new Color(79, 70, 229));
                b.drawString(t, x + (bw - fm.stringWidth(t)) / 2, y + (bh + fm.getAscent() - fm.getDescent()) / 2);
                b.dispose();
            }
        }
    }

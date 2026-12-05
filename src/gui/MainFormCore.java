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

/**
 * Kelas dasar berisi state bersama, konstanta, renderer, dan helper tampilan.
 * Kode dipindahkan dari MainForm tanpa mengubah isi logika.
 */
abstract class MainFormCore extends JFrame {
    // ---------------------------------------------------------------------
    //  Format tanggal/jam
    // ---------------------------------------------------------------------
    protected static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    protected static final Locale ID = Locale.forLanguageTag("id-ID");
    protected static final DateTimeFormatter FMT_HARI = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", ID);
    protected static final DateTimeFormatter FMT_TGL = DateTimeFormatter.ofPattern("d MMMM yyyy", ID);
    protected static final DateTimeFormatter FMT_TGL_PENDEK = DateTimeFormatter.ofPattern("d MMM yyyy", ID);
    protected static final DateTimeFormatter FMT_JAM = DateTimeFormatter.ofPattern("HH:mm");

    // ---------------------------------------------------------------------
    //  Palet warna. Semua warna dikumpulin di sini sebagai konstanta, jadi kalau mau
    //  ganti tema cukup ubah di satu tempat, nggak perlu nyari satu-satu.
    // ---------------------------------------------------------------------
    static final Color AKSEN_1    = new Color(99, 102, 241);   // ungu (indigo)
    static final Color AKSEN_2    = new Color(14, 165, 233);   // biru langit
    static final Color SIDEBAR    = new Color(15, 23, 42);     // navy
    static final Color SIDEBAR_HV = new Color(30, 41, 59);
    static final Color BG         = new Color(241, 245, 249);  // abu terang latar
    static final Color KARTU      = Color.WHITE;
    static final Color TEKS       = new Color(15, 23, 42);
    static final Color TEKS_2     = new Color(71, 85, 105);
    static final Color TEKS_PUDAR = new Color(100, 116, 139);
    static final Color GARIS      = new Color(226, 232, 240);
    static final Color GARIS_TEBAL = new Color(203, 213, 225);
    static final Color HALUS      = new Color(248, 250, 252);
    static final Color HIJAU      = new Color(22, 163, 74);
    static final Color MERAH      = new Color(220, 38, 38);
    static final Color KUNING     = new Color(245, 158, 11);
    static final Color KUNING_TUA = new Color(180, 83, 9);
    static final Color ORANYE     = new Color(234, 88, 12);
    static final Color BIRU_TUA   = new Color(3, 105, 161);
    // warna pil status: {teks, latar}
    protected static final Color[] ST_TERSEDIA = {new Color(21, 128, 61), new Color(220, 252, 231)};
    protected static final Color[] ST_DIPAKAI  = {BIRU_TUA, new Color(224, 242, 254)};
    protected static final Color[] ST_RUSAK    = {new Color(185, 28, 28), new Color(254, 226, 226)};
    protected static final Color[] ST_JENIS    = {TEKS_2, new Color(241, 245, 249)};

    // Font: Segoe UI untuk teks, Consolas (monospace) untuk angka/timer supaya lebarnya rata.
    static final Font F_BIASA = new Font("Segoe UI", Font.PLAIN, 13);
    static final Font F_TEBAL = new Font("Segoe UI", Font.BOLD, 13);
    static final Font F_KECIL = new Font("Segoe UI", Font.PLAIN, 12);
    static final Font F_MONO  = new Font("Consolas", Font.BOLD, 13);
    static final Font F_SIMBOL = new Font("Segoe UI Symbol", Font.PLAIN, 13);

    // ---------------------------------------------------------------------
    //  Objek DAO: "jembatan" ke database. Tiap tabel punya DAO sendiri.
    // ---------------------------------------------------------------------
    protected final KomputerDAO komputerDAO = new KomputerDAO();
    protected final SesiDAO sesiDAO = new SesiDAO();
    protected final MemberDAO memberDAO = new MemberDAO();
    protected String namaOperator;
    protected final LocalDateTime waktuLogin = LocalDateTime.now();

    // ---------------------------------------------------------------------
    //  Navigasi & header
    // ---------------------------------------------------------------------
    protected final CardLayout kartu = new CardLayout();
    protected final JPanel konten = new JPanel(kartu);
    protected final CardLayout kartuHeader = new CardLayout();
    protected final JPanel headerKanan = new JPanel(kartuHeader);
    protected final JLabel lblJudulHalaman = new JLabel();
    protected final JLabel lblSubJudul = new JLabel();
    protected final String[] subJudul = new String[5];
    protected final JLabel lblJam = new JLabel();
    protected final List<TombolMenu> menu = new ArrayList<>();
    protected final Kolom[] kolomCari = new Kolom[5];   // kotak cari di header tiap halaman (boleh null)
    protected int halamanAktif = 0;

    // ---------------------------------------------------------------------
    //  Data yang dipakai bersama. Diisi ulang setiap muatSemua() dipanggil.
    //  memberMap = "kamus" id -> Member, biar nyari member dari id-nya cepat.
    //  sudahBunyi = id sesi yang billing-nya sudah habis & sudah dikasih bunyi peringatan
    //  (biar "beep"-nya cuma sekali, nggak tiap detik).
    // ---------------------------------------------------------------------
    protected List<Fasilitas> semuaUnit = new ArrayList<>();
    protected List<Fasilitas> unitTersedia = new ArrayList<>();
    protected List<Member> semuaMember = new ArrayList<>();
    protected final Map<Integer, Member> memberMap = new HashMap<>();
    protected List<Sesi> aktifList = new ArrayList<>();
    protected final java.util.Set<Integer> sudahBunyi = new java.util.HashSet<>();
    // id member -> sesi yang sedang dia pakai (untuk saldo yang berkurang langsung di halaman Member)
    protected final Map<Integer, Sesi> sesiMember = new HashMap<>();
    // Sesi yang gagal dihentikan otomatis (mis. database putus) -> tidak dicoba tiap detik
    protected final java.util.Set<Integer> gagalAutoStop = new java.util.HashSet<>();
    protected boolean sedangAutoStop = false;
    /** Saldo di bawah nominal ini ditandai "menipis". */
    protected static final int SALDO_TIPIS = 5_000;

    // ---------------------------------------------------------------------
    //  Halaman Sesi Aktif
    // ---------------------------------------------------------------------
    protected final JLabel statTersedia = new JLabel();
    protected final JLabel statAktif = new JLabel();
    protected final JLabel statPendapatan = new JLabel();
    protected final JLabel statRusak = new JLabel();
    protected final JPanel gridUnit = new JPanel(new GridLayout(0, 4, 12, 12));
    protected String filterPeta = null;                 // null = semua jenis
    protected Fasilitas unitDipilih = null;             // unit yang akan dipakai untuk sesi baru
    protected final Avatar avUnit = new Avatar("?", false, AKSEN_1, 40);
    protected final JLabel lblUnitNama = new JLabel();
    protected final JLabel lblUnitInfo = new JLabel();
    protected final Segmen segPelanggan = new Segmen("Non-member", "Member");
    protected final CardLayout kartuPelanggan = new CardLayout();
    protected final JPanel panelPelanggan = new JPanel(kartuPelanggan);
    protected final Kolom txtPelanggan = new Kolom("Nama pelanggan", null);
    protected final JComboBox<Member> cmbMember = new JComboBox<>();
    // Billing non-member: Bebas (bayar sesuai pemakaian) atau paket waktu yang dibayar di muka.
    protected final Chip[] chipDurasi = new Chip[5];
    protected static final int[] DURASI_MENIT = {0, 30, 60, 120, 180};   // 0 = bebas
    protected static final int[] TAMBAH_BILLING = {15, 30, 60, 120};      // pilihan "Tambah billing"
    protected final JLabel lblInfoBilling = new JLabel(" ");
    protected final JLabel lblInfoMember = new JLabel(" ");

    // ---------------------------------------------------------------------
    //  Halaman Unit / Komputer
    // ---------------------------------------------------------------------
    protected final DefaultTableModel mPc = buatModel("ID", "Unit", "Jenis", "Tarif / jam", "Status", "Dipakai hari ini", "Aksi");
    protected final JTable tPc = new JTable(mPc);
    protected final TableRowSorter<DefaultTableModel> sorterPc = new TableRowSorter<>(mPc);
    protected final Chip[] chipUnit = new Chip[5];
    protected static final String[] LABEL_CHIP_UNIT = {"Semua", "PC Reguler", "PC VIP", "Meeting Room", "Rusak"};
    protected int filterUnitIdx = 0;
    protected final JLabel lblModeUnit = new JLabel("Unit baru");
    protected final JLabel lblNamaUnit = new JLabel("—");
    protected final Kolom txtNamaPc = new Kolom("Mis. PC-04", null);
    protected final Opsi[] opsiJenis = new Opsi[3];
    protected final Fasilitas[] JENIS = {new PCReguler(0, "", ""), new PCVip(0, "", ""), new MeetingRoom(0, "", "")};
    protected final Tombol btnSimpanUnit = new Tombol("Tambah unit", AKSEN_1);
    protected final Tombol btnRusak = new Tombol("Tandai rusak", ORANYE);
    protected final Tombol btnHapusUnit = new Tombol("Hapus", MERAH);
    protected final JPanel barisAksiUnit = new JPanel(new GridLayout(1, 2, 8, 0));

    // ---------------------------------------------------------------------
    //  Halaman Member
    // ---------------------------------------------------------------------
    // Member cuma SATU jenis. Saldo berupa uang dan ditampilkan dalam rupiah saja.
    protected static final int KOL_SALDO = 3;      // indeks kolom "Sisa saldo" di model
    protected final DefaultTableModel mMember = buatModel("ID", "Member", "No. HP", "Sisa saldo", "Terdaftar", "Aksi");
    protected final JTable tMember = new JTable(mMember);
    protected final TableRowSorter<DefaultTableModel> sorterMember = new TableRowSorter<>(mMember);
    protected final JLabel statMember = new JLabel();
    protected final JLabel statTotalSaldo = new JLabel();
    protected final JLabel statMemberSesi = new JLabel();
    protected final JLabel statSaldoTipis = new JLabel();
    protected final Chip[] chipMember = new Chip[3];   // Semua / Sedang sesi / Saldo menipis
    protected int filterMemberIdx = 0;
    protected final List<Paket> daftarPaket = new ArrayList<>();
    protected final JLabel lblCatatanTopup = new JLabel();
    protected final Avatar avMember = new Avatar("?", false, AKSEN_1, 46);
    protected final JLabel lblMemberNama = new JLabel("Pilih member");
    protected final JLabel lblMemberSaldo = new JLabel("di tabel sebelah kiri");
    protected final JLabel lblTopupTotal = new JLabel("-");
    protected final JLabel lblTopupSetelah = new JLabel("-");
    protected final JLabel lblSaldoSekarang = new JLabel("-");
    protected static final int[] NOMINAL_TOPUP = {10_000, 20_000, 30_000, 50_000, 75_000, 100_000};
    protected int nominalTopup = 20_000;
    // Selain paket nominal, operator bisa isi nominal saldo bebas (Rp).
    protected final ButtonGroup grupPaket = new ButtonGroup();
    protected final Kolom txtNominal = new Kolom("Contoh: 25000", null);
    protected final JLabel lblKonversi = new JLabel(" ");

    // ---------------------------------------------------------------------
    //  Halaman Riwayat
    // ---------------------------------------------------------------------
    protected final DefaultTableModel mRiwayat =
            buatModel("ID", "Unit", "Jenis", "Pelanggan", "Mulai", "Selesai", "Durasi", "Biaya", "Bayar");
    protected final JTable tRiwayat = new JTable(mRiwayat);
    protected final TableRowSorter<DefaultTableModel> sorterRiwayat = new TableRowSorter<>(mRiwayat);
    protected int rentangRiwayat = 0;   // 0 hari ini, 1 = 7 hari, 2 = bulan ini, 3 = semua
    protected final JLabel rwPendapatan = new JLabel("Rp 0");
    protected final JLabel rwTransaksi = new JLabel("0");
    protected final JLabel rwPemakaian = new JLabel("0m");
    protected Invoice invoiceDipilih = null;
    // Top-up member ikut tampil di riwayat. Di tabel, ID top-up disimpan NEGATIF (-12) supaya
    // tidak bentrok dengan ID sesi (12). topupMap = kamus id top-up -> data top-up-nya.
    protected Topup topupDipilih = null;
    protected int tipeRiwayat = 0;          // 0 = semua transaksi, 1 = sesi saja, 2 = top-up member saja
    protected final Map<Integer, Topup> topupMap = new HashMap<>();
    protected JPanel strukPanel;
    protected final JLabel lblNoInvoice = new JLabel("");
    protected final JPanel strukIsi = new JPanel();

    // ---------------------------------------------------------------------
    //  Halaman Rekap Bulanan
    // ---------------------------------------------------------------------
    protected YearMonth bulanRekap = YearMonth.now();
    protected final JLabel lblBulan = new JLabel();
    protected final JLabel rkPendapatan = new JLabel();
    protected final JLabel rkSesi = new JLabel();
    protected final JLabel rkJam = new JLabel();
    protected final JLabel rkRata = new JLabel();
    protected final JLabel lblLegendaMaks = new JLabel();
    protected final DefaultTableModel mRkHari = buatModel("Tanggal", "Sesi", "Total jam", "Pendapatan");
    protected final JTable tRkHari = new JTable(mRkHari);
    protected final JPanel panelJenis = new JPanel();
    protected final GrafikBatang grafik = new GrafikBatang();
    protected List<Rekap> rekapJenisTerakhir = new ArrayList<>();
    protected List<Rekap> rekapMetodeTerakhir = new ArrayList<>();

    protected abstract void cekAutoStop();
    protected abstract void perbaruiSaldoLive();
    protected abstract void muatSemua();
    protected abstract void muatRekap();
    protected abstract void modeUnitBaru();
    protected abstract void dialogMember(Member m);
    protected abstract void bangunPeta();
    protected abstract void terapkanFilterUnit();
    protected abstract void terapkanFilterMember();
    protected abstract void perbaruiEstimasi();
    protected abstract void eksporRekap();
    protected JPanel halaman() {
        JPanel p = new JPanel(new BorderLayout(0, 18));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(22, 28, 22, 28));
        return p;
    }

    /** Panel putih untuk kolom kanan (form), isinya disusun vertikal (BoxLayout). */
    protected JPanel panelSamping() {
        JPanel k = new PanelBulat(KARTU, GARIS, 14);
        k.setLayout(new BoxLayout(k, BoxLayout.Y_AXIS));
        k.setBorder(new EmptyBorder(18, 18, 18, 18));
        return k;
    }

    /**
     * Kolom kanan dengan lebar tetap. Isinya ditaruh di NORTH supaya menempel di atas,
     * lalu dibungkus scroll supaya kalau jendela pendek isinya tetap bisa digulir.
     */
    protected JComponent kolomKanan(JPanel isi, int lebar) {
        JPanel kolom = new JPanel(new BorderLayout());
        kolom.setOpaque(false);
        kolom.add(isi, BorderLayout.NORTH);
        JScrollPane sp = gulir(kolom);
        sp.setPreferredSize(new Dimension(lebar, 0));
        return sp;
    }

    /** Bikin komponen selebar panel dengan tinggi tetap (dipakai di BoxLayout). */
    protected <T extends JComponent> T penuh(T c, int tinggi) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, tinggi));
        c.setPreferredSize(new Dimension(10, tinggi));
        return c;
    }

    protected JLabel judulKartu(String t) {
        JLabel j = new JLabel(t);
        j.setFont(new Font("Segoe UI", Font.BOLD, 16));
        j.setForeground(TEKS);
        j.setAlignmentX(LEFT_ALIGNMENT);
        return j;
    }

    protected JLabel judulKecil(String t) {
        JLabel j = new JLabel(t);
        j.setFont(new Font("Segoe UI", Font.BOLD, 11));
        j.setForeground(TEKS_PUDAR);
        j.setAlignmentX(LEFT_ALIGNMENT);
        return j;
    }

    /** Label di atas, input di bawah, selebar panel. */
    protected JPanel blokField(String label, JComponent c) {
        JLabel l = new JLabel(label);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l.setForeground(TEKS_2);
        int tinggi = c.getPreferredSize().height;
        if (c instanceof JTextField || c instanceof JComboBox || c instanceof Segmen) tinggi = 40;
        c.setPreferredSize(new Dimension(10, tinggi));
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        p.add(l, BorderLayout.NORTH);
        p.add(c, BorderLayout.CENTER);
        return penuh(p, tinggi + 24);
    }

    /** Baris "kunci ........ nilai". */
    protected JPanel barisInfo(String kunci, String nilai, boolean mono) {
        JLabel n = new JLabel(nilai);
        n.setFont(mono ? F_MONO : F_TEBAL);
        n.setForeground(TEKS);
        return barisInfo(kunci, n);
    }

    protected JPanel barisInfo(String kunci, JLabel nilai) {
        JLabel k = new JLabel(kunci);
        k.setFont(F_BIASA);
        k.setForeground(TEKS);
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setOpaque(false);
        p.add(k, BorderLayout.WEST);
        p.add(nilai, BorderLayout.EAST);
        return penuh(p, 22);
    }

    /** Tombol teks seperti tautan (link). */
    protected JButton tautan(String t) {
        JButton b = new JButton(t);
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setForeground(AKSEN_1);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(2, 0, 2, 0));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    /**
     * Kartu statistik: garis warna 4px di kiri, label huruf besar kecil, angka besar.
     * Teks angka boleh pakai helper angka("2", "/ 7 unit") supaya akhirannya kecil & pudar.
     */
    protected JPanel kartuStat(String judul, JLabel nilai, Color warna) {
        JPanel k = new PanelBulat(KARTU, GARIS, 14) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setClip(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));
                g2.setColor(warna);
                g2.fillRect(0, 0, 4, getHeight());
                g2.dispose();
            }
        };
        k.setLayout(new BoxLayout(k, BoxLayout.Y_AXIS));
        k.setBorder(new EmptyBorder(16, 20, 16, 18));
        JLabel j = new JLabel(judul.toUpperCase());
        j.setFont(new Font("Segoe UI", Font.BOLD, 11));
        j.setForeground(TEKS_2);
        nilai.setFont(new Font("Segoe UI", Font.BOLD, 26));
        if (nilai.getForeground() != AKSEN_1) nilai.setForeground(TEKS);
        k.add(j);
        k.add(Box.createVerticalStrut(8));
        k.add(nilai);
        return k;
    }

    /** Kartu statistik + penjelasan yang muncul kalau mouse diarahkan ke kartunya. */
    protected JPanel kartuStat(String judul, JLabel nilai, Color warna, String penjelasan) {
        JPanel k = kartuStat(judul, nilai, warna);
        k.setToolTipText(penjelasan);
        return k;
    }

    /** "2" + "/ 7 unit" -> teks HTML: angka besar, akhiran kecil abu-abu. */
    protected static String angka(String utama, String akhiran) {
        return "<html>" + utama + " <span style='font-size:12px;color:#64748b;font-weight:normal'>" + akhiran + "</span></html>";
    }

    /**
     * Membungkus panel dengan scroll vertikal. Lebarnya mengikuti jendela; kalau jendela lebih
     * pendek dari isinya, muncul scrollbar (alih-alih isinya terpotong / gepeng).
     */
    protected JScrollPane gulir(JPanel isi) {
        class PanelGulir extends JPanel implements Scrollable {
            PanelGulir() { super(new BorderLayout()); setOpaque(false); add(isi); }
            @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
            @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }
            @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return r.height; }
            @Override public boolean getScrollableTracksViewportWidth() { return true; }
            @Override public boolean getScrollableTracksViewportHeight() {
                return getParent() instanceof JViewport && getParent().getHeight() > getPreferredSize().height;
            }
        }
        JScrollPane sp = new JScrollPane(new PanelGulir());
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    protected void gayaCombo(JComboBox<?> c) {
        c.setFont(F_BIASA);
        c.setBackground(Color.WHITE);
        c.setForeground(TEKS);
    }

    /**
     * Gaya tabel seragam: tanpa garis vertikal, garis horizontal tipis, header abu tipis
     * huruf besar, baris terpilih ungu muda.
     */
    protected void gayaTabel(JTable t, int tinggiBaris) {
        t.setRowHeight(tinggiBaris);
        t.setFont(F_BIASA);
        t.setForeground(TEKS);
        t.setShowVerticalLines(false);
        t.setShowHorizontalLines(true);
        t.setGridColor(new Color(238, 242, 246));
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setSelectionBackground(new Color(238, 242, 255));
        t.setSelectionForeground(TEKS);
        t.setFillsViewportHeight(true);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setDefaultRenderer(Object.class, new RendererTeks(F_BIASA, TEKS, SwingConstants.LEFT));
        t.setFocusable(false);

        JTableHeader h = t.getTableHeader();
        h.setReorderingAllowed(false);
        h.setResizingAllowed(false);
        h.setPreferredSize(new Dimension(0, 40));
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tb, Object v, boolean s, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(tb, v, s, f, r, c);
                l.setText(String.valueOf(v).toUpperCase());
                l.setFont(new Font("Segoe UI", Font.BOLD, 11));
                l.setForeground(TEKS_PUDAR);
                l.setBackground(HALUS);
                l.setHorizontalAlignment(String.valueOf(v).equals("Biaya") || String.valueOf(v).equals("Pendapatan")
                        || String.valueOf(v).equals("Aksi") ? SwingConstants.RIGHT : SwingConstants.LEFT);
                l.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, GARIS), new EmptyBorder(0, 16, 0, 16)));
                return l;
            }
        });
    }

    protected JScrollPane scrollTabel(JTable t) {
        JScrollPane sp = new JScrollPane(t);
        sp.setBorder(new EmptyBorder(0, 1, 1, 1));
        sp.setOpaque(false);
        sp.getViewport().setBackground(KARTU);
        return sp;
    }

    protected static DocumentListener ubahTeks(Runnable r) {
        return new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e)  { r.run(); }
            @Override public void removeUpdate(DocumentEvent e)  { r.run(); }
            @Override public void changedUpdate(DocumentEvent e) { r.run(); }
        };
    }

    static Color[] warnaStatus(String st) {
        return st.equals("TERSEDIA") ? ST_TERSEDIA : st.equals("DIPAKAI") ? ST_DIPAKAI : ST_RUSAK;
    }

    // =====================================================================
    //  RENDERER TABEL
    //  "Renderer" = objek yang menentukan CARA sebuah sel tabel digambar. Defaultnya cuma
    //  teks biasa; di sini kita bikin versi sendiri: teks dengan font tertentu, pil warna,
    //  avatar + nama, bar saldo, dan ikon pensil.
    // =====================================================================

    /** Renderer teks dasar: padding kiri-kanan 16px, font & warna bisa diatur. */
    protected static class RendererTeks extends DefaultTableCellRenderer {
        protected final Font font;
        protected final Color warna;
        RendererTeks(Font font, Color warna, int rata) {
            this.font = font;
            this.warna = warna;
            setHorizontalAlignment(rata);
        }
        /** Bisa di-override untuk mengubah nilai sebelum ditampilkan (mis. 135 -> "2j 15m"). */
        protected Object ubah(Object v) { return v; }
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            super.getTableCellRendererComponent(t, ubah(v), s, false, r, c);
            setBorder(new EmptyBorder(0, 16, 0, 16));
            setFont(String.valueOf(getText()).startsWith("★") ? F_SIMBOL : font);
            setForeground(warna);
            if (!s) setBackground(KARTU);
            return this;
        }
    }

    /**
     * Renderer pil: teks dibungkus kotak bulat berwarna. Kita override paintComponent supaya
     * bisa menggambar bentuknya sendiri (Swing nggak punya komponen "badge" bawaan).
     * jenis = true -> pil abu (untuk kolom Jenis), false -> pil warna status.
     */
    protected static class RendererPill extends RendererTeks {
        protected final boolean jenis;
        protected Color[] w = ST_TERSEDIA;
        RendererPill(boolean jenis) { super(new Font("Segoe UI Symbol", Font.BOLD, 11), TEKS, SwingConstants.LEFT); this.jenis = jenis; }
        @Override protected Object ubah(Object v) {
            String st = String.valueOf(v);
            w = jenis ? ST_JENIS : warnaStatus(st);
            if (jenis) return st;
            return "● " + (st.equals("DIPAKAI") ? "Dipakai" : st.equals("RUSAK") ? "Rusak" : "Tersedia");
        }
        @Override protected void paintComponent(Graphics g) { gambarPill(g, this, getText(), w, 16); }
    }

    /** Dipakai renderer pil & komponen Pill: gambar latar sel + kotak bulat + teks. */
    static void gambarPill(Graphics g, JComponent c, String teks, Color[] w, int x) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        if (c.isOpaque()) {
            g2.setColor(c.getBackground());
            g2.fillRect(0, 0, c.getWidth(), c.getHeight());
        }
        g2.setFont(c.getFont());
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(teks) + 18, ph = 22, y = (c.getHeight() - ph) / 2;
        g2.setColor(w[1]);
        g2.fill(new RoundRectangle2D.Float(x, y, tw, ph, ph, ph));
        g2.setColor(w[0]);
        g2.drawString(teks, x + 9, y + (ph + fm.getAscent() - fm.getDescent()) / 2);
        g2.dispose();
    }

    /** Kolom "Bayar" di riwayat: pil Tunai (hijau) / QRIS (ungu) / Saldo member (abu). */
    protected static class RendererMetode extends RendererTeks {
        protected Color[] w = ST_TERSEDIA;
        RendererMetode() { super(new Font("Segoe UI", Font.BOLD, 11), TEKS, SwingConstants.LEFT); }
        @Override protected Object ubah(Object v) {
            String t = String.valueOf(v);
            w = warnaMetode(t);
            return t;
        }
        @Override protected void paintComponent(Graphics g) { gambarPill(g, this, getText(), w, 16); }
    }

    /** Warna pil metode bayar (dari label-nya): {teks, latar}. */
    protected static Color[] warnaMetode(String label) {
        if (label.equals("QRIS")) return new Color[]{new Color(67, 56, 202), new Color(224, 231, 255)};
        if (label.startsWith("Saldo")) return ST_JENIS;
        return ST_TERSEDIA;
    }

    /** Ikon pensil dalam kotak kecil bergaris (kolom "Aksi"). */
    protected static class RendererAksi extends RendererTeks {
        RendererAksi() { super(F_SIMBOL, TEKS_2, SwingConstants.RIGHT); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());
            int s = 32, x = getWidth() - s - 16, y = (getHeight() - s) / 2;
            g2.setColor(new Color(241, 245, 249));
            g2.fill(new RoundRectangle2D.Float(x, y, s, s, 8, 8));
            g2.setColor(GARIS_TEBAL);
            g2.draw(new RoundRectangle2D.Float(x, y, s - 1, s - 1, 8, 8));
            Ikon.gambar(g2, "pensil", x + 8, y + 8, 16, TEKS_2);
            g2.dispose();
        }
    }

    /** Kolom Member: avatar kotak berisi inisial + nama tebal. */
    protected static class RendererMember extends RendererTeks {
        RendererMember() { super(F_TEBAL, TEKS, SwingConstants.LEFT); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());
            int s = 32, y = (getHeight() - s) / 2;
            g2.setColor(new Color(224, 231, 255));
            g2.fill(new RoundRectangle2D.Float(16, y, s, s, 10, 10));
            g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
            FontMetrics fm = g2.getFontMetrics();
            String in = inisial(getText());
            g2.setColor(AKSEN_1);
            g2.drawString(in, 16 + (s - fm.stringWidth(in)) / 2, y + (s + fm.getAscent() - fm.getDescent()) / 2);
            g2.setFont(F_TEBAL);
            fm = g2.getFontMetrics();
            g2.setColor(TEKS);
            g2.drawString(getText(), 16 + s + 12, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }

    /**
     * Sisa saldo (RUPIAH saja): teks mono berwarna + bar kecil.
     * Kalau member sedang sesi, saldonya ikut berkurang tiap menit dan di sebelahnya
     * muncul keterangan "● main di PC-01".
     * Warna: merah < Rp 5.000, kuning < Rp 10.000, hijau aman. Bar penuh = Rp 100.000.
     */
    protected class RendererSaldo extends RendererTeks {
        protected int saldo;
        protected String rp = "", main = null;
        RendererSaldo() { super(F_MONO, TEKS, SwingConstants.LEFT); }
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            saldo = v instanceof Integer ? (Integer) v : 0;
            Sesi sesi = sesiMember.get((Integer) mMember.getValueAt(t.convertRowIndexToModel(r), 0));
            main = sesi == null ? null : "● main di " + sesi.getNamaPc();
            rp = rupiah(Math.max(0, saldo));
            return super.getTableCellRendererComponent(t, rp, s, f, r, c);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());
            Color warna = saldo < SALDO_TIPIS ? MERAH : saldo < 2 * SALDO_TIPIS ? KUNING_TUA : HIJAU;
            g2.setFont(F_MONO);
            int tengah = getHeight() / 2;
            g2.setColor(warna);
            g2.drawString(rp, 16, tengah - 3);
            if (main != null) {
                int lebarRp = g2.getFontMetrics().stringWidth(rp);
                g2.setFont(new Font("Segoe UI Symbol", Font.BOLD, 11));
                g2.setColor(BIRU_TUA);
                g2.drawString(main, 16 + lebarRp + 10, tengah - 3);
            }
            int lebar = Math.min(120, getWidth() - 32);
            g2.setColor(GARIS);
            g2.fill(new RoundRectangle2D.Float(16, tengah + 5, lebar, 5, 5, 5));
            int isi = (int) Math.round(lebar * Math.min(1.0, saldo / 100_000.0));
            if (isi > 0) {
                g2.setColor(warna);
                g2.fill(new RoundRectangle2D.Float(16, tengah + 5, Math.max(5, isi), 5, 5, 5));
            }
            g2.dispose();
        }
    }

    /** Kolom Unit di riwayat: nama unit tebal + jenis kecil di bawahnya (2 baris). */
    protected class RendererUnitRiwayat extends RendererTeks {
        protected String jenis = "";
        RendererUnitRiwayat() { super(F_TEBAL, TEKS, SwingConstants.LEFT); }
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            super.getTableCellRendererComponent(t, v, s, f, r, c);
            jenis = String.valueOf(mRiwayat.getValueAt(t.convertRowIndexToModel(r), 2));
            return this;
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setColor(TEKS);
            g2.setFont(F_TEBAL);
            g2.drawString(getText(), 16, getHeight() / 2 - 2);
            g2.setColor(TEKS_PUDAR);
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            g2.drawString(jenis, 16, getHeight() / 2 + 13);
            g2.dispose();
        }
    }

    /** Kolom Waktu di riwayat: "12:10–14:10" (ditambah tanggal kalau bukan hari ini). */
    protected class RendererWaktu extends RendererTeks {
        RendererWaktu() { super(F_MONO, TEKS_PUDAR, SwingConstants.LEFT); }
        protected int baris;
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            baris = t.convertRowIndexToModel(r);
            return super.getTableCellRendererComponent(t, v, s, f, r, c);
        }
        @Override protected Object ubah(Object v) {
            LocalDateTime m = LocalDateTime.parse(v.toString(), FMT);
            LocalDateTime s = LocalDateTime.parse(mRiwayat.getValueAt(baris, 5).toString(), FMT);
            String tgl = m.toLocalDate().equals(LocalDate.now()) ? "" : m.format(DateTimeFormatter.ofPattern("dd/MM ")) ;
            if (m.equals(s)) return tgl + m.format(FMT_JAM);          // top-up: cuma satu waktu
            return tgl + m.format(FMT_JAM) + "–" + s.format(FMT_JAM);
        }
    }

    // =====================================================================
    //  KOMPONEN CUSTOM
    //  Semua class di bawah ini "turunan" (extends) komponen Swing, lalu paintComponent-nya
    //  di-override supaya bisa digambar sesuai desain: sudut bulat, warna lembut, dll.
    // =====================================================================

    /** Panel dengan sudut bulat dan garis tepi. */
    // Komponen visual dipisahkan ke KomponenUI.java.
    // =====================================================================
    //  UTILITAS
    // =====================================================================
    protected static DefaultTableModel buatModel(String... kolom) {
        return new DefaultTableModel(kolom, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    protected static String labelJenis(String jenis) {
        return Fasilitas.buat(0, "", "", jenis).getLabelJenis();
    }

    /** 186000 -> "Rp 186.000" */
    protected static String rupiah(int nilai) {
        return String.format("Rp %,d", nilai).replace(',', '.');
    }

    /** 130 menit -> "2j 10m", 45 -> "45m" (format ringkas seperti di desain). */
    protected static String durasiPendek(int menit) {
        if (menit <= 0) return "0m";
        if (menit < 60) return menit + "m";
        return (menit / 60) + "j " + String.format("%02d", menit % 60) + "m";
    }

    /** Total jam per hari di tabel rekap, contoh 1155 menit -> "19,3". */
    protected static String jam(int menit) {
        return String.format("%.1f", menit / 60.0).replace('.', ',');
    }

    /** Jam dibulatkan kalau pas, contoh 37440 menit -> "624", 1155 -> "19,3". */
    protected static String jamBulat(int menit) {
        return menit % 60 == 0 ? String.valueOf(menit / 60) : jam(menit);
    }

    /** "Operator Utama" -> "OU", "Salsa" -> "SA". */
    static String inisial(String nama) {
        if (nama == null || nama.trim().isEmpty()) return "?";
        String[] k = nama.replace("★", "").trim().split("\\s+");
        if (k.length >= 2) return ("" + k[0].charAt(0) + k[1].charAt(0)).toUpperCase();
        return k[0].substring(0, Math.min(2, k[0].length())).toUpperCase();
    }

    /** "VIP-02" -> "V2", "PC-01" -> "P1" (huruf pertama + karakter terakhir). */
    protected static String inisialUnit(String nama) {
        return ("" + nama.charAt(0) + nama.charAt(nama.length() - 1)).toUpperCase();
    }

    protected static String kapital(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    protected void info(String pesan) {
        JOptionPane.showMessageDialog(this, pesan);
    }

    protected void error(SQLException ex) {
        JOptionPane.showMessageDialog(this, "Kesalahan database:\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }
}

package operasi;

/**
 * Superclass abstrak untuk semua fasilitas yang bisa disewa.
 * Subclass: MeetingRoom, PCReguler, PCVip — masing-masing punya tarif per jam sendiri.
 */
public abstract class Fasilitas {
    private final int id;
    private final String nama;
    private final String status;

    protected Fasilitas(int id, String nama, String status) {
        this.id = id;
        this.nama = nama;
        this.status = status;
    }

    /** Kode jenis yang disimpan di kolom `jenis` database. */
    public abstract String getJenis();

    /** Nama jenis untuk ditampilkan di UI. */
    public abstract String getLabelJenis();

    /** Tarif per jam (Rp) — di-override tiap subclass (polymorphism). */
    public abstract int getTarifPerJam();

    /** Biaya dihitung per menit, dibulatkan ke atas. */
    public int hitungBiaya(int menit) {
        return (int) Math.ceil(menit * getTarifPerJam() / 60.0);
    }

    /** Versi lama: saldo dianggap saldo member Reguler. */
    public int menitSaldo(int menit) {
        return menitSaldo(menit, PCReguler.TARIF);
    }

    /**
     * Berapa menit saldo member yang terpotong kalau memakai unit ini selama "menit".
     * Rumus: menit x (tarif unit / tarif jenis member), dibulatkan ke atas.
     * - Member VIP main di PC VIP      -> 60 menit = 60 menit saldo (1:1).
     * - Member Reguler main di PC VIP  -> 60 menit = 96 menit saldo (8.000 / 5.000).
     * - Member VIP main di PC Reguler  -> 60 menit = 38 menit saldo (5.000 / 8.000).
     */
    public int menitSaldo(int menit, int tarifMember) {
        return (int) Math.ceil(menit * (double) getTarifPerJam() / tarifMember);
    }

    /** Factory: membuat objek subclass yang tepat dari data database. */
    public static Fasilitas buat(int id, String nama, String status, String jenis) {
        switch (jenis) {
            case MeetingRoom.JENIS: return new MeetingRoom(id, nama, status);
            case PCVip.JENIS:       return new PCVip(id, nama, status);
            default:                return new PCReguler(id, nama, status);
        }
    }

    /** Tarif berdasarkan kode jenis (tanpa perlu membuat objek dari DB). */
    public static int tarifUntuk(String jenis) {
        return buat(0, "", "", jenis).getTarifPerJam();
    }

    public int getId()        { return id; }
    public String getNama()   { return nama; }
    public String getStatus() { return status; }

    @Override
    public String toString() { return nama + " (" + getLabelJenis() + ")"; }   // dipakai oleh JComboBox
}

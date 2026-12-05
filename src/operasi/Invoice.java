package operasi;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Data invoice satu sesi yang sudah selesai. */
public class Invoice {
    private final int idSesi;
    private final String operator;
    private final String pelanggan;
    private final String namaMember;     // null jika bukan member
    private final String noHp;
    private final String unit;
    private final Fasilitas fasilitas;
    private final LocalDateTime mulai;
    private final LocalDateTime selesai;
    private final int durasiMenit;
    private final int biayaNormal;       // biaya tanpa potongan saldo
    private final int saldoTerpakai;     // saldo yang dipotong (Rp; data lama: menit)
    private final int sisaSaldo;         // sisa saldo setelah sesi (Rp; data lama: menit)
    private final int totalBayar;        // yang dibayar tunai
    private final boolean saldoRupiah;   // true = saldoTerpakai & sisaSaldo dalam rupiah
    private final String metodeBayar;    // TUNAI / QRIS / SALDO (null = data lama, dianggap tunai)

    /** Constructor lengkap dengan metode pembayaran. */
    public Invoice(int idSesi, String operator, String pelanggan, String namaMember, String noHp,
                   String unit, Fasilitas fasilitas, LocalDateTime mulai, LocalDateTime selesai,
                   int durasiMenit, int biayaNormal, int saldoTerpakai, int sisaSaldo, int totalBayar,
                   boolean saldoRupiah, String metodeBayar) {
        this.metodeBayar = metodeBayar;
        this.idSesi = idSesi;
        this.operator = operator;
        this.pelanggan = pelanggan;
        this.namaMember = namaMember;
        this.noHp = noHp;
        this.unit = unit;
        this.fasilitas = fasilitas;
        this.mulai = mulai;
        this.selesai = selesai;
        this.durasiMenit = durasiMenit;
        this.biayaNormal = biayaNormal;
        this.saldoTerpakai = saldoTerpakai;
        this.sisaSaldo = sisaSaldo;
        this.totalBayar = totalBayar;
        this.saldoRupiah = saldoRupiah;
    }

    /** Constructor tanpa metode pembayaran. */
    public Invoice(int idSesi, String operator, String pelanggan, String namaMember, String noHp,
                   String unit, Fasilitas fasilitas, LocalDateTime mulai, LocalDateTime selesai,
                   int durasiMenit, int biayaNormal, int saldoTerpakai, int sisaSaldo, int totalBayar,
                   boolean saldoRupiah) {
        this(idSesi, operator, pelanggan, namaMember, noHp, unit, fasilitas, mulai, selesai,
                durasiMenit, biayaNormal, saldoTerpakai, sisaSaldo, totalBayar, saldoRupiah, null);
    }

    /** Constructor lama: saldo dalam menit (invoice sebelum saldo diubah jadi uang). */
    public Invoice(int idSesi, String operator, String pelanggan, String namaMember, String noHp,
                   String unit, Fasilitas fasilitas, LocalDateTime mulai, LocalDateTime selesai,
                   int durasiMenit, int biayaNormal, int saldoTerpakai, int sisaSaldo, int totalBayar) {
        this(idSesi, operator, pelanggan, namaMember, noHp, unit, fasilitas, mulai, selesai,
                durasiMenit, biayaNormal, saldoTerpakai, sisaSaldo, totalBayar, false);
    }

    /** Contoh: INV-20261119-0042 */
    public String getNomor() {
        return "INV-" + selesai.format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-" + String.format("%04d", idSesi);
    }

    public boolean isMember()           { return namaMember != null; }
    /** Nilai rupiah dari saldo yang terpakai (potongan). */
    public int getPotongan()            { return biayaNormal - totalBayar; }

    public int getIdSesi()              { return idSesi; }
    public String getOperator()         { return operator; }
    public String getPelanggan()        { return pelanggan; }
    public String getNamaMember()       { return namaMember; }
    public String getNoHp()             { return noHp; }
    public String getUnit()             { return unit; }
    public Fasilitas getFasilitas()     { return fasilitas; }
    public LocalDateTime getMulai()     { return mulai; }
    public LocalDateTime getSelesai()   { return selesai; }
    public int getDurasiMenit()         { return durasiMenit; }
    public int getBiayaNormal()         { return biayaNormal; }
    public int getSaldoTerpakai()       { return saldoTerpakai; }
    public int getSisaSaldo()           { return sisaSaldo; }
    public int getTotalBayar()          { return totalBayar; }
    public boolean isSaldoRupiah()      { return saldoRupiah; }
    public String getMetodeBayar()      { return metodeBayar; }

    /** Teks metode untuk struk: member yang lunas pakai saldo -> "Saldo member", lainnya Tunai / QRIS. */
    public String getLabelMetode() {
        if (isMember() && totalBayar == 0) return Pembayaran.label(Pembayaran.SALDO);
        return Pembayaran.label(metodeBayar);
    }
}

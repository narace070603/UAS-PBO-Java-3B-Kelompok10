package operasi;

import java.time.LocalDateTime;

public class Sesi {
    private final int idSesi;
    private final String namaPc;
    private final String jenis;            // REGULER / VIP / MEETING
    private final String pelanggan;
    private final LocalDateTime mulai;
    private final LocalDateTime selesai;   // null jika masih berjalan
    private final Integer durasiMenit;     // null jika masih berjalan
    private final Integer totalBiaya;      // null jika masih berjalan
    private final Integer idMember;        // null jika bukan member
    private final Integer targetMenit;     // billing non-member dalam menit, null = waktu bebas
    private final String metodeBayar;      // TUNAI / QRIS / SALDO, null = belum dibayar (waktu bebas)

    public Sesi(int idSesi, String namaPc, String jenis, String pelanggan, LocalDateTime mulai,
                LocalDateTime selesai, Integer durasiMenit, Integer totalBiaya, Integer idMember,
                Integer targetMenit, String metodeBayar) {
        this.metodeBayar = metodeBayar;
        this.idMember = idMember;
        this.idSesi = idSesi;
        this.namaPc = namaPc;
        this.jenis = jenis;
        this.pelanggan = pelanggan;
        this.mulai = mulai;
        this.selesai = selesai;
        this.durasiMenit = durasiMenit;
        this.totalBiaya = totalBiaya;
        this.targetMenit = targetMenit;
    }

    /** Constructor tanpa metode bayar. */
    public Sesi(int idSesi, String namaPc, String jenis, String pelanggan, LocalDateTime mulai,
                LocalDateTime selesai, Integer durasiMenit, Integer totalBiaya, Integer idMember,
                Integer targetMenit) {
        this(idSesi, namaPc, jenis, pelanggan, mulai, selesai, durasiMenit, totalBiaya, idMember, targetMenit, null);
    }

    /** Constructor lama (tanpa billing). */
    public Sesi(int idSesi, String namaPc, String jenis, String pelanggan, LocalDateTime mulai,
                LocalDateTime selesai, Integer durasiMenit, Integer totalBiaya, Integer idMember) {
        this(idSesi, namaPc, jenis, pelanggan, mulai, selesai, durasiMenit, totalBiaya, idMember, null);
    }

    public int getIdSesi()              { return idSesi; }
    public String getNamaPc()           { return namaPc; }
    public String getJenis()            { return jenis; }
    public String getPelanggan()       { return pelanggan; }
    public LocalDateTime getMulai()     { return mulai; }
    public LocalDateTime getSelesai()   { return selesai; }
    public Integer getDurasiMenit()     { return durasiMenit; }
    public Integer getTotalBiaya()      { return totalBiaya; }
    public Integer getIdMember()        { return idMember; }
    public Integer getTargetMenit()     { return targetMenit; }
    public String getMetodeBayar()      { return metodeBayar; }
    public boolean isMember()           { return idMember != null; }
    public boolean adaBilling()         { return targetMenit != null && targetMenit > 0; }
}

package operasi;

/** Satu baris rekap: dikelompokkan per jenis unit atau per tanggal. */
public class Rekap {
    private final String kunci;       // jenis (REGULER/VIP/MEETING) atau tanggal
    private final int jumlahSesi;
    private final int totalMenit;
    private final int pendapatan;

    public Rekap(String kunci, int jumlahSesi, int totalMenit, int pendapatan) {
        this.kunci = kunci;
        this.jumlahSesi = jumlahSesi;
        this.totalMenit = totalMenit;
        this.pendapatan = pendapatan;
    }

    public String getKunci()    { return kunci; }
    public int getJumlahSesi()  { return jumlahSesi; }
    public int getTotalMenit()  { return totalMenit; }
    public int getPendapatan()  { return pendapatan; }
}

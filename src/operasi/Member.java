package operasi;

import java.time.LocalDateTime;

/**
 * Pelanggan terdaftar yang memiliki SALDO berupa UANG (Rupiah).
 *
 * Member hanya ada SATU jenis. Saldo bisa dipakai di unit mana saja:
 * - Top-up Rp 20.000 = saldo bertambah persis Rp 20.000.
 * - Saat member sedang sesi, saldo berkurang sesuai tarif unit yang dipakai.
 * - Kalau saldo habis, sesi otomatis berhenti.
 */
public class Member {
    private final int id;
    private final String nama;
    private final String noHp;
    private final int saldo;              // dalam rupiah
    private final LocalDateTime tglDaftar;

    public Member(int id, String nama, String noHp, int saldo, LocalDateTime tglDaftar) {
        this.id = id;
        this.nama = nama;
        this.noHp = noHp;
        this.saldo = saldo;
        this.tglDaftar = tglDaftar;
    }

    public int getId()                  { return id; }
    public String getNama()             { return nama; }
    public String getNoHp()             { return noHp; }
    public int getSaldo()               { return saldo; }
    public LocalDateTime getTglDaftar() { return tglDaftar; }

    /** Rupiah -> menit dengan tarif tertentu (dibulatkan ke bawah). */
    public static int menitDari(int rupiah, int tarifPerJam) {
        return rupiah <= 0 ? 0 : (int) ((long) rupiah * 60 / tarifPerJam);
    }

    /** Contoh: 135 menit -> "2 jam 15 menit". */
    public static String formatWaktu(int menit) {
        if (menit <= 0) return "0 menit";
        int jam = menit / 60, sisa = menit % 60;
        if (jam == 0) return sisa + " menit";
        return sisa == 0 ? jam + " jam" : jam + " jam " + sisa + " menit";
    }

    @Override
    public String toString() { return nama; }   // dipakai JComboBox
}

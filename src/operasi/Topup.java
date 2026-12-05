package operasi;

import java.time.LocalDateTime;

/**
 * Satu transaksi top-up saldo member (untuk ditampilkan di halaman Riwayat & Pendapatan).
 * Top-up ikut dihitung sebagai pendapatan karena uangnya diterima saat member mengisi saldo.
 */
public class Topup {
    private final int idTopup;
    private final String namaMember;
    private final int harga;               // nominal yang dibayar (rupiah) = saldo yang masuk
    private final LocalDateTime waktu;
    private final String metodeBayar;      // TUNAI / QRIS

    public Topup(int idTopup, String namaMember, int harga, LocalDateTime waktu, String metodeBayar) {
        this.idTopup = idTopup;
        this.namaMember = namaMember;
        this.harga = harga;
        this.waktu = waktu;
        this.metodeBayar = metodeBayar;
    }

    public int getIdTopup()             { return idTopup; }
    public String getNamaMember()       { return namaMember; }
    public int getHarga()               { return harga; }
    public LocalDateTime getWaktu()     { return waktu; }
    public String getMetodeBayar()      { return metodeBayar; }
}

package operasi;

/**
 * Metode pembayaran yang dicatat di tabel sesi & topup (kolom metode_bayar).
 * - TUNAI : uang cash di kasir.
 * - QRIS  : pelanggan scan kode QRIS kasir.
 * - SALDO : sesi member yang dibayar memakai saldo member (bukan pemasukan baru,
 *           karena uangnya sudah diterima waktu top-up).
 */
public final class Pembayaran {
    public static final String TUNAI = "TUNAI";
    public static final String QRIS  = "QRIS";
    public static final String SALDO = "SALDO";

    private Pembayaran() { }

    /** Kode -> teks untuk ditampilkan. Data lama (null) dianggap tunai. */
    public static String label(String metode) {
        if (QRIS.equals(metode))  return "QRIS";
        if (SALDO.equals(metode)) return "Saldo member";
        return "Tunai";
    }
}

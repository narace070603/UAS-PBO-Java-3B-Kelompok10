package operasi;

public class PCVip extends Fasilitas {
    public static final String JENIS = "VIP";
    public static final int TARIF = 8_000;

    public PCVip(int id, String nama, String status) { super(id, nama, status); }

    @Override public String getJenis()      { return JENIS; }
    @Override public String getLabelJenis() { return "PC VIP"; }
    @Override public int getTarifPerJam()   { return TARIF; }
}

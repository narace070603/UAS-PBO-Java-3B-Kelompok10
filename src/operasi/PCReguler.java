package operasi;

public class PCReguler extends Fasilitas {
    public static final String JENIS = "REGULER";
    public static final int TARIF = 5_000;

    public PCReguler(int id, String nama, String status) { super(id, nama, status); }

    @Override public String getJenis()      { return JENIS; }
    @Override public String getLabelJenis() { return "PC Reguler"; }
    @Override public int getTarifPerJam()   { return TARIF; }
}

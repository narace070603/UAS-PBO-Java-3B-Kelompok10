package operasi;

public class MeetingRoom extends Fasilitas {
    public static final String JENIS = "MEETING";
    public static final int TARIF = 25_000;

    public MeetingRoom(int id, String nama, String status) { super(id, nama, status); }

    @Override public String getJenis()      { return JENIS; }
    @Override public String getLabelJenis() { return "Meeting Room"; }
    @Override public int getTarifPerJam()   { return TARIF; }
}

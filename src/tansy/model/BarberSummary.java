package tansy.model;

/** Ringkasan kinerja satu barber pada suatu periode. */
public class BarberSummary {

    public int barberId;
    public String barberName;
    public int serviceCount;
    public long revenue;
    public long commission;
    public long unpaidCommission; // komisi yang belum masuk rekap gaji
}

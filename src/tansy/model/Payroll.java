package tansy.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Payroll {

    public int id;
    public int barberId;
    public String barberName;
    public LocalDate periodStart;
    public LocalDate periodEnd;
    public int serviceCount;
    public long revenue;
    public long commission;
    public String status; // PENDING atau PAID
    public LocalDateTime createdAt;
    public String createdByName;
    public LocalDateTime paidAt;
    public String paidByName;
    public String note;

    public boolean isPaid() {
        return "PAID".equals(status);
    }

    public String statusLabel() {
        return isPaid() ? "Sudah dibayar" : "Belum dibayar";
    }
}

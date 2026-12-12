package tansy.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Transaction {

    public int id;
    public String invoiceNo;
    public LocalDate date;
    public LocalDateTime time;
    public int cashierId;
    public String cashierName;
    public String customerName;
    public String paymentMethod; // CASH atau QRIS
    public long total;
    public Long cashReceived;
    public Long changeAmount;
    public String qrisProof; // path relatif terhadap folder aplikasi
    public String itemsSummary; // ringkasan untuk daftar riwayat
    public int itemCount;
    public List<TransactionItem> items = new ArrayList<>();

    public String methodLabel() {
        return "QRIS".equals(paymentMethod) ? "QRIS" : "Cash";
    }
}

package tansy.model;

import java.math.BigDecimal;

public class TransactionItem {

    public int id;
    public int transactionId;
    public int serviceId;
    public int barberId;
    public String barberName;
    public String serviceName;
    public String categoryName;
    public long price;
    public BigDecimal commissionPercent;
    public long commissionAmount;
    public Integer payrollId;
}

package tansy.dao;

import java.time.LocalDate;
import java.util.List;
import tansy.db.Db;
import tansy.model.BarberSummary;
import tansy.model.DaySummary;
import tansy.model.ServiceSummary;

/** Query laporan: omzet, pelayanan, dan komisi barber. */
public final class ReportDao {

    /** Total keseluruhan pada suatu periode. */
    public static class Totals {

        public int transactionCount;
        public int serviceCount;
        public long revenue;
        public long cash;
        public long qris;
        public long commission;
    }

    private ReportDao() {
    }

    public static Totals totals(LocalDate from, LocalDate to) {
        Totals t = new Totals();
        Db.one("SELECT COUNT(*), COALESCE(SUM(total),0), COALESCE(SUM(IF(payment_method='CASH',total,0)),0), "
                + "COALESCE(SUM(IF(payment_method='QRIS',total,0)),0) FROM transactions WHERE trx_date BETWEEN ? AND ?", rs -> {
                    t.transactionCount = rs.getInt(1);
                    t.revenue = rs.getLong(2);
                    t.cash = rs.getLong(3);
                    t.qris = rs.getLong(4);
                    return t;
                }, from, to);
        Db.one("SELECT COUNT(*), COALESCE(SUM(i.commission_amount),0) FROM transaction_items i "
                + "JOIN transactions x ON x.id = i.transaction_id WHERE x.trx_date BETWEEN ? AND ?", rs -> {
                    t.serviceCount = rs.getInt(1);
                    t.commission = rs.getLong(2);
                    return t;
                }, from, to);
        return t;
    }

    public static List<DaySummary> byDay(LocalDate from, LocalDate to) {
        return Db.list("SELECT t.trx_date, COUNT(*) AS n, COALESCE(SUM(t.total),0) AS rev, "
                + "COALESCE(SUM(IF(t.payment_method='CASH',t.total,0)),0) AS cash, "
                + "COALESCE(SUM(IF(t.payment_method='QRIS',t.total,0)),0) AS qris, "
                + "COALESCE(SUM((SELECT COUNT(*) FROM transaction_items i WHERE i.transaction_id = t.id)),0) AS svc "
                + "FROM transactions t WHERE t.trx_date BETWEEN ? AND ? GROUP BY t.trx_date ORDER BY t.trx_date", rs -> {
                    DaySummary d = new DaySummary();
                    d.date = rs.getDate("trx_date").toLocalDate();
                    d.transactionCount = rs.getInt("n");
                    d.revenue = rs.getLong("rev");
                    d.cash = rs.getLong("cash");
                    d.qris = rs.getLong("qris");
                    d.serviceCount = rs.getInt("svc");
                    return d;
                }, from, to);
    }

    /** Ringkasan per barber. Barber nonaktif tanpa aktivitas pada periode tidak ditampilkan. */
    public static List<BarberSummary> byBarber(LocalDate from, LocalDate to) {
        List<BarberSummary> all = Db.list("SELECT b.id, b.name, b.active, COUNT(t.id) AS n, "
                + "COALESCE(SUM(CASE WHEN t.id IS NOT NULL THEN i.price END),0) AS rev, "
                + "COALESCE(SUM(CASE WHEN t.id IS NOT NULL THEN i.commission_amount END),0) AS com, "
                + "COALESCE(SUM(CASE WHEN t.id IS NOT NULL AND i.payroll_id IS NULL THEN i.commission_amount END),0) AS unpaid "
                + "FROM barbers b LEFT JOIN transaction_items i ON i.barber_id = b.id "
                + "LEFT JOIN transactions t ON t.id = i.transaction_id AND t.trx_date BETWEEN ? AND ? "
                + "GROUP BY b.id, b.name, b.active ORDER BY b.name", rs -> {
                    BarberSummary s = new BarberSummary();
                    s.barberId = rs.getInt("id");
                    s.barberName = rs.getString("name");
                    s.serviceCount = rs.getInt("n");
                    s.revenue = rs.getLong("rev");
                    s.commission = rs.getLong("com");
                    s.unpaidCommission = rs.getLong("unpaid");
                    return rs.getInt("active") == 1 || s.serviceCount > 0 ? s : null;
                }, from, to);
        all.removeIf(java.util.Objects::isNull);
        return all;
    }

    public static List<ServiceSummary> byService(LocalDate from, LocalDate to) {
        return Db.list("SELECT i.service_name, i.category_name, COUNT(*) AS n, SUM(i.price) AS rev "
                + "FROM transaction_items i JOIN transactions t ON t.id = i.transaction_id "
                + "WHERE t.trx_date BETWEEN ? AND ? GROUP BY i.service_name, i.category_name "
                + "ORDER BY rev DESC, n DESC", rs -> {
                    ServiceSummary s = new ServiceSummary();
                    s.name = rs.getString("service_name");
                    s.category = rs.getString("category_name");
                    s.count = rs.getInt("n");
                    s.revenue = rs.getLong("rev");
                    return s;
                }, from, to);
    }

    /** Total komisi yang belum masuk rekap penggajian (seluruh waktu). */
    public static long unpaidCommissionTotal() {
        return Db.scalar("SELECT COALESCE(SUM(commission_amount),0) FROM transaction_items WHERE payroll_id IS NULL");
    }

    /** Rincian layanan seorang barber pada periode: tanggal, no. struk, layanan, harga, persen, komisi, status rekap. */
    public static List<Object[]> barberItems(int barberId, LocalDate from, LocalDate to) {
        return Db.list("SELECT t.trx_time, t.invoice_no, i.service_name, i.price, i.commission_percent, i.commission_amount, "
                + "i.payroll_id, p.status FROM transaction_items i JOIN transactions t ON t.id = i.transaction_id "
                + "LEFT JOIN payrolls p ON p.id = i.payroll_id "
                + "WHERE i.barber_id=? AND t.trx_date BETWEEN ? AND ? ORDER BY t.trx_time DESC, i.id DESC", rs -> {
                    String status = rs.getString("status");
                    String label = status == null ? "Belum direkap" : "PAID".equals(status) ? "Sudah dibayar" : "Direkap (belum dibayar)";
                    return new Object[]{rs.getTimestamp(1).toLocalDateTime(), rs.getString(2), rs.getString(3),
                        rs.getLong(4), rs.getBigDecimal(5), rs.getLong(6), label};
                }, barberId, from, to);
    }
}

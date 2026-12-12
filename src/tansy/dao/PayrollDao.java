package tansy.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import tansy.db.DataException;
import tansy.db.Db;
import tansy.model.BarberSummary;
import tansy.model.Payroll;

/**
 * Rekap penggajian barber. Satu rekap mengambil semua layanan seorang barber pada periode tertentu yang
 * belum pernah direkap (payroll_id masih kosong), sehingga satu layanan tidak mungkin terbayar dua kali.
 */
public final class PayrollDao {

    private static final String SELECT = "SELECT p.id, p.barber_id, b.name AS barber_name, p.period_start, p.period_end, "
            + "p.service_count, p.revenue, p.commission, p.status, p.created_at, cu.full_name AS created_name, "
            + "p.paid_at, pu.full_name AS paid_name, p.note "
            + "FROM payrolls p JOIN barbers b ON b.id = p.barber_id JOIN users cu ON cu.id = p.created_by "
            + "LEFT JOIN users pu ON pu.id = p.paid_by ";

    private PayrollDao() {
    }

    private static Payroll map(ResultSet rs) throws SQLException {
        Payroll p = new Payroll();
        p.id = rs.getInt("id");
        p.barberId = rs.getInt("barber_id");
        p.barberName = rs.getString("barber_name");
        p.periodStart = rs.getDate("period_start").toLocalDate();
        p.periodEnd = rs.getDate("period_end").toLocalDate();
        p.serviceCount = rs.getInt("service_count");
        p.revenue = rs.getLong("revenue");
        p.commission = rs.getLong("commission");
        p.status = rs.getString("status");
        p.createdAt = rs.getTimestamp("created_at").toLocalDateTime();
        p.createdByName = rs.getString("created_name");
        java.sql.Timestamp pa = rs.getTimestamp("paid_at");
        p.paidAt = pa == null ? null : pa.toLocalDateTime();
        p.paidByName = rs.getString("paid_name");
        p.note = rs.getString("note");
        return p;
    }

    /** Layanan yang belum direkap untuk satu barber pada periode (pratinjau sebelum membuat rekap). */
    public static BarberSummary preview(int barberId, LocalDate from, LocalDate to) {
        BarberSummary s = new BarberSummary();
        s.barberId = barberId;
        Db.one("SELECT COUNT(*), COALESCE(SUM(i.price),0), COALESCE(SUM(i.commission_amount),0) "
                + "FROM transaction_items i JOIN transactions t ON t.id = i.transaction_id "
                + "WHERE i.barber_id=? AND i.payroll_id IS NULL AND t.trx_date BETWEEN ? AND ?", rs -> {
                    s.serviceCount = rs.getInt(1);
                    s.revenue = rs.getLong(2);
                    s.commission = rs.getLong(3);
                    s.unpaidCommission = s.commission;
                    return s;
                }, barberId, from, to);
        return s;
    }

    public static int create(int barberId, LocalDate from, LocalDate to, String note, int creatorId) {
        if (from == null || to == null || to.isBefore(from)) {
            throw new DataException("Periode tidak valid: tanggal akhir tidak boleh sebelum tanggal awal.");
        }
        try (Connection c = Db.get()) {
            c.setAutoCommit(false);
            try {
                int count = 0;
                long revenue = 0;
                long commission = 0;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT COUNT(*), COALESCE(SUM(i.price),0), COALESCE(SUM(i.commission_amount),0) "
                        + "FROM transaction_items i JOIN transactions t ON t.id = i.transaction_id "
                        + "WHERE i.barber_id=? AND i.payroll_id IS NULL AND t.trx_date BETWEEN ? AND ? FOR UPDATE")) {
                    Db.bind(ps, barberId, from, to);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        count = rs.getInt(1);
                        revenue = rs.getLong(2);
                        commission = rs.getLong(3);
                    }
                }
                if (count == 0) {
                    throw new DataException("Tidak ada layanan yang belum direkap untuk barber dan periode ini.");
                }
                int id;
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO payrolls (barber_id, period_start, period_end, service_count, revenue, commission, "
                        + "created_at, created_by, note) VALUES (?,?,?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
                    String n = note == null || note.trim().isEmpty() ? null : note.trim();
                    Db.bind(ps, barberId, from, to, count, revenue, commission, LocalDateTime.now().withNano(0), creatorId, n);
                    ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        rs.next();
                        id = rs.getInt(1);
                    }
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE transaction_items i JOIN transactions t ON t.id = i.transaction_id SET i.payroll_id=? "
                        + "WHERE i.barber_id=? AND i.payroll_id IS NULL AND t.trx_date BETWEEN ? AND ?")) {
                    Db.bind(ps, id, barberId, from, to);
                    ps.executeUpdate();
                }
                c.commit();
                return id;
            } catch (SQLException | RuntimeException e) {
                try {
                    c.rollback();
                } catch (SQLException ignored) {
                    // abaikan
                }
                throw e;
            }
        } catch (SQLException e) {
            throw new DataException("Gagal membuat rekap gaji: " + Db.describe(e), e);
        }
    }

    public static List<Payroll> list(Integer barberId, String status) {
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (barberId != null) {
            sql.append("AND p.barber_id=? ");
            params.add(barberId);
        }
        if (status != null) {
            sql.append("AND p.status=? ");
            params.add(status);
        }
        sql.append("ORDER BY p.created_at DESC, p.id DESC");
        return Db.list(sql.toString(), PayrollDao::map, params.toArray());
    }

    public static Payroll get(int id) {
        return Db.one(SELECT + "WHERE p.id=?", PayrollDao::map, id);
    }

    public static void markPaid(int id, int userId) {
        int n = Db.exec("UPDATE payrolls SET status='PAID', paid_at=?, paid_by=? WHERE id=? AND status='PENDING'",
                LocalDateTime.now().withNano(0), userId, id);
        if (n == 0) {
            throw new DataException("Rekap ini sudah berstatus dibayar atau tidak ditemukan.");
        }
    }

    /** Menghapus rekap yang belum dibayar; layanan di dalamnya kembali menjadi "belum direkap". */
    public static void delete(int id) {
        Payroll p = get(id);
        if (p == null) {
            throw new DataException("Rekap tidak ditemukan.");
        }
        if (p.isPaid()) {
            throw new DataException("Rekap yang sudah dibayar tidak dapat dihapus.");
        }
        try (Connection c = Db.get()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement("UPDATE transaction_items SET payroll_id=NULL WHERE payroll_id=?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM payrolls WHERE id=? AND status='PENDING'")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataException("Gagal menghapus rekap: " + Db.describe(e), e);
        }
    }

    /** Rincian layanan dalam satu rekap: tanggal, no. struk, layanan, harga, persen, komisi. */
    public static List<Object[]> detail(int payrollId) {
        return Db.list("SELECT t.trx_date, t.invoice_no, i.service_name, i.price, i.commission_percent, i.commission_amount "
                + "FROM transaction_items i JOIN transactions t ON t.id = i.transaction_id "
                + "WHERE i.payroll_id=? ORDER BY t.trx_time, i.id", rs -> new Object[]{
                    rs.getDate(1).toLocalDate(), rs.getString(2), rs.getString(3), rs.getLong(4),
                    rs.getBigDecimal(5), rs.getLong(6)}, payrollId);
    }
}

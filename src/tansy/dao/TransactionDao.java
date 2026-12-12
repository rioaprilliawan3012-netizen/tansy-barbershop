package tansy.dao;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import tansy.db.DataException;
import tansy.db.Db;
import tansy.model.CartItem;
import tansy.model.Transaction;
import tansy.model.TransactionItem;
import tansy.util.ProofStore;

public final class TransactionDao {

    private static final String SELECT = "SELECT t.id, t.invoice_no, t.trx_date, t.trx_time, t.cashier_id, u.full_name AS cashier_name, "
            + "t.customer_name, t.payment_method, t.total, t.cash_received, t.change_amount, t.qris_proof, "
            + "(SELECT COUNT(*) FROM transaction_items i WHERE i.transaction_id = t.id) AS item_count, "
            + "(SELECT GROUP_CONCAT(CONCAT(i.service_name, ' (', b.name, ')') ORDER BY i.id SEPARATOR ', ') "
            + "   FROM transaction_items i JOIN barbers b ON b.id = i.barber_id WHERE i.transaction_id = t.id) AS items_summary "
            + "FROM transactions t JOIN users u ON u.id = t.cashier_id ";

    private TransactionDao() {
    }

    private static Transaction map(ResultSet rs) throws SQLException {
        Transaction t = new Transaction();
        t.id = rs.getInt("id");
        t.invoiceNo = rs.getString("invoice_no");
        t.date = rs.getDate("trx_date").toLocalDate();
        t.time = rs.getTimestamp("trx_time").toLocalDateTime();
        t.cashierId = rs.getInt("cashier_id");
        t.cashierName = rs.getString("cashier_name");
        t.customerName = rs.getString("customer_name");
        t.paymentMethod = rs.getString("payment_method");
        t.total = rs.getLong("total");
        long cr = rs.getLong("cash_received");
        t.cashReceived = rs.wasNull() ? null : cr;
        long ch = rs.getLong("change_amount");
        t.changeAmount = rs.wasNull() ? null : ch;
        t.qrisProof = rs.getString("qris_proof");
        t.itemCount = rs.getInt("item_count");
        t.itemsSummary = rs.getString("items_summary");
        return t;
    }

    // ------------------------------------------------------------------ simpan transaksi

    /**
     * Menyimpan satu transaksi lengkap (header + semua layanan) secara atomik.
     * Harga dan komisi dihitung ulang dari database, bukan dari data di layar.
     *
     * @param cashReceived uang diterima (wajib untuk CASH)
     * @param proof gambar bukti QRIS (wajib untuk QRIS)
     */
    public static Transaction save(int cashierId, String customerName, String method, List<CartItem> cart,
            Long cashReceived, File proof) {
        if (cart == null || cart.isEmpty()) {
            throw new DataException("Pilih minimal satu layanan sebelum menyimpan transaksi.");
        }
        if (!"CASH".equals(method) && !"QRIS".equals(method)) {
            throw new DataException("Metode pembayaran harus Cash atau QRIS.");
        }
        if ("QRIS".equals(method) && (proof == null || !proof.isFile())) {
            throw new DataException("Bukti pembayaran QRIS (tangkapan layar) wajib dilampirkan.");
        }
        if (customerName != null && customerName.trim().length() > 80) {
            throw new DataException("Nama pelanggan maksimal 80 karakter.");
        }
        BigDecimal percent = SettingsDao.commissionPercent();
        final int maxAttempts = 10;
        for (int attempt = 0; attempt < maxAttempts; attempt++) {
            try {
                int id = doSave(cashierId, customerName, method, cart, cashReceived, proof, percent);
                return get(id);
            } catch (SQLException e) {
                if (isRetryable(e) && attempt < maxAttempts - 1) {
                    // nomor urut harian bentrok / deadlock dengan transaksi lain: tunggu sebentar lalu coba lagi
                    try {
                        Thread.sleep(15 + (long) (Math.random() * 60));
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new DataException("Penyimpanan transaksi dibatalkan.", ie);
                    }
                    continue;
                }
                throw new DataException("Gagal menyimpan transaksi: " + Db.describe(e), e);
            } catch (IOException e) {
                throw new DataException("Gagal menyimpan bukti pembayaran: " + e.getMessage(), e);
            }
        }
        throw new DataException("Gagal menyimpan transaksi. Silakan coba lagi.");
    }

    private static boolean isRetryable(SQLException e) {
        return Db.isDuplicate(e) || "40001".equals(e.getSQLState()) || e.getErrorCode() == 1213 || e.getErrorCode() == 1205;
    }

    private static int doSave(int cashierId, String customerName, String method, List<CartItem> cart, Long cashReceived,
            File proof, BigDecimal percent) throws SQLException, IOException {
        try (Connection c = Db.get()) {
            c.setAutoCommit(false);
            String storedProof = null;
            try {
                LocalDateTime now = LocalDateTime.now().withNano(0);
                LocalDate today = now.toLocalDate();

                int seq;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT COALESCE(MAX(daily_seq),0)+1 FROM transactions WHERE trx_date=? FOR UPDATE")) {
                    ps.setDate(1, java.sql.Date.valueOf(today));
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        seq = rs.getInt(1);
                    }
                }
                String invoice = "TNS-" + today.format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + String.format("%03d", seq);

                // baca ulang harga dari database
                List<TransactionItem> items = new ArrayList<>();
                long total = 0;
                for (CartItem ci : cart) {
                    TransactionItem it = new TransactionItem();
                    try (PreparedStatement ps = c.prepareStatement(
                            "SELECT s.name, s.price, cat.name FROM services s JOIN service_categories cat ON cat.id = s.category_id "
                            + "WHERE s.id=? AND s.active=1")) {
                        ps.setInt(1, ci.service.id);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                throw new DataException("Layanan \"" + ci.service.name + "\" sudah tidak tersedia. Hapus dari daftar lalu coba lagi.");
                            }
                            it.serviceName = rs.getString(1);
                            it.price = rs.getLong(2);
                            it.categoryName = rs.getString(3);
                        }
                    }
                    try (PreparedStatement ps = c.prepareStatement("SELECT name FROM barbers WHERE id=? AND active=1")) {
                        ps.setInt(1, ci.barber.id);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                throw new DataException("Barber \"" + ci.barber.name + "\" sudah tidak aktif. Pilih barber lain.");
                            }
                        }
                    }
                    it.serviceId = ci.service.id;
                    it.barberId = ci.barber.id;
                    it.commissionPercent = percent;
                    it.commissionAmount = percent.multiply(BigDecimal.valueOf(it.price))
                            .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP).longValueExact();
                    total += it.price;
                    items.add(it);
                }

                Long received = null;
                Long change = null;
                if ("CASH".equals(method)) {
                    if (cashReceived == null || cashReceived < total) {
                        throw new DataException("Uang yang diterima kurang dari total pembayaran.");
                    }
                    received = cashReceived;
                    change = cashReceived - total;
                } else {
                    storedProof = ProofStore.store(proof, invoice);
                }

                int trxId;
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO transactions (invoice_no, trx_date, daily_seq, trx_time, cashier_id, customer_name, "
                        + "payment_method, total, cash_received, change_amount, qris_proof) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    String cust = customerName == null || customerName.trim().isEmpty() ? null : customerName.trim();
                    Db.bind(ps, invoice, today, seq, now, cashierId, cust, method, total, received, change, storedProof);
                    ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        rs.next();
                        trxId = rs.getInt(1);
                    }
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO transaction_items (transaction_id, service_id, barber_id, service_name, category_name, "
                        + "price, commission_percent, commission_amount) VALUES (?,?,?,?,?,?,?,?)")) {
                    for (TransactionItem it : items) {
                        Db.bind(ps, trxId, it.serviceId, it.barberId, it.serviceName, it.categoryName, it.price,
                                it.commissionPercent, it.commissionAmount);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                c.commit();
                return trxId;
            } catch (SQLException | IOException | RuntimeException e) {
                try {
                    c.rollback();
                } catch (SQLException ignored) {
                    // abaikan
                }
                if (storedProof != null) {
                    ProofStore.deleteQuietly(storedProof);
                }
                throw e;
            }
        }
    }

    // ------------------------------------------------------------------ baca

    public static Transaction get(int id) {
        Transaction t = Db.one(SELECT + "WHERE t.id=?", TransactionDao::map, id);
        if (t != null) {
            t.items = items(id);
        }
        return t;
    }

    public static List<TransactionItem> items(int transactionId) {
        return Db.list("SELECT i.id, i.transaction_id, i.service_id, i.barber_id, b.name AS barber_name, i.service_name, "
                + "i.category_name, i.price, i.commission_percent, i.commission_amount, i.payroll_id "
                + "FROM transaction_items i JOIN barbers b ON b.id = i.barber_id WHERE i.transaction_id=? ORDER BY i.id",
                rs -> {
                    TransactionItem it = new TransactionItem();
                    it.id = rs.getInt("id");
                    it.transactionId = rs.getInt("transaction_id");
                    it.serviceId = rs.getInt("service_id");
                    it.barberId = rs.getInt("barber_id");
                    it.barberName = rs.getString("barber_name");
                    it.serviceName = rs.getString("service_name");
                    it.categoryName = rs.getString("category_name");
                    it.price = rs.getLong("price");
                    it.commissionPercent = rs.getBigDecimal("commission_percent");
                    it.commissionAmount = rs.getLong("commission_amount");
                    int p = rs.getInt("payroll_id");
                    it.payrollId = rs.wasNull() ? null : p;
                    return it;
                }, transactionId);
    }

    /**
     * Riwayat transaksi dengan filter. method / barberId / keyword boleh null.
     */
    public static List<Transaction> search(LocalDate from, LocalDate to, String method, Integer barberId, String keyword) {
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE t.trx_date BETWEEN ? AND ? ");
        List<Object> params = new ArrayList<>();
        params.add(from);
        params.add(to);
        if (method != null) {
            sql.append("AND t.payment_method=? ");
            params.add(method);
        }
        if (barberId != null) {
            sql.append("AND EXISTS (SELECT 1 FROM transaction_items x WHERE x.transaction_id=t.id AND x.barber_id=?) ");
            params.add(barberId);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append("AND (t.invoice_no LIKE ? OR t.customer_name LIKE ?) ");
            String like = "%" + keyword.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            params.add(like);
            params.add(like);
        }
        sql.append("ORDER BY t.trx_time DESC, t.id DESC");
        return Db.list(sql.toString(), TransactionDao::map, params.toArray());
    }

    // ------------------------------------------------------------------ batalkan (khusus owner)

    /** True bila ada layanan pada transaksi ini yang sudah masuk rekap penggajian. */
    public static boolean isInPayroll(int transactionId) {
        return Db.scalar("SELECT COUNT(*) FROM transaction_items WHERE transaction_id=? AND payroll_id IS NOT NULL",
                transactionId) > 0;
    }

    /** Membatalkan (menghapus) transaksi yang salah input. Ditolak bila komisinya sudah masuk rekap gaji. */
    public static void delete(int transactionId) {
        Transaction t = get(transactionId);
        if (t == null) {
            throw new DataException("Transaksi tidak ditemukan.");
        }
        if (isInPayroll(transactionId)) {
            throw new DataException("Transaksi ini sudah masuk rekap penggajian dan tidak dapat dibatalkan. "
                    + "Hapus dulu rekap gaji yang belum dibayar jika memang perlu.");
        }
        Db.exec("DELETE FROM transactions WHERE id=?", transactionId);
        if (t.qrisProof != null) {
            ProofStore.deleteQuietly(t.qrisProof);
        }
    }
}

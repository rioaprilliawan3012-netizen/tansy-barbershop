package tansy.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Akses database: koneksi dan helper query sederhana. */
public final class Db {

    /** Memetakan satu baris ResultSet menjadi objek. */
    public interface RowMapper<T> {

        T map(ResultSet rs) throws SQLException;
    }

    private static DbConfig config = DbConfig.load();

    private Db() {
    }

    public static synchronized DbConfig config() {
        return config;
    }

    public static synchronized void setConfig(DbConfig c) {
        config = c;
    }

    public static Connection get() throws SQLException {
        DbConfig c = config();
        return DriverManager.getConnection(c.url(true), c.user, c.password);
    }

    /** Koneksi ke server tanpa memilih database (untuk membuat database). */
    public static Connection getServer(DbConfig c) throws SQLException {
        return DriverManager.getConnection(c.url(false), c.user, c.password);
    }

    /** Mencoba koneksi ke database; mengembalikan null bila berhasil atau pesan kesalahan. */
    public static String test(DbConfig c) {
        try (Connection con = DriverManager.getConnection(c.url(true), c.user, c.password)) {
            try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM users");
                    ResultSet rs = ps.executeQuery()) {
                rs.next();
            }
            return null;
        } catch (SQLException e) {
            return describe(e);
        }
    }

    public static String describe(SQLException e) {
        String m = e.getMessage() == null ? e.toString() : e.getMessage();
        int nl = m.indexOf('\n');
        if (nl > 0) {
            m = m.substring(0, nl);
        }
        String low = m.toLowerCase();
        String hint = null;
        if (low.contains("access denied")) {
            hint = "Username atau password database salah.";
        } else if (low.contains("unknown database")) {
            hint = "Database belum dibuat. Gunakan tombol \"Buat Database Baru\".";
        } else if (low.contains("connection refused") || low.contains("communications link failure")
                || low.contains("could not connect to address") && !low.contains("access denied")) {
            hint = "Server database tidak ditemukan atau belum dijalankan (periksa host, port, dan pastikan MySQL/MariaDB aktif).";
        } else if (low.contains("no suitable driver")) {
            hint = "Driver JDBC tidak ditemukan. Pastikan folder lib berisi mariadb-java-client.";
        } else if (low.contains("table") && low.contains("doesn't exist")) {
            hint = "Struktur tabel belum ada. Gunakan tombol \"Buat Database Baru\".";
        }
        return hint == null ? m : hint + "\n(" + m + ")";
    }

    // ------------------------------------------------------------------ helper query

    public static void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object p = params[i];
            if (p instanceof LocalDate) {
                ps.setDate(i + 1, java.sql.Date.valueOf((LocalDate) p));
            } else if (p instanceof LocalDateTime) {
                ps.setTimestamp(i + 1, Timestamp.valueOf((LocalDateTime) p));
            } else if (p instanceof Boolean) {
                ps.setInt(i + 1, ((Boolean) p) ? 1 : 0);
            } else {
                ps.setObject(i + 1, p);
            }
        }
    }

    public static <T> List<T> list(String sql, RowMapper<T> mapper, Object... params) {
        try (Connection c = get(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(mapper.map(rs));
                }
                return out;
            }
        } catch (SQLException e) {
            throw new DataException("Gagal membaca data: " + describe(e), e);
        }
    }

    /** Baris pertama atau null. */
    public static <T> T one(String sql, RowMapper<T> mapper, Object... params) {
        List<T> l = list(sql, mapper, params);
        return l.isEmpty() ? null : l.get(0);
    }

    public static int exec(String sql, Object... params) {
        try (Connection c = get(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataException("Gagal menyimpan data: " + describe(e), e);
        }
    }

    /** Insert dan kembalikan id hasil auto-increment. */
    public static int insert(String sql, Object... params) {
        try (Connection c = get(); PreparedStatement ps = c.prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, params);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DataException("Gagal menyimpan data: " + describe(e), e);
        }
    }

    public static long scalar(String sql, Object... params) {
        Long v = one(sql, rs -> {
            long x = rs.getLong(1);
            return rs.wasNull() ? 0L : x;
        }, params);
        return v == null ? 0L : v;
    }

    /** True bila pelanggaran constraint (duplikat / masih direferensikan). */
    public static boolean isConstraint(Throwable t) {
        while (t != null) {
            if (t instanceof SQLException) {
                String state = ((SQLException) t).getSQLState();
                if (state != null && state.startsWith("23")) {
                    return true;
                }
            }
            t = t.getCause();
        }
        return false;
    }

    public static boolean isDuplicate(Throwable t) {
        while (t != null) {
            if (t instanceof SQLException && ((SQLException) t).getErrorCode() == 1062) {
                return true;
            }
            t = t.getCause();
        }
        return false;
    }
}

package tansy.dao;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import tansy.db.DataException;
import tansy.db.Db;
import tansy.model.Barber;

public final class BarberDao {

    private BarberDao() {
    }

    private static Barber map(ResultSet rs) throws SQLException {
        Barber b = new Barber();
        b.id = rs.getInt("id");
        b.name = rs.getString("name");
        b.phone = rs.getString("phone");
        b.active = rs.getInt("active") == 1;
        return b;
    }

    public static List<Barber> listAll() {
        return Db.list("SELECT id, name, phone, active FROM barbers ORDER BY active DESC, name", BarberDao::map);
    }

    public static List<Barber> listActive() {
        return Db.list("SELECT id, name, phone, active FROM barbers WHERE active=1 ORDER BY name", BarberDao::map);
    }

    public static Barber get(int id) {
        return Db.one("SELECT id, name, phone, active FROM barbers WHERE id=?", BarberDao::map, id);
    }

    private static String checkName(String name) {
        name = name == null ? "" : name.trim();
        if (name.isEmpty()) {
            throw new DataException("Nama barber wajib diisi.");
        }
        if (name.length() > 80) {
            throw new DataException("Nama barber maksimal 80 karakter.");
        }
        return name;
    }

    public static void add(String name, String phone) {
        name = checkName(name);
        try {
            Db.insert("INSERT INTO barbers (name, phone) VALUES (?, ?)", name, blankToNull(phone));
        } catch (DataException e) {
            if (Db.isDuplicate(e)) {
                throw new DataException("Barber dengan nama \"" + name + "\" sudah ada.");
            }
            throw e;
        }
    }

    public static void update(int id, String name, String phone) {
        name = checkName(name);
        try {
            Db.exec("UPDATE barbers SET name=?, phone=? WHERE id=?", name, blankToNull(phone), id);
        } catch (DataException e) {
            if (Db.isDuplicate(e)) {
                throw new DataException("Barber dengan nama \"" + name + "\" sudah ada.");
            }
            throw e;
        }
    }

    public static void setActive(int id, boolean active) {
        Db.exec("UPDATE barbers SET active=? WHERE id=?", active, id);
    }

    /** Barber hanya dapat dihapus bila belum punya transaksi/penggajian/akun; selain itu nonaktifkan saja. */
    public static boolean hasHistory(int id) {
        return Db.scalar("SELECT (SELECT COUNT(*) FROM transaction_items WHERE barber_id=?)"
                + " + (SELECT COUNT(*) FROM payrolls WHERE barber_id=?)"
                + " + (SELECT COUNT(*) FROM users WHERE barber_id=?)", id, id, id) > 0;
    }

    public static void delete(int id) {
        if (hasHistory(id)) {
            throw new DataException("Barber ini sudah memiliki riwayat transaksi/akun, sehingga tidak dapat dihapus. "
                    + "Nonaktifkan saja agar tidak muncul di kasir.");
        }
        Db.exec("DELETE FROM barbers WHERE id=?", id);
    }

    private static String blankToNull(String s) {
        return s == null || s.trim().isEmpty() ? null : s.trim();
    }
}

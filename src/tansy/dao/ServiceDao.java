package tansy.dao;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import tansy.db.DataException;
import tansy.db.Db;
import tansy.model.Category;
import tansy.model.Service;

public final class ServiceDao {

    private static final String SELECT = "SELECT s.id, s.category_id, c.name AS category_name, s.name, s.price, s.active "
            + "FROM services s JOIN service_categories c ON c.id = s.category_id ";

    private ServiceDao() {
    }

    private static Service map(ResultSet rs) throws SQLException {
        Service s = new Service();
        s.id = rs.getInt("id");
        s.categoryId = rs.getInt("category_id");
        s.categoryName = rs.getString("category_name");
        s.name = rs.getString("name");
        s.price = rs.getLong("price");
        s.active = rs.getInt("active") == 1;
        return s;
    }

    public static List<Category> categories() {
        return Db.list("SELECT id, name, sort_order FROM service_categories ORDER BY sort_order, name", rs -> {
            Category c = new Category();
            c.id = rs.getInt(1);
            c.name = rs.getString(2);
            c.sortOrder = rs.getInt(3);
            return c;
        });
    }

    public static List<Service> listAll() {
        return Db.list(SELECT + "ORDER BY s.active DESC, c.sort_order, s.id", ServiceDao::map);
    }

    public static List<Service> listActive() {
        return Db.list(SELECT + "WHERE s.active=1 ORDER BY c.sort_order, s.id", ServiceDao::map);
    }

    private static void validate(String name, long price) {
        if (name == null || name.trim().isEmpty()) {
            throw new DataException("Nama layanan wajib diisi.");
        }
        if (name.trim().length() > 80) {
            throw new DataException("Nama layanan maksimal 80 karakter.");
        }
        if (price <= 0) {
            throw new DataException("Harga layanan harus lebih dari 0.");
        }
    }

    public static void add(int categoryId, String name, long price) {
        validate(name, price);
        try {
            Db.insert("INSERT INTO services (category_id, name, price) VALUES (?,?,?)", categoryId, name.trim(), price);
        } catch (DataException e) {
            if (Db.isDuplicate(e)) {
                throw new DataException("Layanan \"" + name.trim() + "\" sudah ada.");
            }
            throw e;
        }
    }

    /** Mengubah harga tidak memengaruhi transaksi lama (harga disalin ke detail transaksi). */
    public static void update(int id, int categoryId, String name, long price) {
        validate(name, price);
        try {
            Db.exec("UPDATE services SET category_id=?, name=?, price=? WHERE id=?", categoryId, name.trim(), price, id);
        } catch (DataException e) {
            if (Db.isDuplicate(e)) {
                throw new DataException("Layanan \"" + name.trim() + "\" sudah ada.");
            }
            throw e;
        }
    }

    public static void setActive(int id, boolean active) {
        Db.exec("UPDATE services SET active=? WHERE id=?", active, id);
    }

    public static boolean isUsed(int id) {
        return Db.scalar("SELECT COUNT(*) FROM transaction_items WHERE service_id=?", id) > 0;
    }

    public static void delete(int id) {
        if (isUsed(id)) {
            throw new DataException("Layanan ini sudah dipakai pada transaksi, sehingga tidak dapat dihapus. "
                    + "Nonaktifkan saja agar tidak muncul di kasir.");
        }
        Db.exec("DELETE FROM services WHERE id=?", id);
    }
}

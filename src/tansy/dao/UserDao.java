package tansy.dao;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import tansy.db.DataException;
import tansy.db.Db;
import tansy.model.User;
import tansy.util.Passwords;

public final class UserDao {

    private static final String COLS = "id, username, password_hash, full_name, role, barber_id, active";

    private UserDao() {
    }

    private static User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.id = rs.getInt("id");
        u.username = rs.getString("username");
        u.passwordHash = rs.getString("password_hash");
        u.fullName = rs.getString("full_name");
        u.role = rs.getString("role");
        int b = rs.getInt("barber_id");
        u.barberId = rs.wasNull() ? null : b;
        u.active = rs.getInt("active") == 1;
        return u;
    }

    /** Mengembalikan pengguna bila username/password benar dan akun aktif; selain itu null. */
    public static User authenticate(String username, String password) {
        if (username == null || password == null) {
            return null;
        }
        User u = Db.one("SELECT " + COLS + " FROM users WHERE username=?", UserDao::map, username.trim());
        if (u == null || !u.active) {
            return null;
        }
        return Passwords.verify(password, u.passwordHash) ? u : null;
    }

    public static User get(int id) {
        return Db.one("SELECT " + COLS + " FROM users WHERE id=?", UserDao::map, id);
    }

    public static List<User> list() {
        return Db.list("SELECT " + COLS + " FROM users ORDER BY role DESC, full_name", UserDao::map);
    }

    public static void changePassword(int userId, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new DataException("Password minimal 6 karakter.");
        }
        Db.exec("UPDATE users SET password_hash=? WHERE id=?", Passwords.hash(newPassword), userId);
    }

    public static void add(String username, String fullName, String role, Integer barberId, String password) {
        username = username == null ? "" : username.trim();
        if (!username.matches("[A-Za-z0-9._-]{3,40}")) {
            throw new DataException("Username 3-40 karakter: huruf, angka, titik, garis bawah atau strip.");
        }
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new DataException("Nama lengkap wajib diisi.");
        }
        if (password == null || password.length() < 6) {
            throw new DataException("Password minimal 6 karakter.");
        }
        try {
            Db.insert("INSERT INTO users (username, password_hash, full_name, role, barber_id) VALUES (?,?,?,?,?)",
                    username, Passwords.hash(password), fullName.trim(), role, barberId);
        } catch (DataException e) {
            if (Db.isDuplicate(e)) {
                throw new DataException("Username \"" + username + "\" sudah dipakai.");
            }
            throw e;
        }
    }

    public static void setActive(int userId, boolean active) {
        if (!active) {
            long owners = Db.scalar("SELECT COUNT(*) FROM users WHERE role='OWNER' AND active=1 AND id<>?", userId);
            User u = get(userId);
            if (u != null && u.isOwner() && owners == 0) {
                throw new DataException("Minimal harus ada satu akun Owner yang aktif.");
            }
        }
        Db.exec("UPDATE users SET active=? WHERE id=?", active, userId);
    }
}

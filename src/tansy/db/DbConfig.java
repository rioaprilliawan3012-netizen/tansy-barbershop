package tansy.db;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Properties;
import tansy.util.AppPaths;

/** Pengaturan koneksi database, disimpan di config/db.properties. */
public class DbConfig {

    public String scheme = "mariadb"; // mariadb atau mysql
    public String host = "localhost";
    public String port = "3306";
    public String name = "tansy_barbershop";
    public String user = "root";
    public String password = "";

    public static DbConfig load() {
        DbConfig c = new DbConfig();
        File f = AppPaths.configFile();
        if (f.isFile()) {
            Properties p = new Properties();
            try (InputStream in = new FileInputStream(f)) {
                p.load(in);
                c.scheme = p.getProperty("db.scheme", c.scheme).trim().toLowerCase();
                c.host = p.getProperty("db.host", c.host).trim();
                c.port = p.getProperty("db.port", c.port).trim();
                c.name = p.getProperty("db.name", c.name).trim();
                c.user = p.getProperty("db.user", c.user).trim();
                c.password = p.getProperty("db.password", c.password);
            } catch (IOException e) {
                // pakai nilai bawaan
            }
        }
        return c;
    }

    public void save() throws IOException {
        File f = AppPaths.configFile();
        File dir = f.getParentFile();
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Tidak dapat membuat folder " + dir);
        }
        Properties p = new Properties();
        p.setProperty("db.scheme", scheme);
        p.setProperty("db.host", host);
        p.setProperty("db.port", port);
        p.setProperty("db.name", name);
        p.setProperty("db.user", user);
        p.setProperty("db.password", password);
        try (OutputStream out = new FileOutputStream(f)) {
            p.store(out, "Konfigurasi database Tansy Barbershop (MySQL/MariaDB)");
        }
    }

    public String url(boolean withDatabase) {
        String extra = "mysql".equals(scheme) ? "&useSSL=false&allowPublicKeyRetrieval=true" : "";
        return "jdbc:" + ("mysql".equals(scheme) ? "mysql" : "mariadb") + "://" + host + ":" + port + "/"
                + (withDatabase ? name : "") + "?connectTimeout=5000&useUnicode=true&characterEncoding=UTF-8" + extra;
    }

    public DbConfig copy() {
        DbConfig c = new DbConfig();
        c.scheme = scheme;
        c.host = host;
        c.port = port;
        c.name = name;
        c.user = user;
        c.password = password;
        return c;
    }
}

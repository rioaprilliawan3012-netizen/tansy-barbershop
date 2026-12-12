package tansy.db;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Menjalankan skrip SQL bawaan (schema.sql, sample_data.sql) yang ada di dalam aplikasi. */
public final class SchemaInstaller {

    public static final String SCHEMA = "/tansy/sql/schema.sql";
    public static final String SAMPLE = "/tansy/sql/sample_data.sql";

    private SchemaInstaller() {
    }

    /**
     * Membuat ulang database beserta data awal. Bila includeSample true, data contoh ikut dimuat.
     * PERINGATAN: database dengan nama yang sama akan dihapus lebih dulu.
     */
    public static void install(DbConfig cfg, boolean includeSample) throws SQLException, IOException {
        List<String> statements = new ArrayList<>(readStatements(SCHEMA, cfg.name));
        if (includeSample) {
            statements.addAll(readStatements(SAMPLE, cfg.name));
        }
        try (Connection c = Db.getServer(cfg); Statement st = c.createStatement()) {
            for (String sql : statements) {
                st.execute(sql);
            }
        }
    }

    /** Hanya memuat data contoh ke database yang sudah ada (menambah, tidak menghapus apa pun). */
    public static void loadSample(DbConfig cfg) throws SQLException, IOException {
        List<String> statements = readStatements(SAMPLE, cfg.name);
        try (Connection c = Db.getServer(cfg); Statement st = c.createStatement()) {
            try (java.sql.ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM `" + cfg.name + "`.transactions")) {
                rs.next();
                if (rs.getInt(1) > 0) {
                    throw new IOException("Data contoh hanya dapat dimuat pada database yang belum memiliki transaksi.");
                }
            }
            for (String sql : statements) {
                st.execute(sql);
            }
        }
    }

    static List<String> readStatements(String resource, String dbName) throws IOException {
        InputStream in = SchemaInstaller.class.getResourceAsStream(resource);
        if (in == null) {
            throw new IOException("Berkas SQL tidak ditemukan di dalam aplikasi: " + resource);
        }
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                String t = line.trim();
                if (t.isEmpty() || t.startsWith("--")) {
                    continue;
                }
                cur.append(line).append('\n');
                if (t.endsWith(";")) {
                    String sql = cur.toString().trim();
                    sql = sql.substring(0, sql.length() - 1);
                    out.add(sql.replace("tansy_barbershop", dbName));
                    cur.setLength(0);
                }
            }
        }
        return out;
    }
}

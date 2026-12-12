package tansy.ui;

import java.awt.Window;
import java.io.IOException;
import java.sql.SQLException;
import javax.swing.JLabel;
import tansy.db.DataException;
import tansy.db.Db;
import tansy.db.DbConfig;
import tansy.db.SchemaInstaller;

/** Pengaturan koneksi database + pembuatan database awal. Tampil otomatis bila koneksi gagal. */
public class DbSetupDialog extends FormDialog {

    private static final long serialVersionUID = 1L;

    private final RoundCombo<String> server = new RoundCombo<>(new String[]{"MariaDB", "MySQL"});
    private final RoundTextField host = new RoundTextField(18);
    private final RoundTextField port = new RoundTextField(18);
    private final RoundTextField dbName = new RoundTextField(18);
    private final RoundTextField user = new RoundTextField(18);
    private final RoundPasswordField password = new RoundPasswordField(18);
    private final javax.swing.JCheckBox withSample = UI.check("Sertakan data contoh (35 hari transaksi)");
    private final JLabel status = new JLabel(" ");

    public DbSetupDialog(Window owner, String problem) {
        super(owner, "Koneksi Database", "Simpan & Gunakan");
        DbConfig c = Db.config();
        server.setSelectedIndex("mysql".equals(c.scheme) ? 1 : 0);
        host.setText(c.host);
        port.setText(c.port);
        dbName.setText(c.name);
        user.setText(c.user);
        password.setText(c.password);

        if (problem != null) {
            JLabel p = new JLabel("<html><div style='width:360px'>Aplikasi belum dapat terhubung ke database:<br><b>"
                    + escape(problem) + "</b><br><br>Periksa pengaturan di bawah. Jika database belum ada, gunakan "
                    + "\"Buat Database Baru\".</div></html>");
            p.setFont(Theme.plain(12.5f));
            p.setForeground(Theme.DANGER);
            addFull(p);
        }
        addRow("Server", server);
        addRow("Host", host);
        addRow("Port", port);
        addRow("Nama database", dbName);
        addRow("Pengguna", user);
        addRow("Password", password);

        javax.swing.JPanel actions = UI.transparent(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        RoundButton test = new RoundButton("Tes Koneksi", RoundButton.Kind.SECONDARY);
        RoundButton create = new RoundButton("Buat Database Baru", RoundButton.Kind.SECONDARY);
        test.addActionListener(e -> test());
        create.addActionListener(e -> createDatabase());
        actions.add(test);
        actions.add(create);
        addFull(actions);
        addFull(withSample);
        status.setFont(Theme.base());
        addFull(status);
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private DbConfig read() {
        DbConfig c = new DbConfig();
        c.scheme = server.getSelectedIndex() == 1 ? "mysql" : "mariadb";
        c.host = host.getText().trim();
        c.port = port.getText().trim();
        c.name = dbName.getText().trim();
        c.user = user.getText().trim();
        c.password = new String(password.getPassword());
        if (c.host.isEmpty() || c.name.isEmpty() || c.user.isEmpty()) {
            throw new DataException("Host, nama database, dan pengguna wajib diisi.");
        }
        if (!c.port.matches("\\d{1,5}")) {
            throw new DataException("Port harus berupa angka.");
        }
        if (!c.name.matches("[A-Za-z0-9_]{1,64}")) {
            throw new DataException("Nama database hanya boleh huruf, angka, dan garis bawah.");
        }
        return c;
    }

    private void setStatus(String msg, boolean ok) {
        status.setText("<html><div style='width:360px'>" + escape(msg) + "</div></html>");
        status.setForeground(ok ? Theme.SUCCESS : Theme.DANGER);
        pack();
    }

    private void test() {
        try {
            DbConfig c = read();
            String err = Db.test(c);
            if (err == null) {
                setStatus("Koneksi berhasil.", true);
            } else {
                setStatus("Gagal: " + err, false);
            }
        } catch (DataException e) {
            setStatus(e.getMessage(), false);
        }
    }

    private void createDatabase() {
        DbConfig c;
        try {
            c = read();
        } catch (DataException e) {
            setStatus(e.getMessage(), false);
            return;
        }
        if (!Dialogs.confirmDanger(this, "Buat database baru?", "Database \"" + c.name + "\" akan DIHAPUS lalu dibuat ulang dengan "
                + "data awal (12 layanan, 3 barber, akun owner dan admin). Semua data lama di database itu hilang.",
                "Ya, Buat Ulang")) {
            return;
        }
        try {
            SchemaInstaller.install(c, withSample.isSelected());
            Db.setConfig(c);
            c.save();
            setStatus("Database berhasil dibuat" + (withSample.isSelected() ? " beserta data contoh" : "")
                    + ". Akun awal: tansy / tansy123 (owner), azka / azka123 (admin). Klik \"Simpan & Gunakan\".", true);
        } catch (SQLException e) {
            setStatus("Gagal membuat database: " + Db.describe(e), false);
        } catch (IOException e) {
            setStatus("Gagal: " + e.getMessage(), false);
        }
    }

    @Override
    protected boolean onSave() {
        DbConfig c = read();
        String err = Db.test(c);
        if (err != null) {
            throw new DataException("Koneksi gagal: " + err);
        }
        Db.setConfig(c);
        try {
            c.save();
        } catch (IOException e) {
            throw new DataException("Koneksi berhasil, tetapi pengaturan tidak dapat disimpan: " + e.getMessage());
        }
        return true;
    }
}

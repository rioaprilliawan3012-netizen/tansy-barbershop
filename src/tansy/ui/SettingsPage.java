package tansy.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import tansy.dao.BarberDao;
import tansy.dao.SettingsDao;
import tansy.dao.UserDao;
import tansy.db.DataException;
import tansy.db.Db;
import tansy.model.Barber;
import tansy.model.User;
import tansy.util.AppPaths;
import tansy.util.Fmt;
import tansy.util.ProofStore;

/** Pengaturan toko, komisi, kode QRIS, akun pengguna, dan koneksi database (khusus owner). */
public class SettingsPage extends Page {

    private static final long serialVersionUID = 1L;

    private final RoundTextField shopName = new RoundTextField(26);
    private final RoundTextField shopAddress = new RoundTextField(26);
    private final RoundTextField shopPhone = new RoundTextField(26);
    private final RoundTextField footer = new RoundTextField(26);
    private final RoundTextField commission = new RoundTextField(8);
    private final JLabel qrisLabel = UI.muted(" ");
    private String qrisPath = "";
    private final SimpleTableModel userModel = new SimpleTableModel("Username", "Nama", "Peran", "Barber", "Status")
            .types(String.class, String.class, String.class, String.class, String.class);
    private final JTable userTable = UI.table(userModel);
    private final JLabel dbInfo = UI.muted(" ");
    private List<User> users = new ArrayList<>();

    public SettingsPage(AppContext ctx) {
        super(ctx);
        add(UI.pageHeader("Pengaturan", "Profil toko, persentase komisi, kode QRIS, akun pengguna, dan database.", null), BorderLayout.NORTH);

        JPanel col = UI.vbox();
        col.add(shopCard());
        col.add(UI.gap(0, 14));
        col.add(commissionCard());
        col.add(UI.gap(0, 14));
        col.add(usersCard());
        col.add(UI.gap(0, 14));
        col.add(databaseCard());
        JPanel wrap = new ScrollPanel(new BorderLayout());
        wrap.add(col, BorderLayout.NORTH);
        add(UI.scrollPlain(wrap), BorderLayout.CENTER);
    }

    private Card card(String title, String subtitle) {
        Card c = new Card(14, 16);
        c.setLayout(new BorderLayout(0, 12));
        JPanel head = UI.vbox();
        JLabel t = UI.h2(title);
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.add(t);
        if (subtitle != null) {
            JLabel s = UI.muted(subtitle);
            s.setAlignmentX(Component.LEFT_ALIGNMENT);
            head.add(UI.gap(0, 2));
            head.add(s);
        }
        c.add(head, BorderLayout.NORTH);
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    private static int formRow(JPanel p, int row, String label, Component field) {
        GridBagConstraints a = new GridBagConstraints();
        a.gridx = 0;
        a.gridy = row;
        a.anchor = GridBagConstraints.WEST;
        a.insets = new Insets(0, 0, 10, 16);
        p.add(UI.bold(label), a);
        GridBagConstraints b = new GridBagConstraints();
        b.gridx = 1;
        b.gridy = row;
        b.anchor = GridBagConstraints.WEST;
        b.fill = GridBagConstraints.HORIZONTAL;
        b.weightx = 1;
        b.insets = new Insets(0, 0, 10, 0);
        p.add(field, b);
        return row + 1;
    }

    // ------------------------------------------------------------------ profil toko

    private Card shopCard() {
        Card c = card("Profil Toko", "Dicetak pada setiap struk.");
        JPanel f = UI.transparent(new GridBagLayout());
        int r = 0;
        r = formRow(f, r, "Nama usaha", shopName);
        r = formRow(f, r, "Alamat", shopAddress);
        r = formRow(f, r, "No. telepon", shopPhone);
        r = formRow(f, r, "Pesan di struk", footer);
        c.add(f, BorderLayout.CENTER);
        RoundButton save = new RoundButton("Simpan Profil", RoundButton.Kind.PRIMARY);
        save.addActionListener(e -> saveShop());
        JPanel b = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        b.setOpaque(false);
        b.add(save);
        c.add(b, BorderLayout.SOUTH);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 330));
        return c;
    }

    private void saveShop() {
        String name = shopName.getText().trim();
        if (name.isEmpty()) {
            Dialogs.warn(this, "Nama usaha wajib diisi.");
            return;
        }
        Dialogs.guard(this, () -> {
            SettingsDao.set(SettingsDao.SHOP_NAME, name);
            SettingsDao.set(SettingsDao.SHOP_ADDRESS, shopAddress.getText().trim());
            SettingsDao.set(SettingsDao.SHOP_PHONE, shopPhone.getText().trim());
            SettingsDao.set(SettingsDao.RECEIPT_FOOTER, footer.getText().trim());
            ctx.settingsChanged();
            Dialogs.success(this, "Profil toko disimpan.");
        });
    }

    // ------------------------------------------------------------------ komisi + QRIS

    private Card commissionCard() {
        Card c = card("Komisi dan Kode QRIS", "Persentase komisi hanya berlaku untuk transaksi yang dibuat setelah diubah.");
        JPanel f = UI.transparent(new GridBagLayout());
        int r = 0;
        JPanel pc = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        pc.setOpaque(false);
        pc.add(commission);
        pc.add(UI.bold("% dari harga setiap layanan"));
        r = formRow(f, r, "Komisi barber", pc);

        JPanel q = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        q.setOpaque(false);
        RoundButton pick = new RoundButton("Pilih Gambar QRIS", RoundButton.Kind.SECONDARY);
        RoundButton view = new RoundButton("Lihat", RoundButton.Kind.GHOST);
        pick.addActionListener(e -> pickQris());
        view.addActionListener(e -> {
            File fl = AppPaths.resolve(qrisPath);
            if (fl == null) {
                Dialogs.info(this, "Belum ada gambar QRIS.");
            } else {
                new ImageViewerDialog(ctx.window(), "Kode QRIS", null, fl).setVisible(true);
            }
        });
        q.add(pick);
        q.add(view);
        q.add(qrisLabel);
        r = formRow(f, r, "Kode QRIS toko", q);
        c.add(f, BorderLayout.CENTER);
        RoundButton save = new RoundButton("Simpan", RoundButton.Kind.PRIMARY);
        save.addActionListener(e -> saveCommission());
        JPanel b = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        b.setOpaque(false);
        b.add(save);
        c.add(b, BorderLayout.SOUTH);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 240));
        return c;
    }

    private void pickQris() {
        File f = UI.chooseFile(this, "Pilih gambar kode QRIS", false, null, "Gambar", "png", "jpg", "jpeg", "bmp", "gif");
        if (f == null) {
            return;
        }
        if (!ProofStore.isImage(f)) {
            Dialogs.warn(this, "File harus berupa gambar (PNG, JPG, JPEG, BMP, GIF).");
            return;
        }
        try {
            String name = f.getName();
            String ext = name.substring(name.lastIndexOf('.')).toLowerCase(Locale.ROOT);
            File dir = AppPaths.dataDir("qris");
            File dest = new File(dir, "qris-toko" + ext);
            Files.copy(f.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);
            qrisPath = "data/qris/qris-toko" + ext;
            qrisLabel.setText("Terpilih: " + f.getName() + " (klik Simpan)");
        } catch (IOException e) {
            Dialogs.error(this, "Gagal menyalin gambar: " + e.getMessage());
        }
    }

    private void saveCommission() {
        BigDecimal p;
        try {
            p = new BigDecimal(commission.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            Dialogs.warn(this, "Persentase komisi harus berupa angka, misalnya 40 atau 37,5.");
            return;
        }
        if (p.signum() < 0 || p.compareTo(new BigDecimal("100")) > 0) {
            Dialogs.warn(this, "Persentase komisi harus antara 0 dan 100.");
            return;
        }
        final BigDecimal pct = p.setScale(2, java.math.RoundingMode.HALF_UP);
        Dialogs.guard(this, () -> {
            SettingsDao.set(SettingsDao.COMMISSION, pct.stripTrailingZeros().toPlainString());
            SettingsDao.set(SettingsDao.QRIS_IMAGE, qrisPath);
            qrisLabel.setText(qrisPath.isEmpty() ? "Belum ada gambar" : "Tersimpan");
            Dialogs.success(this, "Pengaturan disimpan. Komisi " + Fmt.percent(pct) + " berlaku untuk transaksi berikutnya.");
        });
    }

    // ------------------------------------------------------------------ akun

    private Card usersCard() {
        Card c = card("Akun Pengguna", "Admin (Kasir) mengelola transaksi; Owner mengelola seluruh data.");
        UI.widths(userTable, 110, 150, 120, 110, 80);
        JPanel sp = new JPanel(new BorderLayout());
        sp.setOpaque(false);
        sp.add(UI.scroll(userTable), BorderLayout.CENTER);
        sp.setPreferredSize(new Dimension(10, 170));
        c.add(sp, BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.setOpaque(false);
        RoundButton add = new RoundButton("+ Tambah Akun", RoundButton.Kind.PRIMARY);
        RoundButton toggle = new RoundButton("Aktif / Nonaktif", RoundButton.Kind.SECONDARY);
        RoundButton reset = new RoundButton("Reset Password", RoundButton.Kind.SECONDARY);
        RoundButton mine = new RoundButton("Ubah Password Saya", RoundButton.Kind.SECONDARY);
        add.addActionListener(e -> {
            if (new UserDialog(ctx.window()).showDialog()) {
                loadUsers();
            }
        });
        toggle.addActionListener(e -> toggleUser());
        reset.addActionListener(e -> {
            User u = selectedUser();
            if (u == null) {
                Dialogs.info(this, "Pilih akun pada tabel terlebih dahulu.");
                return;
            }
            new PasswordDialog(ctx.window(), u, false).showDialog();
        });
        mine.addActionListener(e -> new PasswordDialog(ctx.window(), ctx.user(), true).showDialog());
        btns.add(add);
        btns.add(toggle);
        btns.add(reset);
        btns.add(mine);
        c.add(btns, BorderLayout.SOUTH);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 320));
        return c;
    }

    private User selectedUser() {
        int v = userTable.getSelectedRow();
        if (v < 0) {
            return null;
        }
        int m = userTable.convertRowIndexToModel(v);
        return m < users.size() ? users.get(m) : null;
    }

    private void toggleUser() {
        User u = selectedUser();
        if (u == null) {
            Dialogs.info(this, "Pilih akun pada tabel terlebih dahulu.");
            return;
        }
        if (u.id == ctx.user().id) {
            Dialogs.warn(this, "Akun yang sedang dipakai tidak dapat dinonaktifkan.");
            return;
        }
        Dialogs.guard(this, () -> {
            UserDao.setActive(u.id, !u.active);
            loadUsers();
        });
    }

    private void loadUsers() {
        users = UserDao.list();
        List<Object[]> rows = new ArrayList<>();
        for (User u : users) {
            String b = "-";
            if (u.barberId != null) {
                Barber br = BarberDao.get(u.barberId);
                b = br == null ? "-" : br.name;
            }
            rows.add(new Object[]{u.username, u.fullName, u.roleLabel(), b, u.active ? "Aktif" : "Nonaktif"});
        }
        userModel.setRows(rows);
    }

    // ------------------------------------------------------------------ database

    private Card databaseCard() {
        Card c = card("Database", "Aplikasi memakai MySQL/MariaDB. Data tersimpan di server database, bukan di file aplikasi.");
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        row.setOpaque(false);
        RoundButton cfg = new RoundButton("Pengaturan Koneksi...", RoundButton.Kind.SECONDARY);
        cfg.addActionListener(e -> {
            if (new DbSetupDialog(ctx.window(), null).showDialog()) {
                refreshDbInfo();
                Dialogs.info(this, "Koneksi diperbarui. Disarankan keluar lalu masuk kembali agar semua halaman memuat data dari database ini.");
            }
        });
        row.add(cfg);
        row.add(dbInfo);
        c.add(row, BorderLayout.CENTER);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));
        return c;
    }

    private void refreshDbInfo() {
        tansy.db.DbConfig d = Db.config();
        dbInfo.setText(("mysql".equals(d.scheme) ? "MySQL" : "MariaDB") + "  •  " + d.host + ":" + d.port + "  •  " + d.name);
    }

    @Override
    public void onShow() {
        Dialogs.guard(this, () -> {
            shopName.setText(SettingsDao.get(SettingsDao.SHOP_NAME, "Tansy Barbershop"));
            shopAddress.setText(SettingsDao.get(SettingsDao.SHOP_ADDRESS, ""));
            shopPhone.setText(SettingsDao.get(SettingsDao.SHOP_PHONE, ""));
            footer.setText(SettingsDao.get(SettingsDao.RECEIPT_FOOTER, ""));
            commission.setText(Fmt.percent(SettingsDao.commissionPercent()).replace("%", "").replace('.', ','));
            qrisPath = SettingsDao.get(SettingsDao.QRIS_IMAGE, "");
            qrisLabel.setText(qrisPath.isEmpty() ? "Belum ada gambar" : "Tersimpan");
            loadUsers();
            refreshDbInfo();
        });
    }
}

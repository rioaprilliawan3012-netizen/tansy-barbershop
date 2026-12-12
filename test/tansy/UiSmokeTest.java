package tansy;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dialog;
import java.awt.Graphics2D;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import tansy.dao.UserDao;
import tansy.db.Db;
import tansy.db.DbConfig;
import tansy.model.User;
import tansy.ui.LoginFrame;
import tansy.ui.MainFrame;
import tansy.ui.MoneyField;
import tansy.ui.UI;

/** Menjalankan antarmuka sungguhan di layar virtual, mengunjungi semua halaman, dan menyimpan screenshot. */
public class UiSmokeTest {

    static File outDir;
    static int problems;

    static void shot(Component c, String name) throws Exception {
        final BufferedImage[] holder = new BufferedImage[1];
        SwingUtilities.invokeAndWait(() -> {
            int w = Math.max(1, c.getWidth());
            int h = Math.max(1, c.getHeight());
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            c.printAll(g);
            g.dispose();
            holder[0] = img;
        });
        ImageIO.write(holder[0], "png", new File(outDir, name + ".png"));
        System.out.println("  screenshot " + name + " (" + holder[0].getWidth() + "x" + holder[0].getHeight() + ")");
    }

    static void sleep(long ms) throws InterruptedException {
        Thread.sleep(ms);
    }

    static void edt(Runnable r) throws Exception {
        SwingUtilities.invokeAndWait(r);
    }

    static <T extends Component> List<T> find(Container root, Class<T> type, Predicate<T> p) {
        List<T> out = new ArrayList<>();
        walk(root, type, p, out);
        return out;
    }

    @SuppressWarnings("unchecked")
    static <T extends Component> void walk(Container c, Class<T> type, Predicate<T> p, List<T> out) {
        for (Component k : c.getComponents()) {
            if (type.isInstance(k) && p.test((T) k)) {
                out.add((T) k);
            }
            if (k instanceof Container) {
                walk((Container) k, type, p, out);
            }
        }
    }

    /** Menunggu dialog modal dengan judul tertentu muncul, memotretnya, lalu menutupnya. */
    static Thread captureDialog(String titlePart, String shotName) {
        Thread t = new Thread(() -> {
            try {
                for (int i = 0; i < 100; i++) {
                    for (Window w : Window.getWindows()) {
                        if (w instanceof JDialog && w.isVisible() && ((JDialog) w).getTitle() != null
                                && ((JDialog) w).getTitle().contains(titlePart)) {
                            sleep(500);
                            shot(((JDialog) w).getContentPane(), shotName);
                            edt(w::dispose);
                            return;
                        }
                    }
                    sleep(100);
                }
                System.out.println("  GAGAL: dialog '" + titlePart + "' tidak muncul");
                problems++;
            } catch (Exception e) {
                e.printStackTrace();
                problems++;
            }
        });
        t.start();
        return t;
    }

    static void clickButton(Container root, String text) throws Exception {
        List<AbstractButton> bs = find(root, AbstractButton.class, b -> text.equals(b.getText()) && b.isShowing());
        if (bs.isEmpty()) {
            System.out.println("  GAGAL: tombol '" + text + "' tidak ditemukan");
            problems++;
            return;
        }
        edt(() -> bs.get(0).doClick());
    }

    public static void main(String[] args) throws Exception {
        outDir = new File(args[0]);
        outDir.mkdirs();
        DbConfig cfg = new DbConfig();
        cfg.user = "tansy";
        cfg.password = "tansy_pass";
        Db.setConfig(cfg);
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            System.out.println("  EXCEPTION tak tertangani: " + e);
            e.printStackTrace(System.out);
            problems++;
        });
        UI.installLookAndFeel();

        System.out.println("== Login");
        final LoginFrame[] lf = new LoginFrame[1];
        edt(() -> {
            lf[0] = new LoginFrame(u -> {
            });
            lf[0].setVisible(true);
        });
        sleep(600);
        shot(lf[0].getContentPane(), "01-login");
        edt(lf[0]::dispose);

        System.out.println("== Admin: kasir");
        User admin = UserDao.authenticate("azka", "azka123");
        final MainFrame[] mf = new MainFrame[1];
        edt(() -> {
            mf[0] = new MainFrame(admin, () -> {
            });
            mf[0].setVisible(true);
        });
        sleep(800);
        shot(mf[0].getContentPane(), "02-kasir-kosong");

        List<AbstractButton> tiles = find(mf[0].getContentPane(), AbstractButton.class,
                b -> b.getClass().getSimpleName().equals("ServiceTile"));
        System.out.println("  jumlah kartu layanan: " + tiles.size());
        if (tiles.size() != 12) {
            System.out.println("  GAGAL: harus ada 12 kartu layanan");
            problems++;
        }
        edt(() -> {
            tiles.get(0).doClick(); // Potong Dewasa
            tiles.get(1).doClick(); // Potong Anak
            tiles.get(6).doClick(); // Creambath
        });
        List<MoneyField> mfs = find(mf[0].getContentPane(), MoneyField.class, x -> true);
        edt(() -> mfs.get(0).setValue(200_000));
        sleep(500);
        shot(mf[0].getContentPane(), "03-kasir-terisi");

        Thread cap = captureDialog("Struk", "04-struk");
        clickButton(mf[0].getContentPane(), "Simpan Transaksi");
        cap.join(15000);
        sleep(300);
        shot(mf[0].getContentPane(), "05-kasir-setelah-simpan");

        // QRIS tab tanpa bukti harus ditolak (dialog peringatan)
        edt(() -> tiles.get(0).doClick());
        clickButton(mf[0].getContentPane(), "QRIS");
        sleep(300);
        shot(mf[0].getContentPane(), "06-kasir-qris");
        Thread cap2 = captureDialog("Perhatian", "07-peringatan-qris");
        clickButton(mf[0].getContentPane(), "Simpan Transaksi");
        cap2.join(15000);

        mf[0].navigate("history");
        sleep(700);
        shot(mf[0].getContentPane(), "08-riwayat-admin");
        edt(mf[0]::dispose);

        System.out.println("== Owner");
        User owner = UserDao.authenticate("tansy", "tansy123");
        edt(() -> {
            mf[0] = new MainFrame(owner, () -> {
            });
            mf[0].setVisible(true);
        });
        sleep(1000);
        String[][] pages = {{"dashboard", "10-dashboard"}, {"history", "11-riwayat-owner"}, {"reports", "12-laporan"},
        {"commission", "13-komisi"}, {"payroll", "14-penggajian"}, {"barbers", "15-barber"}, {"services", "16-layanan"},
        {"settings", "17-pengaturan"}};
        for (String[] p : pages) {
            edt(() -> mf[0].navigate(p[0]));
            sleep(900);
            shot(mf[0].getContentPane(), p[1]);
        }

        // tab laporan lain
        edt(() -> mf[0].navigate("reports"));
        sleep(400);
        clickButton(mf[0].getContentPane(), "Per Layanan");
        sleep(300);
        shot(mf[0].getContentPane(), "12b-laporan-layanan");
        clickButton(mf[0].getContentPane(), "Per Barber");
        sleep(300);
        shot(mf[0].getContentPane(), "12c-laporan-barber");

        // detail transaksi
        edt(() -> mf[0].navigate("history"));
        sleep(500);
        List<javax.swing.JTable> tables = find(mf[0].getContentPane(), javax.swing.JTable.class, x -> x.isShowing());
        edt(() -> tables.get(0).setRowSelectionInterval(0, 0));
        Thread cap3 = captureDialog("Detail Transaksi", "18-detail-transaksi");
        clickButton(mf[0].getContentPane(), "Lihat Detail");
        cap3.join(15000);

        // dialog tambah layanan
        edt(() -> mf[0].navigate("services"));
        sleep(400);
        Thread cap4 = captureDialog("Tambah Layanan", "19-dialog-tambah-layanan");
        clickButton(mf[0].getContentPane(), "+ Tambah Layanan");
        cap4.join(15000);

        // detail rekap gaji
        edt(() -> mf[0].navigate("payroll"));
        sleep(500);
        List<javax.swing.JTable> pt = find(mf[0].getContentPane(), javax.swing.JTable.class, x -> x.isShowing());
        edt(() -> pt.get(0).setRowSelectionInterval(0, 0));
        Thread cap5 = captureDialog("Rincian Rekap", "20-detail-rekap");
        clickButton(mf[0].getContentPane(), "Lihat Rincian");
        cap5.join(15000);

        // kalender
        edt(() -> mf[0].navigate("history"));
        sleep(400);
        List<AbstractButton> cal = find(mf[0].getContentPane(), AbstractButton.class, b -> "Pilih tanggal".equals(b.getToolTipText()) && b.isShowing());
        edt(() -> cal.get(0).doClick());
        sleep(600);
        shot(mf[0].getLayeredPane(), "21-riwayat-kalender");

        System.out.println();
        System.out.println(problems == 0 ? "HASIL: UI smoke test selesai tanpa masalah" : "HASIL: " + problems + " masalah");
        System.exit(problems == 0 ? 0 : 1);
    }
}

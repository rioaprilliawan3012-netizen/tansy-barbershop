package tansy;

import java.awt.image.BufferedImage;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import tansy.dao.BarberDao;
import tansy.dao.PayrollDao;
import tansy.dao.ReportDao;
import tansy.dao.ServiceDao;
import tansy.dao.SettingsDao;
import tansy.dao.TransactionDao;
import tansy.dao.UserDao;
import tansy.db.DataException;
import tansy.db.Db;
import tansy.db.DbConfig;
import tansy.db.SchemaInstaller;
import tansy.model.Barber;
import tansy.model.CartItem;
import tansy.model.Payroll;
import tansy.model.Service;
import tansy.model.Transaction;
import tansy.model.User;
import tansy.util.AppPaths;

/** Uji integrasi lapisan data terhadap database nyata (database uji terpisah: tansy_test). */
public class DaoTest {

    static int pass;
    static int fail;

    static void check(String name, boolean ok) {
        if (ok) {
            pass++;
            System.out.println("  OK    " + name);
        } else {
            fail++;
            System.out.println("  GAGAL " + name);
        }
    }

    static void expectError(String name, Runnable r, String contains) {
        try {
            r.run();
            check(name + " (harus ditolak)", false);
        } catch (DataException e) {
            boolean ok = contains == null || e.getMessage().toLowerCase().contains(contains.toLowerCase());
            if (!ok) {
                System.out.println("        pesan: " + e.getMessage());
            }
            check(name, ok);
        }
    }

    static Barber byName(List<Barber> l, String n) {
        for (Barber b : l) {
            if (b.name.equals(n)) {
                return b;
            }
        }
        throw new IllegalStateException("barber tidak ada: " + n);
    }

    public static void main(String[] args) throws Exception {
        File tmp = Files.createTempDirectory("tansy-test").toFile();
        AppPaths.setBase(tmp);
        DbConfig cfg = new DbConfig();
        cfg.name = "tansy_test";
        cfg.user = "tansy";
        cfg.password = "tansy_pass";
        SchemaInstaller.install(cfg, false);
        Db.setConfig(cfg);

        System.out.println("== Data awal");
        check("12 layanan", ServiceDao.listAll().size() == 12);
        check("4 kategori", ServiceDao.categories().size() == 4);
        check("3 barber", BarberDao.listAll().size() == 3);
        check("komisi awal 40%", SettingsDao.commissionPercent().compareTo(new BigDecimal("40")) == 0);
        long totalPrice = 0;
        for (Service s : ServiceDao.listAll()) {
            totalPrice += s.price;
        }
        check("jumlah harga 12 layanan = 1.485.000", totalPrice == 1_485_000);

        System.out.println("== Autentikasi");
        User owner = UserDao.authenticate("tansy", "tansy123");
        User admin = UserDao.authenticate("azka", "azka123");
        check("login owner", owner != null && owner.isOwner());
        check("login admin", admin != null && !admin.isOwner() && admin.barberId != null && admin.barberId == 3);
        check("password salah ditolak", UserDao.authenticate("tansy", "salah") == null);
        check("user tidak ada ditolak", UserDao.authenticate("nobody", "x") == null);

        List<Barber> barbers = BarberDao.listActive();
        Barber fadil = byName(barbers, "Fadil");
        Barber reki = byName(barbers, "Reki");
        List<Service> services = ServiceDao.listActive();
        Service dewasa = services.get(0);
        Service anak = services.get(1);
        Service fullColor = services.get(2);
        check("urutan layanan sesuai konsep", dewasa.name.equals("Potong Dewasa") && anak.name.equals("Potong Anak")
                && fullColor.name.equals("Full Color"));

        System.out.println("== Transaksi Cash");
        List<CartItem> cart = new ArrayList<>();
        cart.add(new CartItem(dewasa, fadil));
        cart.add(new CartItem(fullColor, reki));
        cart.add(new CartItem(anak, fadil));
        Transaction t1 = TransactionDao.save(admin.id, "Budi", "CASH", cart, 400_000L, null);
        check("total = 30.000+300.000+15.000 = 345.000", t1.total == 345_000);
        check("kembalian 55.000", t1.changeAmount != null && t1.changeAmount == 55_000);
        check("3 item tersimpan", t1.items.size() == 3);
        check("nomor struk format", t1.invoiceNo.matches("TNS-\\d{8}-001"));
        check("komisi item = 40%", t1.items.get(1).commissionAmount == 120_000 && t1.items.get(0).commissionAmount == 12_000
                && t1.items.get(2).commissionAmount == 6_000);
        check("barber per item tersimpan", t1.items.get(1).barberName.equals("Reki") && t1.items.get(0).barberName.equals("Fadil"));

        Transaction t2 = TransactionDao.save(admin.id, null, "CASH", List.of(new CartItem(dewasa, fadil)), 30_000L, null);
        check("nomor urut harian bertambah", t2.invoiceNo.endsWith("-002"));
        check("uang pas, kembalian 0", t2.changeAmount != null && t2.changeAmount == 0);

        System.out.println("== Validasi transaksi");
        expectError("keranjang kosong", () -> TransactionDao.save(admin.id, null, "CASH", new ArrayList<>(), 1L, null), "minimal satu");
        expectError("uang kurang", () -> TransactionDao.save(admin.id, null, "CASH", List.of(new CartItem(dewasa, fadil)), 29_999L, null), "kurang");
        expectError("uang tidak diisi", () -> TransactionDao.save(admin.id, null, "CASH", List.of(new CartItem(dewasa, fadil)), null, null), "kurang");
        expectError("QRIS tanpa bukti", () -> TransactionDao.save(admin.id, null, "QRIS", List.of(new CartItem(dewasa, fadil)), null, null), "bukti");
        expectError("metode tidak dikenal", () -> TransactionDao.save(admin.id, null, "KARTU", List.of(new CartItem(dewasa, fadil)), 1L, null), "metode");
        check("transaksi gagal tidak tersimpan (jumlah tetap 2)", TransactionDao.search(LocalDate.now(), LocalDate.now(), null, null, null).size() == 2);

        System.out.println("== Transaksi QRIS + bukti");
        File shot = new File(tmp, "ss.png");
        ImageIO.write(new BufferedImage(60, 100, BufferedImage.TYPE_INT_RGB), "png", shot);
        Transaction t3 = TransactionDao.save(admin.id, "Rafi", "QRIS", List.of(new CartItem(dewasa, reki), new CartItem(anak, reki)), null, shot);
        check("QRIS total 45.000", t3.total == 45_000 && t3.cashReceived == null);
        check("path bukti tersimpan", t3.qrisProof != null && t3.qrisProof.startsWith("data/qris_proofs/"));
        check("file bukti disalin ke folder aplikasi", AppPaths.resolve(t3.qrisProof).isFile());
        File notImage = new File(tmp, "x.txt");
        Files.writeString(notImage.toPath(), "bukan gambar");
        expectError("bukti bukan gambar ditolak", () -> TransactionDao.save(admin.id, null, "QRIS", List.of(new CartItem(dewasa, fadil)), null, notImage), "gambar");
        check("tidak ada sisa file bukti dari transaksi gagal", new File(tmp, "data/qris_proofs").list().length == 1);

        System.out.println("== Barber/layanan nonaktif");
        BarberDao.setActive(reki.id, false);
        expectError("barber nonaktif ditolak", () -> TransactionDao.save(admin.id, null, "CASH", List.of(new CartItem(dewasa, reki)), 30_000L, null), "tidak aktif");
        BarberDao.setActive(reki.id, true);
        ServiceDao.setActive(anak.id, false);
        expectError("layanan nonaktif ditolak", () -> TransactionDao.save(admin.id, null, "CASH", List.of(new CartItem(anak, fadil)), 15_000L, null), "tidak tersedia");
        ServiceDao.setActive(anak.id, true);

        System.out.println("== Harga dibaca ulang dari database");
        Service fake = new Service();
        fake.id = dewasa.id;
        fake.name = "Potong Dewasa";
        fake.price = 1; // harga palsu dari layar
        Transaction t4 = TransactionDao.save(admin.id, null, "CASH", List.of(new CartItem(fake, fadil)), 30_000L, null);
        check("harga palsu diabaikan, tetap 30.000", t4.total == 30_000);

        System.out.println("== Perubahan harga & persentase komisi tidak mengubah transaksi lama");
        ServiceDao.update(dewasa.id, dewasa.categoryId, dewasa.name, 35_000);
        SettingsDao.set(SettingsDao.COMMISSION, "50");
        Transaction t5 = TransactionDao.save(admin.id, null, "CASH", List.of(new CartItem(dewasa, fadil)), 35_000L, null);
        check("transaksi baru pakai harga & komisi baru (35.000, 50% = 17.500)", t5.total == 35_000 && t5.items.get(0).commissionAmount == 17_500);
        check("transaksi lama tetap (30.000)", TransactionDao.get(t2.id).total == 30_000 && TransactionDao.get(t2.id).items.get(0).commissionAmount == 12_000);
        ServiceDao.update(dewasa.id, dewasa.categoryId, dewasa.name, 30_000);
        SettingsDao.set(SettingsDao.COMMISSION, "40");

        System.out.println("== Pencarian riwayat");
        LocalDate d = LocalDate.now();
        check("semua 5 transaksi", TransactionDao.search(d, d, null, null, null).size() == 5 + 0);
        check("filter QRIS = 1", TransactionDao.search(d, d, "QRIS", null, null).size() == 1);
        check("filter barber Reki = 2 (t1,t3)", TransactionDao.search(d, d, null, reki.id, null).size() == 2);
        check("cari pelanggan 'bud'", TransactionDao.search(d, d, null, null, "bud").size() == 1);
        check("cari nomor struk", TransactionDao.search(d, d, null, null, t2.invoiceNo).size() == 1);
        check("karakter % tidak jadi wildcard", TransactionDao.search(d, d, null, null, "%").isEmpty());
        check("rentang kemarin kosong", TransactionDao.search(d.minusDays(1), d.minusDays(1), null, null, null).isEmpty());

        System.out.println("== Laporan");
        ReportDao.Totals tot = ReportDao.totals(d, d);
        long expectedRevenue = 345_000 + 30_000 + 45_000 + 30_000 + 35_000;
        check("omzet = " + expectedRevenue, tot.revenue == expectedRevenue);
        check("5 transaksi, 8 layanan", tot.transactionCount == 5 && tot.serviceCount == 8);
        check("cash + qris = omzet", tot.cash + tot.qris == tot.revenue && tot.qris == 45_000);
        long expectedCommission = 12_000 + 120_000 + 6_000 + 12_000 + 12_000 + 6_000 + 12_000 + 17_500;
        check("total komisi = " + expectedCommission, tot.commission == expectedCommission);
        long sumBarber = 0;
        for (var s : ReportDao.byBarber(d, d)) {
            sumBarber += s.commission;
        }
        check("jumlah komisi per barber = total komisi", sumBarber == tot.commission);
        long sumService = 0;
        for (var s : ReportDao.byService(d, d)) {
            sumService += s.revenue;
        }
        check("jumlah omzet per layanan = omzet", sumService == tot.revenue);
        check("laporan harian 1 baris", ReportDao.byDay(d, d).size() == 1 && ReportDao.byDay(d, d).get(0).revenue == tot.revenue);

        System.out.println("== Penggajian");
        var prev = PayrollDao.preview(fadil.id, d, d);
        long fadilCommission = 12_000 + 6_000 + 12_000 + 12_000 + 17_500;
        check("pratinjau Fadil: komisi " + fadilCommission, prev.commission == fadilCommission && prev.serviceCount == 5);
        expectError("periode terbalik ditolak", () -> PayrollDao.create(fadil.id, d, d.minusDays(1), null, owner.id), "periode");
        int pid = PayrollDao.create(fadil.id, d, d, "Minggu 1", owner.id);
        Payroll p = PayrollDao.get(pid);
        check("rekap tersimpan, status PENDING", p != null && p.status.equals("PENDING") && p.commission == fadilCommission && p.serviceCount == 5);
        check("pratinjau kosong setelah direkap (tidak bisa dobel)", PayrollDao.preview(fadil.id, d, d).serviceCount == 0);
        expectError("rekap ulang periode sama ditolak", () -> PayrollDao.create(fadil.id, d, d, null, owner.id), "tidak ada layanan");
        check("komisi belum direkap total berkurang", ReportDao.unpaidCommissionTotal() == expectedCommission - fadilCommission);
        check("rincian rekap 5 baris", PayrollDao.detail(pid).size() == 5);
        expectError("transaksi dalam rekap tidak bisa dibatalkan", () -> TransactionDao.delete(t1.id), "rekap penggajian");
        PayrollDao.delete(pid);
        check("hapus rekap melepas layanan", PayrollDao.preview(fadil.id, d, d).serviceCount == 5 && PayrollDao.get(pid) == null);
        int pid2 = PayrollDao.create(fadil.id, d, d, null, owner.id);
        PayrollDao.markPaid(pid2, owner.id);
        check("tandai dibayar", PayrollDao.get(pid2).isPaid() && PayrollDao.get(pid2).paidByName != null);
        expectError("bayar dua kali ditolak", () -> PayrollDao.markPaid(pid2, owner.id), "sudah");
        expectError("rekap dibayar tidak bisa dihapus", () -> PayrollDao.delete(pid2), "sudah dibayar");

        System.out.println("== Integritas data master");
        expectError("barber berriwayat tidak bisa dihapus", () -> BarberDao.delete(fadil.id), "riwayat");
        expectError("layanan terpakai tidak bisa dihapus", () -> ServiceDao.delete(dewasa.id), "dipakai");
        BarberDao.add("Tes", "0812");
        Barber tes = null;
        for (Barber b : BarberDao.listAll()) {
            if (b.name.equals("Tes")) {
                tes = b;
            }
        }
        check("tambah barber baru", tes != null);
        expectError("nama barber kembar ditolak", () -> BarberDao.add("tes", null), "sudah ada");
        BarberDao.delete(tes.id);
        check("barber tanpa riwayat bisa dihapus", BarberDao.listAll().size() == 3);
        ServiceDao.add(1, "Layanan Uji", 10_000);
        expectError("layanan kembar ditolak", () -> ServiceDao.add(1, "Layanan Uji", 10_000), "sudah ada");
        expectError("harga 0 ditolak", () -> ServiceDao.add(1, "Gratis", 0), "harga");
        for (Service s : ServiceDao.listAll()) {
            if (s.name.equals("Layanan Uji")) {
                ServiceDao.delete(s.id);
            }
        }
        check("layanan tanpa riwayat bisa dihapus", ServiceDao.listAll().size() == 12);

        System.out.println("== Akun");
        expectError("password pendek ditolak", () -> UserDao.changePassword(admin.id, "123"), "minimal");
        UserDao.changePassword(admin.id, "azkabaru1");
        check("password baru berlaku", UserDao.authenticate("azka", "azkabaru1") != null && UserDao.authenticate("azka", "azka123") == null);
        UserDao.add("kasir2", "Kasir Dua", "ADMIN", null, "rahasia12");
        expectError("username kembar ditolak", () -> UserDao.add("kasir2", "X", "ADMIN", null, "rahasia12"), "sudah dipakai");
        UserDao.setActive(UserDao.authenticate("kasir2", "rahasia12").id, false);
        check("akun nonaktif tidak bisa login", UserDao.authenticate("kasir2", "rahasia12") == null);
        expectError("owner terakhir tidak bisa dinonaktifkan", () -> UserDao.setActive(owner.id, false), "owner");

        System.out.println("== Pembatalan transaksi (owner)");
        Transaction t6 = TransactionDao.save(admin.id, null, "QRIS", List.of(new CartItem(dewasa, reki)), null, shot);
        File proofFile = AppPaths.resolve(t6.qrisProof);
        TransactionDao.delete(t6.id);
        check("transaksi QRIS dibatalkan beserta file bukti", TransactionDao.get(t6.id) == null && !proofFile.exists());

        System.out.println("== Konkurensi nomor struk");
        Thread[] ths = new Thread[6];
        final List<String> invoices = java.util.Collections.synchronizedList(new ArrayList<>());
        final List<String> errors = java.util.Collections.synchronizedList(new ArrayList<>());
        for (int i = 0; i < ths.length; i++) {
            ths[i] = new Thread(() -> {
                try {
                    invoices.add(TransactionDao.save(2, null, "CASH", List.of(new CartItem(dewasa, fadil)), 30_000L, null).invoiceNo);
                } catch (RuntimeException e) {
                    errors.add(e.getMessage());
                }
            });
            ths[i].start();
        }
        for (Thread th : ths) {
            th.join();
        }
        check("6 transaksi paralel semuanya tersimpan (" + errors + ")", invoices.size() == 6);
        check("nomor struk unik", new java.util.HashSet<>(invoices).size() == invoices.size());

        System.out.println();
        System.out.println("HASIL: " + pass + " lulus, " + fail + " gagal");
        try (var c = Db.getServer(cfg); var st = c.createStatement()) {
            st.execute("DROP DATABASE tansy_test");
        }
        System.exit(fail == 0 ? 0 : 1);
    }
}

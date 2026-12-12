package tansy.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import tansy.dao.BarberDao;
import tansy.dao.TransactionDao;
import tansy.model.Barber;
import tansy.model.Transaction;
import tansy.util.Csv;
import tansy.util.Fmt;

/** Riwayat transaksi dengan filter tanggal, metode, barber, dan pencarian. */
public class HistoryPage extends Page {

    private static final long serialVersionUID = 1L;

    private static final String ALL_BARBERS = "Semua barber";

    private final DatePicker fromPicker;
    private final DatePicker toPicker;
    private final RoundCombo<String> methodCombo = new RoundCombo<>(new String[]{"Semua metode", "Cash", "QRIS"});
    private final RoundCombo<Object> barberCombo = new RoundCombo<>();
    private final RoundTextField search = new RoundTextField(14).hint("Cari no. struk / pelanggan");
    private final SimpleTableModel model = new SimpleTableModel("No. Struk", "Waktu", "Pelanggan", "Layanan (Barber)", "Total",
            "Metode", "Kasir").types(String.class, java.time.LocalDateTime.class, String.class, String.class, Long.class,
                    String.class, String.class);
    private final JTable table = UI.table(model);
    private final JLabel summary = UI.muted(" ");
    private final boolean isOwner;
    private List<Transaction> current = new ArrayList<>();
    private boolean loading;

    public HistoryPage(AppContext ctx) {
        super(ctx);
        this.isOwner = ctx.user().isOwner();
        LocalDate today = LocalDate.now();
        fromPicker = new DatePicker(isOwner ? today.withDayOfMonth(1) : today);
        toPicker = new DatePicker(today);
        buildUi();
    }

    private void buildUi() {
        RoundButton export = new RoundButton("Ekspor CSV", RoundButton.Kind.SECONDARY);
        export.addActionListener(e -> exportCsv());
        add(UI.pageHeader("Riwayat Transaksi", "Seluruh transaksi yang tersimpan. Klik dua kali pada baris untuk melihat rincian.", export),
                BorderLayout.NORTH);

        JPanel content = UI.transparent(new BorderLayout(0, 12));

        // ---- filter
        Card filters = new Card(14, 12);
        filters.setLayout(new BorderLayout(0, 10));
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row1.setOpaque(false);
        row1.add(UI.bold("Periode"));
        row1.add(fromPicker);
        row1.add(UI.muted("s/d"));
        row1.add(toPicker);
        row1.add(quick("Hari Ini", () -> setRange(LocalDate.now(), LocalDate.now())));
        row1.add(quick("7 Hari", () -> setRange(LocalDate.now().minusDays(6), LocalDate.now())));
        row1.add(quick("Bulan Ini", () -> setRange(LocalDate.now().withDayOfMonth(1), LocalDate.now())));
        row1.add(quick("Semua", () -> setRange(LocalDate.of(2000, 1, 1), LocalDate.now())));
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row2.setOpaque(false);
        methodCombo.setPreferredSize(new java.awt.Dimension(180, 36));
        barberCombo.setPreferredSize(new java.awt.Dimension(170, 36));
        row2.add(methodCombo);
        row2.add(barberCombo);
        row2.add(search);
        RoundButton go = new RoundButton("Terapkan", RoundButton.Kind.PRIMARY);
        go.addActionListener(e -> reload());
        row2.add(go);
        JPanel rows = UI.vbox();
        row1.setAlignmentX(Component.LEFT_ALIGNMENT);
        row2.setAlignmentX(Component.LEFT_ALIGNMENT);
        rows.add(row1);
        rows.add(UI.gap(0, 10));
        rows.add(row2);
        filters.add(rows, BorderLayout.CENTER);
        content.add(filters, BorderLayout.NORTH);

        // ---- tabel
        UI.money(table, 4);
        UI.widths(table, 150, 125, 110, 320, 100, 70, 80);
        table.getRowSorter().toggleSortOrder(1);
        table.getRowSorter().toggleSortOrder(1); // terbaru di atas
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.rowAtPoint(e.getPoint()) >= 0) {
                    openSelected();
                }
            }
        });
        content.add(UI.scroll(table), BorderLayout.CENTER);

        // ---- bawah
        JPanel foot = UI.transparent(new BorderLayout());
        summary.setFont(Theme.bold(13f));
        summary.setForeground(Theme.TEXT);
        foot.add(summary, BorderLayout.WEST);
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        RoundButton receipt = new RoundButton("Cetak Struk", RoundButton.Kind.SECONDARY);
        RoundButton detail = new RoundButton("Lihat Detail", RoundButton.Kind.PRIMARY);
        receipt.addActionListener(e -> {
            Transaction t = selected();
            if (t == null) {
                Dialogs.info(this, "Pilih satu transaksi pada tabel terlebih dahulu.");
                return;
            }
            new ReceiptDialog(ctx.window(), TransactionDao.get(t.id), false).setVisible(true);
        });
        detail.addActionListener(e -> openSelected());
        btns.add(receipt);
        btns.add(detail);
        foot.add(btns, BorderLayout.EAST);
        content.add(foot, BorderLayout.SOUTH);
        add(content, BorderLayout.CENTER);

        fromPicker.addActionListener(e -> reload());
        toPicker.addActionListener(e -> reload());
        methodCombo.addActionListener(e -> reload());
        barberCombo.addActionListener(e -> reload());
        search.addActionListener(e -> reload());
    }

    private RoundButton quick(String text, Runnable r) {
        RoundButton b = new RoundButton(text, RoundButton.Kind.GHOST);
        b.addActionListener(e -> r.run());
        return b;
    }

    private void setRange(LocalDate from, LocalDate to) {
        loading = true;
        fromPicker.setDate(from);
        toPicker.setDate(to);
        loading = false;
        reload();
    }

    @Override
    public void onShow() {
        loading = true;
        Object keep = barberCombo.getSelectedItem();
        List<Object> items = new ArrayList<>();
        items.add(ALL_BARBERS);
        items.addAll(BarberDao.listAll());
        barberCombo.setModel(new DefaultComboBoxModel<>(items.toArray()));
        if (keep instanceof Barber) {
            for (Object o : items) {
                if (o instanceof Barber && ((Barber) o).id == ((Barber) keep).id) {
                    barberCombo.setSelectedItem(o);
                }
            }
        }
        // jika rentang waktu belum mencakup hari ini, sertakan agar transaksi baru terlihat
        if (toPicker.getDate() != null && toPicker.getDate().isBefore(LocalDate.now())
                && fromPicker.getDate() != null && fromPicker.getDate().equals(LocalDate.now())) {
            toPicker.setDate(LocalDate.now());
        }
        loading = false;
        reload();
    }

    private Transaction selected() {
        int v = table.getSelectedRow();
        if (v < 0) {
            return null;
        }
        int m = table.convertRowIndexToModel(v);
        return m < current.size() ? current.get(m) : null;
    }

    private void openSelected() {
        Transaction t = selected();
        if (t == null) {
            Dialogs.info(this, "Pilih satu transaksi pada tabel terlebih dahulu.");
            return;
        }
        Dialogs.guard(this, () -> {
            Transaction full = TransactionDao.get(t.id);
            if (full == null) {
                Dialogs.warn(this, "Transaksi tidak ditemukan (mungkin sudah dibatalkan).");
                reload();
                return;
            }
            TransactionDialog d = new TransactionDialog(ctx.window(), full, isOwner);
            d.setVisible(true);
            if (d.isChanged()) {
                reload();
            }
        });
    }

    private void reload() {
        if (loading) {
            return;
        }
        LocalDate from = fromPicker.getDate();
        LocalDate to = toPicker.getDate();
        if (from == null || to == null) {
            return;
        }
        if (to.isBefore(from)) {
            summary.setText("Tanggal akhir tidak boleh sebelum tanggal awal.");
            summary.setForeground(Theme.DANGER);
            model.clear();
            current = new ArrayList<>();
            return;
        }
        String method = methodCombo.getSelectedIndex() == 1 ? "CASH" : methodCombo.getSelectedIndex() == 2 ? "QRIS" : null;
        Object b = barberCombo.getSelectedItem();
        Integer barberId = b instanceof Barber ? ((Barber) b).id : null;
        Dialogs.guard(this, () -> {
            current = TransactionDao.search(from, to, method, barberId, search.getText());
            List<Object[]> rows = new ArrayList<>();
            long total = 0;
            long cash = 0;
            long qris = 0;
            for (Transaction t : current) {
                rows.add(new Object[]{t.invoiceNo, t.time, t.customerName == null ? "-" : t.customerName,
                    t.itemsSummary == null ? "" : t.itemsSummary, t.total, t.methodLabel(), t.cashierName});
                total += t.total;
                if ("CASH".equals(t.paymentMethod)) {
                    cash += t.total;
                } else {
                    qris += t.total;
                }
            }
            model.setRows(rows);
            summary.setForeground(Theme.TEXT);
            summary.setText(current.size() + " transaksi  •  Total " + Fmt.rp(total) + "  •  Cash " + Fmt.rp(cash)
                    + "  •  QRIS " + Fmt.rp(qris));
        });
    }

    private void exportCsv() {
        if (model.getRowCount() == 0) {
            Dialogs.info(this, "Tidak ada data untuk diekspor pada filter ini.");
            return;
        }
        java.io.File f = UI.chooseFile(this, "Ekspor riwayat transaksi", true, "riwayat-transaksi.csv", "File CSV", "csv");
        if (f == null) {
            return;
        }
        try {
            List<String[]> rows = new ArrayList<>();
            rows.add(new String[]{"No. Struk", "Waktu", "Pelanggan", "Layanan (Barber)", "Total", "Metode", "Kasir"});
            for (Transaction t : current) {
                rows.add(new String[]{t.invoiceNo, Fmt.dateTime(t.time), t.customerName == null ? "" : t.customerName,
                    t.itemsSummary == null ? "" : t.itemsSummary, Long.toString(t.total), t.methodLabel(), t.cashierName});
            }
            Csv.write(f, rows);
            Dialogs.success(this, "Data diekspor ke:\n" + f.getAbsolutePath());
        } catch (java.io.IOException ex) {
            Dialogs.error(this, "Gagal menulis file: " + ex.getMessage());
        }
    }
}

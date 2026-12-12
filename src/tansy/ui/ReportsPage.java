package tansy.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.print.PrinterException;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import tansy.dao.ReportDao;
import tansy.model.BarberSummary;
import tansy.model.DaySummary;
import tansy.model.ServiceSummary;
import tansy.util.Csv;
import tansy.util.Fmt;

/** Laporan omzet, pelayanan per layanan, dan per barber pada suatu periode. */
public class ReportsPage extends Page {

    private static final long serialVersionUID = 1L;

    private static final String[] TABS = {"Omzet Harian", "Per Layanan", "Per Barber"};

    private final PeriodBar period = new PeriodBar(LocalDate.now().withDayOfMonth(1), LocalDate.now());
    private final JLabel vRevenue = new JLabel();
    private final JLabel vTrx = new JLabel();
    private final JLabel vServices = new JLabel();
    private final JLabel vCash = new JLabel();
    private final JLabel vQris = new JLabel();
    private final JLabel vCommission = new JLabel();
    private final BarChart chart = new BarChart();

    private final SimpleTableModel dayModel = new SimpleTableModel("Tanggal", "Transaksi", "Layanan", "Cash", "QRIS", "Omzet")
            .types(LocalDate.class, Integer.class, Integer.class, Long.class, Long.class, Long.class);
    private final SimpleTableModel serviceModel = new SimpleTableModel("Layanan", "Kategori", "Jumlah", "Omzet", "Porsi")
            .types(String.class, String.class, Integer.class, Long.class, String.class);
    private final SimpleTableModel barberModel = new SimpleTableModel("Barber", "Layanan", "Omzet Layanan", "Komisi")
            .types(String.class, Integer.class, Long.class, Long.class);
    private final JTable dayTable = UI.table(dayModel);
    private final JTable serviceTable = UI.table(serviceModel);
    private final JTable barberTable = UI.table(barberModel);

    private final CardLayout cards = new CardLayout();
    private final JPanel cardPanel = new JPanel(cards);
    private final RoundButton[] tabButtons = new RoundButton[TABS.length];
    private int activeTab;

    public ReportsPage(AppContext ctx) {
        super(ctx);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        RoundButton print = new RoundButton("Cetak", RoundButton.Kind.SECONDARY);
        RoundButton export = new RoundButton("Ekspor CSV", RoundButton.Kind.SECONDARY);
        print.addActionListener(e -> print());
        export.addActionListener(e -> export());
        actions.add(print);
        actions.add(export);
        add(UI.pageHeader("Laporan", "Omzet, pelayanan, dan komisi barber pada periode yang dipilih.", actions), BorderLayout.NORTH);

        JPanel content = UI.transparent(new BorderLayout(0, 12));

        JPanel top = UI.vbox();
        Card pc = new Card(14, 12);
        pc.setLayout(new BorderLayout());
        pc.add(period, BorderLayout.WEST);
        pc.setAlignmentX(Component.LEFT_ALIGNMENT);
        pc.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        top.add(pc);
        top.add(UI.gap(0, 12));
        JPanel stats = new JPanel(new GridLayout(1, 6, 10, 0));
        stats.setOpaque(false);
        stats.setAlignmentX(Component.LEFT_ALIGNMENT);
        stats.add(mini("Omzet", vRevenue));
        stats.add(mini("Transaksi", vTrx));
        stats.add(mini("Layanan", vServices));
        stats.add(mini("Cash", vCash));
        stats.add(mini("QRIS", vQris));
        stats.add(mini("Komisi Barber", vCommission));
        stats.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));
        top.add(stats);
        top.add(UI.gap(0, 12));

        JPanel seg = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        seg.setOpaque(false);
        seg.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            tabButtons[i] = new RoundButton(TABS[i], i == 0 ? RoundButton.Kind.PRIMARY : RoundButton.Kind.SECONDARY);
            tabButtons[i].addActionListener(e -> selectTab(idx));
            seg.add(tabButtons[i]);
        }
        top.add(seg);
        content.add(top, BorderLayout.NORTH);

        // ---- isi tab
        UI.money(dayTable, 3, 4, 5);
        UI.right(dayTable, 1, 2);
        dayTable.getRowSorter().toggleSortOrder(0);
        UI.money(serviceTable, 3);
        UI.right(serviceTable, 2, 4);
        UI.money(barberTable, 2, 3);
        UI.right(barberTable, 1);

        JPanel daily = UI.transparent(new BorderLayout(0, 12));
        Card chartCard = new Card();
        chartCard.setLayout(new BorderLayout());
        chartCard.add(chart, BorderLayout.CENTER);
        chartCard.setPreferredSize(new Dimension(10, 210));
        daily.add(chartCard, BorderLayout.NORTH);
        daily.add(UI.scroll(dayTable), BorderLayout.CENTER);
        cardPanel.setOpaque(false);
        cardPanel.add(daily, "0");
        cardPanel.add(UI.scroll(serviceTable), "1");
        cardPanel.add(UI.scroll(barberTable), "2");
        content.add(cardPanel, BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);

        period.onChange(this::load);
    }

    private JPanel mini(String title, JLabel value) {
        Card c = new Card(12, 10);
        c.setLayout(new BorderLayout(0, 2));
        c.add(UI.label(title, Theme.bold(11.5f), Theme.MUTED), BorderLayout.NORTH);
        value.setFont(Theme.bold(16f));
        value.setForeground(Theme.TEXT);
        c.add(value, BorderLayout.CENTER);
        return c;
    }

    private void selectTab(int i) {
        activeTab = i;
        for (int k = 0; k < tabButtons.length; k++) {
            tabButtons[k].setKind(k == i ? RoundButton.Kind.PRIMARY : RoundButton.Kind.SECONDARY);
        }
        cards.show(cardPanel, Integer.toString(i));
    }

    @Override
    public void onShow() {
        load();
    }

    private void load() {
        if (!period.valid()) {
            return;
        }
        Dialogs.guard(this, () -> {
            LocalDate from = period.from();
            LocalDate to = period.to();
            ReportDao.Totals t = ReportDao.totals(from, to);
            vRevenue.setText(Fmt.rp(t.revenue));
            vTrx.setText(Integer.toString(t.transactionCount));
            vServices.setText(Integer.toString(t.serviceCount));
            vCash.setText(Fmt.rp(t.cash));
            vQris.setText(Fmt.rp(t.qris));
            vCommission.setText(Fmt.rp(t.commission));

            List<DaySummary> days = ReportDao.byDay(from, to);
            List<Object[]> dr = new ArrayList<>();
            for (DaySummary d : days) {
                dr.add(new Object[]{d.date, d.transactionCount, d.serviceCount, d.cash, d.qris, d.revenue});
            }
            dayModel.setRows(dr);
            List<String> labels = new ArrayList<>();
            List<Long> values = new ArrayList<>();
            long span = java.time.temporal.ChronoUnit.DAYS.between(from, to) + 1;
            if (span <= 62) {
                java.util.Map<LocalDate, Long> m = new java.util.HashMap<>();
                for (DaySummary d : days) {
                    m.put(d.date, d.revenue);
                }
                for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
                    labels.add(Fmt.dayMonthShort(d));
                    values.add(m.getOrDefault(d, 0L));
                }
            } else {
                for (DaySummary d : days) {
                    labels.add(Fmt.date(d.date));
                    values.add(d.revenue);
                }
            }
            chart.setData(labels, values);

            List<Object[]> sr = new ArrayList<>();
            for (ServiceSummary s : ReportDao.byService(from, to)) {
                String share = t.revenue == 0 ? "0%" : Math.round(s.revenue * 100.0 / t.revenue) + "%";
                sr.add(new Object[]{s.name, s.category, s.count, s.revenue, share});
            }
            serviceModel.setRows(sr);

            List<Object[]> br = new ArrayList<>();
            for (BarberSummary b : ReportDao.byBarber(from, to)) {
                br.add(new Object[]{b.barberName, b.serviceCount, b.revenue, b.commission});
            }
            barberModel.setRows(br);
        });
    }

    private JTable activeTable() {
        return activeTab == 0 ? dayTable : activeTab == 1 ? serviceTable : barberTable;
    }

    private String periodText() {
        return Fmt.date(period.from()) + " - " + Fmt.date(period.to());
    }

    private void print() {
        if (!period.valid()) {
            Dialogs.warn(this, "Periode tidak valid.");
            return;
        }
        try {
            activeTable().print(JTable.PrintMode.FIT_WIDTH,
                    new MessageFormat("Tansy Barbershop - Laporan " + TABS[activeTab] + " (" + periodText() + ")"),
                    new MessageFormat("Halaman {0}"));
        } catch (PrinterException e) {
            Dialogs.error(this, "Gagal mencetak: " + e.getMessage());
        } catch (java.awt.HeadlessException e) {
            Dialogs.error(this, "Pencetakan tidak tersedia pada lingkungan ini.");
        }
    }

    private void export() {
        if (!period.valid()) {
            Dialogs.warn(this, "Periode tidak valid.");
            return;
        }
        JTable t = activeTable();
        if (t.getRowCount() == 0) {
            Dialogs.info(this, "Tidak ada data untuk diekspor pada periode ini.");
            return;
        }
        String base = "laporan-" + TABS[activeTab].toLowerCase().replace(' ', '-') + ".csv";
        java.io.File f = UI.chooseFile(this, "Ekspor laporan", true, base, "File CSV", "csv");
        if (f == null) {
            return;
        }
        try {
            SimpleTableModel m = (SimpleTableModel) t.getModel();
            List<String[]> rows = new ArrayList<>();
            rows.add(new String[]{"Tansy Barbershop - " + TABS[activeTab], periodText()});
            String[] head = new String[m.getColumnCount()];
            for (int c = 0; c < head.length; c++) {
                head[c] = m.getColumnName(c);
            }
            rows.add(head);
            for (int r = 0; r < t.getRowCount(); r++) {
                int mr = t.convertRowIndexToModel(r);
                String[] row = new String[head.length];
                for (int c = 0; c < head.length; c++) {
                    Object v = m.getValueAt(mr, c);
                    row[c] = v instanceof LocalDate ? Fmt.date((LocalDate) v) : v == null ? "" : v.toString();
                }
                rows.add(row);
            }
            Csv.write(f, rows);
            Dialogs.success(this, "Laporan diekspor ke:\n" + f.getAbsolutePath()
                    + "\n\nAngka rupiah ditulis tanpa pemisah agar dapat dihitung di Excel.");
        } catch (java.io.IOException ex) {
            Dialogs.error(this, "Gagal menulis file: " + ex.getMessage());
        }
    }
}

package tansy.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import tansy.dao.ReportDao;
import tansy.dao.SettingsDao;
import tansy.model.BarberSummary;
import tansy.util.Fmt;

/** Perhitungan komisi barber per periode, dengan rincian layanan per barber. */
public class CommissionPage extends Page {

    private static final long serialVersionUID = 1L;

    private final PeriodBar period = new PeriodBar(LocalDate.now().withDayOfMonth(1), LocalDate.now());
    private final JLabel percentInfo = UI.muted(" ");
    private final SimpleTableModel barberModel = new SimpleTableModel("Barber", "Layanan", "Omzet Layanan", "Komisi", "Belum Direkap")
            .types(String.class, Integer.class, Long.class, Long.class, Long.class);
    private final JTable barberTable = UI.table(barberModel);
    private final SimpleTableModel itemModel = new SimpleTableModel("Waktu", "No. Struk", "Layanan", "Harga", "%", "Komisi", "Status")
            .types(java.time.LocalDateTime.class, String.class, String.class, Long.class, String.class, Long.class, String.class);
    private final JTable itemTable = UI.table(itemModel);
    private final JLabel detailTitle = UI.h2("Rincian Layanan");
    private final JLabel totals = UI.bold(" ");
    private List<BarberSummary> summaries = new ArrayList<>();

    public CommissionPage(AppContext ctx) {
        super(ctx);
        RoundButton payroll = new RoundButton("Buka Penggajian", RoundButton.Kind.PRIMARY);
        payroll.addActionListener(e -> ctx.navigate("payroll"));
        add(UI.pageHeader("Komisi Barber", "Komisi dihitung dari harga setiap layanan yang dikerjakan masing-masing barber.", payroll),
                BorderLayout.NORTH);

        JPanel content = UI.transparent(new BorderLayout(0, 12));
        JPanel top = UI.vbox();
        Card pc = new Card(14, 12);
        pc.setLayout(new BorderLayout(0, 8));
        pc.add(period, BorderLayout.NORTH);
        pc.add(percentInfo, BorderLayout.SOUTH);
        pc.setAlignmentX(Component.LEFT_ALIGNMENT);
        pc.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));
        top.add(pc);
        top.add(UI.gap(0, 12));

        UI.money(barberTable, 2, 3, 4);
        UI.right(barberTable, 1);
        barberTable.setRowHeight(38);
        JComponentSize.height(barberTable, 3);
        top.add(wrap(UI.scroll(barberTable), 170));
        top.add(UI.gap(0, 6));
        JPanel tot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        tot.setOpaque(false);
        tot.setAlignmentX(Component.LEFT_ALIGNMENT);
        tot.add(totals);
        top.add(tot);
        content.add(top, BorderLayout.NORTH);

        JPanel detail = UI.transparent(new BorderLayout(0, 8));
        detail.add(detailTitle, BorderLayout.NORTH);
        UI.money(itemTable, 3, 5);
        UI.right(itemTable, 4);
        UI.widths(itemTable, 130, 130, 180, 90, 50, 90, 150);
        itemTable.getRowSorter().toggleSortOrder(0);
        itemTable.getRowSorter().toggleSortOrder(0);
        detail.add(UI.scroll(itemTable), BorderLayout.CENTER);
        content.add(detail, BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);

        barberTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadItems();
            }
        });
        period.onChange(this::load);
    }

    private static JPanel wrap(JComponent c, int h) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(c, BorderLayout.CENTER);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setPreferredSize(new Dimension(10, h));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, h));
        return p;
    }

    /** Pembantu kecil agar tinggi area tabel mengikuti jumlah baris. */
    private static final class JComponentSize {

        static void height(JTable t, int rows) {
            t.setPreferredScrollableViewportSize(new Dimension(10, t.getRowHeight() * rows));
        }
    }

    @Override
    public void onShow() {
        percentInfo.setText("Persentase komisi saat ini: " + Fmt.percent(SettingsDao.commissionPercent())
                + "  (ubah di menu Pengaturan; hanya berlaku untuk transaksi baru)");
        load();
    }

    private void load() {
        if (!period.valid()) {
            return;
        }
        Dialogs.guard(this, () -> {
            summaries = ReportDao.byBarber(period.from(), period.to());
            List<Object[]> rows = new ArrayList<>();
            int n = 0;
            long omzet = 0;
            long komisi = 0;
            long belum = 0;
            for (BarberSummary s : summaries) {
                rows.add(new Object[]{s.barberName, s.serviceCount, s.revenue, s.commission, s.unpaidCommission});
                n += s.serviceCount;
                omzet += s.revenue;
                komisi += s.commission;
                belum += s.unpaidCommission;
            }
            barberModel.setRows(rows);
            totals.setText("Total: " + n + " layanan  •  Omzet " + Fmt.rp(omzet) + "  •  Komisi " + Fmt.rp(komisi)
                    + "  •  Belum direkap " + Fmt.rp(belum));
            if (!rows.isEmpty()) {
                barberTable.setRowSelectionInterval(0, 0);
            } else {
                itemModel.clear();
                detailTitle.setText("Rincian Layanan");
            }
        });
    }

    private void loadItems() {
        int v = barberTable.getSelectedRow();
        if (v < 0 || !period.valid()) {
            return;
        }
        int m = barberTable.convertRowIndexToModel(v);
        if (m >= summaries.size()) {
            return;
        }
        BarberSummary s = summaries.get(m);
        detailTitle.setText("Rincian Layanan – " + s.barberName);
        Dialogs.guard(this, () -> {
            List<Object[]> rows = new ArrayList<>();
            for (Object[] r : ReportDao.barberItems(s.barberId, period.from(), period.to())) {
                rows.add(new Object[]{r[0], r[1], r[2], r[3], Fmt.percent((java.math.BigDecimal) r[4]), r[5], r[6]});
            }
            itemModel.setRows(rows);
        });
    }
}

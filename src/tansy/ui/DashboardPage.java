package tansy.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import tansy.dao.ReportDao;
import tansy.model.BarberSummary;
import tansy.model.DaySummary;
import tansy.model.ServiceSummary;
import tansy.util.Fmt;

/** Dashboard owner: ringkasan pendapatan, pelayanan, dan kinerja barber. */
public class DashboardPage extends Page {

    private static final long serialVersionUID = 1L;

    private final JLabel todayRevenue = new JLabel();
    private final JLabel todayNote = UI.muted(" ");
    private final JLabel todayServices = new JLabel();
    private final JLabel todayServicesNote = UI.muted(" ");
    private final JLabel monthRevenue = new JLabel();
    private final JLabel monthNote = UI.muted(" ");
    private final JLabel unpaid = new JLabel();
    private final JLabel unpaidNote = UI.muted(" ");
    private final BarChart chart = new BarChart();
    private final SplitBar split = new SplitBar();
    private final SimpleTableModel barberModel = new SimpleTableModel("Barber", "Layanan", "Omzet", "Komisi")
            .types(String.class, Integer.class, Long.class, Long.class);
    private final SimpleTableModel serviceModel = new SimpleTableModel("Layanan", "Terjual", "Omzet")
            .types(String.class, Integer.class, Long.class);
    private final JLabel monthTitle = UI.h2("Kinerja Barber");

    public DashboardPage(AppContext ctx) {
        super(ctx);
        RoundButton refresh = new RoundButton("Muat Ulang", RoundButton.Kind.SECONDARY);
        refresh.addActionListener(e -> onShow());
        add(UI.pageHeader("Dashboard", Fmt.dateFull(LocalDate.now()), refresh), BorderLayout.NORTH);

        JPanel body = new ScrollPanel(new GridBagLayout());

        // ---- baris 1: kartu statistik
        JPanel stats = new JPanel(new GridLayout(1, 4, 14, 0));
        stats.setOpaque(false);
        stats.add(statCard("Omzet Hari Ini", todayRevenue, todayNote, Theme.ACCENT));
        stats.add(statCard("Pelayanan Hari Ini", todayServices, todayServicesNote, Theme.INFO));
        stats.add(statCard("Omzet Bulan Ini", monthRevenue, monthNote, Theme.SUCCESS));
        stats.add(statCard("Komisi Belum Dibayar", unpaid, unpaidNote, Theme.DANGER));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 14, 0);
        body.add(stats, c);

        // ---- baris 2: grafik + pembayaran
        JPanel mid = new JPanel(new GridBagLayout());
        mid.setOpaque(false);
        Card chartCard = new Card();
        chartCard.setLayout(new BorderLayout(0, 8));
        chartCard.add(UI.h2("Omzet 14 Hari Terakhir"), BorderLayout.NORTH);
        chartCard.add(chart, BorderLayout.CENTER);
        Card splitCard = new Card();
        splitCard.setLayout(new BorderLayout(0, 8));
        splitCard.add(UI.h2("Metode Pembayaran (Bulan Ini)"), BorderLayout.NORTH);
        splitCard.add(split, BorderLayout.CENTER);
        GridBagConstraints m1 = new GridBagConstraints();
        m1.gridx = 0;
        m1.weightx = 2;
        m1.weighty = 1;
        m1.fill = GridBagConstraints.BOTH;
        m1.insets = new Insets(0, 0, 0, 14);
        mid.add(chartCard, m1);
        GridBagConstraints m2 = new GridBagConstraints();
        m2.gridx = 1;
        m2.weightx = 1;
        m2.weighty = 1;
        m2.fill = GridBagConstraints.BOTH;
        mid.add(splitCard, m2);
        mid.setPreferredSize(new Dimension(10, 270));
        GridBagConstraints c2 = new GridBagConstraints();
        c2.gridx = 0;
        c2.gridy = 1;
        c2.weightx = 1;
        c2.weighty = 0.5;
        c2.fill = GridBagConstraints.BOTH;
        c2.insets = new Insets(0, 0, 14, 0);
        body.add(mid, c2);

        // ---- baris 3: tabel barber + layanan terlaris
        JPanel low = new JPanel(new GridLayout(1, 2, 14, 0));
        low.setOpaque(false);
        low.add(tableCard(monthTitle, barberModel, new int[]{2, 3}));
        low.add(tableCard(UI.h2("Layanan Terlaris (Bulan Ini)"), serviceModel, new int[]{2}));
        GridBagConstraints c3 = new GridBagConstraints();
        c3.gridx = 0;
        c3.gridy = 2;
        c3.weightx = 1;
        c3.weighty = 0.5;
        c3.fill = GridBagConstraints.BOTH;
        body.add(low, c3);

        add(UI.scrollPlain(body), BorderLayout.CENTER);
    }

    private JPanel statCard(String title, JLabel value, JLabel note, Color accent) {
        Card card = new Card(14, 14);
        card.setLayout(new BorderLayout(0, 4));
        JPanel top = UI.hbox();
        JComponent dot = new JComponent() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(accent);
                g2.fillOval(0, 4, 10, 10);
                g2.dispose();
            }
        };
        dot.setPreferredSize(new Dimension(18, 18));
        dot.setMaximumSize(new Dimension(18, 18));
        top.add(dot);
        top.add(UI.label(title, Theme.bold(12.5f), Theme.MUTED));
        card.add(top, BorderLayout.NORTH);
        value.setFont(Theme.bold(23f));
        value.setForeground(Theme.TEXT);
        card.add(value, BorderLayout.CENTER);
        card.add(note, BorderLayout.SOUTH);
        return card;
    }

    private JPanel tableCard(JLabel title, SimpleTableModel model, int[] moneyCols) {
        Card card = new Card();
        card.setLayout(new BorderLayout(0, 10));
        card.add(title, BorderLayout.NORTH);
        JTable t = UI.table(model);
        t.setRowHeight(34);
        UI.money(t, moneyCols);
        for (int i = 0; i < model.getColumnCount(); i++) {
            if (Integer.class.equals(model.getColumnClass(i))) {
                UI.right(t, i);
            }
        }
        card.add(UI.scroll(t), BorderLayout.CENTER);
        card.setPreferredSize(new Dimension(10, 230));
        return card;
    }

    @Override
    public void onShow() {
        Dialogs.guard(this, this::load);
    }

    private void load() {
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);

        ReportDao.Totals td = ReportDao.totals(today, today);
        todayRevenue.setText(Fmt.rp(td.revenue));
        todayNote.setText(td.transactionCount + " transaksi  •  QRIS " + Fmt.compact(td.qris));
        todayServices.setText(Integer.toString(td.serviceCount));
        todayServicesNote.setText("layanan dikerjakan hari ini");

        ReportDao.Totals mo = ReportDao.totals(monthStart, today);
        monthRevenue.setText(Fmt.rp(mo.revenue));
        monthNote.setText(mo.transactionCount + " transaksi  •  " + mo.serviceCount + " layanan");
        long unp = ReportDao.unpaidCommissionTotal();
        unpaid.setText(Fmt.rp(unp));
        unpaidNote.setText(unp == 0 ? "semua komisi sudah direkap" : "belum masuk rekap penggajian");

        // grafik 14 hari
        LocalDate start = today.minusDays(13);
        Map<LocalDate, Long> byDay = new HashMap<>();
        for (DaySummary d : ReportDao.byDay(start, today)) {
            byDay.put(d.date, d.revenue);
        }
        List<String> labels = new ArrayList<>();
        List<Long> values = new ArrayList<>();
        for (int i = 0; i < 14; i++) {
            LocalDate d = start.plusDays(i);
            labels.add(Fmt.dayMonthShort(d));
            values.add(byDay.getOrDefault(d, 0L));
        }
        chart.setData(labels, values);

        split.set(mo.cash, mo.qris);

        monthTitle.setText("Kinerja Barber (" + Fmt.monthName(today.getMonthValue()) + ")");
        List<Object[]> br = new ArrayList<>();
        for (BarberSummary b : ReportDao.byBarber(monthStart, today)) {
            br.add(new Object[]{b.barberName, b.serviceCount, b.revenue, b.commission});
        }
        barberModel.setRows(br);

        List<Object[]> sr = new ArrayList<>();
        int n = 0;
        for (ServiceSummary s : ReportDao.byService(monthStart, today)) {
            if (n++ >= 6) {
                break;
            }
            sr.add(new Object[]{s.name, s.count, s.revenue});
        }
        serviceModel.setRows(sr);
    }

    /** Batang bertumpuk Cash vs QRIS dengan legenda. */
    private static final class SplitBar extends JComponent {

        private static final long serialVersionUID = 1L;
        private long cash;
        private long qris;

        void set(long cash, long qris) {
            this.cash = cash;
            this.qris = qris;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            long total = cash + qris;
            int barY = 20;
            int barH = 18;
            g2.setColor(new Color(0xEEF0F3));
            g2.fillRoundRect(0, barY, w, barH, barH, barH);
            if (total > 0) {
                int cw = (int) Math.round(w * (cash / (double) total));
                g2.setClip(new java.awt.geom.RoundRectangle2D.Float(0, barY, w, barH, barH, barH));
                g2.setColor(Theme.SUCCESS);
                g2.fillRect(0, barY, cw, barH);
                g2.setColor(Theme.INFO);
                g2.fillRect(cw, barY, w - cw, barH);
                g2.setClip(null);
            }
            legend(g2, 0, 76, "Cash", cash, total, Theme.SUCCESS);
            legend(g2, 0, 150, "QRIS", qris, total, Theme.INFO);
            if (total == 0) {
                g2.setColor(Theme.MUTED);
                g2.setFont(Theme.plain(12f));
                g2.drawString("Belum ada transaksi bulan ini", 0, 14);
            }
            g2.dispose();
        }

        private void legend(Graphics2D g2, int x, int y, String name, long v, long total, Color c) {
            g2.setColor(c);
            g2.fillOval(x, y - 10, 10, 10);
            g2.setColor(Theme.MUTED);
            g2.setFont(Theme.bold(12.5f));
            g2.drawString(name, x + 18, y);
            g2.setColor(Theme.TEXT);
            g2.setFont(Theme.bold(18f));
            g2.drawString(Fmt.rp(v), x, y + 26);
            g2.setColor(Theme.MUTED);
            g2.setFont(Theme.plain(12f));
            int pct = total == 0 ? 0 : (int) Math.round(v * 100.0 / total);
            g2.drawString(pct + "% dari omzet", x, y + 44);
        }
    }
}

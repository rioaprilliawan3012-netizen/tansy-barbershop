package tansy.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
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
import tansy.dao.BarberDao;
import tansy.dao.PayrollDao;
import tansy.model.Barber;
import tansy.model.BarberSummary;
import tansy.model.Payroll;
import tansy.util.Fmt;

/** Rekap penggajian (komisi) barber: buat rekap per periode, tandai dibayar, lihat riwayat. */
public class PayrollPage extends Page {

    private static final long serialVersionUID = 1L;

    private final RoundCombo<Barber> barberCombo = new RoundCombo<>();
    private final PeriodBar period = new PeriodBar(LocalDate.now().withDayOfMonth(1), LocalDate.now());
    private final JLabel previewLabel = UI.muted(" ");
    private final RoundTextField note = new RoundTextField(18).hint("Catatan (opsional)");
    private final RoundButton createBtn = new RoundButton("Buat Rekap", RoundButton.Kind.PRIMARY);
    private final RoundCombo<String> statusFilter = new RoundCombo<>(new String[]{"Semua status", "Belum dibayar", "Sudah dibayar"});
    private final RoundCombo<Object> barberFilter = new RoundCombo<>();
    private final SimpleTableModel model = new SimpleTableModel("#", "Barber", "Periode", "Layanan", "Omzet", "Komisi", "Status", "Dibayar")
            .types(Integer.class, String.class, String.class, Integer.class, Long.class, Long.class, String.class, String.class);
    private final JTable table = UI.table(model);
    private final JLabel summary = UI.muted(" ");
    private List<Payroll> current = new ArrayList<>();
    private boolean loading;

    public PayrollPage(AppContext ctx) {
        super(ctx);
        add(UI.pageHeader("Penggajian Barber",
                "Rekap mengumpulkan layanan yang belum pernah direkap, sehingga satu layanan tidak mungkin dibayar dua kali.", null),
                BorderLayout.NORTH);

        JPanel content = UI.transparent(new BorderLayout(0, 12));

        // ---- kartu buat rekap
        Card create = new Card(14, 14);
        create.setLayout(new BorderLayout(0, 10));
        create.add(UI.h2("Buat Rekap Gaji"), BorderLayout.NORTH);
        JPanel rows = UI.vbox();
        JPanel r1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        r1.setOpaque(false);
        r1.setAlignmentX(Component.LEFT_ALIGNMENT);
        r1.add(UI.bold("Barber"));
        barberCombo.setPreferredSize(new Dimension(170, 36));
        r1.add(barberCombo);
        JPanel r1b = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        r1b.setOpaque(false);
        r1b.setAlignmentX(Component.LEFT_ALIGNMENT);
        r1b.add(period);
        JPanel r2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        r2.setOpaque(false);
        r2.setAlignmentX(Component.LEFT_ALIGNMENT);
        previewLabel.setFont(Theme.bold(13f));
        r2.add(previewLabel);
        JPanel r3 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        r3.setOpaque(false);
        r3.setAlignmentX(Component.LEFT_ALIGNMENT);
        r3.add(note);
        r3.add(createBtn);
        rows.add(r1);
        rows.add(UI.gap(0, 8));
        rows.add(r1b);
        rows.add(UI.gap(0, 8));
        rows.add(r2);
        rows.add(UI.gap(0, 8));
        rows.add(r3);
        create.add(rows, BorderLayout.CENTER);
        content.add(create, BorderLayout.NORTH);

        // ---- daftar rekap
        JPanel list = UI.transparent(new BorderLayout(0, 10));
        JPanel lh = UI.transparent(new BorderLayout());
        lh.add(UI.h2("Riwayat Rekap"), BorderLayout.WEST);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filters.setOpaque(false);
        barberFilter.setPreferredSize(new Dimension(160, 36));
        statusFilter.setPreferredSize(new Dimension(160, 36));
        filters.add(barberFilter);
        filters.add(statusFilter);
        lh.add(filters, BorderLayout.EAST);
        list.add(lh, BorderLayout.NORTH);

        UI.right(table, 0, 3);
        UI.money(table, 4, 5);
        UI.widths(table, 40, 110, 190, 70, 110, 110, 120, 140);
        table.getRowSorter().toggleSortOrder(0);
        table.getRowSorter().toggleSortOrder(0);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.rowAtPoint(e.getPoint()) >= 0) {
                    openDetail();
                }
            }
        });
        list.add(UI.scroll(table), BorderLayout.CENTER);

        JPanel foot = UI.transparent(new BorderLayout());
        foot.add(summary, BorderLayout.WEST);
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        RoundButton del = new RoundButton("Hapus Rekap", RoundButton.Kind.DANGER);
        RoundButton pay = new RoundButton("Tandai Dibayar", RoundButton.Kind.SUCCESS);
        RoundButton detail = new RoundButton("Lihat Rincian", RoundButton.Kind.PRIMARY);
        del.addActionListener(e -> delete());
        pay.addActionListener(e -> pay());
        detail.addActionListener(e -> openDetail());
        btns.add(del);
        btns.add(pay);
        btns.add(detail);
        foot.add(btns, BorderLayout.EAST);
        list.add(foot, BorderLayout.SOUTH);
        content.add(list, BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);

        barberCombo.addActionListener(e -> preview());
        period.onChange(this::preview);
        createBtn.addActionListener(e -> createPayroll());
        statusFilter.addActionListener(e -> load());
        barberFilter.addActionListener(e -> load());
    }

    @Override
    public void onShow() {
        loading = true;
        Barber keep = (Barber) barberCombo.getSelectedItem();
        List<Barber> all = BarberDao.listAll();
        barberCombo.setModel(new DefaultComboBoxModel<>(all.toArray(new Barber[0])));
        if (keep != null) {
            for (Barber b : all) {
                if (b.id == keep.id) {
                    barberCombo.setSelectedItem(b);
                }
            }
        }
        Object fk = barberFilter.getSelectedItem();
        List<Object> items = new ArrayList<>();
        items.add("Semua barber");
        items.addAll(all);
        barberFilter.setModel(new DefaultComboBoxModel<>(items.toArray()));
        if (fk instanceof Barber) {
            for (Object o : items) {
                if (o instanceof Barber && ((Barber) o).id == ((Barber) fk).id) {
                    barberFilter.setSelectedItem(o);
                }
            }
        }
        loading = false;
        preview();
        load();
    }

    private void preview() {
        if (loading) {
            return;
        }
        Barber b = (Barber) barberCombo.getSelectedItem();
        if (b == null || !period.valid()) {
            previewLabel.setText(period.valid() ? "Pilih barber." : "Periode tidak valid.");
            previewLabel.setForeground(Theme.DANGER);
            createBtn.setEnabled(false);
            return;
        }
        Dialogs.guard(this, () -> {
            BarberSummary s = PayrollDao.preview(b.id, period.from(), period.to());
            if (s.serviceCount == 0) {
                previewLabel.setText("Tidak ada layanan yang belum direkap untuk " + b.name + " pada periode ini.");
                previewLabel.setForeground(Theme.MUTED);
                createBtn.setEnabled(false);
            } else {
                previewLabel.setText(s.serviceCount + " layanan belum direkap  •  Omzet " + Fmt.rp(s.revenue)
                        + "  •  Komisi " + Fmt.rp(s.commission));
                previewLabel.setForeground(Theme.TEXT);
                createBtn.setEnabled(true);
            }
        });
    }

    private void createPayroll() {
        Barber b = (Barber) barberCombo.getSelectedItem();
        if (b == null || !period.valid()) {
            return;
        }
        Dialogs.guard(this, () -> {
            BarberSummary s = PayrollDao.preview(b.id, period.from(), period.to());
            if (!Dialogs.confirm(this, "Buat rekap gaji?", "Rekap untuk " + b.name + " periode " + Fmt.date(period.from()) + " - "
                    + Fmt.date(period.to()) + ":\n" + s.serviceCount + " layanan, komisi " + Fmt.rp(s.commission)
                    + ".\n\nLayanan ini akan dikunci ke dalam rekap.", "Buat Rekap")) {
                return;
            }
            int id = PayrollDao.create(b.id, period.from(), period.to(), note.getText(), ctx.user().id);
            note.setText("");
            preview();
            load();
            Payroll p = PayrollDao.get(id);
            if (p != null) {
                PayrollDetailDialog d = new PayrollDetailDialog(ctx.window(), p, ctx.user().id);
                d.setVisible(true);
                if (d.isChanged()) {
                    load();
                }
            }
        });
    }

    private void load() {
        if (loading) {
            return;
        }
        Object b = barberFilter.getSelectedItem();
        Integer barberId = b instanceof Barber ? ((Barber) b).id : null;
        int si = statusFilter.getSelectedIndex();
        String status = si == 1 ? "PENDING" : si == 2 ? "PAID" : null;
        Dialogs.guard(this, () -> {
            current = PayrollDao.list(barberId, status);
            List<Object[]> rows = new ArrayList<>();
            long pending = 0;
            long paid = 0;
            for (Payroll p : current) {
                rows.add(new Object[]{p.id, p.barberName, Fmt.date(p.periodStart) + " - " + Fmt.date(p.periodEnd), p.serviceCount,
                    p.revenue, p.commission, p.statusLabel(), p.isPaid() ? Fmt.dateTime(p.paidAt) : "-"});
                if (p.isPaid()) {
                    paid += p.commission;
                } else {
                    pending += p.commission;
                }
            }
            model.setRows(rows);
            summary.setText(current.size() + " rekap  •  Belum dibayar " + Fmt.rp(pending) + "  •  Sudah dibayar " + Fmt.rp(paid));
        });
    }

    private Payroll selected() {
        int v = table.getSelectedRow();
        if (v < 0) {
            return null;
        }
        int m = table.convertRowIndexToModel(v);
        return m < current.size() ? current.get(m) : null;
    }

    private void openDetail() {
        Payroll p = selected();
        if (p == null) {
            Dialogs.info(this, "Pilih satu rekap pada tabel terlebih dahulu.");
            return;
        }
        Dialogs.guard(this, () -> {
            PayrollDetailDialog d = new PayrollDetailDialog(ctx.window(), p, ctx.user().id);
            d.setVisible(true);
            if (d.isChanged()) {
                load();
            }
        });
    }

    private void pay() {
        Payroll p = selected();
        if (p == null) {
            Dialogs.info(this, "Pilih satu rekap pada tabel terlebih dahulu.");
            return;
        }
        if (p.isPaid()) {
            Dialogs.info(this, "Rekap ini sudah ditandai dibayar.");
            return;
        }
        if (Dialogs.confirm(this, "Tandai sudah dibayar?", "Komisi " + p.barberName + " sebesar " + Fmt.rp(p.commission)
                + " akan ditandai sudah dibayarkan.", "Ya, Sudah Dibayar")) {
            Dialogs.guard(this, () -> {
                PayrollDao.markPaid(p.id, ctx.user().id);
                load();
            });
        }
    }

    private void delete() {
        Payroll p = selected();
        if (p == null) {
            Dialogs.info(this, "Pilih satu rekap pada tabel terlebih dahulu.");
            return;
        }
        if (p.isPaid()) {
            Dialogs.info(this, "Rekap yang sudah dibayar tidak dapat dihapus.");
            return;
        }
        if (Dialogs.confirmDanger(this, "Hapus rekap?", "Rekap #" + p.id + " (" + p.barberName + ") akan dihapus, dan "
                + p.serviceCount + " layanan di dalamnya kembali berstatus belum direkap.", "Hapus Rekap")) {
            Dialogs.guard(this, () -> {
                PayrollDao.delete(p.id);
                preview();
                load();
            });
        }
    }
}

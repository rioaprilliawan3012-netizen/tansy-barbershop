package tansy.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.print.PrinterException;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.border.EmptyBorder;
import tansy.dao.PayrollDao;
import tansy.model.Payroll;
import tansy.util.Csv;
import tansy.util.Fmt;

/** Rincian satu rekap penggajian: cetak, ekspor, dan tandai dibayar. */
public class PayrollDetailDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private boolean changed;
    private final transient Payroll payroll;
    private final transient List<Object[]> detail;
    private final JTable table;
    private final int userId;

    public PayrollDetailDialog(Window owner, Payroll p, int userId) {
        super(owner, "Rincian Rekap Gaji", Dialog.ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        this.payroll = p;
        this.userId = userId;
        this.detail = PayrollDao.detail(p.id);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Theme.SURFACE);
        root.setBorder(new EmptyBorder(22, 26, 18, 26));

        JPanel head = UI.transparent(new BorderLayout());
        JPanel hl = UI.vbox();
        JLabel name = UI.label(p.barberName, Theme.bold(20f), Theme.TEXT);
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel per = UI.muted("Periode " + Fmt.date(p.periodStart) + " - " + Fmt.date(p.periodEnd) + "  •  Rekap #" + p.id);
        per.setAlignmentX(Component.LEFT_ALIGNMENT);
        hl.add(name);
        hl.add(UI.gap(0, 3));
        hl.add(per);
        head.add(hl, BorderLayout.WEST);
        head.add(p.isPaid() ? UI.badge("Sudah dibayar", Theme.SUCCESS, Theme.SUCCESS_SOFT)
                : UI.badge("Belum dibayar", Theme.ACCENT_PRESS, Theme.ACCENT_SOFT), BorderLayout.EAST);
        root.add(head, BorderLayout.NORTH);

        JPanel body = UI.vbox();
        JPanel info = UI.transparent(new GridBagLayout());
        info.setAlignmentX(Component.LEFT_ALIGNMENT);
        int r = 0;
        r = row(info, r, "Jumlah layanan", p.serviceCount + " layanan");
        r = row(info, r, "Omzet layanan", Fmt.rp(p.revenue));
        r = row(info, r, "Komisi yang dibayarkan", Fmt.rp(p.commission));
        r = row(info, r, "Dibuat", Fmt.dateTime(p.createdAt) + " oleh " + p.createdByName);
        if (p.isPaid()) {
            r = row(info, r, "Dibayar", Fmt.dateTime(p.paidAt) + (p.paidByName == null ? "" : " oleh " + p.paidByName));
        }
        if (p.note != null && !p.note.isEmpty()) {
            r = row(info, r, "Catatan", p.note);
        }
        body.add(info);
        body.add(UI.gap(0, 12));

        SimpleTableModel model = new SimpleTableModel("Tanggal", "No. Struk", "Layanan", "Harga", "%", "Komisi")
                .types(LocalDate.class, String.class, String.class, Long.class, String.class, Long.class);
        List<Object[]> rows = new ArrayList<>();
        for (Object[] d : detail) {
            rows.add(new Object[]{d[0], d[1], d[2], d[3], Fmt.percent((java.math.BigDecimal) d[4]), d[5]});
        }
        model.setRows(rows);
        table = UI.table(model);
        table.setAutoCreateRowSorter(false);
        UI.money(table, 3, 5);
        UI.right(table, 4);
        UI.widths(table, 90, 140, 180, 90, 50, 90);
        JComponent sp = UI.scroll(table);
        sp.setPreferredSize(new Dimension(700, 280));
        sp.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(sp);
        root.add(body, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new BorderLayout());
        buttons.setOpaque(false);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        RoundButton print = new RoundButton("Cetak Slip", RoundButton.Kind.SECONDARY);
        RoundButton export = new RoundButton("Ekspor CSV", RoundButton.Kind.SECONDARY);
        print.addActionListener(e -> print());
        export.addActionListener(e -> export());
        left.add(print);
        left.add(export);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        if (!p.isPaid()) {
            RoundButton pay = new RoundButton("Tandai Sudah Dibayar", RoundButton.Kind.SUCCESS);
            pay.addActionListener(e -> markPaid());
            right.add(pay);
        }
        RoundButton close = new RoundButton("Tutup", RoundButton.Kind.PRIMARY);
        close.addActionListener(e -> dispose());
        right.add(close);
        buttons.add(left, BorderLayout.WEST);
        buttons.add(right, BorderLayout.EAST);
        root.add(buttons, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(close);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setLocationRelativeTo(owner);
    }

    private static int row(JPanel p, int row, String k, String v) {
        GridBagConstraints a = new GridBagConstraints();
        a.gridx = 0;
        a.gridy = row;
        a.anchor = GridBagConstraints.WEST;
        a.insets = new Insets(0, 0, 4, 24);
        p.add(UI.muted(k), a);
        GridBagConstraints b = new GridBagConstraints();
        b.gridx = 1;
        b.gridy = row;
        b.anchor = GridBagConstraints.WEST;
        b.weightx = 1;
        b.insets = new Insets(0, 0, 4, 0);
        p.add(UI.bold(v), b);
        return row + 1;
    }

    private void markPaid() {
        if (!Dialogs.confirm(this, "Tandai sudah dibayar?", "Komisi " + payroll.barberName + " sebesar " + Fmt.rp(payroll.commission)
                + " akan ditandai sudah dibayarkan. Rekap yang sudah dibayar tidak dapat dihapus.", "Ya, Sudah Dibayar")) {
            return;
        }
        Dialogs.guard(this, () -> {
            PayrollDao.markPaid(payroll.id, userId);
            changed = true;
            dispose();
        });
    }

    private void print() {
        try {
            table.print(JTable.PrintMode.FIT_WIDTH,
                    new MessageFormat("Slip Komisi " + payroll.barberName + " (" + Fmt.date(payroll.periodStart) + " - "
                            + Fmt.date(payroll.periodEnd) + ") - Total " + Fmt.rp(payroll.commission)),
                    new MessageFormat("Tansy Barbershop - Halaman {0}"));
        } catch (PrinterException e) {
            Dialogs.error(this, "Gagal mencetak: " + e.getMessage());
        } catch (java.awt.HeadlessException e) {
            Dialogs.error(this, "Pencetakan tidak tersedia pada lingkungan ini.");
        }
    }

    private void export() {
        java.io.File f = UI.chooseFile(this, "Ekspor rincian rekap", true,
                "rekap-gaji-" + payroll.barberName.toLowerCase().replace(' ', '-') + "-" + payroll.id + ".csv", "File CSV", "csv");
        if (f == null) {
            return;
        }
        try {
            List<String[]> rows = new ArrayList<>();
            rows.add(new String[]{"Slip komisi " + payroll.barberName, "Periode " + Fmt.date(payroll.periodStart) + " - "
                + Fmt.date(payroll.periodEnd), "Total komisi", Long.toString(payroll.commission)});
            rows.add(new String[]{"Tanggal", "No. Struk", "Layanan", "Harga", "Persen", "Komisi"});
            for (Object[] d : detail) {
                rows.add(new String[]{Fmt.date((LocalDate) d[0]), (String) d[1], (String) d[2], d[3].toString(),
                    d[4].toString(), d[5].toString()});
            }
            Csv.write(f, rows);
            Dialogs.success(this, "Rincian diekspor ke:\n" + f.getAbsolutePath());
        } catch (java.io.IOException ex) {
            Dialogs.error(this, "Gagal menulis file: " + ex.getMessage());
        }
    }

    /** True bila status rekap berubah sehingga daftar perlu dimuat ulang. */
    public boolean isChanged() {
        return changed;
    }
}

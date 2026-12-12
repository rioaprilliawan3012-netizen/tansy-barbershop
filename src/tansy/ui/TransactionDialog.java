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
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.border.EmptyBorder;
import tansy.dao.TransactionDao;
import tansy.model.Transaction;
import tansy.model.TransactionItem;
import tansy.util.AppPaths;
import tansy.util.Fmt;

/** Rincian satu transaksi. Owner dapat membatalkan transaksi yang salah input. */
public class TransactionDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private boolean changed;

    public TransactionDialog(Window owner, Transaction t, boolean isOwner) {
        super(owner, "Detail Transaksi", Dialog.ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        final Transaction trx = t.items.isEmpty() ? TransactionDao.get(t.id) : t;

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Theme.SURFACE);
        root.setBorder(new EmptyBorder(22, 26, 18, 26));

        // ---- judul
        JPanel head = UI.transparent(new BorderLayout());
        JPanel hl = UI.vbox();
        JLabel inv = UI.label(trx.invoiceNo, Theme.bold(20f), Theme.TEXT);
        inv.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel when = UI.muted(Fmt.dateFull(trx.date) + ", pukul " + Fmt.TIME.format(trx.time));
        when.setAlignmentX(Component.LEFT_ALIGNMENT);
        hl.add(inv);
        hl.add(UI.gap(0, 3));
        hl.add(when);
        head.add(hl, BorderLayout.WEST);
        boolean qris = "QRIS".equals(trx.paymentMethod);
        head.add(UI.badge(trx.methodLabel(), qris ? Theme.INFO : Theme.SUCCESS, qris ? Theme.INFO_SOFT : Theme.SUCCESS_SOFT),
                BorderLayout.EAST);

        // ---- info + tabel
        JPanel body = UI.vbox();
        JPanel info = UI.transparent(new GridBagLayout());
        info.setAlignmentX(Component.LEFT_ALIGNMENT);
        int r = 0;
        r = infoRow(info, r, "Kasir", trx.cashierName);
        r = infoRow(info, r, "Pelanggan", trx.customerName == null || trx.customerName.isEmpty() ? "-" : trx.customerName);
        if (!qris && trx.cashReceived != null) {
            r = infoRow(info, r, "Uang diterima", Fmt.rp(trx.cashReceived));
            r = infoRow(info, r, "Kembalian", Fmt.rp(trx.changeAmount == null ? 0 : trx.changeAmount));
        }
        body.add(info);
        body.add(UI.gap(0, 12));

        List<Object[]> rows = new ArrayList<>();
        for (TransactionItem it : trx.items) {
            if (isOwner) {
                rows.add(new Object[]{it.serviceName, it.categoryName, it.barberName, it.price,
                    Fmt.percent(it.commissionPercent), it.commissionAmount});
            } else {
                rows.add(new Object[]{it.serviceName, it.categoryName, it.barberName, it.price});
            }
        }
        SimpleTableModel model = isOwner
                ? new SimpleTableModel("Layanan", "Kategori", "Barber", "Harga", "Komisi %", "Komisi")
                        .types(String.class, String.class, String.class, Long.class, String.class, Long.class)
                : new SimpleTableModel("Layanan", "Kategori", "Barber", "Harga")
                        .types(String.class, String.class, String.class, Long.class);
        model.setRows(rows);
        JTable table = UI.table(model);
        table.setAutoCreateRowSorter(false);
        if (isOwner) {
            UI.money(table, 3, 5);
            UI.right(table, 4);
        } else {
            UI.money(table, 3);
        }
        if (isOwner) {
            UI.widths(table, 190, 170, 100, 100, 80, 100);
        } else {
            UI.widths(table, 220, 190, 120, 110);
        }
        JComponent sp = UI.scroll(table);
        int h = Math.min(280, 46 + 37 * Math.max(1, trx.items.size()));
        sp.setPreferredSize(new Dimension(isOwner ? 740 : 640, h));
        sp.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(sp);
        body.add(UI.gap(0, 10));

        JPanel totalRow = UI.transparent(new BorderLayout());
        totalRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        totalRow.add(UI.label("Total pembayaran", Theme.bold(14f), Theme.MUTED), BorderLayout.WEST);
        totalRow.add(UI.label(Fmt.rp(trx.total), Theme.bold(22f), Theme.TEXT), BorderLayout.EAST);
        body.add(totalRow);

        root.add(head, BorderLayout.NORTH);
        root.add(body, BorderLayout.CENTER);

        // ---- tombol
        JPanel buttons = new JPanel(new BorderLayout());
        buttons.setOpaque(false);
        JPanel leftBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftBtns.setOpaque(false);
        if (isOwner) {
            RoundButton del = new RoundButton("Batalkan Transaksi", RoundButton.Kind.DANGER);
            del.addActionListener(e -> cancelTransaction(trx));
            leftBtns.add(del);
        }
        JPanel rightBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightBtns.setOpaque(false);
        if (qris) {
            RoundButton proof = new RoundButton("Lihat Bukti QRIS", RoundButton.Kind.SECONDARY);
            proof.addActionListener(e -> new ImageViewerDialog(this, "Bukti Pembayaran QRIS",
                    trx.invoiceNo + "  •  " + Fmt.rp(trx.total), AppPaths.resolve(trx.qrisProof)).setVisible(true));
            rightBtns.add(proof);
        }
        RoundButton receipt = new RoundButton("Lihat / Cetak Struk", RoundButton.Kind.SECONDARY);
        receipt.addActionListener(e -> new ReceiptDialog(this, trx, false).setVisible(true));
        RoundButton close = new RoundButton("Tutup", RoundButton.Kind.PRIMARY);
        close.addActionListener(e -> dispose());
        rightBtns.add(receipt);
        rightBtns.add(close);
        buttons.add(leftBtns, BorderLayout.WEST);
        buttons.add(rightBtns, BorderLayout.EAST);
        root.add(buttons, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(close);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setLocationRelativeTo(owner);
    }

    private static int infoRow(JPanel p, int row, String k, String v) {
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

    private void cancelTransaction(Transaction trx) {
        if (!Dialogs.confirmDanger(this, "Batalkan transaksi?",
                "Transaksi " + trx.invoiceNo + " senilai " + Fmt.rp(trx.total) + " akan dihapus permanen beserta bukti QRIS-nya. "
                + "Omzet dan komisi barber akan ikut berkurang. Tindakan ini tidak dapat dibatalkan.", "Ya, Batalkan")) {
            return;
        }
        Dialogs.guard(this, () -> {
            TransactionDao.delete(trx.id);
            changed = true;
            dispose();
        });
    }

    /** True bila transaksi dibatalkan sehingga daftar perlu dimuat ulang. */
    public boolean isChanged() {
        return changed;
    }
}

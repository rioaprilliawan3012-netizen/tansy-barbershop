package tansy.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import tansy.dao.BarberDao;
import tansy.dao.ServiceDao;
import tansy.dao.SettingsDao;
import tansy.dao.TransactionDao;
import tansy.model.Barber;
import tansy.model.CartItem;
import tansy.model.Category;
import tansy.model.Service;
import tansy.model.Transaction;
import tansy.util.AppPaths;
import tansy.util.Fmt;
import tansy.util.ProofStore;

/** Halaman kasir: pilih layanan + barber, hitung total, bayar Cash/QRIS, simpan, cetak struk. */
public class CashierPage extends Page {

    private static final long serialVersionUID = 1L;

    private final RoundCombo<Barber> defaultBarber = new RoundCombo<>();
    private final JPanel catalog = UI.vbox();
    private final SimpleTableModel cartModel = new SimpleTableModel("Layanan", "Barber", "Harga", "")
            .types(Object.class, Object.class, Long.class, String.class).editableColumns(1);
    private final JTable cartTable = UI.table(cartModel);
    private final RoundCombo<Barber> editorCombo = new RoundCombo<>();
    private final JLabel totalLabel = new JLabel("Rp0");
    private final JLabel countLabel = UI.muted("0 layanan");
    private final RoundTextField customerField = new RoundTextField(12).hint("Nama pelanggan (opsional)");
    private final CardLayout paymentCards = new CardLayout();
    private final JPanel paymentPanel = new JPanel(paymentCards);
    private final RoundButton cashBtn = new RoundButton("Cash", RoundButton.Kind.PRIMARY);
    private final RoundButton qrisBtn = new RoundButton("QRIS", RoundButton.Kind.SECONDARY);
    private final MoneyField cashField = new MoneyField(10);
    private final JLabel changeLabel = new JLabel("Rp0");
    private final JLabel changeCaption = UI.muted("Kembalian");
    private final JLabel proofLabel = UI.muted("Belum ada bukti");
    private final RoundButton viewProofBtn = new RoundButton("Lihat", RoundButton.Kind.GHOST);
    private final RoundButton saveBtn = new RoundButton("Simpan Transaksi", RoundButton.Kind.PRIMARY);
    private String method = "CASH";
    private File proofFile;
    private List<Barber> barbers = new ArrayList<>();

    public CashierPage(AppContext ctx) {
        super(ctx);
        buildUi();
    }

    private void buildUi() {
        // ---------------------------------------------------------------- kiri: katalog layanan
        JPanel left = UI.transparent(new BorderLayout(0, 0));
        JPanel head = UI.transparent(new BorderLayout(12, 0));
        JPanel titles = UI.vbox();
        JLabel t = UI.h1("Kasir");
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel d = UI.muted(Fmt.dateFull(LocalDate.now()));
        d.setAlignmentX(Component.LEFT_ALIGNMENT);
        titles.add(t);
        titles.add(UI.gap(0, 3));
        titles.add(d);
        head.add(titles, BorderLayout.WEST);
        JPanel pick = UI.transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pick.add(UI.bold("Barber default"));
        defaultBarber.setPreferredSize(new Dimension(170, 36));
        pick.add(defaultBarber);
        head.add(pick, BorderLayout.EAST);
        head.setBorder(new EmptyBorder(0, 0, 14, 0));
        left.add(head, BorderLayout.NORTH);

        JScrollPane catalogScroll = UI.scrollPlain(catalog);
        left.add(catalogScroll, BorderLayout.CENTER);

        // ---------------------------------------------------------------- kanan: pesanan
        Card right = new Card(14, 16);
        right.setLayout(new BorderLayout(0, 10));
        right.setPreferredSize(new Dimension(450, 10));

        JPanel rhead = UI.transparent(new BorderLayout());
        JPanel rt = UI.hbox();
        rt.add(UI.h2("Pesanan"));
        rt.add(UI.gap(8, 0));
        rt.add(countLabel);
        rhead.add(rt, BorderLayout.WEST);
        RoundButton clear = new RoundButton("Kosongkan", RoundButton.Kind.GHOST);
        clear.addActionListener(e -> clearCart());
        rhead.add(clear, BorderLayout.EAST);
        right.add(rhead, BorderLayout.NORTH);

        setupCartTable();
        JScrollPane cartScroll = UI.scroll(cartTable);
        cartScroll.setPreferredSize(new Dimension(10, 200));
        right.add(cartScroll, BorderLayout.CENTER);

        JPanel bottom = UI.vbox();
        customerField.setAlignmentX(Component.LEFT_ALIGNMENT);
        customerField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        bottom.add(customerField);
        bottom.add(UI.gap(0, 12));

        JPanel totalRow = UI.transparent(new BorderLayout());
        totalRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        totalRow.add(UI.label("Total Bayar", Theme.bold(14f), Theme.MUTED), BorderLayout.WEST);
        totalLabel.setFont(Theme.bold(26f));
        totalLabel.setForeground(Theme.TEXT);
        totalRow.add(totalLabel, BorderLayout.EAST);
        bottom.add(totalRow);
        bottom.add(UI.gap(0, 12));

        JPanel seg = new JPanel(new GridLayout(1, 2, 6, 0));
        seg.setOpaque(false);
        seg.setAlignmentX(Component.LEFT_ALIGNMENT);
        seg.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        seg.add(cashBtn);
        seg.add(qrisBtn);
        cashBtn.addActionListener(e -> setMethod("CASH"));
        qrisBtn.addActionListener(e -> setMethod("QRIS"));
        bottom.add(seg);
        bottom.add(UI.gap(0, 10));

        paymentPanel.setOpaque(false);
        paymentPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        paymentPanel.add(buildCashPanel(), "CASH");
        paymentPanel.add(buildQrisPanel(), "QRIS");
        paymentPanel.setPreferredSize(new Dimension(10, 128));
        paymentPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 128));
        bottom.add(paymentPanel);
        bottom.add(UI.gap(0, 12));

        saveBtn.setFont(Theme.bold(15f));
        saveBtn.setPreferredSize(new Dimension(10, 46));
        saveBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        saveBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        saveBtn.addActionListener(e -> save());
        bottom.add(saveBtn);
        right.add(bottom, BorderLayout.SOUTH);

        JPanel center = UI.transparent(new BorderLayout(18, 0));
        center.add(left, BorderLayout.CENTER);
        center.add(right, BorderLayout.EAST);
        add(center, BorderLayout.CENTER);

        cashField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                updateChange();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                updateChange();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                updateChange();
            }
        });
        refreshTotals();
    }

    private JPanel buildCashPanel() {
        JPanel p = UI.vbox();
        JPanel row = UI.transparent(new BorderLayout(10, 0));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        row.add(UI.bold("Uang diterima"), BorderLayout.WEST);
        cashField.setHorizontalAlignment(SwingConstants.RIGHT);
        cashField.setFont(Theme.bold(15f));
        cashField.hint("0");
        row.add(cashField, BorderLayout.CENTER);
        p.add(row);
        p.add(UI.gap(0, 8));
        JPanel quick = new JPanel(new GridLayout(1, 3, 6, 0));
        quick.setOpaque(false);
        quick.setAlignmentX(Component.LEFT_ALIGNMENT);
        quick.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        RoundButton exact = new RoundButton("Uang Pas", RoundButton.Kind.SECONDARY);
        RoundButton b50 = new RoundButton("50.000", RoundButton.Kind.SECONDARY);
        RoundButton b100 = new RoundButton("100.000", RoundButton.Kind.SECONDARY);
        exact.addActionListener(e -> cashField.setValue(total()));
        b50.addActionListener(e -> cashField.setValue(50_000));
        b100.addActionListener(e -> cashField.setValue(100_000));
        quick.add(exact);
        quick.add(b50);
        quick.add(b100);
        p.add(quick);
        p.add(UI.gap(0, 8));
        JPanel chg = UI.transparent(new BorderLayout());
        chg.setAlignmentX(Component.LEFT_ALIGNMENT);
        chg.add(changeCaption, BorderLayout.WEST);
        changeLabel.setFont(Theme.bold(17f));
        chg.add(changeLabel, BorderLayout.EAST);
        p.add(chg);
        return p;
    }

    private JPanel buildQrisPanel() {
        JPanel p = UI.vbox();
        JLabel info = UI.muted("Pelanggan membayar ke satu kode QRIS toko.");
        info.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(info);
        p.add(UI.gap(0, 8));
        JPanel row1 = new JPanel(new GridLayout(1, 3, 6, 0));
        row1.setOpaque(false);
        row1.setAlignmentX(Component.LEFT_ALIGNMENT);
        row1.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        RoundButton show = new RoundButton("Tampilkan QRIS", RoundButton.Kind.SECONDARY);
        RoundButton attach = new RoundButton("Pilih Bukti", RoundButton.Kind.SECONDARY);
        RoundButton paste = new RoundButton("Tempel", RoundButton.Kind.SECONDARY);
        paste.setToolTipText("Tempel tangkapan layar dari clipboard");
        show.addActionListener(e -> showQris());
        attach.addActionListener(e -> chooseProof());
        paste.addActionListener(e -> pasteProof());
        row1.add(show);
        row1.add(attach);
        row1.add(paste);
        p.add(row1);
        p.add(UI.gap(0, 8));
        JPanel row2 = UI.transparent(new BorderLayout(6, 0));
        row2.setAlignmentX(Component.LEFT_ALIGNMENT);
        row2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        proofLabel.setFont(Theme.plain(12.5f));
        row2.add(proofLabel, BorderLayout.CENTER);
        viewProofBtn.setVisible(false);
        viewProofBtn.addActionListener(e -> {
            if (proofFile != null) {
                new ImageViewerDialog(ctx.window(), "Bukti Pembayaran QRIS", null, proofFile).setVisible(true);
            }
        });
        row2.add(viewProofBtn, BorderLayout.EAST);
        p.add(row2);
        return p;
    }

    // ------------------------------------------------------------------ tabel pesanan

    private void setupCartTable() {
        cartTable.setAutoCreateRowSorter(false);
        cartTable.setRowHeight(40);
        cartTable.getTableHeader().setReorderingAllowed(false);
        UI.money(cartTable, 2);
        UI.widths(cartTable, 150, 100, 80, 30);

        DefaultCellEditor ed = new DefaultCellEditor(editorCombo);
        ed.setClickCountToStart(1);
        cartTable.getColumnModel().getColumn(1).setCellEditor(ed);
        cartTable.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean sel, boolean focus, int row, int col) {
                super.getTableCellRendererComponent(table, value, sel, false, row, col);
                setBorder(new EmptyBorder(0, 12, 0, 22));
                setBackground(sel ? Theme.ACCENT_SOFT : Theme.SURFACE);
                setForeground(Theme.TEXT);
                setToolTipText("Klik untuk mengganti barber");
                return this;
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.MUTED);
                g2.setStroke(new java.awt.BasicStroke(1.6f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                int cx = getWidth() - 12;
                int cy = getHeight() / 2;
                Path2D p = new Path2D.Float();
                p.moveTo(cx - 3.5, cy - 1.5);
                p.lineTo(cx, cy + 2);
                p.lineTo(cx + 3.5, cy - 1.5);
                g2.draw(p);
                g2.dispose();
            }
        });
        cartTable.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean sel, boolean focus, int row, int col) {
                super.getTableCellRendererComponent(table, "×", sel, false, row, col);
                setHorizontalAlignment(SwingConstants.CENTER);
                setFont(Theme.bold(18f));
                setForeground(Theme.DANGER);
                setBackground(sel ? Theme.ACCENT_SOFT : Theme.SURFACE);
                setBorder(null);
                setToolTipText("Hapus layanan ini");
                return this;
            }
        });
        cartTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = cartTable.rowAtPoint(e.getPoint());
                int col = cartTable.columnAtPoint(e.getPoint());
                if (row >= 0 && col == 3) {
                    if (cartTable.isEditing()) {
                        cartTable.getCellEditor().stopCellEditing();
                    }
                    cartModel.removeRow(row);
                    refreshTotals();
                }
            }
        });
        cartTable.getInputMap(JComponent.WHEN_FOCUSED).put(javax.swing.KeyStroke.getKeyStroke("DELETE"), "removeRow");
        cartTable.getActionMap().put("removeRow", new javax.swing.AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                int r = cartTable.getSelectedRow();
                if (r >= 0 && !cartTable.isEditing()) {
                    cartModel.removeRow(r);
                    refreshTotals();
                }
            }
        });
    }

    // ------------------------------------------------------------------ data

    @Override
    public void onShow() {
        loadBarbers();
        loadCatalog();
    }

    private void loadBarbers() {
        barbers = BarberDao.listActive();
        Barber keep = (Barber) defaultBarber.getSelectedItem();
        defaultBarber.setModel(new DefaultComboBoxModel<>(barbers.toArray(new Barber[0])));
        Integer prefer = keep != null ? Integer.valueOf(keep.id) : ctx.user().barberId;
        for (Barber b : barbers) {
            if (prefer != null && b.id == prefer) {
                defaultBarber.setSelectedItem(b);
                break;
            }
        }
        editorCombo.setModel(new DefaultComboBoxModel<>(barbers.toArray(new Barber[0])));
    }

    private void loadCatalog() {
        catalog.removeAll();
        List<Service> services = ServiceDao.listActive();
        List<Category> cats = ServiceDao.categories();
        boolean any = false;
        for (Category c : cats) {
            List<Service> in = new ArrayList<>();
            for (Service s : services) {
                if (s.categoryId == c.id) {
                    in.add(s);
                }
            }
            if (in.isEmpty()) {
                continue;
            }
            any = true;
            JLabel title = UI.label(c.name.toUpperCase(), Theme.bold(11.5f), Theme.MUTED);
            title.setAlignmentX(Component.LEFT_ALIGNMENT);
            title.setBorder(new EmptyBorder(0, 2, 8, 0));
            catalog.add(title);
            JPanel grid = new JPanel(new GridLayout(0, 3, 10, 10));
            grid.setOpaque(false);
            grid.setAlignmentX(Component.LEFT_ALIGNMENT);
            for (Service s : in) {
                grid.add(new ServiceTile(s));
            }
            int rows = (in.size() + 2) / 3;
            for (int i = in.size(); i < rows * 3; i++) {
                JPanel filler = new JPanel();
                filler.setOpaque(false);
                grid.add(filler);
            }
            grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, rows * 80 + (rows - 1) * 10));
            catalog.add(grid);
            catalog.add(UI.gap(0, 18));
        }
        if (!any) {
            catalog.add(UI.muted("Belum ada layanan aktif. Owner dapat menambahkannya di menu Data Layanan."));
        }
        catalog.revalidate();
        catalog.repaint();
    }

    private void addService(Service s) {
        Barber b = (Barber) defaultBarber.getSelectedItem();
        if (b == null) {
            Dialogs.warn(this, "Belum ada barber aktif. Owner perlu menambahkan atau mengaktifkan barber terlebih dahulu.");
            return;
        }
        cartModel.addRow(new Object[]{s, b, s.price, ""});
        int last = cartModel.getRowCount() - 1;
        cartTable.scrollRectToVisible(cartTable.getCellRect(last, 0, true));
        refreshTotals();
    }

    private void clearCart() {
        if (cartTable.isEditing()) {
            cartTable.getCellEditor().cancelCellEditing();
        }
        cartModel.clear();
        refreshTotals();
    }

    private long total() {
        long t = 0;
        for (Object[] r : cartModel.rows()) {
            t += (Long) r[2];
        }
        return t;
    }

    private void refreshTotals() {
        long t = total();
        totalLabel.setText(Fmt.rp(t));
        int n = cartModel.getRowCount();
        countLabel.setText(n + " layanan");
        updateChange();
    }

    private void updateChange() {
        long t = total();
        long paid = cashField.getValue();
        if (paid <= 0) {
            changeCaption.setText("Kembalian");
            changeLabel.setText("-");
            changeLabel.setForeground(Theme.MUTED);
        } else if (paid >= t) {
            changeCaption.setText("Kembalian");
            changeLabel.setText(Fmt.rp(paid - t));
            changeLabel.setForeground(Theme.SUCCESS);
        } else {
            changeCaption.setText("Kurang");
            changeLabel.setText(Fmt.rp(t - paid));
            changeLabel.setForeground(Theme.DANGER);
        }
    }

    // ------------------------------------------------------------------ pembayaran

    private void setMethod(String m) {
        method = m;
        boolean cash = "CASH".equals(m);
        cashBtn.setKind(cash ? RoundButton.Kind.PRIMARY : RoundButton.Kind.SECONDARY);
        qrisBtn.setKind(cash ? RoundButton.Kind.SECONDARY : RoundButton.Kind.PRIMARY);
        paymentCards.show(paymentPanel, m);
        cashBtn.repaint();
        qrisBtn.repaint();
    }

    private void showQris() {
        String path = SettingsDao.get(SettingsDao.QRIS_IMAGE, "");
        File f = AppPaths.resolve(path);
        if (f == null) {
            Dialogs.info(this, "Gambar kode QRIS toko belum diatur. Owner dapat mengunggahnya di menu Pengaturan.");
            return;
        }
        new ImageViewerDialog(ctx.window(), "Kode QRIS Tansy Barbershop",
                "Tunjukkan kode ini kepada pelanggan. Total: " + Fmt.rp(total()), f).setVisible(true);
    }

    private void chooseProof() {
        File f = UI.chooseFile(this, "Pilih bukti pembayaran QRIS", false, null, "Gambar", "png", "jpg", "jpeg", "bmp", "gif");
        if (f == null) {
            return;
        }
        if (!ProofStore.isImage(f)) {
            Dialogs.warn(this, "Bukti pembayaran harus berupa gambar (PNG, JPG, JPEG, BMP, GIF).");
            return;
        }
        if (f.length() > 15L * 1024 * 1024) {
            Dialogs.warn(this, "Ukuran gambar maksimal 15 MB.");
            return;
        }
        setProof(f, f.getName());
    }

    private void pasteProof() {
        try {
            Transferable tr = Toolkit.getDefaultToolkit().getSystemClipboard().getContents(null);
            if (tr == null || !tr.isDataFlavorSupported(DataFlavor.imageFlavor)) {
                Dialogs.info(this, "Clipboard tidak berisi gambar. Salin tangkapan layar bukti pembayaran terlebih dahulu.");
                return;
            }
            java.awt.Image im = (java.awt.Image) tr.getTransferData(DataFlavor.imageFlavor);
            BufferedImage bi = new BufferedImage(im.getWidth(null), im.getHeight(null), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = bi.createGraphics();
            g.drawImage(im, 0, 0, Color.WHITE, null);
            g.dispose();
            File tmp = File.createTempFile("bukti-qris-", ".png");
            tmp.deleteOnExit();
            ImageIO.write(bi, "png", tmp);
            setProof(tmp, "Tangkapan layar dari clipboard");
        } catch (IOException | java.awt.datatransfer.UnsupportedFlavorException | IllegalStateException ex) {
            Dialogs.error(this, "Gagal membaca clipboard: " + ex.getMessage());
        }
    }

    private void setProof(File f, String label) {
        proofFile = f;
        proofLabel.setText("✓ " + label);
        proofLabel.setForeground(Theme.SUCCESS);
        viewProofBtn.setVisible(true);
    }

    private void resetProof() {
        proofFile = null;
        proofLabel.setText("Belum ada bukti");
        proofLabel.setForeground(Theme.MUTED);
        viewProofBtn.setVisible(false);
    }

    // ------------------------------------------------------------------ simpan

    private void save() {
        if (cartTable.isEditing()) {
            cartTable.getCellEditor().stopCellEditing();
        }
        if (cartModel.getRowCount() == 0) {
            Dialogs.warn(this, "Pilih minimal satu layanan terlebih dahulu.");
            return;
        }
        long total = total();
        Long cash = null;
        File proof = null;
        if ("CASH".equals(method)) {
            long paid = cashField.getValue();
            if (paid < total) {
                Dialogs.warn(this, "Uang yang diterima (" + Fmt.rp(paid) + ") kurang dari total " + Fmt.rp(total) + ".");
                cashField.requestFocusInWindow();
                return;
            }
            cash = paid;
        } else {
            if (proofFile == null) {
                Dialogs.warn(this, "Lampirkan bukti pembayaran QRIS (tangkapan layar) sebelum menyimpan.");
                return;
            }
            proof = proofFile;
        }
        List<CartItem> cart = new ArrayList<>();
        for (Object[] r : cartModel.rows()) {
            cart.add(new CartItem((Service) r[0], (Barber) r[1]));
        }
        final Long cashFinal = cash;
        final File proofFinal = proof;
        Dialogs.guard(this, () -> {
            Transaction t = TransactionDao.save(ctx.user().id, customerField.getText(), method, cart, cashFinal, proofFinal);
            resetForm();
            new ReceiptDialog(ctx.window(), t, true).setVisible(true);
        });
    }

    private void resetForm() {
        cartModel.clear();
        customerField.setText("");
        cashField.setText("");
        resetProof();
        setMethod("CASH");
        refreshTotals();
    }

    // ------------------------------------------------------------------ kartu layanan

    private final class ServiceTile extends JButton {

        private static final long serialVersionUID = 1L;
        private final Service service;

        ServiceTile(Service s) {
            this.service = s;
            setRolloverEnabled(true);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(150, 80));
            addActionListener(e -> addService(service));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            boolean hot = getModel().isRollover();
            boolean press = getModel().isPressed();
            RoundRectangle2D r = new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 2, 24, 24);
            g2.setColor(press ? Theme.ACCENT_SOFT : Theme.SURFACE);
            g2.fill(r);
            g2.setColor(hot ? Theme.ACCENT : Theme.BORDER);
            g2.setStroke(new java.awt.BasicStroke(hot ? 1.8f : 1f));
            g2.draw(r);
            g2.setFont(Theme.bold(13.5f));
            g2.setColor(Theme.TEXT);
            java.awt.FontMetrics fm = g2.getFontMetrics();
            String name = clip(service.name, fm, getWidth() - 28);
            g2.drawString(name, 14, 30);
            g2.setFont(Theme.bold(15f));
            g2.setColor(Theme.ACCENT_PRESS);
            g2.drawString(Fmt.rp(service.price), 14, getHeight() - 20);
            g2.dispose();
        }

        private String clip(String s, java.awt.FontMetrics fm, int max) {
            if (fm.stringWidth(s) <= max) {
                return s;
            }
            String t = s;
            while (t.length() > 1 && fm.stringWidth(t + "...") > max) {
                t = t.substring(0, t.length() - 1);
            }
            return t + "...";
        }
    }
}

package tansy.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import javax.swing.ButtonGroup;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import tansy.dao.SettingsDao;
import tansy.db.DataException;
import tansy.model.User;

/** Jendela utama: menu samping + halaman konten sesuai peran pengguna. */
public class MainFrame extends JFrame implements AppContext {

    private static final long serialVersionUID = 1L;

    private final transient User user;
    private final transient Runnable onLogout;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final transient Map<String, NavButton> navButtons = new LinkedHashMap<>();
    private final transient Map<String, Page> pages = new LinkedHashMap<>();
    private final transient Map<String, Function<AppContext, Page>> factories = new LinkedHashMap<>();
    private final ButtonGroup group = new ButtonGroup();
    private final JLabel shopLabel = UI.label(" ", Theme.plain(11.5f), new Color(0x7C8494));
    private String currentKey;

    public MainFrame(User user, Runnable onLogout) {
        super("Tansy Barbershop");
        this.user = user;
        this.onLogout = onLogout;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1180, 720));

        JPanel root = new JPanel(new BorderLayout());
        root.add(buildSidebar(), BorderLayout.WEST);
        content.setBackground(Theme.BG);
        root.add(content, BorderLayout.CENTER);
        setContentPane(root);

        if (user.isOwner()) {
            register("dashboard", "Dashboard", "dashboard", DashboardPage::new);
            register("history", "Riwayat Transaksi", "history", HistoryPage::new);
            register("reports", "Laporan", "reports", ReportsPage::new);
            register("commission", "Komisi Barber", "commission", CommissionPage::new);
            register("payroll", "Penggajian", "payroll", PayrollPage::new);
            register("barbers", "Data Barber", "barbers", BarbersPage::new);
            register("services", "Data Layanan", "services", ServicesPage::new);
            register("settings", "Pengaturan", "settings", SettingsPage::new);
        } else {
            register("cashier", "Kasir", "cashier", CashierPage::new);
            register("history", "Riwayat Transaksi", "history", HistoryPage::new);
        }
        settingsChanged();
        setSize(1360, 820);
        setLocationRelativeTo(null);
        navigate(user.isOwner() ? "dashboard" : "cashier");
    }

    private JPanel buildSidebar() {
        JPanel side = new JPanel() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(Theme.SIDEBAR);
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        side.setLayout(new BorderLayout());
        side.setPreferredSize(new Dimension(244, 10));
        side.setBorder(new EmptyBorder(22, 16, 16, 16));

        JPanel top = UI.vbox();
        JPanel brand = UI.hbox();
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.add(new LogoMark(40));
        brand.add(UI.gap(12, 0));
        JPanel names = UI.vbox();
        JLabel n = UI.label("Tansy", Theme.bold(20f), Color.WHITE);
        n.setAlignmentX(Component.LEFT_ALIGNMENT);
        shopLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        names.add(n);
        names.add(shopLabel);
        brand.add(names);
        top.add(brand);
        top.add(UI.gap(0, 26));
        JPanel nav = UI.vbox();
        nav.setName("nav");
        nav.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(nav);
        side.add(top, BorderLayout.NORTH);
        navPanel = nav;

        JPanel bottom = UI.vbox();
        JPanel card = new JPanel(new BorderLayout(10, 0)) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.SIDEBAR_HOVER);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(10, 10, 10, 10));
        card.add(avatar(), BorderLayout.WEST);
        JPanel who = UI.vbox();
        JLabel nm = UI.label(user.fullName, Theme.bold(13f), Color.WHITE);
        nm.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel rl = UI.label(user.roleLabel(), Theme.plain(11.5f), Theme.SIDEBAR_TEXT);
        rl.setAlignmentX(Component.LEFT_ALIGNMENT);
        who.add(nm);
        who.add(rl);
        card.add(who, BorderLayout.CENTER);
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        bottom.add(card);
        bottom.add(UI.gap(0, 8));

        bottom.add(darkButton("Ubah Password", () -> new PasswordDialog(this, user, true).showDialog()));
        bottom.add(UI.gap(0, 2));
        bottom.add(darkButton("Keluar", this::logout));
        side.add(bottom, BorderLayout.SOUTH);
        return side;
    }

    private JPanel navPanel;

    private JComponent darkButton(String text, Runnable action) {
        JComponent b = new NavButton(text, text.startsWith("Keluar") ? "logout" : "settings") {
            private static final long serialVersionUID = 1L;
        };
        ((NavButton) b).setPreferredSize(new Dimension(212, 38));
        ((NavButton) b).setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        ((NavButton) b).addActionListener(e -> {
            ((NavButton) b).setSelected(false);
            action.run();
        });
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        return b;
    }

    private JComponent avatar() {
        JComponent c = new JComponent() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(Theme.ACCENT);
                g2.fillOval(0, 0, 36, 36);
                g2.setColor(new Color(0x2A1E00));
                g2.setFont(Theme.bold(16f));
                String s = user.fullName.isEmpty() ? "?" : user.fullName.substring(0, 1).toUpperCase();
                java.awt.FontMetrics fm = g2.getFontMetrics();
                g2.drawString(s, (36 - fm.stringWidth(s)) / 2, (36 - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        };
        c.setPreferredSize(new Dimension(36, 36));
        return c;
    }

    private void register(String key, String label, String icon, Function<AppContext, Page> factory) {
        factories.put(key, factory);
        NavButton b = new NavButton(label, icon);
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.addActionListener(e -> navigate(key));
        group.add(b);
        navButtons.put(key, b);
        navPanel.add(b);
        navPanel.add(UI.gap(0, 3));
    }

    // ------------------------------------------------------------------ AppContext

    @Override
    public User user() {
        return user;
    }

    @Override
    public Window window() {
        return this;
    }

    @Override
    public void navigate(String key) {
        Function<AppContext, Page> f = factories.get(key);
        if (f == null) {
            return;
        }
        try {
            Page p = pages.get(key);
            if (p == null) {
                p = f.apply(this);
                pages.put(key, p);
                content.add(p, key);
            }
            NavButton b = navButtons.get(key);
            if (b != null) {
                b.setSelected(true);
            }
            currentKey = key;
            p.onShow();
            cards.show(content, key);
            content.revalidate();
            content.repaint();
        } catch (DataException e) {
            Dialogs.error(this, e.getMessage());
        }
    }

    @Override
    public void settingsChanged() {
        try {
            shopLabel.setText(SettingsDao.get(SettingsDao.SHOP_NAME, "Tansy Barbershop"));
        } catch (DataException e) {
            shopLabel.setText("Tansy Barbershop");
        }
    }

    public String currentKey() {
        return currentKey;
    }

    private void logout() {
        if (Dialogs.confirm(this, "Keluar dari aplikasi?", "Anda akan kembali ke halaman masuk.", "Keluar")) {
            onLogout.run();
            dispose();
        }
    }

}

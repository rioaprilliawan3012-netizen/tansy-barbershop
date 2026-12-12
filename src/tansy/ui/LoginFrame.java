package tansy.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.util.function.Consumer;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import tansy.dao.UserDao;
import tansy.db.DataException;
import tansy.model.User;

/** Jendela masuk. */
public class LoginFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final RoundTextField username = new RoundTextField(20).hint("Username");
    private final RoundPasswordField password = new RoundPasswordField(20).hint("Password");
    private final JLabel error = new JLabel(" ");
    private final RoundButton loginBtn = new RoundButton("Masuk", RoundButton.Kind.PRIMARY);
    private final transient Consumer<User> onSuccess;

    public LoginFrame(Consumer<User> onSuccess) {
        super("Tansy Barbershop - Masuk");
        this.onSuccess = onSuccess;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout());
        root.add(brandPanel(), BorderLayout.WEST);
        root.add(formPanel(), BorderLayout.CENTER);
        setContentPane(root);
        getRootPane().setDefaultButton(loginBtn);
        setSize(860, 520);
        setLocationRelativeTo(null);
    }

    private JPanel brandPanel() {
        JPanel p = new JPanel() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.SIDEBAR);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(Theme.alpha(Theme.ACCENT, 28));
                g2.fillOval(-120, getHeight() - 220, 340, 340);
                g2.setColor(Theme.alpha(Theme.ACCENT, 16));
                g2.fillOval(getWidth() - 140, -90, 260, 260);
                g2.dispose();
            }
        };
        p.setLayout(new GridBagLayout());
        p.setPreferredSize(new Dimension(380, 520));
        JPanel in = UI.vbox();
        LogoMark logo = new LogoMark(64);
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);
        in.add(logo);
        in.add(UI.gap(0, 22));
        JLabel t = UI.label("Tansy", Theme.bold(40f), Color.WHITE);
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        in.add(t);
        JLabel s = UI.label("Barbershop", Theme.bold(18f), Theme.ACCENT);
        s.setAlignmentX(Component.LEFT_ALIGNMENT);
        in.add(s);
        in.add(UI.gap(0, 18));
        JLabel d = UI.label("<html>Sistem Informasi Manajemen<br>kasir, komisi barber, dan laporan usaha.</html>",
                Theme.plain(13.5f), Theme.SIDEBAR_TEXT);
        d.setAlignmentX(Component.LEFT_ALIGNMENT);
        in.add(d);
        in.add(UI.gap(0, 40));
        JLabel loc = UI.label("Kuningan, Jawa Barat", Theme.plain(12f), new Color(0x7C8494));
        loc.setAlignmentX(Component.LEFT_ALIGNMENT);
        in.add(loc);
        p.add(in);
        return p;
    }

    private JPanel formPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Theme.SURFACE);
        JPanel in = UI.vbox();
        in.setPreferredSize(new Dimension(330, 330));
        JLabel h = UI.label("Selamat datang", Theme.bold(26f), Theme.TEXT);
        h.setAlignmentX(Component.LEFT_ALIGNMENT);
        in.add(h);
        JLabel sub = UI.muted("Masuk untuk melanjutkan ke aplikasi.");
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        in.add(UI.gap(0, 4));
        in.add(sub);
        in.add(UI.gap(0, 26));
        in.add(field("Username", username));
        in.add(UI.gap(0, 14));
        in.add(field("Password", password));
        in.add(UI.gap(0, 8));
        error.setFont(Theme.base());
        error.setForeground(Theme.DANGER);
        error.setAlignmentX(Component.LEFT_ALIGNMENT);
        in.add(error);
        in.add(UI.gap(0, 8));
        loginBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        loginBtn.setPreferredSize(new Dimension(330, 44));
        loginBtn.setFont(Theme.bold(14.5f));
        loginBtn.addActionListener(e -> doLogin());
        in.add(loginBtn);
        in.add(UI.gap(0, 14));
        RoundButton db = new RoundButton("Pengaturan Database", RoundButton.Kind.GHOST);
        db.setAlignmentX(Component.LEFT_ALIGNMENT);
        db.addActionListener(e -> new DbSetupDialog(this, null).showDialog());
        in.add(db);
        p.add(in);
        return p;
    }

    private JPanel field(String label, Component f) {
        JPanel p = UI.vbox();
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel l = UI.bold(label);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(l);
        p.add(UI.gap(0, 6));
        ((javax.swing.JComponent) f).setAlignmentX(Component.LEFT_ALIGNMENT);
        ((javax.swing.JComponent) f).setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        ((javax.swing.JComponent) f).setPreferredSize(new Dimension(330, 40));
        p.add(f);
        return p;
    }

    private void doLogin() {
        error.setText(" ");
        String u = username.getText().trim();
        String pw = new String(password.getPassword());
        if (u.isEmpty() || pw.isEmpty()) {
            error.setText("Username dan password wajib diisi.");
            return;
        }
        try {
            User user = UserDao.authenticate(u, pw);
            if (user == null) {
                error.setText("Username atau password salah.");
                password.setText("");
                password.requestFocusInWindow();
                return;
            }
            onSuccess.accept(user);
            dispose();
        } catch (DataException e) {
            error.setText("<html><div style='width:320px'>" + e.getMessage() + "</div></html>");
        }
    }
}

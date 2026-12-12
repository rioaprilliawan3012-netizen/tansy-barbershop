package tansy.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.border.EmptyBorder;
import tansy.db.DataException;

/** Dialog pesan dan konfirmasi bergaya aplikasi (pengganti JOptionPane). */
public final class Dialogs {

    private enum Kind {
        INFO, ERROR, WARN, ASK, SUCCESS
    }

    private Dialogs() {
    }

    public static void info(Component parent, String msg) {
        show(parent, "Informasi", msg, Kind.INFO, "OK", null, false);
    }

    public static void success(Component parent, String msg) {
        show(parent, "Berhasil", msg, Kind.SUCCESS, "OK", null, false);
    }

    public static void warn(Component parent, String msg) {
        show(parent, "Perhatian", msg, Kind.WARN, "OK", null, false);
    }

    public static void error(Component parent, String msg) {
        show(parent, "Terjadi Kesalahan", msg, Kind.ERROR, "OK", null, false);
    }

    public static boolean confirm(Component parent, String title, String msg, String okText) {
        return show(parent, title, msg, Kind.ASK, okText, "Batal", false);
    }

    public static boolean confirmDanger(Component parent, String title, String msg, String okText) {
        return show(parent, title, msg, Kind.WARN, okText, "Batal", true);
    }

    /** Menjalankan aksi; kesalahan data/tak terduga ditampilkan sebagai dialog, tidak menutup aplikasi. */
    public static void guard(Component parent, Runnable r) {
        try {
            r.run();
        } catch (DataException e) {
            error(parent, e.getMessage());
        } catch (RuntimeException e) {
            e.printStackTrace();
            error(parent, "Terjadi kesalahan tak terduga: " + e);
        }
    }

    private static boolean show(Component parent, String title, String msg, Kind kind, String ok, String cancel, boolean danger) {
        Window owner = UI.ownerOf(parent);
        JDialog d = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        d.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        final boolean[] result = {false};

        JPanel root = new JPanel(new BorderLayout(16, 0));
        root.setBackground(Theme.SURFACE);
        root.setBorder(new EmptyBorder(22, 24, 16, 24));

        root.add(new IconBadge(kind), BorderLayout.WEST);

        JPanel center = new JPanel(new BorderLayout(0, 6));
        center.setOpaque(false);
        center.add(UI.h2(title), BorderLayout.NORTH);
        JTextArea ta = new JTextArea(msg);
        ta.setEditable(false);
        ta.setFocusable(false);
        ta.setLineWrap(true);
        ta.setWrapStyleWord(true);
        ta.setOpaque(false);
        ta.setFont(Theme.base());
        ta.setForeground(Theme.MUTED);
        ta.setColumns(34);
        ta.setBorder(null);
        center.add(ta, BorderLayout.CENTER);
        root.add(center, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.setBorder(new EmptyBorder(18, 0, 0, 0));
        RoundButton okBtn = new RoundButton(ok, danger ? RoundButton.Kind.DANGER : RoundButton.Kind.PRIMARY);
        okBtn.addActionListener(e -> {
            result[0] = true;
            d.dispose();
        });
        if (cancel != null) {
            RoundButton cb = new RoundButton(cancel, RoundButton.Kind.SECONDARY);
            cb.addActionListener(e -> d.dispose());
            buttons.add(cb);
        }
        buttons.add(okBtn);
        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.add(buttons, BorderLayout.EAST);
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(Theme.SURFACE);
        wrap.add(root, BorderLayout.CENTER);
        root.add(south, BorderLayout.SOUTH);
        d.setContentPane(wrap);
        d.getRootPane().setDefaultButton(null);
        d.getRootPane().registerKeyboardAction(e -> d.dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        d.getRootPane().registerKeyboardAction(e -> okBtn.doClick(), KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        d.pack();
        d.setLocationRelativeTo(owner);
        d.setVisible(true);
        return result[0];
    }

    /** Lingkaran ikon berwarna di sisi kiri dialog. */
    private static final class IconBadge extends JComponent {

        private final Kind kind;

        IconBadge(Kind k) {
            this.kind = k;
            setPreferredSize(new java.awt.Dimension(44, 44));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            java.awt.Color bg;
            java.awt.Color fg;
            String s;
            switch (kind) {
                case ERROR:
                    bg = Theme.DANGER_SOFT;
                    fg = Theme.DANGER;
                    s = "!";
                    break;
                case WARN:
                    bg = Theme.ACCENT_SOFT;
                    fg = Theme.ACCENT_PRESS;
                    s = "!";
                    break;
                case SUCCESS:
                    bg = Theme.SUCCESS_SOFT;
                    fg = Theme.SUCCESS;
                    s = "✓";
                    break;
                case ASK:
                    bg = Theme.INFO_SOFT;
                    fg = Theme.INFO;
                    s = "?";
                    break;
                default:
                    bg = Theme.INFO_SOFT;
                    fg = Theme.INFO;
                    s = "i";
                    break;
            }
            g2.setColor(bg);
            g2.fillOval(0, 0, 42, 42);
            g2.setColor(fg);
            g2.setFont(Theme.bold(22f));
            java.awt.FontMetrics fm = g2.getFontMetrics();
            g2.drawString(s, (42 - fm.stringWidth(s)) / 2, (42 - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }
}

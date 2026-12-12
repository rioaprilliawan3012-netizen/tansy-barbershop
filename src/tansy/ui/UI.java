package tansy.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FileDialog;
import java.awt.Font;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Window;
import java.io.File;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.table.TableModel;
import tansy.util.Fmt;

/** Pabrik komponen dan gaya bersama. */
public final class UI {

    private UI() {
    }

    // ------------------------------------------------------------------ look and feel

    public static void installLookAndFeel() {
        try {
            System.setProperty("awt.useSystemAAFontSettings", "on");
            System.setProperty("swing.aatext", "true");
            UIManager.put("swing.boldMetal", Boolean.FALSE);
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception e) {
            // pakai bawaan
        }
        FontUIResource base = new FontUIResource(Theme.base());
        for (Object key : java.util.Collections.list(UIManager.getDefaults().keys())) {
            if (key instanceof String && ((String) key).endsWith(".font")) {
                UIManager.put(key, base);
            }
        }
        UIManager.put("ScrollBarUI", ModernScrollBarUI.class.getName());
        UIManager.put("Panel.background", new ColorUIResource(Theme.BG));
        UIManager.put("ToolTip.background", new ColorUIResource(0x1F2937));
        UIManager.put("ToolTip.foreground", new ColorUIResource(Color.WHITE));
        UIManager.put("ToolTip.border", BorderFactory.createEmptyBorder(5, 9, 5, 9));
        UIManager.put("ToolTip.font", new FontUIResource(Theme.plain(12f)));
        UIManager.put("TextArea.selectionBackground", new ColorUIResource(Theme.ACCENT_SOFT));
        UIManager.put("TextArea.selectionForeground", new ColorUIResource(Theme.TEXT));
        UIManager.put("Table.selectionBackground", new ColorUIResource(Theme.ACCENT_SOFT));
        UIManager.put("Table.selectionForeground", new ColorUIResource(Theme.TEXT));
        UIManager.put("Button.focus", new ColorUIResource(Theme.ACCENT));
        UIManager.put("Menu.font", base);
    }

    // ------------------------------------------------------------------ label & teks

    public static JLabel label(String text, Font f, Color c) {
        JLabel l = new JLabel(text);
        l.setFont(f);
        l.setForeground(c);
        return l;
    }

    public static JLabel h1(String t) {
        return label(t, Theme.bold(22f), Theme.TEXT);
    }

    public static JLabel h2(String t) {
        return label(t, Theme.bold(15f), Theme.TEXT);
    }

    public static JLabel text(String t) {
        return label(t, Theme.base(), Theme.TEXT);
    }

    public static JLabel muted(String t) {
        return label(t, Theme.plain(12.5f), Theme.MUTED);
    }

    public static JLabel bold(String t) {
        return label(t, Theme.bold(13f), Theme.TEXT);
    }

    /** Lencana kecil berwarna (mis. status). */
    public static JLabel badge(String text, Color fg, Color bg) {
        JLabel l = new JLabel(text, SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        l.setOpaque(false);
        l.setBackground(bg);
        l.setForeground(fg);
        l.setFont(Theme.bold(11.5f));
        l.setBorder(new EmptyBorder(3, 10, 3, 10));
        return l;
    }

    public static JCheckBox check(String text) {
        JCheckBox c = new JCheckBox(text);
        c.setOpaque(false);
        c.setFont(Theme.base());
        c.setForeground(Theme.TEXT);
        c.setFocusPainted(false);
        return c;
    }

    // ------------------------------------------------------------------ tata letak

    public static JPanel transparent(java.awt.LayoutManager lm) {
        JPanel p = new JPanel(lm);
        p.setOpaque(false);
        return p;
    }

    public static JPanel vbox() {
        JPanel p = transparent(null);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        return p;
    }

    public static JPanel hbox() {
        JPanel p = transparent(null);
        p.setLayout(new BoxLayout(p, BoxLayout.X_AXIS));
        return p;
    }

    public static Component gap(int w, int h) {
        return Box.createRigidArea(new Dimension(w, h));
    }

    /** Judul halaman + subjudul di kiri, tombol aksi di kanan. */
    public static JPanel pageHeader(String title, String subtitle, JComponent actions) {
        JPanel p = transparent(new BorderLayout(12, 0));
        JPanel left = vbox();
        JLabel t = h1(title);
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        left.add(t);
        if (subtitle != null) {
            JLabel s = muted(subtitle);
            s.setAlignmentX(Component.LEFT_ALIGNMENT);
            left.add(gap(0, 3));
            left.add(s);
        }
        p.add(left, BorderLayout.WEST);
        if (actions != null) {
            p.add(actions, BorderLayout.EAST);
        }
        p.setBorder(new EmptyBorder(0, 0, 14, 0));
        return p;
    }

    public static GridBagConstraints gbc(int x, int y) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = x;
        c.gridy = y;
        c.insets = new Insets(0, 0, 0, 0);
        c.anchor = GridBagConstraints.WEST;
        return c;
    }

    public static Window ownerOf(Component c) {
        if (c == null) {
            return null;
        }
        return c instanceof Window ? (Window) c : SwingUtilities.getWindowAncestor(c);
    }

    // ------------------------------------------------------------------ tabel

    public static JTable table(TableModel model) {
        JTable t = new JTable(model);
        t.setRowHeight(36);
        t.setShowGrid(false);
        t.setShowHorizontalLines(true);
        t.setGridColor(new Color(0xF0F1F4));
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setFont(Theme.base());
        t.setForeground(Theme.TEXT);
        t.setBackground(Theme.SURFACE);
        t.setSelectionBackground(Theme.ACCENT_SOFT);
        t.setSelectionForeground(Theme.TEXT);
        t.setFillsViewportHeight(true);
        t.setFocusable(true);
        t.setAutoCreateRowSorter(true);
        t.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        JTableHeader h = t.getTableHeader();
        h.setReorderingAllowed(false);
        h.setPreferredSize(new Dimension(10, 38));
        final TableCellRenderer base = new DefaultTableCellRenderer();
        h.setDefaultRenderer((table, value, sel, focus, row, col) -> {
            JLabel l = (JLabel) base.getTableCellRendererComponent(table, value, false, false, row, col);
            l.setFont(Theme.bold(12f));
            l.setForeground(Theme.MUTED);
            l.setBackground(Theme.SURFACE_ALT);
            l.setOpaque(true);
            l.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                    new EmptyBorder(0, 12, 0, 12)));
            int mc = table.convertColumnIndexToModel(col);
            Class<?> cls = table.getModel().getColumnClass(mc);
            Object r = table.getColumnModel().getColumn(col).getHeaderValue();
            l.setHorizontalAlignment(isRightColumn(table, col) ? SwingConstants.RIGHT : SwingConstants.LEFT);
            l.setText(r == null ? "" : r.toString());
            return l;
        });
        DefaultTableCellRenderer def = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean sel, boolean focus, int row, int col) {
                super.getTableCellRendererComponent(table, value, sel, false, row, col);
                setBorder(new EmptyBorder(0, 12, 0, 12));
                setHorizontalAlignment(isRightColumn(table, col) ? SwingConstants.RIGHT : SwingConstants.LEFT);
                if (!sel) {
                    setBackground(Theme.SURFACE);
                }
                setForeground(Theme.TEXT);
                return this;
            }

            @Override
            protected void setValue(Object v) {
                if (v instanceof java.time.LocalDateTime) {
                    setText(Fmt.dateTime((java.time.LocalDateTime) v));
                } else if (v instanceof java.time.LocalDate) {
                    setText(Fmt.date((java.time.LocalDate) v));
                } else {
                    super.setValue(v);
                }
            }
        };
        t.setDefaultRenderer(java.time.LocalDateTime.class, def);
        t.setDefaultRenderer(java.time.LocalDate.class, def);
        t.setDefaultRenderer(Object.class, def);
        t.setDefaultRenderer(String.class, def);
        t.setDefaultRenderer(Long.class, def);
        t.setDefaultRenderer(Integer.class, def);
        return t;
    }

    private static boolean isRightColumn(JTable t, int viewCol) {
        Object p = t.getColumnModel().getColumn(viewCol).getIdentifier();
        return p instanceof String && ((String) p).startsWith("R:");
    }

    /** Kolom bernilai rupiah (nilai Long), rata kanan, ditampilkan "Rp30.000". */
    public static void money(JTable t, int... cols) {
        DefaultTableCellRenderer r = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean sel, boolean focus, int row, int col) {
                super.getTableCellRendererComponent(table, value instanceof Number ? Fmt.rp(((Number) value).longValue()) : value,
                        sel, false, row, col);
                setBorder(new EmptyBorder(0, 12, 0, 12));
                setHorizontalAlignment(SwingConstants.RIGHT);
                if (!sel) {
                    setBackground(Theme.SURFACE);
                }
                setForeground(Theme.TEXT);
                return this;
            }
        };
        for (int c : cols) {
            TableColumn tc = t.getColumnModel().getColumn(c);
            tc.setCellRenderer(r);
            tc.setIdentifier("R:" + tc.getHeaderValue());
        }
    }

    /** Kolom angka biasa, rata kanan. */
    public static void right(JTable t, int... cols) {
        for (int c : cols) {
            TableColumn tc = t.getColumnModel().getColumn(c);
            tc.setIdentifier("R:" + tc.getHeaderValue());
        }
    }

    public static void widths(JTable t, int... w) {
        for (int i = 0; i < w.length && i < t.getColumnCount(); i++) {
            if (w[i] > 0) {
                t.getColumnModel().getColumn(i).setPreferredWidth(w[i]);
            }
        }
    }

    public static JScrollPane scroll(JComponent c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        sp.getViewport().setBackground(Theme.SURFACE);
        sp.getVerticalScrollBar().setUnitIncrement(18);
        return sp;
    }

    /** Menggulung tanpa garis tepi, untuk isi di dalam kartu. */
    public static JScrollPane scrollPlain(JComponent c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(18);
        return sp;
    }

    // ------------------------------------------------------------------ pilih berkas

    /**
     * Dialog berkas. exts tanpa titik (mis. "png","jpg"). Windows/macOS memakai dialog bawaan sistem.
     */
    public static File chooseFile(Component parent, String title, boolean save, String defaultName, String desc, String... exts) {
        Window w = ownerOf(parent);
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        boolean nativeDialog = os.contains("win") || os.contains("mac");
        if (nativeDialog && w instanceof Frame) {
            FileDialog fd = new FileDialog((Frame) w, title, save ? FileDialog.SAVE : FileDialog.LOAD);
            if (defaultName != null) {
                fd.setFile(defaultName);
            }
            if (!save && exts.length > 0) {
                StringBuilder sb = new StringBuilder();
                for (String e : exts) {
                    sb.append("*.").append(e).append(';');
                }
                fd.setFile(sb.toString());
            }
            fd.setVisible(true);
            if (fd.getFile() == null) {
                return null;
            }
            return new File(fd.getDirectory(), fd.getFile());
        }
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle(title);
        if (exts.length > 0) {
            fc.setFileFilter(new FileNameExtensionFilter(desc, exts));
        }
        if (save && defaultName != null) {
            fc.setSelectedFile(new File(defaultName));
        }
        int r = save ? fc.showSaveDialog(w) : fc.showOpenDialog(w);
        if (r != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File f = fc.getSelectedFile();
        if (save && exts.length > 0 && !f.getName().toLowerCase(Locale.ROOT).endsWith("." + exts[0])) {
            f = new File(f.getParentFile(), f.getName() + "." + exts[0]);
        }
        return f;
    }
}

package tansy.ui;

import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.ComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.ComboPopup;

/** Combo box datar bersudut membulat (tidak dapat diketik). */
public class RoundCombo<E> extends JComboBox<E> {

    public RoundCombo() {
        super();
        init();
    }

    public RoundCombo(E[] items) {
        super(items);
        init();
    }

    public RoundCombo(ComboBoxModel<E> model) {
        super(model);
        init();
    }

    private void init() {
        setOpaque(false);
        setFont(Theme.base());
        setMaximumRowCount(10);
    }

    @Override
    public void updateUI() {
        setUI(new ComboUI());
        setRenderer(new ItemRenderer());
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(isEnabled() ? Theme.SURFACE : Theme.SURFACE_ALT);
        g2.fill(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, FieldPainter.ARC, FieldPainter.ARC));
        g2.dispose();
        super.paintComponent(g);
    }

    @Override
    protected void paintBorder(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        boolean focus = isFocusOwner() || isPopupVisible();
        g2.setColor(focus ? Theme.ACCENT : Theme.BORDER_STRONG);
        g2.setStroke(new BasicStroke(focus ? 1.6f : 1f));
        g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, FieldPainter.ARC, FieldPainter.ARC));
        g2.dispose();
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(Math.max(d.width, 80), Math.max(d.height, 36));
    }

    /** Renderer dengan jarak dalam dan warna pilihan kuning lembut. */
    static class ItemRenderer extends DefaultListCellRenderer {

        ItemRenderer() {
            setBorder(new EmptyBorder(7, 11, 7, 11));
        }

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
            super.getListCellRendererComponent(list, value, index, selected, false);
            setFont(Theme.base());
            setBorder(new EmptyBorder(7, 11, 7, 11));
            if (index < 0) {
                setOpaque(false);
            } else {
                setOpaque(true);
                setBackground(selected ? Theme.ACCENT_SOFT : Theme.SURFACE);
            }
            setForeground(Theme.TEXT);
            return this;
        }
    }

    static class ComboUI extends BasicComboBoxUI {

        @Override
        protected JButton createArrowButton() {
            JButton b = new JButton() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(Theme.MUTED);
                    g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    int cx = getWidth() / 2;
                    int cy = getHeight() / 2;
                    Path2D p = new Path2D.Float();
                    p.moveTo(cx - 4, cy - 2);
                    p.lineTo(cx, cy + 2);
                    p.lineTo(cx + 4, cy - 2);
                    g2.draw(p);
                    g2.dispose();
                }
            };
            b.setBorder(new EmptyBorder(0, 0, 0, 0));
            b.setContentAreaFilled(false);
            b.setFocusPainted(false);
            b.setOpaque(false);
            b.setPreferredSize(new Dimension(28, 28));
            return b;
        }

        @Override
        public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
            // latar dilukis oleh RoundCombo
        }

        @Override
        public void paintCurrentValue(Graphics g, Rectangle bounds, boolean hasFocus) {
            javax.swing.ListCellRenderer<Object> r = comboBox.getRenderer();
            Component c = r.getListCellRendererComponent(listBox, comboBox.getSelectedItem(), -1, false, false);
            c.setFont(comboBox.getFont());
            c.setForeground(comboBox.isEnabled() ? Theme.TEXT : Theme.MUTED);
            currentValuePane.paintComponent(g, c, comboBox, bounds.x, bounds.y, bounds.width, bounds.height, false);
        }

        @Override
        protected ComboPopup createPopup() {
            BasicComboPopup p = new BasicComboPopup(comboBox) {
                @Override
                protected JScrollPane createScroller() {
                    JScrollPane sp = super.createScroller();
                    sp.getVerticalScrollBar().setUI(new ModernScrollBarUI());
                    sp.setBorder(new EmptyBorder(0, 0, 0, 0));
                    return sp;
                }
            };
            p.setBorder(new LineBorder(Theme.BORDER_STRONG));
            return p;
        }

        @Override
        protected Dimension getDisplaySize() {
            Dimension d = super.getDisplaySize();
            return new Dimension(d.width, Math.max(d.height, 30));
        }

        @Override
        public void installUI(JComponent c) {
            super.installUI(c);
            comboBox.setOpaque(false);
        }
    }
}

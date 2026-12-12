package tansy.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.plaf.basic.BasicScrollBarUI;

/** Scrollbar tipis dengan jempol membulat. */
public class ModernScrollBarUI extends BasicScrollBarUI {

    /** Dipanggil Swing lewat UIManager (kunci "ScrollBarUI"). */
    public static javax.swing.plaf.ComponentUI createUI(JComponent c) {
        return new ModernScrollBarUI();
    }

    private static JButton zero() {
        JButton b = new JButton();
        b.setPreferredSize(new Dimension(0, 0));
        b.setMinimumSize(new Dimension(0, 0));
        b.setMaximumSize(new Dimension(0, 0));
        return b;
    }

    @Override
    protected void configureScrollBarColors() {
        thumbColor = new Color(0xC4C9D2);
        trackColor = Theme.SURFACE;
    }

    @Override
    protected JButton createDecreaseButton(int orientation) {
        return zero();
    }

    @Override
    protected JButton createIncreaseButton(int orientation) {
        return zero();
    }

    @Override
    public Dimension getPreferredSize(JComponent c) {
        return scrollbar.getOrientation() == javax.swing.JScrollBar.VERTICAL ? new Dimension(11, 40) : new Dimension(40, 11);
    }

    @Override
    protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
        // transparan
    }

    @Override
    protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
        if (r.isEmpty() || !scrollbar.isEnabled()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(isThumbRollover() || isDragging ? new Color(0x9AA1AD) : thumbColor);
        boolean vertical = scrollbar.getOrientation() == javax.swing.JScrollBar.VERTICAL;
        int pad = 2;
        if (vertical) {
            g2.fillRoundRect(r.x + pad, r.y + pad, r.width - pad * 2, r.height - pad * 2, 8, 8);
        } else {
            g2.fillRoundRect(r.x + pad, r.y + pad, r.width - pad * 2, r.height - pad * 2, 8, 8);
        }
        g2.dispose();
    }
}

package tansy.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.text.JTextComponent;

/** Lukisan bersama untuk kolom isian bersudut membulat. */
final class FieldPainter {

    static final int ARC = 16;

    private FieldPainter() {
    }

    static void background(JTextComponent c, Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(c.isEnabled() && c.isEditable() ? Theme.SURFACE : Theme.SURFACE_ALT);
        g2.fill(new RoundRectangle2D.Float(0.5f, 0.5f, c.getWidth() - 1, c.getHeight() - 1, ARC, ARC));
        g2.dispose();
    }

    static void foreground(JTextComponent c, Graphics g, String hint, boolean invalid) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        if (hint != null && c.getText().isEmpty() && !c.isFocusOwner()) {
            g2.setFont(c.getFont());
            g2.setColor(new Color(0x9CA3AF));
            FontMetrics fm = g2.getFontMetrics();
            int y = (c.getHeight() - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(hint, c.getInsets().left, y);
        }
        boolean focus = c.isFocusOwner();
        Color line = invalid ? Theme.DANGER : focus ? Theme.ACCENT : Theme.BORDER_STRONG;
        g2.setColor(line);
        g2.setStroke(new BasicStroke(focus || invalid ? 1.6f : 1f));
        g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, c.getWidth() - 1, c.getHeight() - 1, ARC, ARC));
        g2.dispose();
    }
}

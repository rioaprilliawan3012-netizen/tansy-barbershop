package tansy.ui;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JToggleButton;

/** Tombol menu samping dengan ikon; yang aktif diberi garis kuning di kiri. */
public class NavButton extends JToggleButton {

    private static final long serialVersionUID = 1L;

    private final String icon;

    public NavButton(String text, String icon) {
        super(text);
        this.icon = icon;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(Theme.bold(13.5f));
        setPreferredSize(new Dimension(212, 42));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        boolean on = isSelected();
        if (on) {
            g2.setColor(Theme.SIDEBAR_ACTIVE);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            g2.setColor(Theme.ACCENT);
            g2.fillRoundRect(0, 9, 4, getHeight() - 18, 4, 4);
        } else if (getModel().isRollover()) {
            g2.setColor(Theme.SIDEBAR_HOVER);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
        }
        java.awt.Color fg = on ? Theme.ACCENT : Theme.SIDEBAR_TEXT;
        Icons.paint(g2, icon, 16, (getHeight() - 20) / 2, 20, fg);
        g2.setFont(getFont());
        g2.setColor(on ? java.awt.Color.WHITE : Theme.SIDEBAR_TEXT);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(getText(), 48, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
        g2.dispose();
    }
}

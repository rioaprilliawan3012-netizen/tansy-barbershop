package tansy.ui;

import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JComponent;

/** Logo sederhana: kotak kuning membulat berisi huruf T. */
public class LogoMark extends JComponent {

    private static final long serialVersionUID = 1L;

    private final int size;

    public LogoMark(int size) {
        this.size = size;
        setPreferredSize(new Dimension(size, size));
        setMinimumSize(new Dimension(size, size));
        setMaximumSize(new Dimension(size, size));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(Theme.ACCENT);
        g2.fillRoundRect(0, 0, size, size, size / 3, size / 3);
        g2.setColor(new java.awt.Color(0x2A1E00));
        g2.setFont(Theme.bold(size * 0.62f));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString("T", (size - fm.stringWidth("T")) / 2, (size - fm.getHeight()) / 2 + fm.getAscent());
        g2.dispose();
    }
}

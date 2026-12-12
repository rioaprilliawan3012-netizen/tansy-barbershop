package tansy.ui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/** Panel putih bersudut membulat dengan garis tipis. */
public class Card extends JPanel {

    private final int radius;
    private Color fill = Theme.SURFACE;
    private Color line = Theme.BORDER;

    public Card() {
        this(14, 16);
    }

    public Card(int radius, int padding) {
        this.radius = radius;
        setOpaque(false);
        setBorder(new EmptyBorder(padding, padding + 2, padding, padding + 2));
    }

    public Card fill(Color c) {
        this.fill = c;
        return this;
    }

    public Card line(Color c) {
        this.line = c;
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        g2.setColor(new Color(0, 0, 0, 10));
        g2.fill(new RoundRectangle2D.Float(0, 1.5f, w, h - 1, radius * 2, radius * 2));
        RoundRectangle2D r = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 2, radius * 2, radius * 2);
        g2.setColor(fill);
        g2.fill(r);
        if (line != null) {
            g2.setColor(line);
            g2.draw(r);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}

package tansy.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JButton;
import javax.swing.border.EmptyBorder;

/** Tombol datar dengan sudut membulat. */
public class RoundButton extends JButton {

    public enum Kind {
        PRIMARY, SECONDARY, DANGER, SUCCESS, GHOST
    }

    private Kind kind;
    private int radius = 10;

    public RoundButton(String text) {
        this(text, Kind.SECONDARY);
    }

    public RoundButton(String text, Kind kind) {
        super(text);
        this.kind = kind;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setFont(Theme.bold(13f));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(new EmptyBorder(9, 16, 9, 16));
    }

    public void setKind(Kind k) {
        this.kind = k;
        repaint();
    }

    public RoundButton radius(int r) {
        this.radius = r;
        return this;
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        Dimension d = super.getPreferredSize();
        int w = fm.stringWidth(getText() == null ? "" : getText()) + getInsets().left + getInsets().right;
        return new Dimension(Math.max(d.width, w), Math.max(d.height, fm.getHeight() + getInsets().top + getInsets().bottom));
    }

    private Color background() {
        boolean on = isEnabled();
        boolean press = getModel().isPressed();
        boolean hover = getModel().isRollover();
        switch (kind) {
            case PRIMARY:
                if (!on) {
                    return Theme.alpha(Theme.ACCENT, 90);
                }
                return press ? Theme.ACCENT_PRESS : hover ? Theme.ACCENT_HOVER : Theme.ACCENT;
            case DANGER:
                if (!on) {
                    return Theme.alpha(Theme.DANGER, 80);
                }
                return press ? new Color(0xA93030) : hover ? new Color(0xDE5959) : Theme.DANGER;
            case SUCCESS:
                if (!on) {
                    return Theme.alpha(Theme.SUCCESS, 80);
                }
                return press ? new Color(0x106A43) : hover ? new Color(0x1FA569) : Theme.SUCCESS;
            case GHOST:
                return press ? new Color(0xE5E7EB) : hover ? new Color(0xF0F1F4) : new Color(0, 0, 0, 0);
            default:
                if (!on) {
                    return Theme.SURFACE_ALT;
                }
                return press ? new Color(0xE5E7EB) : hover ? new Color(0xF3F4F6) : Theme.SURFACE;
        }
    }

    private Color foreground() {
        if (!isEnabled()) {
            return kind == Kind.SECONDARY || kind == Kind.GHOST ? new Color(0xA3A9B5) : Theme.alpha(Color.WHITE, 200);
        }
        switch (kind) {
            case PRIMARY:
                return new Color(0x2A1E00);
            case DANGER:
            case SUCCESS:
                return Color.WHITE;
            default:
                return Theme.TEXT;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        RoundRectangle2D shape = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, radius * 2, radius * 2);
        g2.setColor(background());
        g2.fill(shape);
        if (kind == Kind.SECONDARY) {
            g2.setColor(Theme.BORDER_STRONG);
            g2.draw(shape);
        }
        if (isFocusOwner() && isEnabled()) {
            g2.setColor(Theme.alpha(Theme.ACCENT, 160));
            g2.draw(new RoundRectangle2D.Float(2.5f, 2.5f, w - 5, h - 5, radius * 2 - 3, radius * 2 - 3));
        }
        g2.setFont(getFont());
        g2.setColor(foreground());
        FontMetrics fm = g2.getFontMetrics();
        String t = getText() == null ? "" : getText();
        int x = (w - fm.stringWidth(t)) / 2;
        int y = (h - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(t, x, y);
        g2.dispose();
    }
}

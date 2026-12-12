package tansy.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.ToolTipManager;
import tansy.util.Fmt;

/** Diagram batang sederhana (rupiah) dengan tooltip saat kursor di atas batang. */
public class BarChart extends JComponent {

    private static final long serialVersionUID = 1L;

    private List<String> labels = new ArrayList<>();
    private List<Long> values = new ArrayList<>();
    private int hovered = -1;
    private String emptyText = "Belum ada data pada periode ini";

    public BarChart() {
        setOpaque(false);
        setPreferredSize(new Dimension(400, 220));
        ToolTipManager.sharedInstance().registerComponent(this);
        addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int h = barAt(e.getX());
                if (h != hovered) {
                    hovered = h;
                    repaint();
                }
            }
        });
        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                hovered = -1;
                repaint();
            }
        });
    }

    public void setData(List<String> labels, List<Long> values) {
        this.labels = new ArrayList<>(labels);
        this.values = new ArrayList<>(values);
        hovered = -1;
        repaint();
    }

    public List<Long> values() {
        return values;
    }

    private static long niceMax(long max) {
        if (max <= 0) {
            return 100_000;
        }
        double exp = Math.pow(10, Math.floor(Math.log10(max)));
        double f = max / exp;
        double nice = f <= 1 ? 1 : f <= 2 ? 2 : f <= 2.5 ? 2.5 : f <= 5 ? 5 : 10;
        return (long) Math.ceil(nice * exp);
    }

    private int left() {
        return 52;
    }

    private int barAt(int x) {
        int n = values.size();
        if (n == 0) {
            return -1;
        }
        int plotW = getWidth() - left() - 8;
        if (plotW <= 0) {
            return -1;
        }
        double slot = plotW / (double) n;
        int i = (int) ((x - left()) / slot);
        return i >= 0 && i < n ? i : -1;
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        int i = barAt(e.getX());
        if (i < 0) {
            return null;
        }
        return labels.get(i) + ": " + Fmt.rp(values.get(i));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        int left = left();
        int top = 10;
        int bottom = 26;
        int plotW = w - left - 8;
        int plotH = h - top - bottom;
        g2.setFont(Theme.plain(11f));
        FontMetrics fm = g2.getFontMetrics();

        long max = 0;
        for (long v : values) {
            max = Math.max(max, v);
        }
        long top$ = niceMax(max);
        for (int i = 0; i <= 4; i++) {
            int y = top + plotH - (int) Math.round(plotH * i / 4.0);
            g2.setColor(i == 0 ? Theme.BORDER_STRONG : new Color(0xEEF0F3));
            g2.setStroke(new BasicStroke(1f));
            g2.drawLine(left, y, w - 8, y);
            g2.setColor(Theme.MUTED);
            String s = Fmt.compact(top$ * i / 4);
            g2.drawString(s, left - 8 - fm.stringWidth(s), y + fm.getAscent() / 2 - 1);
        }
        int n = values.size();
        if (n == 0 || max == 0) {
            g2.setColor(Theme.MUTED);
            g2.setFont(Theme.base());
            FontMetrics f2 = g2.getFontMetrics();
            g2.drawString(emptyText, left + (plotW - f2.stringWidth(emptyText)) / 2, top + plotH / 2);
            g2.dispose();
            return;
        }
        double slot = plotW / (double) n;
        int barW = (int) Math.max(6, Math.min(44, slot * 0.58));
        int every = Math.max(1, (int) Math.ceil(36.0 / slot));
        for (int i = 0; i < n; i++) {
            long v = values.get(i);
            int bh = (int) Math.round(plotH * (v / (double) top$));
            int x = left + (int) Math.round(i * slot + (slot - barW) / 2);
            int y = top + plotH - bh;
            boolean hot = i == hovered;
            g2.setColor(hot ? Theme.ACCENT_PRESS : Theme.ACCENT);
            if (bh > 0) {
                Path2D p = new Path2D.Float();
                int r = Math.min(6, barW / 2);
                p.moveTo(x, top + plotH);
                p.lineTo(x, y + r);
                p.quadTo(x, y, x + r, y);
                p.lineTo(x + barW - r, y);
                p.quadTo(x + barW, y, x + barW, y + r);
                p.lineTo(x + barW, top + plotH);
                p.closePath();
                g2.fill(p);
            }
            if (i % every == 0 || hot) {
                g2.setColor(hot ? Theme.TEXT : Theme.MUTED);
                String lb = labels.get(i);
                g2.drawString(lb, x + barW / 2 - fm.stringWidth(lb) / 2, h - 8);
            }
        }
        g2.dispose();
    }
}

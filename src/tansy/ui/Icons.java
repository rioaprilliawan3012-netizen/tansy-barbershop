package tansy.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;

/** Ikon garis sederhana yang digambar dengan Java2D (tanpa berkas gambar). */
public final class Icons {

    private Icons() {
    }

    public static void paint(Graphics2D g0, String key, int x, int y, int s, Color c) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.translate(x, y);
        g.scale(s / 20.0, s / 20.0);
        g.setColor(c);
        g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (key) {
            case "dashboard":
                g.draw(new RoundRectangle2D.Float(2.5f, 2.5f, 6, 7, 2, 2));
                g.draw(new RoundRectangle2D.Float(11.5f, 2.5f, 6, 4, 2, 2));
                g.draw(new RoundRectangle2D.Float(11.5f, 9.5f, 6, 8, 2, 2));
                g.draw(new RoundRectangle2D.Float(2.5f, 12.5f, 6, 5, 2, 2));
                break;
            case "cashier":
                g.draw(new RoundRectangle2D.Float(3.5f, 2.5f, 13, 15, 2, 2));
                g.draw(new Line2D.Float(7, 7, 13, 7));
                g.draw(new Line2D.Float(7, 10.5f, 13, 10.5f));
                g.draw(new Line2D.Float(7, 14, 10, 14));
                break;
            case "history":
                g.draw(new Ellipse2D.Float(2.5f, 2.5f, 15, 15));
                g.draw(new Line2D.Float(10, 6, 10, 10));
                g.draw(new Line2D.Float(10, 10, 13, 12));
                break;
            case "reports":
                g.draw(new Line2D.Float(3, 17, 17, 17));
                g.draw(new RoundRectangle2D.Float(4.5f, 10, 3, 7, 1, 1));
                g.draw(new RoundRectangle2D.Float(8.5f, 5, 3, 12, 1, 1));
                g.draw(new RoundRectangle2D.Float(12.5f, 8, 3, 9, 1, 1));
                break;
            case "commission":
                g.draw(new Ellipse2D.Float(3.5f, 3.5f, 4.5f, 4.5f));
                g.draw(new Ellipse2D.Float(12, 12, 4.5f, 4.5f));
                g.draw(new Line2D.Float(16, 4, 4, 16));
                break;
            case "payroll":
                g.draw(new RoundRectangle2D.Float(2.5f, 5, 15, 10, 2.5f, 2.5f));
                g.draw(new Ellipse2D.Float(7.5f, 7.5f, 5, 5));
                g.draw(new Line2D.Float(5, 8, 5, 8));
                g.draw(new Line2D.Float(15, 12, 15, 12));
                break;
            case "barbers":
                g.draw(new Ellipse2D.Float(6.5f, 2.5f, 7, 7));
                g.draw(new Arc2D.Float(3, 11, 14, 12, 0, 180, Arc2D.OPEN));
                break;
            case "services":
                g.draw(new Ellipse2D.Float(2.5f, 12, 4.5f, 4.5f));
                g.draw(new Ellipse2D.Float(13, 12, 4.5f, 4.5f));
                g.draw(new Line2D.Float(5, 12, 13.5f, 3));
                g.draw(new Line2D.Float(15, 12, 6.5f, 3));
                break;
            case "settings":
                g.draw(new Ellipse2D.Float(6.5f, 6.5f, 7, 7));
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI * i / 4;
                    g.draw(new Line2D.Double(10 + Math.cos(a) * 5.6, 10 + Math.sin(a) * 5.6,
                            10 + Math.cos(a) * 8, 10 + Math.sin(a) * 8));
                }
                break;
            case "logout":
                g.draw(new Line2D.Float(8, 10, 17, 10));
                g.draw(new Line2D.Float(14, 7, 17, 10));
                g.draw(new Line2D.Float(14, 13, 17, 10));
                g.draw(new Line2D.Float(8, 3.5f, 4, 3.5f));
                g.draw(new Line2D.Float(4, 3.5f, 4, 16.5f));
                g.draw(new Line2D.Float(4, 16.5f, 8, 16.5f));
                break;
            default:
                g.draw(new Ellipse2D.Float(4, 4, 12, 12));
        }
        g.dispose();
    }
}

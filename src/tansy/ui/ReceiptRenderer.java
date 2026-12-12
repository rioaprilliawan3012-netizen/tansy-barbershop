package tansy.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import tansy.dao.SettingsDao;
import tansy.model.Transaction;
import tansy.model.TransactionItem;
import tansy.util.Fmt;

/** Menggambar struk transaksi sebagai gambar (untuk pratinjau, cetak, dan simpan PNG). */
public final class ReceiptRenderer {

    private static final int WIDTH = 400;
    private static final int PAD = 20;
    private static final float FONT_SIZE = 13f;

    private ReceiptRenderer() {
    }

    private static final class Line {

        final String text;
        final boolean bold;
        final boolean center;
        final boolean big;

        Line(String text, boolean bold, boolean center, boolean big) {
            this.text = text;
            this.bold = bold;
            this.center = center;
            this.big = big;
        }
    }

    public static BufferedImage render(Transaction t) {
        BufferedImage probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        Graphics2D pg = probe.createGraphics();
        Font mono = Theme.mono(FONT_SIZE);
        pg.setFont(mono);
        FontMetrics fm = pg.getFontMetrics();
        int cols = Math.max(20, (WIDTH - PAD * 2) / fm.charWidth('0'));
        pg.dispose();

        List<Line> lines = build(t, cols);

        int lineH = fm.getHeight() + 2;
        int height = PAD * 2;
        for (Line l : lines) {
            height += l.big ? lineH + 6 : lineH;
        }
        BufferedImage img = new BufferedImage(WIDTH, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, WIDTH, height);
        g.setColor(new Color(0x111111));
        int y = PAD;
        for (Line l : lines) {
            Font f = l.big ? mono.deriveFont(Font.BOLD, FONT_SIZE + 4f) : l.bold ? mono.deriveFont(Font.BOLD) : mono;
            g.setFont(f);
            FontMetrics m = g.getFontMetrics();
            int baseline = y + m.getAscent();
            int x = PAD;
            if (l.center) {
                x = (WIDTH - m.stringWidth(l.text)) / 2;
            }
            g.drawString(l.text, x, baseline);
            y += l.big ? lineH + 6 : lineH;
        }
        g.dispose();
        return img;
    }

    private static List<Line> build(Transaction t, int cols) {
        List<Line> out = new ArrayList<>();
        String shop = SettingsDao.get(SettingsDao.SHOP_NAME, "Tansy Barbershop");
        String addr = SettingsDao.get(SettingsDao.SHOP_ADDRESS, "");
        String phone = SettingsDao.get(SettingsDao.SHOP_PHONE, "");
        String footer = SettingsDao.get(SettingsDao.RECEIPT_FOOTER, "");

        out.add(new Line(shop.toUpperCase(), true, true, true));
        for (String s : wrap(addr, cols)) {
            out.add(new Line(s, false, true, false));
        }
        if (!phone.trim().isEmpty()) {
            out.add(new Line("Telp. " + phone.trim(), false, true, false));
        }
        out.add(new Line(Fmt.repeat('=', cols), false, false, false));
        out.add(new Line(pair("No. Struk", t.invoiceNo, cols), false, false, false));
        out.add(new Line(pair("Tanggal", Fmt.dateTime(t.time), cols), false, false, false));
        out.add(new Line(pair("Kasir", t.cashierName, cols), false, false, false));
        if (t.customerName != null && !t.customerName.trim().isEmpty()) {
            out.add(new Line(pair("Pelanggan", t.customerName, cols), false, false, false));
        }
        out.add(new Line(Fmt.repeat('-', cols), false, false, false));
        for (TransactionItem it : t.items) {
            for (String s : wrap(it.serviceName, cols)) {
                out.add(new Line(s, true, false, false));
            }
            out.add(new Line(pair("  Barber: " + it.barberName, Fmt.rp(it.price), cols), false, false, false));
        }
        out.add(new Line(Fmt.repeat('-', cols), false, false, false));
        out.add(new Line(pair("Jumlah layanan", Integer.toString(t.items.size()), cols), false, false, false));
        out.add(new Line(pair("TOTAL", Fmt.rp(t.total), cols), true, false, false));
        out.add(new Line(pair("Pembayaran", t.methodLabel(), cols), false, false, false));
        if ("CASH".equals(t.paymentMethod) && t.cashReceived != null) {
            out.add(new Line(pair("Tunai", Fmt.rp(t.cashReceived), cols), false, false, false));
            out.add(new Line(pair("Kembali", Fmt.rp(t.changeAmount == null ? 0 : t.changeAmount), cols), false, false, false));
        }
        out.add(new Line(Fmt.repeat('=', cols), false, false, false));
        for (String s : wrap(footer, cols)) {
            out.add(new Line(s, false, true, false));
        }
        out.add(new Line("", false, false, false));
        return out;
    }

    /** "kiri ........ kanan" selebar kolom; kiri dipotong bila terlalu panjang. */
    static String pair(String left, String right, int cols) {
        if (right == null) {
            right = "";
        }
        int space = cols - right.length() - 1;
        if (left.length() > space) {
            left = space > 1 ? left.substring(0, Math.max(0, space - 1)) + "." : "";
        }
        StringBuilder sb = new StringBuilder(left);
        while (sb.length() < cols - right.length()) {
            sb.append(' ');
        }
        return sb.append(right).toString();
    }

    static List<String> wrap(String text, int cols) {
        List<String> out = new ArrayList<>();
        if (text == null || text.trim().isEmpty()) {
            return out;
        }
        StringBuilder cur = new StringBuilder();
        for (String word : text.trim().split("\\s+")) {
            while (word.length() > cols) {
                if (cur.length() > 0) {
                    out.add(cur.toString());
                    cur.setLength(0);
                }
                out.add(word.substring(0, cols));
                word = word.substring(cols);
            }
            if (cur.length() > 0 && cur.length() + 1 + word.length() > cols) {
                out.add(cur.toString());
                cur.setLength(0);
            }
            if (cur.length() > 0) {
                cur.append(' ');
            }
            cur.append(word);
        }
        if (cur.length() > 0) {
            out.add(cur.toString());
        }
        return out;
    }
}

package tansy.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Warna dan huruf tema aplikasi (nuansa arang + kuning tansy). */
public final class Theme {

    public static final Color BG = new Color(0xF3F4F6);
    public static final Color SURFACE = Color.WHITE;
    public static final Color SURFACE_ALT = new Color(0xF9FAFB);

    public static final Color SIDEBAR = new Color(0x161A22);
    public static final Color SIDEBAR_HOVER = new Color(0x222836);
    public static final Color SIDEBAR_ACTIVE = new Color(0x2B3445);
    public static final Color SIDEBAR_TEXT = new Color(0xC3C9D4);

    public static final Color ACCENT = new Color(0xE5A823);
    public static final Color ACCENT_HOVER = new Color(0xF0B73A);
    public static final Color ACCENT_PRESS = new Color(0xC98E10);
    public static final Color ACCENT_SOFT = new Color(0xFFF4D6);

    public static final Color TEXT = new Color(0x1F2937);
    public static final Color MUTED = new Color(0x6B7280);
    public static final Color BORDER = new Color(0xE5E7EB);
    public static final Color BORDER_STRONG = new Color(0xD1D5DB);

    public static final Color SUCCESS = new Color(0x178F5B);
    public static final Color SUCCESS_SOFT = new Color(0xE3F6EC);
    public static final Color DANGER = new Color(0xD14343);
    public static final Color DANGER_SOFT = new Color(0xFDECEC);
    public static final Color INFO = new Color(0x2563EB);
    public static final Color INFO_SOFT = new Color(0xE8F0FE);

    private static String family;

    private Theme() {
    }

    public static synchronized String family() {
        if (family == null) {
            Set<String> have = new HashSet<>(Arrays.asList(
                    GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
            for (String f : new String[]{"Inter", "Segoe UI", "SF Pro Text", "Helvetica Neue", "Ubuntu", "Noto Sans", "DejaVu Sans"}) {
                if (have.contains(f)) {
                    family = f;
                    break;
                }
            }
            if (family == null) {
                family = Font.SANS_SERIF;
            }
        }
        return family;
    }

    public static Font font(int style, float size) {
        return new Font(family(), style, 1).deriveFont(style, size);
    }

    public static Font base() {
        return font(Font.PLAIN, 13f);
    }

    public static Font bold(float size) {
        return font(Font.BOLD, size);
    }

    public static Font plain(float size) {
        return font(Font.PLAIN, size);
    }

    public static Font mono(float size) {
        return new Font(Font.MONOSPACED, Font.PLAIN, 1).deriveFont(Font.PLAIN, size);
    }

    public static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }
}

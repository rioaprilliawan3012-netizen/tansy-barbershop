package tansy.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Format tampilan (rupiah, tanggal) dalam Bahasa Indonesia. */
public final class Fmt {

    private static final String[] MONTHS = {"Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli",
        "Agustus", "September", "Oktober", "November", "Desember"};
    private static final String[] MONTHS_SHORT = {"Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep",
        "Okt", "Nov", "Des"};
    private static final String[] DAYS = {"Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu"};

    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ROOT);
    public static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT);
    public static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.ROOT);

    private Fmt() {
    }

    /** 1250000 -> "1.250.000" */
    public static String num(long v) {
        boolean neg = v < 0;
        String s = Long.toString(Math.abs(v));
        StringBuilder sb = new StringBuilder();
        int cnt = 0;
        for (int i = s.length() - 1; i >= 0; i--) {
            sb.append(s.charAt(i));
            cnt++;
            if (cnt % 3 == 0 && i > 0) {
                sb.append('.');
            }
        }
        sb.reverse();
        return neg ? "-" + sb : sb.toString();
    }

    /** 30000 -> "Rp30.000" */
    public static String rp(long v) {
        return v < 0 ? "-Rp" + num(-v) : "Rp" + num(v);
    }

    /** Mengambil angka dari teks bebas ("Rp 50.000" -> 50000). Mengembalikan 0 bila kosong. */
    public static long parseMoney(String text) {
        if (text == null) {
            return 0;
        }
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (c >= '0' && c <= '9') {
                sb.append(c);
            }
        }
        if (sb.length() == 0) {
            return 0;
        }
        if (sb.length() > 15) {
            throw new NumberFormatException("Angka terlalu besar");
        }
        return Long.parseLong(sb.toString());
    }

    /** Singkat untuk sumbu grafik: 1.250.000 -> "1,3 jt", 350.000 -> "350 rb". */
    public static String compact(long v) {
        long a = Math.abs(v);
        if (a >= 1_000_000) {
            double m = v / 1_000_000.0;
            String t = (Math.abs(m - Math.round(m)) < 0.05) ? Long.toString(Math.round(m)) : String.format(java.util.Locale.ROOT, "%.1f", m).replace('.', ',');
            return t + " jt";
        }
        if (a >= 1_000) {
            return Math.round(v / 1000.0) + " rb";
        }
        return Long.toString(v);
    }

    public static String date(LocalDate d) {
        return d == null ? "-" : DATE.format(d);
    }

    public static String dateTime(LocalDateTime d) {
        return d == null ? "-" : DATETIME.format(d);
    }

    /** "9 Desember 2026" */
    public static String dateLong(LocalDate d) {
        return d.getDayOfMonth() + " " + MONTHS[d.getMonthValue() - 1] + " " + d.getYear();
    }

    /** "Rabu, 9 Desember 2026" */
    public static String dateFull(LocalDate d) {
        return DAYS[d.getDayOfWeek().getValue() - 1] + ", " + dateLong(d);
    }

    /** "9 Des" */
    public static String dayMonthShort(LocalDate d) {
        return d.getDayOfMonth() + " " + MONTHS_SHORT[d.getMonthValue() - 1];
    }

    public static String monthName(int month) {
        return MONTHS[month - 1];
    }

    public static String percent(java.math.BigDecimal p) {
        java.math.BigDecimal s = p.stripTrailingZeros();
        if (s.scale() < 0) {
            s = s.setScale(0);
        }
        return s.toPlainString() + "%";
    }

    public static String repeat(char c, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            sb.append(c);
        }
        return sb.toString();
    }
}

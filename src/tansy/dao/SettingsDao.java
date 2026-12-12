package tansy.dao;

import java.math.BigDecimal;
import tansy.db.Db;

/** Pengaturan aplikasi (tabel settings). */
public final class SettingsDao {

    public static final String SHOP_NAME = "shop_name";
    public static final String SHOP_ADDRESS = "shop_address";
    public static final String SHOP_PHONE = "shop_phone";
    public static final String RECEIPT_FOOTER = "receipt_footer";
    public static final String COMMISSION = "commission_percent";
    public static final String QRIS_IMAGE = "qris_image";

    private SettingsDao() {
    }

    public static String get(String key, String def) {
        String v = Db.one("SELECT setting_value FROM settings WHERE setting_key=?", rs -> rs.getString(1), key);
        return v == null ? def : v;
    }

    public static void set(String key, String value) {
        Db.exec("INSERT INTO settings (setting_key, setting_value) VALUES (?, ?) "
                + "ON DUPLICATE KEY UPDATE setting_value = VALUES(setting_value)", key, value == null ? "" : value);
    }

    public static BigDecimal commissionPercent() {
        try {
            BigDecimal p = new BigDecimal(get(COMMISSION, "40").trim());
            if (p.signum() < 0 || p.compareTo(new BigDecimal("100")) > 0) {
                return new BigDecimal("40");
            }
            return p;
        } catch (NumberFormatException e) {
            return new BigDecimal("40");
        }
    }
}

package tansy.util;

import java.io.File;

/**
 * Menentukan folder dasar aplikasi. Konfigurasi database dan file bukti QRIS
 * disimpan relatif terhadap folder ini sehingga seluruh project bisa dipindah.
 *
 * - Dijalankan dari NetBeans (folder classes): folder project (user.dir).
 * - Dijalankan dari JAR: folder tempat JAR berada; bila folder itu bernama "dist"
 *   maka folder induknya yang dipakai (agar data tidak ikut terhapus saat Clean and Build).
 */
public final class AppPaths {

    private static File base;

    private AppPaths() {
    }

    public static synchronized File base() {
        if (base == null) {
            File dir = new File(System.getProperty("user.dir"));
            try {
                File loc = new File(AppPaths.class.getProtectionDomain().getCodeSource().getLocation().toURI());
                if (loc.isFile()) {
                    File jarDir = loc.getParentFile();
                    if (jarDir != null) {
                        if ("dist".equalsIgnoreCase(jarDir.getName()) && jarDir.getParentFile() != null) {
                            dir = jarDir.getParentFile();
                        } else {
                            dir = jarDir;
                        }
                    }
                }
            } catch (Exception ignored) {
                // pakai user.dir
            }
            base = dir;
        }
        return base;
    }

    /** Hanya untuk pengujian. */
    public static synchronized void setBase(File dir) {
        base = dir;
    }

    public static File configFile() {
        return new File(new File(base(), "config"), "db.properties");
    }

    public static File dataDir(String sub) {
        File d = new File(new File(base(), "data"), sub);
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
    }

    /** Mengubah path relatif (yang disimpan di database) menjadi File absolut. */
    public static File resolve(String relative) {
        if (relative == null || relative.trim().isEmpty()) {
            return null;
        }
        File f = new File(relative);
        return f.isAbsolute() ? f : new File(base(), relative);
    }
}

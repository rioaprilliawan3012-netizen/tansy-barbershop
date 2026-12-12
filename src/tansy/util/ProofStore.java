package tansy.util;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

/** Menyimpan salinan bukti pembayaran QRIS (tangkapan layar) ke folder data/qris_proofs. */
public final class ProofStore {

    private ProofStore() {
    }

    public static boolean isImage(File f) {
        String n = f.getName().toLowerCase(Locale.ROOT);
        return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".bmp") || n.endsWith(".gif");
    }

    /** Menyalin file ke penyimpanan aplikasi dan mengembalikan path relatif (untuk disimpan di database). */
    public static String store(File source, String invoiceNo) throws IOException {
        if (source == null || !source.isFile()) {
            throw new IOException("File bukti pembayaran tidak ditemukan.");
        }
        if (!isImage(source)) {
            throw new IOException("Bukti pembayaran harus berupa gambar (PNG, JPG, JPEG, BMP, GIF).");
        }
        if (source.length() > 15L * 1024 * 1024) {
            throw new IOException("Ukuran gambar bukti pembayaran maksimal 15 MB.");
        }
        String name = source.getName();
        String ext = name.substring(name.lastIndexOf('.')).toLowerCase(Locale.ROOT);
        String rel = "data/qris_proofs/" + invoiceNo + ext;
        File dest = AppPaths.resolve(rel);
        File dir = dest.getParentFile();
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Tidak dapat membuat folder " + dir);
        }
        Files.copy(source.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);
        return rel;
    }

    public static void deleteQuietly(String relative) {
        File f = AppPaths.resolve(relative);
        if (f != null && f.isFile()) {
            //noinspection ResultOfMethodCallIgnored
            f.delete();
        }
    }
}

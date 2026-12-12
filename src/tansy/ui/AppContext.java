package tansy.ui;

import java.awt.Window;
import tansy.model.User;

/** Akses halaman ke sesi aktif dan navigasi jendela utama. */
public interface AppContext {

    User user();

    Window window();

    /** Pindah ke halaman lain berdasarkan kunci (mis. "history"). */
    void navigate(String key);

    /** Memuat ulang nama toko dan elemen lain yang bergantung pada pengaturan. */
    void settingsChanged();
}

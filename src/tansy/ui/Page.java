package tansy.ui;

import java.awt.BorderLayout;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/** Dasar halaman konten. onShow() dipanggil setiap kali halaman ditampilkan (muat ulang data). */
public abstract class Page extends JPanel {

    private static final long serialVersionUID = 1L;

    protected final transient AppContext ctx;

    protected Page(AppContext ctx) {
        super(new BorderLayout());
        this.ctx = ctx;
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(22, 26, 22, 26));
    }

    public void onShow() {
        // diganti oleh subclass bila perlu
    }
}

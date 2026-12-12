package tansy.ui;

import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;

/** Pemilih periode: dari/sampai tanggal + tombol cepat. */
public class PeriodBar extends JPanel {

    private static final long serialVersionUID = 1L;

    private final DatePicker from;
    private final DatePicker to;
    private final List<Runnable> listeners = new ArrayList<>();
    private boolean silent;

    public PeriodBar(LocalDate f, LocalDate t) {
        super(new FlowLayout(FlowLayout.LEFT, 8, 0));
        setOpaque(false);
        from = new DatePicker(f);
        to = new DatePicker(t);
        add(UI.bold("Periode"));
        add(from);
        add(UI.muted("s/d"));
        add(to);
        add(quick("Hari Ini", () -> set(LocalDate.now(), LocalDate.now())));
        add(quick("7 Hari", () -> set(LocalDate.now().minusDays(6), LocalDate.now())));
        add(quick("Bulan Ini", () -> set(LocalDate.now().withDayOfMonth(1), LocalDate.now())));
        add(quick("Bulan Lalu", () -> {
            LocalDate first = LocalDate.now().withDayOfMonth(1).minusMonths(1);
            set(first, first.withDayOfMonth(first.lengthOfMonth()));
        }));
        add(quick("Tahun Ini", () -> set(LocalDate.now().withDayOfYear(1), LocalDate.now())));
        from.addActionListener(e -> fire());
        to.addActionListener(e -> fire());
    }

    private RoundButton quick(String text, Runnable r) {
        RoundButton b = new RoundButton(text, RoundButton.Kind.GHOST);
        b.addActionListener(e -> r.run());
        return b;
    }

    public void set(LocalDate f, LocalDate t) {
        silent = true;
        from.setDate(f);
        to.setDate(t);
        silent = false;
        fire();
    }

    public LocalDate from() {
        return from.getDate();
    }

    public LocalDate to() {
        return to.getDate();
    }

    /** True bila kedua tanggal terisi dan tanggal akhir tidak sebelum tanggal awal. */
    public boolean valid() {
        LocalDate f = from.getDate();
        LocalDate t = to.getDate();
        return f != null && t != null && !t.isBefore(f);
    }

    public void onChange(Runnable r) {
        listeners.add(r);
    }

    private void fire() {
        if (silent) {
            return;
        }
        for (Runnable r : new ArrayList<>(listeners)) {
            r.run();
        }
    }
}

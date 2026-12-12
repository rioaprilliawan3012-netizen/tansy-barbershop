package tansy.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JPanel;
import javax.swing.JTable;
import tansy.dao.BarberDao;
import tansy.dao.ReportDao;
import tansy.model.Barber;
import tansy.model.BarberSummary;

/** Kelola data barber (khusus owner). */
public class BarbersPage extends Page {

    private static final long serialVersionUID = 1L;

    private final SimpleTableModel model = new SimpleTableModel("Nama", "No. Telepon", "Status", "Layanan Dikerjakan")
            .types(String.class, String.class, String.class, Integer.class);
    private final JTable table = UI.table(model);
    private final RoundButton toggleBtn = new RoundButton("Nonaktifkan", RoundButton.Kind.SECONDARY);
    private List<Barber> current = new ArrayList<>();

    public BarbersPage(AppContext ctx) {
        super(ctx);
        RoundButton add = new RoundButton("+ Tambah Barber", RoundButton.Kind.PRIMARY);
        add.addActionListener(e -> edit(null));
        add(UI.pageHeader("Data Barber", "Barber yang aktif akan muncul sebagai pilihan di kasir.", add), BorderLayout.NORTH);

        UI.right(table, 3);
        UI.widths(table, 220, 160, 100, 140);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.rowAtPoint(e.getPoint()) >= 0) {
                    edit(selected());
                }
            }
        });
        table.getSelectionModel().addListSelectionListener(e -> updateToggle());

        JPanel content = UI.transparent(new BorderLayout(0, 12));
        content.add(UI.scroll(table), BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.setOpaque(false);
        RoundButton edit = new RoundButton("Ubah", RoundButton.Kind.SECONDARY);
        RoundButton del = new RoundButton("Hapus", RoundButton.Kind.DANGER);
        edit.addActionListener(e -> edit(selected()));
        toggleBtn.addActionListener(e -> toggle());
        del.addActionListener(e -> delete());
        btns.add(edit);
        btns.add(toggleBtn);
        btns.add(del);
        content.add(btns, BorderLayout.SOUTH);
        add(content, BorderLayout.CENTER);
    }

    private Barber selected() {
        int v = table.getSelectedRow();
        if (v < 0) {
            return null;
        }
        int m = table.convertRowIndexToModel(v);
        return m < current.size() ? current.get(m) : null;
    }

    private void updateToggle() {
        Barber b = selected();
        toggleBtn.setText(b != null && !b.active ? "Aktifkan" : "Nonaktifkan");
    }

    @Override
    public void onShow() {
        Dialogs.guard(this, this::load);
    }

    private void load() {
        current = BarberDao.listAll();
        Map<Integer, Integer> counts = new HashMap<>();
        for (BarberSummary s : ReportDao.byBarber(LocalDate.of(2000, 1, 1), LocalDate.of(2999, 12, 31))) {
            counts.put(s.barberId, s.serviceCount);
        }
        List<Object[]> rows = new ArrayList<>();
        for (Barber b : current) {
            rows.add(new Object[]{b.name, b.phone == null ? "-" : b.phone, b.active ? "Aktif" : "Nonaktif",
                counts.getOrDefault(b.id, 0)});
        }
        model.setRows(rows);
        updateToggle();
    }

    private void edit(Barber b) {
        if (b == null && table.getSelectedRow() >= 0) {
            b = selected();
        }
        final Barber target = b;
        BarberDialog d = new BarberDialog(ctx.window(), target);
        if (d.showDialog()) {
            load();
        }
    }

    private void toggle() {
        Barber b = selected();
        if (b == null) {
            Dialogs.info(this, "Pilih barber pada tabel terlebih dahulu.");
            return;
        }
        Dialogs.guard(this, () -> {
            BarberDao.setActive(b.id, !b.active);
            load();
        });
    }

    private void delete() {
        Barber b = selected();
        if (b == null) {
            Dialogs.info(this, "Pilih barber pada tabel terlebih dahulu.");
            return;
        }
        if (BarberDao.hasHistory(b.id)) {
            Dialogs.info(this, "Barber \"" + b.name + "\" sudah memiliki riwayat transaksi atau akun, sehingga tidak dapat dihapus. "
                    + "Gunakan tombol Nonaktifkan agar tidak muncul di kasir; riwayatnya tetap aman.");
            return;
        }
        if (Dialogs.confirmDanger(this, "Hapus barber?", "Barber \"" + b.name + "\" akan dihapus permanen.", "Hapus")) {
            Dialogs.guard(this, () -> {
                BarberDao.delete(b.id);
                load();
            });
        }
    }

    /** Dialog tambah/ubah barber. */
    private static final class BarberDialog extends FormDialog {

        private static final long serialVersionUID = 1L;
        private final transient Barber barber;
        private final RoundTextField name = new RoundTextField(22);
        private final RoundTextField phone = new RoundTextField(22).hint("Opsional");

        BarberDialog(java.awt.Window owner, Barber b) {
            super(owner, b == null ? "Tambah Barber" : "Ubah Barber", "Simpan");
            this.barber = b;
            if (b != null) {
                name.setText(b.name);
                phone.setText(b.phone == null ? "" : b.phone);
            }
            addRow("Nama", name);
            addRow("No. Telepon", phone);
        }

        @Override
        protected boolean onSave() {
            if (barber == null) {
                BarberDao.add(name.getText(), phone.getText());
            } else {
                BarberDao.update(barber.id, name.getText(), phone.getText());
            }
            return true;
        }
    }
}

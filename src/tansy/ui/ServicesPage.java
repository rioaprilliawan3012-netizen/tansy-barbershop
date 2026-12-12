package tansy.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import tansy.dao.ServiceDao;
import tansy.db.DataException;
import tansy.model.Category;
import tansy.model.Service;
import tansy.util.Fmt;

/** Kelola data layanan dan harga (khusus owner). */
public class ServicesPage extends Page {

    private static final long serialVersionUID = 1L;

    private final SimpleTableModel model = new SimpleTableModel("Kategori", "Layanan", "Harga", "Status")
            .types(String.class, String.class, Long.class, String.class);
    private final JTable table = UI.table(model);
    private final RoundButton toggleBtn = new RoundButton("Nonaktifkan", RoundButton.Kind.SECONDARY);
    private final JLabel info = UI.muted(" ");
    private List<Service> current = new ArrayList<>();

    public ServicesPage(AppContext ctx) {
        super(ctx);
        RoundButton add = new RoundButton("+ Tambah Layanan", RoundButton.Kind.PRIMARY);
        add.addActionListener(e -> edit(null));
        add(UI.pageHeader("Data Layanan",
                "Perubahan harga hanya berlaku untuk transaksi berikutnya; transaksi lama tetap memakai harga saat itu.", add),
                BorderLayout.NORTH);

        UI.money(table, 2);
        UI.widths(table, 180, 240, 120, 100);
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

        JPanel foot = UI.transparent(new BorderLayout());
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
        foot.add(btns, BorderLayout.WEST);
        foot.add(info, BorderLayout.EAST);
        content.add(foot, BorderLayout.SOUTH);
        add(content, BorderLayout.CENTER);
    }

    private Service selected() {
        int v = table.getSelectedRow();
        if (v < 0) {
            return null;
        }
        int m = table.convertRowIndexToModel(v);
        return m < current.size() ? current.get(m) : null;
    }

    private void updateToggle() {
        Service s = selected();
        toggleBtn.setText(s != null && !s.active ? "Aktifkan" : "Nonaktifkan");
    }

    @Override
    public void onShow() {
        Dialogs.guard(this, this::load);
    }

    private void load() {
        current = ServiceDao.listAll();
        List<Object[]> rows = new ArrayList<>();
        int active = 0;
        for (Service s : current) {
            rows.add(new Object[]{s.categoryName, s.name, s.price, s.active ? "Aktif" : "Nonaktif"});
            if (s.active) {
                active++;
            }
        }
        model.setRows(rows);
        info.setText(current.size() + " layanan  •  " + active + " aktif");
        updateToggle();
    }

    private void edit(Service s) {
        ServiceDialog d = new ServiceDialog(ctx.window(), s);
        if (d.showDialog()) {
            load();
        }
    }

    private void toggle() {
        Service s = selected();
        if (s == null) {
            Dialogs.info(this, "Pilih layanan pada tabel terlebih dahulu.");
            return;
        }
        Dialogs.guard(this, () -> {
            ServiceDao.setActive(s.id, !s.active);
            load();
        });
    }

    private void delete() {
        Service s = selected();
        if (s == null) {
            Dialogs.info(this, "Pilih layanan pada tabel terlebih dahulu.");
            return;
        }
        if (ServiceDao.isUsed(s.id)) {
            Dialogs.info(this, "Layanan \"" + s.name + "\" sudah dipakai pada transaksi, sehingga tidak dapat dihapus. "
                    + "Gunakan tombol Nonaktifkan agar tidak muncul di kasir; riwayat transaksinya tetap utuh.");
            return;
        }
        if (Dialogs.confirmDanger(this, "Hapus layanan?", "Layanan \"" + s.name + "\" (" + Fmt.rp(s.price)
                + ") akan dihapus permanen.", "Hapus")) {
            Dialogs.guard(this, () -> {
                ServiceDao.delete(s.id);
                load();
            });
        }
    }

    /** Dialog tambah/ubah layanan. */
    private static final class ServiceDialog extends FormDialog {

        private static final long serialVersionUID = 1L;
        private final transient Service service;
        private final RoundCombo<Category> category = new RoundCombo<>();
        private final RoundTextField name = new RoundTextField(22);
        private final MoneyField price = new MoneyField(12);

        ServiceDialog(java.awt.Window owner, Service s) {
            super(owner, s == null ? "Tambah Layanan" : "Ubah Layanan", "Simpan");
            this.service = s;
            List<Category> cats = ServiceDao.categories();
            category.setModel(new DefaultComboBoxModel<>(cats.toArray(new Category[0])));
            if (s != null) {
                name.setText(s.name);
                price.setValue(s.price);
                for (Category c : cats) {
                    if (c.id == s.categoryId) {
                        category.setSelectedItem(c);
                    }
                }
            }
            price.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
            addRow("Kategori", category);
            addRow("Nama Layanan", name);
            addRow("Harga (Rp)", price);
        }

        @Override
        protected boolean onSave() {
            Category c = (Category) category.getSelectedItem();
            if (c == null) {
                throw new DataException("Kategori belum dipilih.");
            }
            if (service == null) {
                ServiceDao.add(c.id, name.getText(), price.getValue());
            } else {
                ServiceDao.update(service.id, c.id, name.getText(), price.getValue());
            }
            return true;
        }
    }
}

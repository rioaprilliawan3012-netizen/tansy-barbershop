package tansy.ui;

import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import javax.swing.DefaultComboBoxModel;
import tansy.dao.BarberDao;
import tansy.dao.UserDao;
import tansy.model.Barber;

/** Tambah akun pengguna baru (Admin/Kasir atau Owner). */
public class UserDialog extends FormDialog {

    private static final long serialVersionUID = 1L;

    private static final String NONE = "(bukan barber)";

    private final RoundTextField username = new RoundTextField(20);
    private final RoundTextField fullName = new RoundTextField(20);
    private final RoundCombo<String> role = new RoundCombo<>(new String[]{"Admin (Kasir)", "Owner"});
    private final RoundCombo<Object> barber = new RoundCombo<>();
    private final RoundPasswordField password = new RoundPasswordField(20);

    public UserDialog(Window owner) {
        super(owner, "Tambah Akun", "Simpan");
        List<Object> items = new ArrayList<>();
        items.add(NONE);
        items.addAll(BarberDao.listActive());
        barber.setModel(new DefaultComboBoxModel<>(items.toArray()));
        addRow("Username", username);
        addRow("Nama lengkap", fullName);
        addRow("Peran", role);
        addRow("Terhubung ke barber", barber);
        addRow("Password", password.hint("Minimal 6 karakter"));
    }

    @Override
    protected boolean onSave() {
        Object b = barber.getSelectedItem();
        Integer barberId = b instanceof Barber ? ((Barber) b).id : null;
        UserDao.add(username.getText(), fullName.getText(), role.getSelectedIndex() == 1 ? "OWNER" : "ADMIN", barberId,
                new String(password.getPassword()));
        return true;
    }
}

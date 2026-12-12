package tansy.ui;

import java.awt.Window;
import tansy.dao.UserDao;
import tansy.db.DataException;
import tansy.model.User;

/** Ubah password sendiri (butuh password lama) atau reset password pengguna lain (oleh owner). */
public class PasswordDialog extends FormDialog {

    private static final long serialVersionUID = 1L;

    private final transient User target;
    private final boolean requireOld;
    private final RoundPasswordField oldPw = new RoundPasswordField(20);
    private final RoundPasswordField newPw = new RoundPasswordField(20);
    private final RoundPasswordField confirmPw = new RoundPasswordField(20);

    public PasswordDialog(Window owner, User target, boolean requireOld) {
        super(owner, requireOld ? "Ubah Password" : "Reset Password: " + target.username, "Simpan");
        this.target = target;
        this.requireOld = requireOld;
        if (requireOld) {
            addRow("Password lama", oldPw);
        }
        addRow("Password baru", newPw.hint("Minimal 6 karakter"));
        addRow("Ulangi password", confirmPw);
    }

    @Override
    protected boolean onSave() {
        if (requireOld && UserDao.authenticate(target.username, new String(oldPw.getPassword())) == null) {
            throw new DataException("Password lama tidak sesuai.");
        }
        String n = new String(newPw.getPassword());
        if (!n.equals(new String(confirmPw.getPassword()))) {
            throw new DataException("Konfirmasi password tidak sama dengan password baru.");
        }
        UserDao.changePassword(target.id, n);
        return true;
    }
}

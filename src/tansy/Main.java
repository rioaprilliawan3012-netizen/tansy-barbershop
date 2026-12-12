package tansy;

import javax.swing.SwingUtilities;
import tansy.db.Db;
import tansy.model.User;
import tansy.ui.DbSetupDialog;
import tansy.ui.LoginFrame;
import tansy.ui.MainFrame;
import tansy.ui.UI;

/** Titik masuk aplikasi Tansy Barbershop. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        UI.installLookAndFeel();
        SwingUtilities.invokeLater(Main::start);
    }

    private static void start() {
        String err = Db.test(Db.config());
        while (err != null) {
            DbSetupDialog dlg = new DbSetupDialog(null, err);
            if (!dlg.showDialog()) {
                System.exit(0);
            }
            err = Db.test(Db.config());
        }
        showLogin();
    }

    static void showLogin() {
        new LoginFrame(Main::showMain).setVisible(true);
    }

    static void showMain(User user) {
        new MainFrame(user, Main::showLogin).setVisible(true);
    }
}

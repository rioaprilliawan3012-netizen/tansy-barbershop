package tansy.ui;

import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.border.EmptyBorder;
import tansy.db.DataException;

/** Dasar dialog formulir: baris label + isian, pesan kesalahan sebaris, tombol Simpan/Batal. */
public abstract class FormDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    protected final JPanel form = new JPanel(new GridBagLayout());
    protected final RoundButton saveButton;
    protected final RoundButton cancelButton = new RoundButton("Batal", RoundButton.Kind.SECONDARY);
    private final JLabel errorLabel = new JLabel(" ");
    private final Window ownerWindow;
    private boolean saved;
    private int row;

    protected FormDialog(Window owner, String title, String saveText) {
        super(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        this.ownerWindow = owner;
        this.saveButton = new RoundButton(saveText, RoundButton.Kind.PRIMARY);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(Theme.SURFACE);
        root.setBorder(new EmptyBorder(22, 26, 18, 26));

        root.add(UI.h2(title), BorderLayout.NORTH);
        form.setOpaque(false);
        root.add(form, BorderLayout.CENTER);

        errorLabel.setFont(Theme.base());
        errorLabel.setForeground(Theme.DANGER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancelButton);
        buttons.add(saveButton);
        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setOpaque(false);
        south.add(errorLabel, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.EAST);
        root.add(south, BorderLayout.SOUTH);
        setContentPane(root);

        cancelButton.addActionListener(e -> dispose());
        saveButton.addActionListener(e -> doSave());
        getRootPane().setDefaultButton(saveButton);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    protected void addRow(String label, JComponent field) {
        GridBagConstraints c = UI.gbc(0, row);
        c.insets = new Insets(0, 0, 12, 14);
        c.anchor = GridBagConstraints.NORTHWEST;
        JLabel l = UI.bold(label);
        l.setBorder(new EmptyBorder(9, 0, 0, 0));
        form.add(l, c);
        GridBagConstraints f = UI.gbc(1, row);
        f.insets = new Insets(0, 0, 12, 0);
        f.fill = GridBagConstraints.HORIZONTAL;
        f.weightx = 1;
        form.add(field, f);
        row++;
    }

    protected void addFull(JComponent comp) {
        GridBagConstraints c = UI.gbc(0, row);
        c.gridwidth = 2;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.insets = new Insets(0, 0, 12, 0);
        form.add(comp, c);
        row++;
    }

    protected void fail(String message) {
        errorLabel.setText(message);
        pack();
    }

    /** Mengembalikan true bila data valid dan tersimpan (dialog ditutup). Boleh melempar DataException. */
    protected abstract boolean onSave();

    private void doSave() {
        errorLabel.setText(" ");
        try {
            if (onSave()) {
                saved = true;
                dispose();
            }
        } catch (DataException e) {
            fail(e.getMessage());
        } catch (RuntimeException e) {
            e.printStackTrace();
            fail("Terjadi kesalahan: " + e);
        }
    }

    /** Menampilkan dialog; true bila disimpan. */
    public boolean showDialog() {
        setMinimumSize(new java.awt.Dimension(440, 0));
        pack();
        setLocationRelativeTo(ownerWindow);
        setVisible(true);
        return saved;
    }
}

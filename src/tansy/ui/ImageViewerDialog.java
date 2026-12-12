package tansy.ui;

import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Image;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

/** Menampilkan gambar (bukti QRIS / kode QRIS) dengan skala menyesuaikan layar. */
public class ImageViewerDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    public ImageViewerDialog(Window owner, String title, String caption, File file) {
        super(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Theme.SURFACE);
        root.setBorder(new EmptyBorder(18, 20, 16, 20));
        if (caption != null) {
            root.add(UI.muted(caption), BorderLayout.NORTH);
        }

        JComponent body;
        BufferedImage img = null;
        String problem = null;
        if (file == null || !file.isFile()) {
            problem = "File gambar tidak ditemukan." + (file == null ? "" : "\n" + file.getPath());
        } else {
            try {
                img = ImageIO.read(file);
                if (img == null) {
                    problem = "File bukan gambar yang dapat dibuka.";
                }
            } catch (IOException e) {
                problem = "Gagal membuka gambar: " + e.getMessage();
            }
        }
        if (img != null) {
            Dimension screen = java.awt.Toolkit.getDefaultToolkit().getScreenSize();
            int maxW = Math.min(620, screen.width - 160);
            int maxH = Math.min(720, screen.height - 220);
            double s = Math.min(1.0, Math.min(maxW / (double) img.getWidth(), maxH / (double) img.getHeight()));
            Image scaled = s < 1.0
                    ? img.getScaledInstance((int) (img.getWidth() * s), (int) (img.getHeight() * s), Image.SCALE_SMOOTH) : img;
            JLabel l = new JLabel(new ImageIcon(scaled), SwingConstants.CENTER);
            l.setBorder(javax.swing.BorderFactory.createLineBorder(Theme.BORDER));
            body = l;
        } else {
            JLabel l = new JLabel("<html><div style='width:280px'>" + problem.replace("\n", "<br>") + "</div></html>");
            l.setFont(Theme.base());
            l.setForeground(Theme.DANGER);
            l.setBorder(new EmptyBorder(20, 10, 20, 10));
            body = l;
        }
        root.add(body, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        RoundButton close = new RoundButton("Tutup", RoundButton.Kind.PRIMARY);
        close.addActionListener(e -> dispose());
        buttons.add(close);
        root.add(buttons, BorderLayout.SOUTH);
        setContentPane(root);
        getRootPane().setDefaultButton(close);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setLocationRelativeTo(owner);
    }
}

package tansy.ui;

import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.border.EmptyBorder;
import tansy.model.Transaction;

/** Pratinjau struk dengan tombol cetak dan simpan gambar. */
public class ReceiptDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final transient BufferedImage image;
    private final transient Transaction trx;

    public ReceiptDialog(Window owner, Transaction t, boolean justSaved) {
        super(owner, "Struk " + t.invoiceNo, Dialog.ModalityType.APPLICATION_MODAL);
        this.trx = t;
        this.image = ReceiptRenderer.render(t);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Theme.BG);
        root.setBorder(new EmptyBorder(18, 20, 16, 20));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        if (justSaved) {
            head.add(UI.badge("Transaksi tersimpan", Theme.SUCCESS, Theme.SUCCESS_SOFT), BorderLayout.WEST);
        } else {
            head.add(UI.h2("Struk Pembayaran"), BorderLayout.WEST);
        }
        root.add(head, BorderLayout.NORTH);

        JLabel pic = new JLabel(new ImageIcon(image));
        pic.setBorder(new EmptyBorder(0, 0, 0, 0));
        JPanel paper = new JPanel(new BorderLayout());
        paper.setBackground(java.awt.Color.WHITE);
        paper.setBorder(javax.swing.BorderFactory.createLineBorder(Theme.BORDER));
        paper.add(pic, BorderLayout.CENTER);
        JPanel holder = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        holder.setOpaque(false);
        holder.add(paper);
        JScrollPane sp = UI.scrollPlain(holder);
        int h = Math.min(image.getHeight() + 30, 560);
        sp.setPreferredSize(new java.awt.Dimension(image.getWidth() + 50, h));
        root.add(sp, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        RoundButton save = new RoundButton("Simpan Gambar", RoundButton.Kind.SECONDARY);
        RoundButton print = new RoundButton("Cetak Struk", RoundButton.Kind.SECONDARY);
        RoundButton close = new RoundButton(justSaved ? "Selesai" : "Tutup", RoundButton.Kind.PRIMARY);
        save.addActionListener(e -> saveImage());
        print.addActionListener(e -> print());
        close.addActionListener(e -> dispose());
        buttons.add(save);
        buttons.add(print);
        buttons.add(close);
        root.add(buttons, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(close);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setLocationRelativeTo(owner);
    }

    private void saveImage() {
        File f = UI.chooseFile(this, "Simpan struk sebagai gambar", true, "Struk-" + trx.invoiceNo + ".png", "Gambar PNG", "png");
        if (f == null) {
            return;
        }
        try {
            ImageIO.write(image, "png", f);
            Dialogs.success(this, "Struk disimpan di:\n" + f.getAbsolutePath());
        } catch (IOException ex) {
            Dialogs.error(this, "Gagal menyimpan gambar: " + ex.getMessage());
        }
    }

    private void print() {
        try {
            PrinterJob job = PrinterJob.getPrinterJob();
            job.setJobName("Struk " + trx.invoiceNo);
            job.setPrintable((Graphics g, PageFormat pf, int page) -> {
                if (page > 0) {
                    return Printable.NO_SUCH_PAGE;
                }
                double maxW = Math.min(pf.getImageableWidth(), 227); // maksimal sekitar 80 mm
                double scale = maxW / image.getWidth();
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g;
                g2.translate(pf.getImageableX(), pf.getImageableY());
                g2.scale(scale, scale);
                g2.drawImage(image, 0, 0, null);
                return Printable.PAGE_EXISTS;
            });
            if (job.printDialog()) {
                job.print();
            }
        } catch (PrinterException ex) {
            Dialogs.error(this, "Gagal mencetak: " + ex.getMessage());
        } catch (java.awt.HeadlessException ex) {
            Dialogs.error(this, "Pencetakan tidak tersedia pada lingkungan ini.");
        }
    }
}

package tansy.ui;

import java.awt.Graphics;
import javax.swing.JPasswordField;
import javax.swing.border.EmptyBorder;

public class RoundPasswordField extends JPasswordField {

    private String hint;

    public RoundPasswordField(int columns) {
        super(columns);
        setOpaque(false);
        setFont(Theme.base());
        setForeground(Theme.TEXT);
        setCaretColor(Theme.TEXT);
        setSelectionColor(Theme.ACCENT_SOFT);
        setSelectedTextColor(Theme.TEXT);
        setBorder(new EmptyBorder(8, 12, 8, 12));
        addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                repaint();
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                repaint();
            }
        });
    }

    public RoundPasswordField hint(String h) {
        this.hint = h;
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        FieldPainter.background(this, g);
        super.paintComponent(g);
        FieldPainter.foreground(this, g, hint, false);
    }
}

package tansy.ui;

import java.awt.Graphics;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

public class RoundTextField extends JTextField {

    private String hint;
    private boolean invalid;

    public RoundTextField() {
        this(0);
    }

    public RoundTextField(int columns) {
        super(columns);
        setOpaque(false);
        setFont(Theme.base());
        setForeground(Theme.TEXT);
        setCaretColor(Theme.TEXT);
        setSelectionColor(Theme.ACCENT_SOFT);
        setSelectedTextColor(Theme.TEXT);
        setDisabledTextColor(Theme.MUTED);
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

    public RoundTextField hint(String h) {
        this.hint = h;
        return this;
    }

    public void setInvalid(boolean v) {
        this.invalid = v;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        FieldPainter.background(this, g);
        super.paintComponent(g);
        FieldPainter.foreground(this, g, hint, invalid);
    }
}

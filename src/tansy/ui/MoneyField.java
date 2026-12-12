package tansy.ui;

import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import tansy.util.Fmt;

/** Kolom isian rupiah: hanya angka, otomatis diberi pemisah ribuan (30000 -> 30.000). */
public class MoneyField extends RoundTextField {

    private static final long serialVersionUID = 1L;

    private boolean updating;

    public MoneyField(int columns) {
        super(columns);
        getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                reformat();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                reformat();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                reformat();
            }
        });
    }

    private void reformat() {
        if (updating) {
            return;
        }
        SwingUtilities.invokeLater(() -> {
            String t = getText();
            StringBuilder digits = new StringBuilder();
            for (char c : t.toCharArray()) {
                if (c >= '0' && c <= '9') {
                    digits.append(c);
                }
            }
            if (digits.length() > 12) {
                digits.setLength(12);
            }
            String want = digits.length() == 0 ? "" : Fmt.num(Long.parseLong(digits.toString()));
            if (!want.equals(t)) {
                updating = true;
                try {
                    setText(want);
                    setCaretPosition(want.length());
                } finally {
                    updating = false;
                }
            }
        });
    }

    /** Nilai dalam rupiah; 0 bila kosong. */
    public long getValue() {
        return Fmt.parseMoney(getText());
    }

    public void setValue(long v) {
        setText(v <= 0 ? "" : Fmt.num(v));
    }
}

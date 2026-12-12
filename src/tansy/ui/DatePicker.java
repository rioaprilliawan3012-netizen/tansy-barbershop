package tansy.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import tansy.util.Fmt;

/** Pemilih tanggal: kolom teks dd/MM/yyyy + kalender popup. */
public class DatePicker extends JPanel {

    private static final long serialVersionUID = 1L;

    private final RoundTextField field = new RoundTextField(8);
    private final JButton calBtn;
    private final List<ActionListener> listeners = new ArrayList<>();
    private LocalDate date;

    public DatePicker(LocalDate initial) {
        super(new BorderLayout(4, 0));
        setOpaque(false);
        this.date = initial;
        field.setText(Fmt.date(initial));
        field.setBorder(new EmptyBorder(8, 12, 8, 8));
        calBtn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? Theme.ACCENT_SOFT : Theme.SURFACE);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, FieldPainter.ARC, FieldPainter.ARC);
                g2.setColor(Theme.BORDER_STRONG);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, FieldPainter.ARC, FieldPainter.ARC);
                int cx = getWidth() / 2;
                int cy = getHeight() / 2;
                g2.setColor(Theme.TEXT);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(cx - 7, cy - 6, 14, 13, 3, 3);
                g2.drawLine(cx - 7, cy - 2, cx + 7, cy - 2);
                g2.drawLine(cx - 3, cy - 8, cx - 3, cy - 4);
                g2.drawLine(cx + 3, cy - 8, cx + 3, cy - 4);
                g2.fillRect(cx - 4, cy + 1, 2, 2);
                g2.fillRect(cx + 1, cy + 1, 2, 2);
                g2.dispose();
            }
        };
        calBtn.setRolloverEnabled(true);
        calBtn.setContentAreaFilled(false);
        calBtn.setBorderPainted(false);
        calBtn.setFocusPainted(false);
        calBtn.setOpaque(false);
        calBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        calBtn.setPreferredSize(new Dimension(38, 36));
        calBtn.setToolTipText("Pilih tanggal");
        calBtn.addActionListener(e -> showCalendar());
        add(field, BorderLayout.CENTER);
        add(calBtn, BorderLayout.EAST);

        field.addActionListener(e -> commitText());
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                commitText();
            }
        });
    }

    public LocalDate getDate() {
        commitText();
        return date;
    }

    public void setDate(LocalDate d) {
        this.date = d;
        field.setText(Fmt.date(d));
        field.setInvalid(false);
    }

    public void addActionListener(ActionListener l) {
        listeners.add(l);
    }

    private void fire() {
        ActionEvent ev = new ActionEvent(this, ActionEvent.ACTION_PERFORMED, "date");
        for (ActionListener l : new ArrayList<>(listeners)) {
            l.actionPerformed(ev);
        }
    }

    private void commitText() {
        String t = field.getText().trim();
        LocalDate parsed = null;
        boolean ok = false;
        if (!t.isEmpty()) {
            try {
                parsed = LocalDate.parse(t, Fmt.DATE);
                ok = true;
            } catch (DateTimeParseException e) {
                ok = false;
            }
        }
        if (!ok) {
            field.setInvalid(true);
            field.setText(Fmt.date(date));
            field.setInvalid(false);
            return;
        }
        field.setInvalid(false);
        if (!parsed.equals(date)) {
            date = parsed;
            field.setText(Fmt.date(date));
            fire();
        } else {
            field.setText(Fmt.date(date));
        }
    }

    private void showCalendar() {
        JPopupMenu pop = new JPopupMenu();
        pop.setBorder(new LineBorder(Theme.BORDER_STRONG));
        pop.add(new CalendarPanel(date == null ? LocalDate.now() : date, d -> {
            pop.setVisible(false);
            setDate(d);
            fire();
        }));
        pop.show(this, 0, getHeight() + 2);
    }

    private static class CalendarPanel extends JPanel {

        private static final long serialVersionUID = 1L;
        private YearMonth shown;
        private final LocalDate selected;
        private final java.util.function.Consumer<LocalDate> onPick;
        private final JLabel title = new JLabel("", SwingConstants.CENTER);
        private final JPanel grid = new JPanel(new GridLayout(0, 7, 2, 2));

        CalendarPanel(LocalDate selected, java.util.function.Consumer<LocalDate> onPick) {
            super(new BorderLayout(0, 8));
            this.selected = selected;
            this.shown = YearMonth.from(selected);
            this.onPick = onPick;
            setBackground(Theme.SURFACE);
            setBorder(new EmptyBorder(12, 12, 12, 12));
            JPanel head = new JPanel(new BorderLayout());
            head.setOpaque(false);
            head.add(navButton("‹", -1), BorderLayout.WEST);
            title.setFont(Theme.bold(13f));
            head.add(title, BorderLayout.CENTER);
            head.add(navButton("›", 1), BorderLayout.EAST);
            add(head, BorderLayout.NORTH);
            grid.setOpaque(false);
            add(grid, BorderLayout.CENTER);
            JPanel foot = new JPanel(new BorderLayout());
            foot.setOpaque(false);
            RoundButton today = new RoundButton("Hari ini", RoundButton.Kind.GHOST);
            today.addActionListener(e -> onPick.accept(LocalDate.now()));
            foot.add(today, BorderLayout.WEST);
            add(foot, BorderLayout.SOUTH);
            rebuild();
        }

        private JButton navButton(String s, int delta) {
            RoundButton b = new RoundButton(s, RoundButton.Kind.GHOST);
            b.setFont(Theme.bold(18f));
            b.setPreferredSize(new Dimension(36, 30));
            b.addActionListener(e -> {
                shown = shown.plusMonths(delta);
                rebuild();
            });
            return b;
        }

        private void rebuild() {
            title.setText(Fmt.monthName(shown.getMonthValue()) + " " + shown.getYear());
            grid.removeAll();
            String[] names = {"Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min"};
            for (String n : names) {
                JLabel l = new JLabel(n, SwingConstants.CENTER);
                l.setFont(Theme.bold(11f));
                l.setForeground(Theme.MUTED);
                l.setPreferredSize(new Dimension(36, 22));
                grid.add(l);
            }
            LocalDate first = shown.atDay(1);
            int offset = first.getDayOfWeek().getValue() - DayOfWeek.MONDAY.getValue();
            for (int i = 0; i < offset; i++) {
                grid.add(new JLabel(""));
            }
            LocalDate today = LocalDate.now();
            for (int d = 1; d <= shown.lengthOfMonth(); d++) {
                final LocalDate day = shown.atDay(d);
                boolean sel = day.equals(selected);
                boolean isToday = day.equals(today);
                JButton b = new JButton(Integer.toString(d)) {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        if (sel) {
                            g2.setColor(Theme.ACCENT);
                            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                        } else if (getModel().isRollover()) {
                            g2.setColor(Theme.ACCENT_SOFT);
                            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                        } else if (isToday) {
                            g2.setColor(Theme.ACCENT);
                            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                        }
                        g2.dispose();
                        super.paintComponent(g);
                    }
                };
                b.setRolloverEnabled(true);
                b.setMargin(new java.awt.Insets(0, 0, 0, 0));
                b.setBorder(new EmptyBorder(0, 0, 0, 0));
                b.setContentAreaFilled(false);
                b.setBorderPainted(false);
                b.setFocusPainted(false);
                b.setOpaque(false);
                b.setFont(sel ? Theme.bold(12.5f) : Theme.plain(12.5f));
                b.setForeground(sel ? new Color(0x2A1E00) : Theme.TEXT);
                b.setPreferredSize(new Dimension(36, 30));
                b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                b.addActionListener(e -> onPick.accept(day));
                grid.add(b);
            }
            revalidate();
            repaint();
            java.awt.Window w = javax.swing.SwingUtilities.getWindowAncestor(this);
            if (w != null) {
                w.pack();
            }
        }
    }
}

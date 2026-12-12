package tansy.ui;

import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;

/** Model tabel sederhana: kolom tetap, baris berupa Object[]. Sel tidak dapat diubah kecuali ditandai. */
public class SimpleTableModel extends AbstractTableModel {

    private static final long serialVersionUID = 1L;

    private final String[] columns;
    private final Class<?>[] types;
    private final boolean[] editable;
    private List<Object[]> rows = new ArrayList<>();

    public SimpleTableModel(String... columns) {
        this.columns = columns;
        this.types = new Class<?>[columns.length];
        this.editable = new boolean[columns.length];
        java.util.Arrays.fill(types, Object.class);
    }

    public SimpleTableModel types(Class<?>... t) {
        System.arraycopy(t, 0, types, 0, Math.min(t.length, types.length));
        return this;
    }

    public SimpleTableModel editableColumns(int... cols) {
        for (int c : cols) {
            editable[c] = true;
        }
        return this;
    }

    public void setRows(List<Object[]> newRows) {
        this.rows = new ArrayList<>(newRows);
        fireTableDataChanged();
    }

    public void addRow(Object[] row) {
        rows.add(row);
        fireTableRowsInserted(rows.size() - 1, rows.size() - 1);
    }

    public void removeRow(int i) {
        rows.remove(i);
        fireTableRowsDeleted(i, i);
    }

    public void clear() {
        rows.clear();
        fireTableDataChanged();
    }

    public Object[] row(int i) {
        return rows.get(i);
    }

    public List<Object[]> rows() {
        return rows;
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return columns.length;
    }

    @Override
    public String getColumnName(int c) {
        return columns[c];
    }

    @Override
    public Class<?> getColumnClass(int c) {
        return types[c];
    }

    @Override
    public boolean isCellEditable(int r, int c) {
        return editable[c];
    }

    @Override
    public Object getValueAt(int r, int c) {
        return rows.get(r)[c];
    }

    @Override
    public void setValueAt(Object v, int r, int c) {
        rows.get(r)[c] = v;
        fireTableCellUpdated(r, c);
    }
}

package tansy.util;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.swing.table.TableModel;

/** Ekspor ke CSV. Pemisah titik koma + BOM UTF-8 agar langsung rapi di Excel (pengaturan regional Indonesia). */
public final class Csv {

    private Csv() {
    }

    public static void write(File file, List<String[]> rows) throws IOException {
        try (Writer w = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            w.write('﻿');
            for (String[] row : rows) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < row.length; i++) {
                    if (i > 0) {
                        sb.append(';');
                    }
                    sb.append(escape(row[i]));
                }
                sb.append("\r\n");
                w.write(sb.toString());
            }
        }
    }

    public static void write(File file, TableModel model) throws IOException {
        java.util.ArrayList<String[]> rows = new java.util.ArrayList<>();
        String[] head = new String[model.getColumnCount()];
        for (int c = 0; c < head.length; c++) {
            head[c] = model.getColumnName(c);
        }
        rows.add(head);
        for (int r = 0; r < model.getRowCount(); r++) {
            String[] row = new String[head.length];
            for (int c = 0; c < head.length; c++) {
                Object v = model.getValueAt(r, c);
                row[c] = v == null ? "" : v.toString();
            }
            rows.add(row);
        }
        write(file, rows);
    }

    private static String escape(String s) {
        if (s == null) {
            return "";
        }
        // cegah "CSV injection" pada Excel
        if (!s.isEmpty() && "=+@".indexOf(s.charAt(0)) >= 0) {
            s = "'" + s;
        }
        if (s.indexOf(';') >= 0 || s.indexOf('"') >= 0 || s.indexOf('\n') >= 0 || s.indexOf('\r') >= 0) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}

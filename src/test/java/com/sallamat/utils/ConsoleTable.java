package com.sallamat.utils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** بديل console.table – بيطبع List<Map> كجدول في التيرمنال */
public final class ConsoleTable {

    private ConsoleTable() {}

    public static void print(List<? extends Map<String, ?>> rows) {
        if (rows == null || rows.isEmpty()) return;
        Set<String> cols = new LinkedHashSet<>();
        rows.forEach(r -> cols.addAll(r.keySet()));
        List<String> headers = new ArrayList<>();
        headers.add("(index)");
        headers.addAll(cols);

        List<List<String>> lines = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            List<String> line = new ArrayList<>();
            line.add(String.valueOf(i));
            for (String c : cols) {
                Object v = rows.get(i).get(c);
                line.add(v == null ? "" : String.valueOf(v).replace('\n', ' '));
            }
            lines.add(line);
        }

        int[] width = new int[headers.size()];
        for (int c = 0; c < headers.size(); c++) {
            width[c] = headers.get(c).length();
            for (List<String> l : lines) width[c] = Math.max(width[c], Math.min(60, l.get(c).length()));
        }

        StringBuilder sb = new StringBuilder();
        String sep = border(width, '┌', '┬', '┐');
        sb.append(sep).append('\n').append(row(headers, width)).append('\n').append(border(width, '├', '┼', '┤')).append('\n');
        for (List<String> l : lines) sb.append(row(l, width)).append('\n');
        sb.append(border(width, '└', '┴', '┘'));
        System.out.println(sb);
    }

    private static String border(int[] width, char left, char mid, char right) {
        StringBuilder sb = new StringBuilder().append(left);
        for (int i = 0; i < width.length; i++) {
            sb.append("─".repeat(width[i] + 2)).append(i == width.length - 1 ? right : mid);
        }
        return sb.toString();
    }

    private static String row(List<String> cells, int[] width) {
        StringBuilder sb = new StringBuilder("│");
        for (int i = 0; i < cells.size(); i++) {
            String v = cells.get(i);
            if (v.length() > 60) v = v.substring(0, 59) + "…";
            sb.append(' ').append(v).append(" ".repeat(width[i] - v.length())).append(" │");
        }
        return sb.toString();
    }
}

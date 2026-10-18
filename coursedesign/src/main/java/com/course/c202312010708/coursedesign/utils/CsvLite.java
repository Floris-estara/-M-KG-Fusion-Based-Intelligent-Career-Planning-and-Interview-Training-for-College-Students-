package com.course.c202312010708.coursedesign.utils;

import java.util.ArrayList;
import java.util.List;

/**
 * 极简 CSV 解析（支持逗号分隔与双引号包裹，双引号内允许逗号；双引号转义为 ""）
 * 目标：用于批量导入资源，不引入额外依赖。
 */
public class CsvLite {
    public static List<String> parseLine(String line) {
        List<String> out = new ArrayList<>();
        if (line == null) return out;
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    // escaped quote
                    cur.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                out.add(cur.toString().trim());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        out.add(cur.toString().trim());
        return out;
    }
}


package com.terrygao.codegen.util;

/**
 * 简易格式化（不使用 google-java-format）：
 * - 规范换行
 * - 合并多余空行
 * - 去除行尾空白
 * 注意：不会自动重新排参数换行，仅做最基本清理。
 */
public class FormattingUtil {

    public static String formatJava(String src) {
        if (src == null || src.isBlank()) return src;
        String normalized = src.replace("\r\n", "\n");
        String[] lines = normalized.split("\n");
        StringBuilder sb = new StringBuilder();
        int blankRun = 0;
        for (String raw : lines) {
            String line = rtrim(raw);
            if (line.isBlank()) {
                blankRun++;
                if (blankRun > 1) continue;
                sb.append("\n");
            } else {
                blankRun = 0;
                sb.append(line).append("\n");
            }
        }
        return sb.toString();
    }

    private static String rtrim(String l) {
        int end = l.length();
        while (end > 0 && Character.isWhitespace(l.charAt(end - 1))) end--;
        return l.substring(0, end);
    }
}
package com.terrygao.codegen.util;

/**
 * 简易代码格式化（可扩展为使用更专业的格式化器）
 */
public class FormattingUtil {

    public static String formatJava(String code) {
        if (code == null) return "";
        String[] lines = code.split("\\R");
        StringBuilder sb = new StringBuilder();
        boolean lastBlank = false;
        for (String line : lines) {
            String trimmed = line.replaceAll("\\s+$", "");
            if (trimmed.isBlank()) {
                if (!lastBlank) {
                    sb.append("\n");
                    lastBlank = true;
                }
            } else {
                sb.append(trimmed).append("\n");
                lastBlank = false;
            }
        }
        return sb.toString();
    }
}
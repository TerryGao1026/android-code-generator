package com.terrygao.codegen.util;

import com.google.googlejavaformat.java.Formatter;
import com.google.googlejavaformat.java.FormatterException;

/**
 * 封装 google-java-format，失败时抛出让调用方回退。
 */
public class GoogleJavaFormatter {

    private static final Formatter FORMATTER = new Formatter();

    public static String format(String code) throws FormatterException {
        return FORMATTER.formatSource(code);
    }
}
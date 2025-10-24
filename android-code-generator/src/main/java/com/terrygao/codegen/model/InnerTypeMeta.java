package com.terrygao.codegen.model;

/**
 * 内部类型元数据：内部接口、内部类、内部枚举。
 */
public class InnerTypeMeta {
    private final String name;
    private final String source;

    public InnerTypeMeta(String name, String source) {
        this.name = name;
        this.source = source;
    }

    public String getName() { return name; }
    public String getSource() { return source; }
}
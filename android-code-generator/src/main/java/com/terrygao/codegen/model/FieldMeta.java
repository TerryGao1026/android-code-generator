package com.terrygao.codegen.model;

import java.util.List;

/**
 * 成员字段元数据
 */
public class FieldMeta {
    private final String name;
    private final String source;               // 原始声明（含修饰符与可能的初始化）
    private final boolean isConstant;          // static final
    private final boolean defaultSelected;     // 默认选中（常量）
    private final List<String> referencedFields;  // 初始化中引用的字段
    private final List<String> referencedMethods; // 初始化中调用的方法（同类方法名）

    public FieldMeta(String name,
                     String source,
                     boolean isConstant,
                     boolean defaultSelected,
                     List<String> referencedFields,
                     List<String> referencedMethods) {
        this.name = name;
        this.source = source;
        this.isConstant = isConstant;
        this.defaultSelected = defaultSelected;
        this.referencedFields = referencedFields;
        this.referencedMethods = referencedMethods;
    }

    public String getName() { return name; }
    public String getSource() { return source; }
    public boolean isConstant() { return isConstant; }
    public boolean isDefaultSelected() { return defaultSelected; }
    public List<String> getReferencedFields() { return referencedFields; }
    public List<String> getReferencedMethods() { return referencedMethods; }
}
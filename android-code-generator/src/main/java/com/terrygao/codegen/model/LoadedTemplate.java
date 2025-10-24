package com.terrygao.codegen.model;

import java.util.List;

/**
 * 解析后的类模板总信息
 */
public class LoadedTemplate {
    private final String templateId;
    private final String originalClassName;
    private final String originalPackage;
    private final String rawHeader;
    private final String rawImports;
    private final String rawFields;
    private final List<MethodMeta> methods;
    private final List<FieldMeta> fields;
    private final List<InnerTypeMeta> innerTypes; // 新增：内部类型

    public LoadedTemplate(String templateId,
                          String originalClassName,
                          String originalPackage,
                          String rawHeader,
                          String rawImports,
                          String rawFields,
                          List<MethodMeta> methods,
                          List<FieldMeta> fields,
                          List<InnerTypeMeta> innerTypes) {
        this.templateId = templateId;
        this.originalClassName = originalClassName;
        this.originalPackage = originalPackage;
        this.rawHeader = rawHeader;
        this.rawImports = rawImports;
        this.rawFields = rawFields;
        this.methods = methods;
        this.fields = fields;
        this.innerTypes = innerTypes;
    }

    public String getTemplateId() { return templateId; }
    public String getOriginalClassName() { return originalClassName; }
    public String getOriginalPackage() { return originalPackage; }
    public String getRawHeader() { return rawHeader; }
    public String getRawImports() { return rawImports; }
    public String getRawFields() { return rawFields; }
    public List<MethodMeta> getMethods() { return methods; }
    public List<FieldMeta> getFields() { return fields; }
    public List<InnerTypeMeta> getInnerTypes() { return innerTypes; }
}
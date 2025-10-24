package com.terrygao.codegen.model;

import java.util.List;

/**
 * 方法元数据（包含构造方法）
 */
public class MethodMeta {
    private final String name;
    private final String signature;
    private final String source;
    private final boolean required;
    private final boolean defaultSelected;
    private final List<String> dependencies;
    private final String description;
    private final List<String> referencedFields;
    private final List<String> calledMethodNames;
    private final String visibility;
    private final boolean constructor; // 是否是构造方法

    public MethodMeta(String name,
                      String signature,
                      String source,
                      boolean required,
                      boolean defaultSelected,
                      List<String> dependencies,
                      String description,
                      List<String> referencedFields,
                      List<String> calledMethodNames,
                      String visibility,
                      boolean constructor) {
        this.name = name;
        this.signature = signature;
        this.source = source;
        this.required = required;
        this.defaultSelected = defaultSelected;
        this.dependencies = dependencies;
        this.description = description;
        this.referencedFields = referencedFields;
        this.calledMethodNames = calledMethodNames;
        this.visibility = visibility;
        this.constructor = constructor;
    }

    public String getName() { return name; }
    public String getSignature() { return signature; }
    public String getSource() { return source; }
    public boolean isRequired() { return required; }
    public boolean isDefaultSelected() { return defaultSelected; }
    public List<String> getDependencies() { return dependencies; }
    public String getDescription() { return description; }
    public List<String> getReferencedFields() { return referencedFields; }
    public List<String> getCalledMethodNames() { return calledMethodNames; }
    public String getVisibility() { return visibility; }
    public boolean isPrivate() { return "private".equals(visibility); }
    public boolean isPublic() { return "public".equals(visibility); }
    public boolean isConstructor() { return constructor; }
}
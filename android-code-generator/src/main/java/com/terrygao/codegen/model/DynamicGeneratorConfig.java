package com.terrygao.codegen.model;

import java.util.List;

/**
 * 用户传入的生成配置：仅包含公有方法的选择。
 */
public class DynamicGeneratorConfig {
    private String templateId;
    private String packageName;
    private String className;
    private List<String> selectedMethods; // 用户界面勾选的公有方法

    public String getTemplateId() { return templateId; }
    public void setTemplateId(String templateId) { this.templateId = templateId; }

    public String getPackageName() { return packageName; }
    public void setPackageName(String packageName) { this.packageName = packageName; }

    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }

    public List<String> getSelectedMethods() { return selectedMethods; }
    public void setSelectedMethods(List<String> selectedMethods) { this.selectedMethods = selectedMethods; }
}
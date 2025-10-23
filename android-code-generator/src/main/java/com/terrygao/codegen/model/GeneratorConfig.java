package com.terrygao.codegen.model;

/**
 * 用户输入配置模型
 */
public class GeneratorConfig {

    private String templateName;
    private String packageName;
    private String className;
    private String layoutName;
    private boolean viewBinding;
    private boolean clickListener;
    private boolean enableLiveData;
    private String dataType;
    private String listItemLayout;

    public String getTemplateName() { return templateName; }
    public void setTemplateName(String templateName) { this.templateName = templateName; }
    public String getPackageName() { return packageName; }
    public void setPackageName(String packageName) { this.packageName = packageName; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
    public String getLayoutName() { return layoutName; }
    public void setLayoutName(String layoutName) { this.layoutName = layoutName; }
    public boolean isViewBinding() { return viewBinding; }
    public void setViewBinding(boolean viewBinding) { this.viewBinding = viewBinding; }
    public boolean isClickListener() { return clickListener; }
    public void setClickListener(boolean clickListener) { this.clickListener = clickListener; }
    public boolean isEnableLiveData() { return enableLiveData; }
    public void setEnableLiveData(boolean enableLiveData) { this.enableLiveData = enableLiveData; }
    public String getDataType() { return dataType; }
    public void setDataType(String dataType) { this.dataType = dataType; }
    public String getListItemLayout() { return listItemLayout; }
    public void setListItemLayout(String listItemLayout) { this.listItemLayout = listItemLayout; }
}
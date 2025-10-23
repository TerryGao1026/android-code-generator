package com.terrygao.codegen.generator;

import com.terrygao.codegen.model.GeneratorConfig;
import com.terrygao.codegen.template.TemplateManager;
import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateExceptionHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.StringReader;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.Map;

/**
 * 代码生成器：基于 FreeMarker 处理模板
 */
public class CodeGenerator {

    private static final Logger log = LoggerFactory.getLogger(CodeGenerator.class);

    private final TemplateManager templateManager;
    private final Configuration fmConfig;

    public CodeGenerator(TemplateManager templateManager) {
        this.templateManager = templateManager;
        this.fmConfig = new Configuration(Configuration.VERSION_2_3_32);
        fmConfig.setDefaultEncoding("UTF-8");
        fmConfig.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
        fmConfig.setLogTemplateExceptions(false);
        fmConfig.setWrapUncheckedExceptions(true);
    }

    public String generate(GeneratorConfig config) {
        if (config.getTemplateName() == null) {
            return "// 未选择模板";
        }
        try {
            String content = templateManager.loadTemplateContent(config.getTemplateName());
            Template tmpl = new Template(config.getTemplateName(), new StringReader(content), fmConfig);

            Map<String, Object> dataModel = new HashMap<>();
            dataModel.put("packageName", config.getPackageName());
            dataModel.put("className", config.getClassName());
            dataModel.put("layoutName", config.getLayoutName());
            dataModel.put("viewBinding", config.isViewBinding());
            dataModel.put("clickListener", config.isClickListener());
            dataModel.put("dataType", config.getDataType());
            dataModel.put("listItemLayout", config.getListItemLayout());
            dataModel.put("enableLiveData", config.isEnableLiveData());

            StringWriter out = new StringWriter();
            tmpl.process(dataModel, out);
            return out.toString();
        } catch (Exception e) {
            log.error("生成代码失败", e);
            return "// 生成失败: " + e.getMessage();
        }
    }
}
package com.terrygao.codegen.template;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * 模板管理：加载资源目录下的 .ftl 文件
 */
public class TemplateManager {

    private static final Logger log = LoggerFactory.getLogger(TemplateManager.class);

    private final String basePath;

    public TemplateManager(String basePath) {
        this.basePath = basePath;
    }

    public List<String> listTemplates() {
        List<String> list = new ArrayList<>();
        list.add("Activity");
        list.add("Fragment");
        list.add("Adapter");
        list.add("ViewModel");
        return list;
    }

    public String loadTemplateContent(String templateName) {
        String file = basePath + "/" + templateName + ".ftl";
        InputStream is = getClass().getResourceAsStream(file);
        if (is == null) {
            throw new IllegalArgumentException("找不到模板: " + file);
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append('\n');
            }
        } catch (Exception e) {
            log.error("读取模板失败: {}", file, e);
            throw new RuntimeException("读取模板失败: " + e.getMessage(), e);
        }
        return sb.toString();
    }
}
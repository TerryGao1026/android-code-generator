package com.terrygao.codegen.template;

import com.terrygao.codegen.model.LoadedTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 动态扫描外部目录的原始 Java 模板文件
 */
public class DynamicTemplateManager {
    private static final Logger log = LoggerFactory.getLogger(DynamicTemplateManager.class);

    private final Path templateDir;
    private final JavaTemplateAnalyzer analyzer = new JavaTemplateAnalyzer();
    private final Map<String, LoadedTemplate> cache = new LinkedHashMap<>();

    public DynamicTemplateManager(Path templateDir) {
        this.templateDir = templateDir;
        reload();
    }

    public void reload() {
        cache.clear();
        if (!Files.isDirectory(templateDir)) {
            log.warn("模板目录不存在: {}", templateDir);
            return;
        }
        try (var stream = Files.list(templateDir)) {
            stream.filter(p -> p.toString().endsWith(".java"))
                  .forEach(p -> {
                      try {
                          LoadedTemplate lt = analyzer.analyze(p);
                          // templateId 用文件名(不含扩展) 或类名
                          String id = lt.getOriginalClassName();
                          cache.put(id, lt);
                      } catch (Exception ex) {
                          log.error("解析失败: {}", p, ex);
                      }
                  });
        } catch (Exception e) {
            log.error("扫描模板目录失败", e);
        }
    }

    public List<String> listTemplateIds() {
        return new ArrayList<>(cache.keySet());
    }

    public LoadedTemplate get(String id) {
        return cache.get(id);
    }
}
package com.terrygao.codegen.generator;

import com.terrygao.codegen.model.*;
import com.terrygao.codegen.template.DynamicTemplateManager;
import com.terrygao.codegen.util.FormattingUtil;

import java.time.Year;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 根据用户选择的公有方法自动生成：公有方法 + 必需私有方法 + 构造方法 + 必需字段 + 内部类型，
 * 并自动重建 imports（仅保留真正引用的）。
 */
public class DynamicCodeGenerator {

    private final DynamicTemplateManager manager;

    public DynamicCodeGenerator(DynamicTemplateManager manager) {
        this.manager = manager;
    }

    public String generate(DynamicGeneratorConfig cfg) {
        LoadedTemplate t = manager.get(cfg.getTemplateId());
        if (t == null) return "// 模板不存在: " + cfg.getTemplateId();

        // 1. 公有方法初始集合
        Set<String> selectedPublic = new LinkedHashSet<>(
                Optional.ofNullable(cfg.getSelectedMethods()).orElse(List.of())
        );
        for (MethodMeta m : t.getMethods()) {
            if (m.isPublic() && m.isRequired()) {
                selectedPublic.add(m.getName());
            }
        }

        // 2. 公有方法之间 @depends 补齐
        boolean changed;
        do {
            changed = false;
            for (MethodMeta m : t.getMethods()) {
                if (m.isPublic() && selectedPublic.contains(m.getName())) {
                    for (String dep : m.getDependencies()) {
                        MethodMeta depMeta = findMethod(t, dep);
                        if (depMeta != null && depMeta.isPublic() && !selectedPublic.contains(dep)) {
                            selectedPublic.add(dep);
                            changed = true;
                        }
                    }
                }
            }
        } while (changed);

        // 3. 构造方法集合 & 必选私有方法
        Set<String> constructors = new LinkedHashSet<>();
        Set<String> neededPrivate = new LinkedHashSet<>();
        for (MethodMeta m : t.getMethods()) {
            if (m.isConstructor()) constructors.add(m.getName());
            if (m.isPrivate() && m.isRequired()) neededPrivate.add(m.getName());
        }

        // 4. 初始字段集合：public 字段 + 所有常量
        Set<String> selectedFields = new LinkedHashSet<>();
        for (FieldMeta f : t.getFields()) {
            if (isPublicField(f.getSource()) || f.isConstant()) {
                selectedFields.add(f.getName());
            }
        }

        // 5. 方法引用字段（公有 + 构造）
        for (MethodMeta m : t.getMethods()) {
            if (selectedPublic.contains(m.getName()) || constructors.contains(m.getName())) {
                selectedFields.addAll(m.getReferencedFields());
            }
        }

        // 6. 字段闭包：字段初始化引用其它字段
        applyFieldClosure(t, selectedFields);

        // 7. 字段初始化调用的方法 → 加入私有方法集合（后续闭包）
        Set<String> fieldInitCalls = collectFieldInitCalledMethods(t, selectedFields);
        neededPrivate.addAll(fieldInitCalls);

        // 8. 公有 + 构造方法调用到的私有方法
        for (MethodMeta m : t.getMethods()) {
            if (selectedPublic.contains(m.getName()) || constructors.contains(m.getName())) {
                for (String called : m.getCalledMethodNames()) {
                    MethodMeta target = findMethod(t, called);
                    if (target != null && target.isPrivate()) {
                        neededPrivate.add(target.getName());
                    }
                }
            }
        }

        // 9. 私有方法闭包（私有→私有）
        applyPrivateMethodClosure(t, neededPrivate);

        // 10. 私有方法引用字段再补
        for (MethodMeta m : t.getMethods()) {
            if (neededPrivate.contains(m.getName())) {
                selectedFields.addAll(m.getReferencedFields());
            }
        }
        applyFieldClosure(t, selectedFields);

        // === 构建最终源码块（暂不插入 imports，稍后重建） ===
        String packageName = overrideOrDefault(cfg.getPackageName(), t.getOriginalPackage());
        String className = overrideOrDefault(cfg.getClassName(), t.getOriginalClassName());

        StringBuilder bodyBuilder = new StringBuilder();
        bodyBuilder.append("public class ").append(className).append(" {\n\n");

        // 字段
        for (FieldMeta f : t.getFields()) {
            if (selectedFields.contains(f.getName())) {
                bodyBuilder.append(f.getSource()).append("\n\n");
            }
        }

        // 内部类型
        for (InnerTypeMeta inner : t.getInnerTypes()) {
            bodyBuilder.append(inner.getSource()).append("\n\n");
        }

        Set<String> emitted = new HashSet<>();

        // 构造方法
        for (MethodMeta m : t.getMethods()) {
            if (m.isConstructor()) {
                bodyBuilder.append(m.getSource()).append("\n\n");
                emitted.add(m.getName());
            }
        }
        // 公有方法
        for (MethodMeta m : t.getMethods()) {
            if (m.isPublic() && selectedPublic.contains(m.getName())) {
                bodyBuilder.append(m.getSource()).append("\n\n");
                emitted.add(m.getName());
            }
        }
        // 私有方法
        for (MethodMeta m : t.getMethods()) {
            if (m.isPrivate() && neededPrivate.contains(m.getName()) && !emitted.contains(m.getName())) {
                bodyBuilder.append(m.getSource()).append("\n\n");
                emitted.add(m.getName());
            }
        }

        bodyBuilder.append("}\n");

        String classBody = bodyBuilder.toString();

        // === 自动重建 imports ===
        List<String> rebuiltImports = rebuildImports(t.getRawImports(), packageName, className, classBody);

        StringBuilder finalRaw = new StringBuilder();
        finalRaw.append(buildCopyrightHeader());
        if (!packageName.isBlank()) {
            finalRaw.append("package ").append(packageName).append(";\n\n");
        }
        if (!rebuiltImports.isEmpty()) {
            rebuiltImports.forEach(im -> finalRaw.append(im).append("\n"));
            finalRaw.append("\n");
        }
        // 插入类体
        finalRaw.append(classBody);

        String withoutOld = stripExistingHeader(finalRaw.toString());
        String finalCode = buildCopyrightHeader() + withoutOld;

        return FormattingUtil.formatJava(finalCode);
    }

    // ---------------- import 重建核心 ----------------

    private List<String> rebuildImports(String rawImports,
                                        String packageName,
                                        String className,
                                        String aggregateSource) {
        if (rawImports == null || rawImports.isBlank()) return List.of();

        // 去掉我们已经准备重新加版权头的类体里的版权，不影响匹配
        String source = aggregateSource;

        // 收集原始 import 行
        List<String> originalLines = Arrays.stream(rawImports.split("\\R"))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .collect(Collectors.toList());

        Set<String> needed = new LinkedHashSet<>();
        for (String line : originalLines) {
            if (!line.startsWith("import")) continue;
            // 直接保留通配符（可选：做进一步判断）
            if (line.endsWith(".*;")) {
                // 简单策略：暂时保留。若你希望更精细，后续在这里做扫描匹配。
                needed.add(line);
                continue;
            }
            String simpleName = extractSimpleImportName(line);
            if (simpleName == null) continue;

            // 跳过自身类（不需要 import 自己）
            if (simpleName.equals(className)) continue;

            // 在源码中匹配：词边界
            Pattern p = Pattern.compile("\\b" + Pattern.quote(simpleName) + "\\b");
            if (p.matcher(source).find()) {
                needed.add(line);
            }
        }

        // 排序（按字典序）
        List<String> sorted = new ArrayList<>(needed);
        Collections.sort(sorted);
        return sorted;
    }

    private String extractSimpleImportName(String importLine) {
        // import fully.qualified.Type;
        // import static fully.qualified.Type.MEMBER;
        try {
            String noStatic = importLine.replace("import static", "import").trim();
            if (!noStatic.startsWith("import")) return null;
            String core = noStatic.substring("import".length()).trim();
            if (core.endsWith(";")) core = core.substring(0, core.length() - 1).trim();
            // 去掉开头可能的 static 冗余
            if (core.startsWith("static ")) core = core.substring("static ".length()).trim();
            if (core.endsWith(".*")) return core; // 通配直接返回
            int lastDot = core.lastIndexOf('.');
            if (lastDot < 0) return core;
            return core.substring(lastDot + 1);
        } catch (Exception e) {
            return null;
        }
    }

    // ------------------------------------------------

    private boolean isPublicField(String src) {
        // 简单判断：字段声明第一行是否包含 public
        // 多变量声明时 toString() 可能多行，这里只看第一行
        String firstLine = src.stripLeading().split("\\R")[0];
        return firstLine.startsWith("public ") || firstLine.contains(" public ");
    }

    private MethodMeta findMethod(LoadedTemplate t, String name) {
        for (MethodMeta m : t.getMethods()) {
            if (m.getName().equals(name)) return m;
        }
        return null;
    }

    private void applyPrivateMethodClosure(LoadedTemplate t, Set<String> neededPrivate) {
        boolean changed;
        do {
            changed = false;
            Set<String> snapshot = new LinkedHashSet<>(neededPrivate);
            for (MethodMeta m : t.getMethods()) {
                if (m.isPrivate() && snapshot.contains(m.getName())) {
                    for (String called : m.getCalledMethodNames()) {
                        MethodMeta target = findMethod(t, called);
                        if (target != null && target.isPrivate() && !neededPrivate.contains(target.getName())) {
                            neededPrivate.add(target.getName());
                            changed = true;
                        }
                    }
                }
            }
        } while (changed);
    }

    private void applyFieldClosure(LoadedTemplate t, Set<String> selectedFields) {
        boolean changed;
        do {
            changed = false;
            Set<String> snapshot = new LinkedHashSet<>(selectedFields);
            for (FieldMeta f : t.getFields()) {
                if (snapshot.contains(f.getName())) {
                    for (String rf : f.getReferencedFields()) {
                        if (!selectedFields.contains(rf)) {
                            selectedFields.add(rf);
                            changed = true;
                        }
                    }
                }
            }
        } while (changed);
    }

    private Set<String> collectFieldInitCalledMethods(LoadedTemplate t, Set<String> selectedFields) {
        Set<String> names = new LinkedHashSet<>();
        for (FieldMeta f : t.getFields()) {
            if (selectedFields.contains(f.getName())) {
                names.addAll(f.getReferencedMethods());
            }
        }
        return names;
    }

    private String overrideOrDefault(String override, String def) {
        if (override == null || override.isBlank()) return def == null ? "" : def;
        return override;
    }

    private String stripExistingHeader(String source) {
        String trimmed = source.stripLeading();
        if (trimmed.startsWith("/*")) {
            int endIdx = trimmed.indexOf("*/");
            if (endIdx > 0) {
                String headerBlock = trimmed.substring(0, endIdx + 2);
                if (headerBlock.contains("Copyright (c)")) {
                    return trimmed.substring(endIdx + 2).stripLeading();
                }
            }
        }
        return source;
    }

    private String buildCopyrightHeader() {
        int year = Year.now().getValue();
        return "/*\n"
                + " * Copyright (c) 2018-" + year + " ThunderSoft\n"
                + " * All Rights Reserved by Thunder Software Technology Co., Ltd and its affiliates.\n"
                + " * You may not use, copy, distribute, modify, transmit in any form this file\n"
                + " * except in compliance with ThunderSoft in writing by applicable law.\n"
                + " */\n\n";
    }
}
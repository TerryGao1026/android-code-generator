package com.terrygao.codegen.template;

import com.terrygao.codegen.model.FieldMeta;
import com.terrygao.codegen.model.InnerTypeMeta;
import com.terrygao.codegen.model.LoadedTemplate;
import com.terrygao.codegen.model.MethodMeta;
import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.*;
import com.github.javaparser.ast.comments.Comment;
import com.github.javaparser.ast.comments.JavadocComment;
import com.github.javaparser.ast.expr.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Year;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 负责解析类、字段、方法（含构造方法）、内部类型、引用关系。
 */
public class JavaTemplateAnalyzer {

    private static final Logger log = LoggerFactory.getLogger(JavaTemplateAnalyzer.class);
    private final JavaParser parser;

    public JavaTemplateAnalyzer() {
        parser = new JavaParser(new ParserConfiguration());
    }

    public LoadedTemplate analyze(Path file) {
        try {
            String raw = Files.readString(file);
            CompilationUnit cu = parser.parse(raw).getResult()
                    .orElseThrow(() -> new IllegalArgumentException("解析失败: " + file));

            ClassOrInterfaceDeclaration clazz = cu.findFirst(ClassOrInterfaceDeclaration.class)
                    .orElseThrow(() -> new IllegalArgumentException("未找到类定义: " + file));

            String className = clazz.getNameAsString();
            String packageName = cu.getPackageDeclaration()
                    .map(pd -> pd.getName().asString()).orElse("");

            String header = extractHeader(raw);

            // 字段
            List<FieldDeclaration> fieldDecls = clazz.getFields();
            List<FieldMeta> fieldMetas = new ArrayList<>();
            Set<String> allFieldNames = new HashSet<>();
            for (FieldDeclaration fd : fieldDecls) {
                fd.getVariables().forEach(v -> allFieldNames.add(v.getNameAsString()));
            }

            for (FieldDeclaration fd : fieldDecls) {
                boolean isConstant = fd.isStatic() && fd.isFinal();
                for (VariableDeclarator var : fd.getVariables()) {
                    List<String> refsFields = collectInitializerFieldRefs(var, allFieldNames);
                    List<String> refsMethods = collectInitializerMethodRefs(var);
                    fieldMetas.add(new FieldMeta(
                            var.getNameAsString(),
                            fd.toString().trim(),
                            isConstant,
                            isConstant,
                            refsFields,
                            refsMethods
                    ));
                }
            }

            String fieldsSource = fieldDecls.stream()
                    .map(FieldDeclaration::toString)
                    .collect(Collectors.joining("\n"));

            String importsSource = cu.getImports().stream()
                    .map(i -> i.toString().trim())
                    .collect(Collectors.joining("\n"));

            // 方法集合
            List<MethodMeta> methodMetaList = new ArrayList<>();
            Map<String, MethodDeclaration> methodMap = new HashMap<>();
            clazz.getMethods().forEach(md -> methodMap.put(md.getNameAsString(), md));

            // 普通方法
            for (MethodDeclaration m : clazz.getMethods()) {
                methodMetaList.add(buildMethodMeta(m, methodMap, fieldMetas));
            }
            // 构造方法
            for (ConstructorDeclaration c : clazz.getConstructors()) {
                methodMetaList.add(buildConstructorMeta(c, methodMap, fieldMetas));
            }

            // 内部类型：直接遍历最外层类的成员
            List<InnerTypeMeta> innerTypes = new ArrayList<>();
            for (BodyDeclaration<?> member : clazz.getMembers()) {
                if (member instanceof ClassOrInterfaceDeclaration inner) {
                    if (inner != clazz) {
                        innerTypes.add(new InnerTypeMeta(inner.getNameAsString(), inner.toString()));
                    }
                } else if (member instanceof EnumDeclaration enumDecl) {
                    innerTypes.add(new InnerTypeMeta(enumDecl.getNameAsString(), enumDecl.toString()));
                } else if (member instanceof AnnotationDeclaration annDecl) {
                    innerTypes.add(new InnerTypeMeta(annDecl.getNameAsString(), annDecl.toString()));
                }
            }

            return new LoadedTemplate(
                    file.getFileName().toString(),
                    className,
                    packageName,
                    header.replace("${currentYear}", String.valueOf(Year.now().getValue())),
                    importsSource,
                    fieldsSource,
                    methodMetaList,
                    fieldMetas,
                    innerTypes
            );
        } catch (Exception e) {
            log.error("分析模板失败: {}", file, e);
            throw new RuntimeException("分析模板失败: " + e.getMessage(), e);
        }
    }

    private MethodMeta buildMethodMeta(MethodDeclaration m,
                                       Map<String, MethodDeclaration> methodMap,
                                       List<FieldMeta> fields) {
        boolean required = inferRequired(m);
        boolean defaultSelected = required;
        if (hasTag(m, "@defaultOff") && !required) {
            defaultSelected = false;
        }
        List<String> deps = extractDependencies(m);
        String description = extractFirstLineDescription(m);
        Set<String> fieldNames = fields.stream().map(FieldMeta::getName).collect(Collectors.toSet());
        List<String> referencedFields = collectReferencedFields(m, fieldNames);
        List<String> calledInClass = collectCalledMethods(m, methodMap);
        String visibility = m.getModifiers().stream()
                .map(mod -> mod.getKeyword().asString())
                .filter(v -> v.equals("public") || v.equals("private") || v.equals("protected"))
                .findFirst().orElse("default");

        return new MethodMeta(
                m.getNameAsString(),
                m.getDeclarationAsString(false, false, false),
                m.toString(),
                required,
                defaultSelected,
                deps,
                description,
                referencedFields,
                calledInClass,
                visibility,
                false
        );
    }

    private MethodMeta buildConstructorMeta(ConstructorDeclaration c,
                                            Map<String, MethodDeclaration> methodMap,
                                            List<FieldMeta> fields) {
        boolean required = true;
        boolean defaultSelected = true;
        List<String> deps = List.of();
        String description = extractFirstLineDescription(c);
        Set<String> fieldNames = fields.stream().map(FieldMeta::getName).collect(Collectors.toSet());
        List<String> referencedFields = collectReferencedFields(c, fieldNames);
        List<String> calledInClass = collectCalledMethods(c, methodMap);
        String visibility = c.getModifiers().stream()
                .map(mod -> mod.getKeyword().asString())
                .filter(v -> v.equals("public") || v.equals("private") || v.equals("protected"))
                .findFirst().orElse("default");

        return new MethodMeta(
                c.getNameAsString(),
                c.getDeclarationAsString(false, false, false),
                c.toString(),
                required,
                defaultSelected,
                deps,
                description,
                referencedFields,
                calledInClass,
                visibility,
                true
        );
    }

    private String extractHeader(String raw) {
        int idx = raw.indexOf("package ");
        if (idx > 0) return raw.substring(0, idx).trim();
        return "";
    }

    private boolean inferRequired(MethodDeclaration m) {
        if (hasTag(m, "@required")) return true;
        String name = m.getNameAsString();
        return name.equals("init") || name.equals("unInit") || name.equals("getInstance");
    }

    private boolean hasTag(MethodDeclaration m, String tag) {
        if (m.getComment().isPresent() && m.getComment().get().getContent().contains(tag)) return true;
        if (m.getJavadoc().isPresent() &&
                m.getJavadoc().get().getDescription().toText().contains(tag)) return true;
        return false;
    }

    private List<String> extractDependencies(MethodDeclaration m) {
        if (m.getComment().isPresent()) {
            String content = m.getComment().get().getContent();
            int idx = content.indexOf("@depends");
            if (idx >= 0) {
                String tail = content.substring(idx + "@depends".length()).trim();
                String[] parts = tail.split(",");
                List<String> deps = new ArrayList<>();
                for (String p : parts) {
                    String v = p.trim();
                    if (!v.isBlank()) deps.add(v);
                }
                return deps;
            }
        }
        return List.of();
    }

    private String extractFirstLineDescription(Node node) {
        Optional<Comment> commentOpt = node.getComment();
        if (commentOpt.isPresent()) {
            Comment c = commentOpt.get();
            if (c instanceof JavadocComment jc) {
                String full = jc.parse().getDescription().toText();
                String first = firstNonEmpty(full);
                if (!first.isBlank()) return clean(first);
            } else {
                String raw = c.getContent();
                String first = firstNonEmpty(raw);
                if (!first.isBlank()) return clean(first);
            }
        }
        return "";
    }

    private String firstNonEmpty(String text) {
        if (text == null) return "";
        return Arrays.stream(text.split("\\R"))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .findFirst().orElse("");
    }

    private String clean(String line) {
        return line.replaceFirst("^\\*", "").trim();
    }

    private List<String> collectReferencedFields(Node node, Set<String> fieldNames) {
        Set<String> refs = new LinkedHashSet<>();
        node.findAll(NameExpr.class).forEach(ne -> {
            if (fieldNames.contains(ne.getNameAsString())) refs.add(ne.getNameAsString());
        });
        node.findAll(FieldAccessExpr.class).forEach(fa -> {
            if (fieldNames.contains(fa.getNameAsString())) refs.add(fa.getNameAsString());
        });
        return new ArrayList<>(refs);
    }

    private List<String> collectCalledMethods(Node node, Map<String, MethodDeclaration> methodMap) {
        Set<String> calls = new LinkedHashSet<>();
        node.findAll(MethodCallExpr.class).forEach(call -> {
            String n = call.getNameAsString();
            if (methodMap.containsKey(n)) calls.add(n);
        });
        return new ArrayList<>(calls);
    }

    private List<String> collectInitializerFieldRefs(VariableDeclarator var, Set<String> allFieldNames) {
        if (!var.getInitializer().isPresent()) return List.of();
        Set<String> refs = new LinkedHashSet<>();
        var.getInitializer().get().findAll(NameExpr.class).forEach(ne -> {
            String id = ne.getNameAsString();
            if (allFieldNames.contains(id)) refs.add(id);
        });
        var.getInitializer().get().findAll(FieldAccessExpr.class).forEach(fa -> {
            String id = fa.getNameAsString();
            if (allFieldNames.contains(id)) refs.add(id);
        });
        return new ArrayList<>(refs);
    }

    private List<String> collectInitializerMethodRefs(VariableDeclarator var) {
        if (!var.getInitializer().isPresent()) return List.of();
        Set<String> refs = new LinkedHashSet<>();
        var.getInitializer().get().findAll(MethodCallExpr.class).forEach(mc -> refs.add(mc.getNameAsString()));
        return new ArrayList<>(refs);
    }
}
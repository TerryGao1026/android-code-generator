package com.terrygao.codegen.ui;

import com.terrygao.codegen.generator.DynamicCodeGenerator;
import com.terrygao.codegen.model.DynamicGeneratorConfig;
import com.terrygao.codegen.model.LoadedTemplate;
import com.terrygao.codegen.model.MethodMeta;
import com.terrygao.codegen.state.TemplateStateStore;
import com.terrygao.codegen.state.TemplateStateStore.TemplateSelectionState;
import com.terrygao.codegen.template.DynamicTemplateManager;
import com.terrygao.codegen.util.FileUtil;
import com.terrygao.codegen.util.FormattingUtil;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.scene.layout.VBox;
import javafx.geometry.Insets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class DynamicController {

    private static final Logger log = LoggerFactory.getLogger(DynamicController.class);

    @FXML
    private ComboBox<String> templateCombo;
    @FXML
    private TextField packageField;
    @FXML
    private TextField classField;
    @FXML
    private VBox methodsBox;
    @FXML
    private TextArea previewArea;
    @FXML
    private Button generateBtn;
    @FXML
    private Button exportBtn;
    @FXML
    private Button generateAllBtn;
    @FXML
    private Button resetBtn;

    private DynamicTemplateManager manager;
    private DynamicCodeGenerator generator;
    private TemplateStateStore stateStore;
    private TemplateSelectionState currentState;

    private final Map<String, CheckBox> methodCheckMap = new LinkedHashMap<>();

    @FXML
    private void initialize() {
        manager = new DynamicTemplateManager(Path.of("templates-src"));
        generator = new DynamicCodeGenerator(manager);
        stateStore = new TemplateStateStore(manager);

        templateCombo.getItems().addAll(manager.listTemplateIds());
        templateCombo.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldId, newId) -> {
                    if (oldId != null) saveCurrentState(oldId);
                    loadState(newId);
                    updatePreview();
                });

        generateBtn.setOnAction(e -> {
            saveCurrentState(templateCombo.getValue());
            updatePreview();
        });

        exportBtn.setOnAction(e -> exportSingle());
        generateAllBtn.setOnAction(e -> generateAll());

        if (resetBtn != null) {
            resetBtn.setOnAction(e -> {
                stateStore.clear();
                loadState(templateCombo.getValue());
                updatePreview();
                showInfo("状态已重置。");
            });
        }

        if (!templateCombo.getItems().isEmpty()) {
            templateCombo.getSelectionModel().select(0);
            loadState(templateCombo.getValue());
            updatePreview();
        }
    }

    private void loadState(String templateId) {
        methodsBox.getChildren().clear();
        methodCheckMap.clear();
        if (templateId == null) return;
        LoadedTemplate lt = manager.get(templateId);
        if (lt == null) return;

        currentState = stateStore.getOrCreate(templateId);
        packageField.setText(currentState.packageName);
        classField.setText(currentState.className);

        Label title = new Label("公有方法选择（私有方法/字段自动包含）");
        title.setStyle("-fx-font-weight: bold; -fx-padding: 4 0 6 0;");
        methodsBox.getChildren().add(title);

        for (MethodMeta m : lt.getMethods()) {
            if (!m.isPublic()) continue;
            VBox container = new VBox();
            container.setSpacing(2);
            container.setPadding(new Insets(4, 4, 4, 4));

            if (m.getDescription() != null && !m.getDescription().isBlank()) {
                Label desc = new Label(m.getDescription());
                desc.setWrapText(true);
                desc.setStyle("-fx-font-size: 11px; -fx-text-fill: #555;");
                container.getChildren().add(desc);
            }

            CheckBox cb = new CheckBox(m.getName());
            cb.setUserData(m.getName());
            cb.setTooltip(new Tooltip(m.getSignature()));
            cb.setSelected(currentState.selectedMethods.contains(m.getName()));
            cb.setDisable(m.isRequired());

            cb.selectedProperty().addListener((o, ov, nv) -> {
                if (nv) {
                    currentState.selectedMethods.add(m.getName());
                } else {
                    if (m.isRequired()) {
                        cb.setSelected(true);
                    } else {
                        currentState.selectedMethods.remove(m.getName());
                    }
                }
                updatePreview();
            });

            methodCheckMap.put(m.getName(), cb);
            container.getChildren().add(cb);
            methodsBox.getChildren().add(container);
        }
    }

    private void saveCurrentState(String templateId) {
        if (templateId == null || currentState == null) return;
        currentState.packageName = packageField.getText().trim();
        currentState.className = classField.getText().trim();
        stateStore.save(templateId, currentState);
    }

    private DynamicGeneratorConfig buildConfig() {
        DynamicGeneratorConfig cfg = new DynamicGeneratorConfig();
        cfg.setTemplateId(templateCombo.getValue());
        cfg.setPackageName(packageField.getText().trim());
        cfg.setClassName(classField.getText().trim());
        cfg.setSelectedMethods(new ArrayList<>(currentState.selectedMethods));
        return cfg;
    }

    private void updatePreview() {
        if (currentState == null) return;
        String code = generator.generate(buildConfig());
        previewArea.setText(FormattingUtil.formatJava(code));
    }

    private void exportSingle() {
        saveCurrentState(templateCombo.getValue());
        String code = generator.generate(buildConfig());
        FileChooser chooser = new FileChooser();
        chooser.setTitle("保存生成的类");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Java File", "*.java"));
        chooser.setInitialFileName(currentState.className + ".java");
        File target = chooser.showSaveDialog(previewArea.getScene().getWindow());
        if (target == null) return;
        writeFile(target.toPath(), code);
        showInfo("生成成功: " + target.getAbsolutePath());
        resetAll();
    }

    private void generateAll() {
        saveCurrentState(templateCombo.getValue());
        DirectoryChooser dc = new DirectoryChooser();
        dc.setTitle("选择输出根目录");
        File dir = dc.showDialog(previewArea.getScene().getWindow());
        if (dir == null) return;
        Path root = dir.toPath();

        List<String> errors = new ArrayList<>();
        for (String tid : manager.listTemplateIds()) {
            TemplateSelectionState st = stateStore.getOrCreate(tid);
            LoadedTemplate lt = manager.get(tid);
            if (lt != null && (st.className == null || st.className.isBlank())) {
                st.className = lt.getOriginalClassName();
            }
            DynamicGeneratorConfig cfg = new DynamicGeneratorConfig();
            cfg.setTemplateId(tid);
            cfg.setPackageName(st.packageName);
            cfg.setClassName(st.className);
            cfg.setSelectedMethods(new ArrayList<>(st.selectedMethods));
            try {
                String code = generator.generate(cfg);
                Path out = resolveOutputPath(root, st.packageName, st.className);
                Files.createDirectories(out.getParent());
                FileUtil.writeString(out, code);
            } catch (Exception ex) {
                errors.add(tid + ": " + ex.getMessage());
                log.error("生成失败 {}", tid, ex);
            }
        }

        if (errors.isEmpty()) showInfo("全部生成成功 → " + root.toAbsolutePath());
        else showError("部分失败:\n" + String.join("\n", errors));
        resetAll();
    }

    private Path resolveOutputPath(Path root, String packageName, String className) {
        String pkgPath = (packageName == null || packageName.isBlank())
                ? ""
                : packageName.replace('.', '/');
        return root.resolve(pkgPath).resolve(className + ".java");
    }

    private void writeFile(Path path, String code) {
        try {
            Files.createDirectories(path.getParent());
            FileUtil.writeString(path, code);
        } catch (Exception e) {
            showError("写文件失败: " + e.getMessage());
        }
    }

    private void resetAll() {
        stateStore.clear();
        loadState(templateCombo.getValue());
        updatePreview();
    }

    private void showInfo(String msg) { showAlert(Alert.AlertType.INFORMATION, "信息", msg); }
    private void showError(String msg) { showAlert(Alert.AlertType.ERROR, "错误", msg); }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.show();
    }
}
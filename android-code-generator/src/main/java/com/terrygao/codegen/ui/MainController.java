package com.terrygao.codegen.ui;

import com.terrygao.codegen.generator.CodeGenerator;
import com.terrygao.codegen.model.GeneratorConfig;
import com.terrygao.codegen.template.TemplateManager;
import com.terrygao.codegen.util.FileUtil;
import com.terrygao.codegen.util.FormattingUtil;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;

/**
 * 主界面控制器：处理用户交互与数据绑定
 */
public class MainController {

    private static final Logger log = LoggerFactory.getLogger(MainController.class);

    @FXML
    private ComboBox<String> templateComboBox;
    @FXML
    private TextField packageField;
    @FXML
    private TextField classField;
    @FXML
    private TextField layoutField;
    @FXML
    private TextField dataTypeField;
    @FXML
    private TextField itemLayoutField;
    @FXML
    private CheckBox viewBindingCheck;
    @FXML
    private CheckBox clickListenerCheck;
    @FXML
    private CheckBox liveDataCheck;
    @FXML
    private TextArea previewArea;
    @FXML
    private Button generateBtn;
    @FXML
    private Button exportBtn;

    private TemplateManager templateManager;
    private CodeGenerator codeGenerator;

    @FXML
    private void initialize() {
        log.info("初始化主界面控制器");
        templateManager = new TemplateManager("/templates");
        codeGenerator = new CodeGenerator(templateManager);

        templateComboBox.getItems().addAll(templateManager.listTemplates());
        templateComboBox.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldVal, newVal) -> updatePreview());

        ChangeListener<String> refreshListener = (obs, o, n) -> updatePreview();
        packageField.textProperty().addListener(refreshListener);
        classField.textProperty().addListener(refreshListener);
        layoutField.textProperty().addListener(refreshListener);
        dataTypeField.textProperty().addListener(refreshListener);
        itemLayoutField.textProperty().addListener(refreshListener);

        viewBindingCheck.selectedProperty().addListener((o, ov, nv) -> updatePreview());
        clickListenerCheck.selectedProperty().addListener((o, ov, nv) -> updatePreview());
        liveDataCheck.selectedProperty().addListener((o, ov, nv) -> updatePreview());

        generateBtn.setOnAction(e -> updatePreview());
        exportBtn.setOnAction(e -> exportFile());

        if (!templateComboBox.getItems().isEmpty()) {
            templateComboBox.getSelectionModel().select(0);
        }
        updatePreview();
    }

    private void updatePreview() {
        try {
            GeneratorConfig config = buildConfigFromUI();
            String rawCode = codeGenerator.generate(config);
            String formatted = FormattingUtil.formatJava(rawCode);
            previewArea.setText(formatted);
        } catch (Exception ex) {
            log.error("生成预览失败", ex);
            previewArea.setText("// 生成失败: " + ex.getMessage());
        }
    }

    private void exportFile() {
        String code = previewArea.getText();
        if (code == null || code.isBlank()) {
            showAlert(Alert.AlertType.WARNING, "警告", "当前无可导出的代码");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("选择保存位置");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Java File", "*.java"));
        chooser.setInitialFileName(classField.getText().trim() + ".java");
        File file = chooser.showSaveDialog(previewArea.getScene().getWindow());
        if (file != null) {
            try {
                FileUtil.writeString(file.toPath(), code);
                showAlert(Alert.AlertType.INFORMATION, "成功", "已保存到: " + file.getAbsolutePath());
            } catch (Exception ex) {
                log.error("保存文件失败", ex);
                showAlert(Alert.AlertType.ERROR, "错误", "保存失败: " + ex.getMessage());
            }
        }
    }

    private GeneratorConfig buildConfigFromUI() {
        GeneratorConfig config = new GeneratorConfig();
        config.setTemplateName(templateComboBox.getValue());
        config.setPackageName(packageField.getText().trim());
        config.setClassName(classField.getText().trim());
        config.setLayoutName(layoutField.getText().trim());
        config.setViewBinding(viewBindingCheck.isSelected());
        config.setClickListener(clickListenerCheck.isSelected());
        config.setEnableLiveData(liveDataCheck.isSelected());
        config.setDataType(dataTypeField.getText().trim());
        config.setListItemLayout(itemLayoutField.getText().trim());
        return config;
    }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.show();
    }
}
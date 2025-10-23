# Android Code Generator

一个基于 JavaFX + FreeMarker 的 Android Java 代码生成工具，支持 Activity、Fragment、RecyclerView Adapter、ViewModel 等常用模板的快速生成。

## ✨ 功能特性

- 模板选择与动态参数输入
- 支持可选项：ViewBinding、点击监听、LiveData 等
- 实时代码预览
- 一键导出生成文件
- 可扩展的模板体系

## 🧱 项目结构

```
android-code-generator/
├── pom.xml
├── README.md
├── LICENSE
├── .gitignore
└── src
    └── main
        ├── java
        │   └── com/terrygao/codegen
        │       ├── MainApp.java
        │       ├── ui/MainController.java
        │       ├── template/TemplateManager.java
        │       ├── generator/CodeGenerator.java
        │       ├── model/GeneratorConfig.java
        │       └── util/{FileUtil,FormattingUtil}.java
        └── resources
            ├── fxml/main.fxml
            └── templates/{Activity.ftl,Fragment.ftl,Adapter.ftl,ViewModel.ftl}
```

## 🚀 快速开始

```bash
git clone https://github.com/TerryGao1026/android-code-generator.git
cd android-code-generator
mvn clean javafx:run
```

## 🛠 使用说明

1. 启动应用后选择一个模板（如 Activity）
2. 输入包名、类名、布局名
3. 勾选可选功能（如 ViewBinding）
4. 右侧实时显示生成的代码
5. 点击“导出”保存到本地文件

## 🧩 扩展模板

新增模板：在 `src/main/resources/templates/` 中添加 `.ftl` 文件，并在 UI 下拉框中增加对应名称即可。

## 🗂 模板变量约定

| 变量名          | 说明                |
|----------------|---------------------|
| packageName    | 包名                |
| className      | 类名                |
| layoutName     | 布局文件名（不含前缀） |
| viewBinding    | 是否使用 ViewBinding |
| clickListener  | 是否生成点击监听     |
| dataType       | Adapter 数据类型     |
| listItemLayout | Adapter item 布局名  |
| enableLiveData | 是否使用 LiveData    |

## 📦 依赖

- JavaFX 17
- FreeMarker 2.3.x
- SLF4J Simple

## 📄 许可证

本项目使用 MIT License，详情见 LICENSE 文件。

## 🤝 贡献

欢迎提交 Issue 和 Pull Request 来扩展更多 Android 模板。
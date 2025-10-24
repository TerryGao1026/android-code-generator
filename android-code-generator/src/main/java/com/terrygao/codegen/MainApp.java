package com.terrygao.codegen;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * 程序入口：加载动态模板界面
 */
public class MainApp extends Application {

    @Override
    public void start(Stage primaryStage) throws IOException {
        FXMLLoader loader = new FXMLLoader(
                MainApp.class.getResource("/fxml/dynamic.fxml")); // 修改为 dynamic.fxml
        if (loader.getLocation() == null) {
            throw new IllegalStateException("无法找到 /fxml/dynamic.fxml，请确认文件在 src/main/resources/fxml 下");
        }
        Scene scene = new Scene(loader.load());
        primaryStage.setTitle("Android Code Generator (Dynamic Templates)");
        primaryStage.setScene(scene);
        primaryStage.setWidth(1100);
        primaryStage.setHeight(750);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
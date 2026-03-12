package com.psychologistai;

import com.psychologistai.controller.PsychologistAppController;
import javafx.application.Application;
import javafx.stage.Stage;
import javafx.scene.Scene;

public class Main extends Application {
    @Override
    public void start(Stage primaryStage) {
        PsychologistAppController controller = new PsychologistAppController();
        controller.show(primaryStage);

        // Подключение CSS
        Scene scene = primaryStage.getScene();
        if (scene != null) {
            scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());
        }
    }

    public static void main(String[] args) {
        // Отложенная загрузка OpenCV до момента реального использования
        System.out.println("🚀 Запуск приложения ИИ-Психолог...");
        System.out.println("⚠️ OpenCV будет загружена при первом использовании");

        launch(args);
    }
}
package com.psychologistai.gui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.application.Platform;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.effect.DropShadow;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import java.util.List;
import java.io.File;

public class PsychologistGUI {
    private BorderPane root;
    private VBox chatArea;
    private TextField inputField;
    private Button sendButton;
    private Button uploadButton;
    private Button restartButton;
    private ImageView photoPreview;     // Для отображения готовых фото
    private ImageView cameraPreview;    // Для отображения превью с камеры
    private Label emotionLabel;
    private Label faceCountLabel;
    private ProgressIndicator progressIndicator;
    private VBox emotionInfoBox;
    private TextArea analysisTextArea;
    private ScrollPane chatScroll;

    // ДОБАВЛЕНА КНОПКА ЭКСПОРТА
    private Button exportChatButton;

    // ДОБАВЛЕНЫ КНОПКИ ДЛЯ ВЕБ-КАМЕРЫ
    private Button cameraButton;
    private Button captureButton;
    private Button stopCameraButton;

    // ПАНЕЛЬ ДЛЯ ВЕБ-КАМЕРЫ
    private VBox cameraPanel;
    private ComboBox<String> cameraSelector;

    // Контейнер для переключения между фото и камерой
    private StackPane imageContainer;

    public PsychologistGUI() {
        initializeComponents();
    }

    private void initializeComponents() {
        // === ЗАГОЛОВОК ===
        Label title = new Label("🧠 ИИ-Психолог: Анализ Эмоций");
        title.setFont(Font.font("Segoe UI", 22));
        title.setStyle("-fx-font-weight: bold; -fx-text-fill: linear-gradient(to right, #2196F3, #9C27B0);");

        // === ОБЛАСТЬ ЧАТА ===
        chatArea = new VBox(10);
        chatArea.setPadding(new Insets(15));
        chatArea.setStyle("-fx-background-color: #f8f9fa;");

        chatScroll = new ScrollPane(chatArea);
        chatScroll.setFitToWidth(true);
        chatScroll.setStyle("-fx-background-color: transparent; -fx-border-color: transparent;");
        chatScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        chatScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        chatScroll.setPrefHeight(500);

        // === ПОЛЕ ВВОДА ===
        inputField = new TextField();
        inputField.setPromptText("Напишите о вашем состоянии или задайте вопрос...");
        inputField.setStyle(
                "-fx-font-size: 14px; " +
                        "-fx-pref-height: 50px; " +
                        "-fx-background-color: white; " +
                        "-fx-border-color: #e0e0e0; " +
                        "-fx-border-radius: 25; " +
                        "-fx-background-radius: 25; " +
                        "-fx-padding: 0 20 0 20;"
        );

        sendButton = createStyledButton("📤 Отправить", "#4CAF50", 50);

        HBox inputBox = new HBox(10);
        inputBox.setAlignment(Pos.CENTER);
        HBox.setHgrow(inputField, Priority.ALWAYS);
        inputBox.getChildren().addAll(inputField, sendButton);

        // === ПАНЕЛЬ УПРАВЛЕНИЯ ===
        uploadButton = createStyledButton("📁 Загрузить фото", "#2196F3", 40);
        cameraButton = createStyledButton("📸 Сфотографироваться", "#FF5722", 40);
        restartButton = createStyledButton("🔄 Новый сеанс", "#FF9800", 40);
        restartButton.setVisible(false);

        // ДОБАВЛЕНА КНОПКА ЭКСПОРТА
        exportChatButton = createStyledButton("💾 Сохранить чат", "#9C27B0", 40);

        HBox controlPanel = new HBox(10);
        controlPanel.setAlignment(Pos.CENTER);
        controlPanel.getChildren().addAll(uploadButton, cameraButton, restartButton, exportChatButton);

        // === ПАНЕЛЬ АНАЛИЗА ФОТО ===
        VBox photoPanel = new VBox(15);
        photoPanel.setPadding(new Insets(20));
        photoPanel.setStyle("-fx-background-color: #f8f9fa; -fx-border-color: #e0e0e0; -fx-border-width: 0 0 0 1;");
        photoPanel.setPrefWidth(400); // Увеличили ширину для камеры

        Label photoTitle = new Label("📷 Анализ изображения");
        photoTitle.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #333;");

        // Превью для фото (готовое фото)
        photoPreview = new ImageView();
        photoPreview.setFitWidth(380);
        photoPreview.setFitHeight(240);
        photoPreview.setPreserveRatio(true);
        photoPreview.setStyle(
                "-fx-border-color: #ddd; " +
                        "-fx-border-width: 2px; " +
                        "-fx-border-radius: 8; " +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 10, 0, 0, 2);"
        );

        // Превью для камеры (живое видео)
        cameraPreview = new ImageView();
        cameraPreview.setFitWidth(380);
        cameraPreview.setFitHeight(240);
        cameraPreview.setPreserveRatio(true);
        cameraPreview.setStyle(
                "-fx-border-color: #4CAF50; " +
                        "-fx-border-width: 3px; " +
                        "-fx-border-radius: 8; " +
                        "-fx-effect: dropshadow(gaussian, rgba(76,175,80,0.3), 15, 0, 0, 5);"
        );
        cameraPreview.setVisible(false); // Изначально скрыто

        emotionLabel = new Label("😐 Эмоция: Анализ не выполнен");
        emotionLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #2196F3;");

        faceCountLabel = new Label("👥 Лица: не обнаружены");
        faceCountLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #666;");

        progressIndicator = new ProgressIndicator();
        progressIndicator.setVisible(false);
        progressIndicator.setPrefSize(25, 25);

        HBox statusBox = new HBox(15);
        statusBox.setAlignment(Pos.CENTER_LEFT);
        statusBox.getChildren().addAll(emotionLabel, faceCountLabel, progressIndicator);

        Label analysisTitle = new Label("📊 Детальный анализ");
        analysisTitle.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #555;");

        analysisTextArea = new TextArea();
        analysisTextArea.setEditable(false);
        analysisTextArea.setWrapText(true);
        analysisTextArea.setPrefRowCount(8);
        analysisTextArea.setPrefHeight(180);
        analysisTextArea.setStyle(
                "-fx-font-size: 12px; " +
                        "-fx-control-inner-background: #ffffff; " +
                        "-fx-border-color: #e0e0e0; " +
                        "-fx-border-radius: 8; " +
                        "-fx-background-radius: 8; " +
                        "-fx-padding: 10;"
        );

        emotionInfoBox = new VBox(8);
        emotionInfoBox.getChildren().addAll(analysisTitle, analysisTextArea);
        emotionInfoBox.setVisible(false);

        // === ПАНЕЛЬ ВЕБ-КАМЕРЫ (с элементами управления) ===
        cameraPanel = createCameraControlPanel();
        cameraPanel.setVisible(false);

        // Используем StackPane для переключения между фото и камерой
        imageContainer = new StackPane();
        imageContainer.getChildren().addAll(photoPreview, cameraPreview);
        imageContainer.setPrefHeight(240);

        photoPanel.getChildren().addAll(
                photoTitle,
                imageContainer,
                cameraPanel,  // Панель управления камерой под изображением
                new Separator(),
                statusBox,
                new Separator(),
                emotionInfoBox
        );

        // === ШАПКА ===
        HBox header = new HBox(20);
        header.setPadding(new Insets(15, 20, 15, 20));
        header.setStyle("-fx-background-color: linear-gradient(to right, #f8f9fa, #e3f2fd);");
        header.setAlignment(Pos.CENTER_LEFT);

        VBox titleBox = new VBox(3);
        Label mainTitle = new Label("ИИ-Психолог");
        mainTitle.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #2196F3;");
        Label subTitle = new Label("Анализ эмоционального состояния");
        subTitle.setStyle("-fx-font-size: 12px; -fx-text-fill: #666;");
        titleBox.getChildren().addAll(mainTitle, subTitle);

        header.getChildren().add(titleBox);

        // === ОСНОВНОЙ МАКЕТ ===
        root = new BorderPane();

        VBox chatPanel = new VBox(15);
        chatPanel.setPadding(new Insets(20));
        chatPanel.setStyle("-fx-background-color: white;");

        Label chatTitle = new Label("💭 Диалог с психологом");
        chatTitle.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #333;");

        chatPanel.getChildren().addAll(chatTitle, chatScroll, controlPanel, inputBox);

        root.setTop(header);
        root.setCenter(chatPanel);
        root.setRight(photoPanel);
    }

    private VBox createCameraControlPanel() {
        VBox panel = new VBox(10);
        panel.setPadding(new Insets(10));
        panel.setStyle("-fx-background-color: #f0f9ff; -fx-border-color: #b3e0ff; -fx-border-width: 1; -fx-border-radius: 8; -fx-background-radius: 8;");

        // Выбор камеры
        HBox selectorBox = new HBox(10);
        selectorBox.setAlignment(Pos.CENTER_LEFT);

        Label cameraLabel = new Label("Камера:");
        cameraLabel.setStyle("-fx-text-fill: #0066cc; -fx-font-size: 12px; -fx-font-weight: bold;");

        cameraSelector = new ComboBox<>();
        cameraSelector.setPrefWidth(200);
        cameraSelector.setStyle("-fx-background-color: white; -fx-border-color: #99ccff;");

        selectorBox.getChildren().addAll(cameraLabel, cameraSelector);

        // Кнопки управления камерой
        HBox cameraButtons = new HBox(10);
        cameraButtons.setAlignment(Pos.CENTER);

        captureButton = createStyledButton("📷 Сделать снимок", "#4CAF50", 35);
        captureButton.setDisable(true);

        stopCameraButton = createStyledButton("⏹ Остановить камеру", "#F44336", 35);

        cameraButtons.getChildren().addAll(captureButton, stopCameraButton);

        // Индикатор активности камеры
        HBox statusBox = new HBox(10);
        statusBox.setAlignment(Pos.CENTER_LEFT);

        Label statusLabel = new Label("Статус:");
        statusLabel.setStyle("-fx-text-fill: #666; -fx-font-size: 11px;");

        Label statusText = new Label("Камера не активна");
        statusText.setStyle("-fx-text-fill: #F44336; -fx-font-size: 11px; -fx-font-weight: bold;");
        statusText.setId("cameraStatusText");

        statusBox.getChildren().addAll(statusLabel, statusText);

        // Инструкция
        Label instruction = new Label("Выберите камеру и нажмите 'Сделать снимок'");
        instruction.setStyle("-fx-text-fill: #666; -fx-font-size: 11px; -fx-font-style: italic;");

        panel.getChildren().addAll(selectorBox, cameraButtons, statusBox, instruction);

        return panel;
    }

    // МЕТОДЫ ДЛЯ УПРАВЛЕНИЯ ВЕБ-КАМЕРОЙ
    public void showCameraMode(boolean showCamera) {
        Platform.runLater(() -> {
            if (showCamera) {
                // Показываем превью камеры и панель управления
                cameraPreview.setVisible(true);
                photoPreview.setVisible(false);
                cameraPanel.setVisible(true);
                setCameraStatus("Камера активна", "#4CAF50");
            } else {
                // Показываем обычное фото и скрываем камеру
                cameraPreview.setVisible(false);
                photoPreview.setVisible(true);
                cameraPanel.setVisible(false);
            }
        });
    }

    public void setCameraStatus(String status, String color) {
        Platform.runLater(() -> {
            Label statusText = (Label) cameraPanel.lookup("#cameraStatusText");
            if (statusText != null) {
                statusText.setText(status);
                statusText.setStyle("-fx-text-fill: " + color + "; -fx-font-size: 11px; -fx-font-weight: bold;");
            }
        });
    }

    public void updateCameraList(List<String> cameras) {
        Platform.runLater(() -> {
            cameraSelector.getItems().clear();
            cameraSelector.getItems().addAll(cameras);
            if (!cameras.isEmpty()) {
                cameraSelector.getSelectionModel().select(0);
            }
        });
    }

    public void updateCameraImage(javafx.scene.image.Image image) {
        Platform.runLater(() -> {
            cameraPreview.setImage(image);
        });
    }

    public void setCameraActive(boolean active) {
        Platform.runLater(() -> {
            captureButton.setDisable(!active);
            if (active) {
                captureButton.setStyle(captureButton.getStyle().replace("#F44336", "#4CAF50"));
                setCameraStatus("Камера активна ✓", "#4CAF50");
            } else {
                setCameraStatus("Камера не активна", "#F44336");
            }
        });
    }

    public void showPhoto(File photoFile) {
        Platform.runLater(() -> {
            if (photoFile != null && photoFile.exists()) {
                try {
                    Image image = new Image(photoFile.toURI().toString());
                    photoPreview.setImage(image);
                    cameraPreview.setVisible(false);
                    photoPreview.setVisible(true);
                } catch (Exception e) {
                    System.err.println("❌ Ошибка загрузки фото: " + e.getMessage());
                }
            }
        });
    }

    private Button createStyledButton(String text, String color, double height) {
        Button button = new Button(text);
        button.setStyle(String.format(
                "-fx-background-color: %s; " +
                        "-fx-text-fill: white; " +
                        "-fx-font-size: 13px; " +
                        "-fx-font-weight: bold; " +
                        "-fx-pref-height: %.0fpx; " +
                        "-fx-border-radius: 20; " +
                        "-fx-background-radius: 20; " +
                        "-fx-padding: 0 15 0 15; " +
                        "-fx-cursor: hand;", color, height));

        button.setOnMouseEntered(e -> {
            button.setStyle(String.format(
                    "-fx-background-color: %s; " +
                            "-fx-text-fill: white; " +
                            "-fx-font-size: 13px; " +
                            "-fx-font-weight: bold; " +
                            "-fx-pref-height: %.0fpx; " +
                            "-fx-border-radius: 20; " +
                            "-fx-background-radius: 20; " +
                            "-fx-padding: 0 15 0 15; " +
                            "-fx-cursor: hand; " +
                            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.2), 8, 0, 0, 2);",
                    darkenColor(color), height));
        });

        button.setOnMouseExited(e -> {
            button.setStyle(String.format(
                    "-fx-background-color: %s; " +
                            "-fx-text-fill: white; " +
                            "-fx-font-size: 13px; " +
                            "-fx-font-weight: bold; " +
                            "-fx-pref-height: %.0fpx; " +
                            "-fx-border-radius: 20; " +
                            "-fx-background-radius: 20; " +
                            "-fx-padding: 0 15 0 15; " +
                            "-fx-cursor: hand;", color, height));
        });

        return button;
    }

    private String darkenColor(String color) {
        if (color.equals("#4CAF50")) return "#45a049";
        if (color.equals("#2196F3")) return "#1976D2";
        if (color.equals("#FF9800")) return "#F57C00";
        if (color.equals("#9C27B0")) return "#7B1FA2";
        if (color.equals("#FF5722")) return "#E64A19";
        if (color.equals("#F44336")) return "#D32F2F";
        return color;
    }

    // ========== УЛУЧШЕННЫЙ МЕТОД ДОБАВЛЕНИЯ СООБЩЕНИЙ ==========

    public void appendMessage(String sender, String message) {
        Platform.runLater(() -> {
            String timestamp = java.time.LocalTime.now().format(
                    java.time.format.DateTimeFormatter.ofPattern("HH:mm"));

            // Создаем контейнер для сообщения
            HBox messageContainer = new HBox();
            messageContainer.setPadding(new Insets(5, 0, 5, 0));

            // Определяем стиль в зависимости от отправителя
            boolean isUser = sender.equals("Вы");
            boolean isSystem = sender.equals("Система");

            VBox messageBubble = new VBox(5);
            messageBubble.setPadding(new Insets(12, 16, 12, 16));
            messageBubble.setMaxWidth(chatScroll.getWidth() * 0.85);

            // Верхняя строка с отправителем и временем
            HBox headerBox = new HBox(8);
            headerBox.setAlignment(Pos.CENTER_LEFT);

            Label senderLabel = new Label();
            Label timeLabel = new Label(timestamp);
            timeLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #BBE6FF; -fx-font-style: italic;");

            if (isUser) {
                // Сообщение пользователя (справа)
                messageContainer.setAlignment(Pos.CENTER_RIGHT);
                messageBubble.setStyle(
                        "-fx-background-color: linear-gradient(to right, #2196F3, #1976D2); " +
                                "-fx-background-radius: 15 5 15 15; " +
                                "-fx-border-radius: 15 5 15 15;"
                );
                senderLabel.setText("👤 " + sender);
                senderLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: white;");
                timeLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #BBE6FF; -fx-font-style: italic;");
            } else if (isSystem) {
                // Сообщение системы (теперь слева)
                messageContainer.setAlignment(Pos.CENTER_LEFT);
                messageBubble.setStyle(
                        "-fx-background-color: #f5f5f5; " +
                                "-fx-background-radius: 5 15 15 15; " +
                                "-fx-border-radius: 5 15 15 15; " +
                                "-fx-border-color: #ccc; " +
                                "-fx-border-width: 1;"
                );
                senderLabel.setText("⚙️ " + sender);
                senderLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #555;");
                timeLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #7A8B9D; -fx-font-style: italic;");
            } else {
                // Сообщение ИИ (слева)
                messageContainer.setAlignment(Pos.CENTER_LEFT);
                messageBubble.setStyle(
                        "-fx-background-color: white; " +
                                "-fx-background-radius: 5 15 15 15; " +
                                "-fx-border-radius: 5 15 15 15; " +
                                "-fx-border-color: #e0e0e0; " +
                                "-fx-border-width: 1; " +
                                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.05), 3, 0, 0, 1);"
                );
                senderLabel.setText("🤖 " + sender);
                senderLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #2196F3;");
                timeLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #888; -fx-font-style: italic;");
            }

            headerBox.getChildren().addAll(senderLabel, timeLabel);

            // Текст сообщения
            TextFlow messageText = new TextFlow();
            messageText.setLineSpacing(3);

            // Разбиваем сообщение на строки для лучшего форматирования
            String[] lines = message.split("\n");
            for (int i = 0; i < lines.length; i++) {
                Text lineText = new Text(lines[i]);
                if (isUser) {
                    lineText.setStyle("-fx-font-size: 14px; -fx-fill: white; -fx-font-family: 'Segoe UI';");
                } else {
                    lineText.setStyle("-fx-font-size: 14px; -fx-fill: #333; -fx-font-family: 'Segoe UI';");
                }
                messageText.getChildren().add(lineText);
                if (i < lines.length - 1) {
                    messageText.getChildren().add(new Text("\n"));
                }
            }

            // Собираем сообщение
            messageBubble.getChildren().addAll(headerBox, messageText);
            messageContainer.getChildren().add(messageBubble);

            // Добавляем в чат
            chatArea.getChildren().add(messageContainer);

            // Автопрокрутка к последнему сообщению
            chatScroll.setVvalue(1.0);
        });
    }

    // ========== ОСТАЛЬНЫЕ МЕТОДЫ ==========

    public void setDetectedEmotion(String emotionName, String emotionColor, String emoji) {
        Platform.runLater(() -> {
            emotionLabel.setText(String.format("%s Эмоция: %s", emoji, emotionName));
            emotionLabel.setStyle(String.format("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: %s;", emotionColor));
            emotionLabel.setEffect(new DropShadow(10, Color.web(emotionColor).deriveColor(0, 1, 1, 0.3)));
        });
    }

    public void setFaceCount(int count) {
        Platform.runLater(() -> {
            String text = count == 0 ? "👤 Лица: не обнаружены" :
                    count == 1 ? "👤 Обнаружено: 1 лицо" :
                            String.format("👥 Обнаружено: %d лица", count);
            faceCountLabel.setText(text);
        });
    }

    public void showEmotionAnalysis(String analysis) {
        Platform.runLater(() -> {
            analysisTextArea.setText(analysis);
            emotionInfoBox.setVisible(true);
        });
    }

    public void showRestartButton() {
        Platform.runLater(() -> {
            restartButton.setVisible(true);
        });
    }

    public void hideRestartButton() {
        Platform.runLater(() -> {
            restartButton.setVisible(false);
        });
    }

    public void clearChat() {
        Platform.runLater(() -> {
            chatArea.getChildren().clear();
            clearPhotoAnalysis();
        });
    }

    public void clearEmotionAnalysis() {
        Platform.runLater(() -> {
            analysisTextArea.clear();
            emotionInfoBox.setVisible(false);
        });
    }

    public void clearPhotoAnalysis() {
        Platform.runLater(() -> {
            photoPreview.setImage(null);
            cameraPreview.setImage(null);
            analysisTextArea.clear();
            emotionInfoBox.setVisible(false);
            emotionLabel.setText("😐 Эмоция: Анализ не выполнен");
            faceCountLabel.setText("👥 Лица: не обнаружены");
            emotionLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #2196F3;");
            emotionLabel.setEffect(null);
            showCameraMode(false);
        });
    }

    public void resetFaceCount() {
        Platform.runLater(() -> {
            faceCountLabel.setText("👥 Лица: не обнаружены");
        });
    }

    // ========== ГЕТТЕРЫ ==========

    public TextField getInputField() { return inputField; }
    public Button getSendButton() { return sendButton; }
    public Button getUploadButton() { return uploadButton; }
    public Button getRestartButton() { return restartButton; }
    public ImageView getPhotoPreview() { return photoPreview; }
    public ImageView getCameraPreview() { return cameraPreview; }
    public ProgressIndicator getProgressIndicator() { return progressIndicator; }
    public BorderPane getRoot() { return root; }

    // ДОБАВЛЕН ГЕТТЕР ДЛЯ КНОПКИ ЭКСПОРТА
    public Button getExportChatButton() { return exportChatButton; }

    // ГЕТТЕРЫ ДЛЯ КНОПОК ВЕБ-КАМЕРЫ
    public Button getCameraButton() { return cameraButton; }
    public Button getCaptureButton() { return captureButton; }
    public Button getStopCameraButton() { return stopCameraButton; }
    public ComboBox<String> getCameraSelector() { return cameraSelector; }
    public VBox getCameraPanel() { return cameraPanel; }
}
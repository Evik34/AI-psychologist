package com.psychologistai.controller;

import com.psychologistai.entities.*;
import com.psychologistai.services.*;
import com.psychologistai.gui.*;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.DirectoryChooser;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ButtonBar;
import java.io.File;
import java.util.Map;
import java.util.Optional;
import java.util.List;
import org.bytedeco.opencv.opencv_core.Rect; // ИСПРАВЛЕННЫЙ ИМПОРТ

public class PsychologistAppController {
    private PsychologistGUI gui;
    private IntelligentPsychologist psychologist;
    private EmotionRecognitionService emotionRecognition;
    private ChatExportService exportService;
    private WebcamService webcamService;
    private ChatSession currentSession;
    private User currentUser;
    private int conversationStage;
    private Emotion currentEmotion;

    private boolean isCameraActive = false;

    public PsychologistAppController() {
        this.gui = new PsychologistGUI();
        this.psychologist = new IntelligentPsychologist();
        this.emotionRecognition = new EmotionRecognitionService();
        this.exportService = new ChatExportService();
        this.webcamService = new WebcamService();
        this.conversationStage = 0;
        this.currentEmotion = Emotion.NEUTRAL;
        this.currentUser = new User("Пользователь");

        setupEventHandlers();
        startNewSession();
    }

    private void setupEventHandlers() {
        gui.getSendButton().setOnAction(e -> handleUserMessage());
        gui.getInputField().setOnAction(e -> handleUserMessage());
        gui.getUploadButton().setOnAction(e -> handlePhotoUpload());
        gui.getRestartButton().setOnAction(e -> startNewSession());

        gui.getExportChatButton().setOnAction(e -> handleExportChat());

        gui.getCameraButton().setOnAction(e -> handleCameraButton());
        gui.getCaptureButton().setOnAction(e -> handleCapturePhoto());
        gui.getStopCameraButton().setOnAction(e -> handleStopCamera());
    }

    private void handleCameraButton() {
        if (isCameraActive) {
            gui.showCameraMode(true);
            return;
        }

        gui.appendMessage("Система", "🔍 Поиск доступных камер...");
        new Thread(() -> {
            try {
                var cameras = webcamService.getAvailableCameras();
                Platform.runLater(() -> {
                    gui.updateCameraList(cameras);
                    gui.showCameraMode(true);

                    if (cameras.isEmpty()) {
                        gui.appendMessage("Система", "❌ Камеры не найдены");
                    } else {
                        gui.appendMessage("Система", "✅ Найдено " + cameras.size() + " камер");

                        int selectedIndex = 0;
                        if (!cameras.isEmpty() && gui.getCameraSelector().getItems().size() > 0) {
                            selectedIndex = 0;
                        }
                        startCamera(selectedIndex);
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    gui.appendMessage("Система", "❌ Ошибка поиска камер: " + e.getMessage());
                });
            }
        }).start();
    }

    private void startCamera(int cameraIndex) {
        new Thread(() -> {
            boolean started = webcamService.startCamera(gui.getCameraPreview(), cameraIndex);
            Platform.runLater(() -> {
                if (started) {
                    isCameraActive = true;
                    gui.setCameraActive(true);
                    gui.appendMessage("Система", "📹 Камера запущена");
                } else {
                    gui.appendMessage("Система", "❌ Не удалось запустить камеру");
                }
            });
        }).start();
    }

    private void handleCapturePhoto() {
        if (!isCameraActive) {
            gui.appendMessage("Система", "❌ Камера не активна");
            return;
        }

        gui.appendMessage("Система", "📸 Делаю снимок...");

        new Thread(() -> {
            try {
                File tempDir = new File("temp_photos");
                if (!tempDir.exists()) {
                    tempDir.mkdirs();
                }

                File photoFile = webcamService.capturePhoto(tempDir.getAbsolutePath());

                Platform.runLater(() -> {
                    if (photoFile != null && photoFile.exists()) {
                        gui.appendMessage("Система", "✅ Снимок сделан: " + photoFile.getName());

                        handleStopCamera();

                        gui.showPhoto(photoFile);

                        analyzePhoto(photoFile);
                    } else {
                        gui.appendMessage("Система", "❌ Не удалось сделать снимок");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    gui.appendMessage("Система", "❌ Ошибка при создании снимка: " + e.getMessage());
                });
            }
        }).start();
    }

    private void handleStopCamera() {
        if (isCameraActive) {
            webcamService.stopCamera();
            isCameraActive = false;
            gui.setCameraActive(false);
            gui.showCameraMode(false);
            gui.appendMessage("Система", "⏹ Камера остановлена");
        }
    }

    private void handleExportChat() {
        try {
            if (currentSession == null) {
                showAlert("Ошибка", "Нет активной сессии чата для сохранения");
                return;
            }

            if (currentSession.getMessages().isEmpty()) {
                showAlert("Ошибка", "В текущей сессии нет сообщений для сохранения");
                return;
            }

            System.out.println("✅ Проверка сессии: сессия существует, сообщений: " +
                    currentSession.getMessages().size());

            DirectoryChooser directoryChooser = new DirectoryChooser();
            directoryChooser.setTitle("Выберите папку для сохранения чата");
            directoryChooser.setInitialDirectory(new File(System.getProperty("user.home")));

            File selectedDirectory = directoryChooser.showDialog(null);

            if (selectedDirectory != null) {
                File chatFolder = new File(selectedDirectory, "ИИ-Психолог чаты");
                if (!chatFolder.exists()) {
                    chatFolder.mkdirs();
                }

                String filePath = exportService.exportSessionToTxt(currentSession, chatFolder.getAbsolutePath());

                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Успешно");
                alert.setHeaderText("Чат сохранен");
                alert.setContentText("Файл сохранен:\n" + filePath);

                ButtonType openFolderButton = new ButtonType("Открыть папку", ButtonBar.ButtonData.OTHER);
                alert.getButtonTypes().add(openFolderButton);

                Optional<ButtonType> result = alert.showAndWait();
                if (result.isPresent() && result.get() == openFolderButton) {
                    openFolder(chatFolder.getAbsolutePath());
                }
            }

        } catch (Exception e) {
            showAlert("Ошибка", "Не удалось сохранить чат: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void openFolder(String folderPath) {
        try {
            File folder = new File(folderPath);
            String os = System.getProperty("os.name").toLowerCase();

            if (os.contains("win")) {
                Runtime.getRuntime().exec("explorer.exe \"" + folder.getAbsolutePath() + "\"");
            } else if (os.contains("mac")) {
                Runtime.getRuntime().exec(new String[]{"open", folder.getAbsolutePath()});
            } else {
                Runtime.getRuntime().exec(new String[]{"xdg-open", folder.getAbsolutePath()});
            }
        } catch (Exception e) {
            System.err.println("Не удалось открыть папку: " + e.getMessage());
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void handleUserMessage() {
        String userMessage = gui.getInputField().getText().trim();
        if (userMessage.isEmpty()) return;

        Message userMsg = new Message("Вы", userMessage, Message.MessageType.USER_TEXT);
        if (currentSession != null) {
            currentSession.addMessage(userMsg);
        }

        gui.appendMessage("Вы", userMessage);
        gui.getInputField().clear();
        gui.getProgressIndicator().setVisible(true);

        final String finalUserMessage = userMessage;

        new Thread(() -> {
            try {
                Thread.sleep(1000);

                Platform.runLater(() -> {
                    String response = psychologist.generateResponse(currentEmotion, finalUserMessage, currentSession);

                    Message aiMsg = new Message("ИИ-Психолог", response, Message.MessageType.AI_RESPONSE);
                    if (currentSession != null) {
                        currentSession.addMessage(aiMsg);
                    }

                    gui.appendMessage("ИИ-Психолог", response);
                    conversationStage++;

                    updateCurrentEmotion(finalUserMessage);

                    if (conversationStage >= 4) {
                        gui.showRestartButton();
                    }

                    gui.getProgressIndicator().setVisible(false);
                });

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }).start();
    }

    private void updateCurrentEmotion(String userMessage) {
        Emotion detectedEmotion = analyzeTextEmotion(userMessage);
        if (detectedEmotion != Emotion.NEUTRAL) {
            this.currentEmotion = detectedEmotion;
            if (currentSession != null) {
                currentSession.setDetectedEmotion(detectedEmotion);
            }
            gui.setDetectedEmotion(
                    currentSession.getDetectedEmotion().getDescription(),
                    currentSession.getDetectedEmotion().getColor(),
                    currentSession.getDetectedEmotion().getEmoji()
            );
        }
    }

    // ИСПРАВЛЕННЫЙ МЕТОД: Анализ текста на эмоции (только 5 эмоций)
    private Emotion analyzeTextEmotion(String text) {
        if (text == null) return Emotion.NEUTRAL;

        String lowerText = text.toLowerCase();

        // ГРУСТЬ (SAD)
        if (lowerText.matches(".*(плохо|грустно|груст|печаль|несчаст|тоск|плач|унын|депрес|обид|слез|жал|больно).*")) {
            return Emotion.SAD;
        }
        // ГНЕВ (ANGER)
        else if (lowerText.matches(".*(злюсь|злой|сердит|разоз|злость|ярост|гнев|бешен|раздраж|ненавиж|взбеш|бесит).*")) {
            return Emotion.ANGER;
        }
        // СЧАСТЬЕ (HAPPY)
        else if (lowerText.matches(".*(рад|счастлив|хорошо|ура|весел|радост|прекрас|отличн|люблю|восторг|удач|победа).*")) {
            return Emotion.HAPPY;
        }
        // УДИВЛЕНИЕ (SURPRISE)
        else if (lowerText.matches(".*(удив|неожидан|ого|вау|вот эт|ничего себе|потрясен|изум|невероят|шок).*")) {
            return Emotion.SURPRISE;
        }
        // НЕЙТРАЛЬНОЕ (NEUTRAL) и усталость
        else if (lowerText.matches(".*(нормально|обычно|так себе|ничего|спокойно|устал|устало|устала).*")) {
            return Emotion.NEUTRAL;
        }

        return Emotion.NEUTRAL;
    }

    private void handlePhotoUpload() {
        if (isCameraActive) {
            handleStopCamera();
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Выберите фотографию для анализа");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Изображения", "*.png", "*.jpg", "*.jpeg", "*.bmp")
        );

        File selectedFile = fileChooser.showOpenDialog(null);
        if (selectedFile != null) {
            gui.showPhoto(selectedFile);
            analyzePhoto(selectedFile);
        }
    }

    private void analyzePhoto(File photoFile) {
        Platform.runLater(() -> {
            gui.showCameraMode(false);
            gui.clearEmotionAnalysis();
            gui.resetFaceCount();
            gui.setDetectedEmotion(
                    Emotion.NEUTRAL.getDescription(),
                    Emotion.NEUTRAL.getColor(),
                    Emotion.NEUTRAL.getEmoji()
            );
        });

        gui.getProgressIndicator().setVisible(true);
        gui.appendMessage("Система", "Загружаю и анализирую фотографию...");

        final File finalPhotoFile = photoFile;

        Platform.runLater(() -> {
            try {
                javafx.scene.image.Image image = new javafx.scene.image.Image(finalPhotoFile.toURI().toString());
                gui.getPhotoPreview().setImage(image);
                System.out.println("✅ Фото загружено в предпросмотр");
            } catch (Exception e) {
                gui.appendMessage("Система", "Ошибка загрузки изображения: " + e.getMessage());
                gui.getProgressIndicator().setVisible(false);
                return;
            }
        });

        new Thread(() -> {
            try {
                // ИСПРАВЛЕНО: правильный тип Rect
                Map<Rect, Emotion> allEmotions = emotionRecognition.analyzeAllFaces(finalPhotoFile);

                Platform.runLater(() -> {
                    gui.setFaceCount(allEmotions.size());

                    if (allEmotions.isEmpty()) {
                        gui.appendMessage("ИИ-Психолог", "На фото не обнаружено лиц. Пожалуйста, загрузите другое фото.");
                        gui.getProgressIndicator().setVisible(false);
                        return;
                    }

                    showDetailedFaceAnalysis(finalPhotoFile, allEmotions);
                });

            } catch (Exception e) {
                Platform.runLater(() -> {
                    gui.appendMessage("Система", "Ошибка анализа фото: " + e.getMessage());
                    gui.getProgressIndicator().setVisible(false);
                });
            }
        }).start();
    }

    private void showDetailedFaceAnalysis(File photoFile, Map<Rect, Emotion> allEmotions) {
        String detailedReport = emotionRecognition.getDetailedAnalysisReport(allEmotions, photoFile);

        Emotion dominantEmotion = Emotion.NEUTRAL;
        int maxCount = 0;
        Map<Emotion, Integer> emotionCount = new java.util.HashMap<>();

        for (Emotion emotion : allEmotions.values()) {
            int count = emotionCount.getOrDefault(emotion, 0) + 1;
            emotionCount.put(emotion, count);
            if (count > maxCount) {
                maxCount = count;
                dominantEmotion = emotion;
            }
        }

        final Emotion finalDominantEmotion = dominantEmotion;
        final String finalDetailedReport = detailedReport;
        final int finalFaceCount = allEmotions.size();

        Platform.runLater(() -> {
            currentEmotion = finalDominantEmotion;
            if (currentSession != null) {
                currentSession.setDetectedEmotion(finalDominantEmotion);

                Message photoAnalysisMsg = new Message(
                        "Система",
                        "📊 Проанализировано " + finalFaceCount + " лиц. " +
                                "Преобладающая эмоция: " + finalDominantEmotion.getEmoji() + " " + finalDominantEmotion.getDescription(),
                        Message.MessageType.IMAGE_ANALYSIS,
                        finalDominantEmotion
                );
                currentSession.addMessage(photoAnalysisMsg);
            }

            gui.setDetectedEmotion(
                    finalDominantEmotion.getDescription(),
                    finalDominantEmotion.getColor(),
                    finalDominantEmotion.getEmoji()
            );

            gui.showEmotionAnalysis(finalDetailedReport);

            String greeting = psychologist.generateResponse(currentEmotion, "", currentSession);
            gui.appendMessage("ИИ-Психолог", greeting);

            if (currentSession != null) {
                Message aiMsg = new Message("ИИ-Психолог", greeting, Message.MessageType.AI_RESPONSE);
                currentSession.addMessage(aiMsg);
            }

            gui.appendMessage("Система", "📊 Проанализировано " + finalFaceCount + " лиц. " +
                    "Преобладающая эмоция: " + finalDominantEmotion.getEmoji() + " " + finalDominantEmotion.getDescription());

            conversationStage = 1;
            gui.getProgressIndicator().setVisible(false);
        });
    }

    private void startNewSession() {
        if (isCameraActive) {
            handleStopCamera();
        }

        this.currentSession = new ChatSession(currentUser);
        currentUser.addSession(currentSession);
        this.conversationStage = 0;
        this.currentEmotion = Emotion.NEUTRAL;

        gui.clearChat();
        gui.hideRestartButton();

        gui.setDetectedEmotion(
                Emotion.NEUTRAL.getDescription(),
                Emotion.NEUTRAL.getColor(),
                Emotion.NEUTRAL.getEmoji()
        );

        String welcomeMessage = "👋 Добро пожаловать! Я ваш цифровой помощник-психолог.\n\n" +
                "Я могу помочь вам:\n" +
                "• 📷 Проанализировать ваше эмоциональное состояние по фото\n" +
                "• 📸 Сделать снимок с веб-камеры и проанализировать\n" +
                "• 💬 Поговорить о том, что вас беспокоит\n" +
                "• 🧠 Предложить техники для улучшения состояния\n" +
                "• 💾 Сохранить историю нашего общения (кнопка 'Сохранить чат')\n\n" +
                "Загрузите ваше фото, сделайте снимок или просто напишите, как вы себя чувствуете!";

        gui.appendMessage("ИИ-Психолог", welcomeMessage);

        Message welcomeMsg = new Message("ИИ-Психолог", welcomeMessage, Message.MessageType.AI_RESPONSE);
        currentSession.addMessage(welcomeMsg);

        System.out.println("✅ Новая сессия создана. ID: " + currentSession.getSessionId());
        System.out.println("✅ Сообщений в сессии: " + currentSession.getMessages().size());
    }

    public void show(Stage stage) {
        Scene scene = new Scene(gui.getRoot(), 1200, 800);
        stage.setTitle("🧠 ИИ-Психолог - Анализ эмоциональных состояний");
        stage.setScene(scene);

        stage.setOnCloseRequest(e -> {
            if (isCameraActive) {
                handleStopCamera();
            }
        });

        stage.show();
    }
}
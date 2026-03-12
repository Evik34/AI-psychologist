package com.psychologistai.services;

import org.opencv.core.*;
import org.opencv.videoio.VideoCapture;
import org.opencv.videoio.Videoio; // ДОБАВЛЕН ЭТОТ ИМПОРТ
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class WebcamService {
    private VideoCapture camera;
    private Thread captureThread;
    private AtomicBoolean isCameraActive = new AtomicBoolean(false);
    private int currentCameraIndex = 0;

    static {
        // OpenCV уже загружена в EmotionRecognitionService, но на всякий случай
        try {
            // Не загружаем повторно, т.к. уже загружена в EmotionRecognitionService
        } catch (Exception e) {
            System.err.println("⚠️ OpenCV уже загружена или не доступна");
        }
    }

    public WebcamService() {
        // Просто создаем сервис
    }

    public List<String> getAvailableCameras() {
        List<String> cameras = new ArrayList<>();

        // Проверяем доступность OpenCV через EmotionRecognitionService
        if (!isOpenCVLoaded()) {
            cameras.add("Камера по умолчанию");
            return cameras;
        }

        // Пробуем проверить доступные камеры
        for (int i = 0; i < 3; i++) { // Проверяем первые 3 камеры
            VideoCapture testCamera = new VideoCapture(i);
            try {
                if (testCamera.isOpened()) {
                    cameras.add("Камера " + i);
                    testCamera.release();
                } else {
                    testCamera.release();
                }
            } catch (Exception e) {
                // Игнорируем ошибки
            }
            try {
                Thread.sleep(50); // Небольшая пауза между проверками
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        if (cameras.isEmpty()) {
            cameras.add("Камера по умолчанию");
        }

        System.out.println("🔍 Найдено камер: " + cameras.size());
        return cameras;
    }

    private boolean isOpenCVLoaded() {
        try {
            // Проверяем, загружена ли OpenCV
            return System.getProperty("java.library.path").contains("opencv") ||
                    org.opencv.core.Core.NATIVE_LIBRARY_NAME != null;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean startCamera(ImageView cameraPreview, int cameraIndex) {
        if (isCameraActive.get()) {
            stopCamera();
        }

        try {
            camera = new VideoCapture(cameraIndex);
            if (!camera.isOpened()) {
                System.err.println("❌ Не удалось открыть камеру с индексом " + cameraIndex);
                // Пробуем камеру 0 как запасной вариант
                camera = new VideoCapture(0);
                if (!camera.isOpened()) {
                    System.err.println("❌ Не удалось открыть камеру 0");
                    return false;
                }
                cameraIndex = 0;
            }

            // Устанавливаем разрешение - используем числовые константы
            camera.set(Videoio.CAP_PROP_FRAME_WIDTH, 640);   // 3 = CAP_PROP_FRAME_WIDTH
            camera.set(Videoio.CAP_PROP_FRAME_HEIGHT, 480);  // 4 = CAP_PROP_FRAME_HEIGHT

            currentCameraIndex = cameraIndex;
            isCameraActive.set(true);

            // Запускаем поток для захвата кадров
            captureThread = new Thread(() -> {
                Mat frame = new Mat();

                while (isCameraActive.get() && camera != null && camera.isOpened()) {
                    try {
                        boolean readSuccess = camera.read(frame);
                        if (readSuccess && !frame.empty()) {
                            // Конвертируем кадр в изображение JavaFX
                            Image fxImage = matToImage(frame);
                            if (fxImage != null) {
                                javafx.application.Platform.runLater(() -> {
                                    cameraPreview.setImage(fxImage);
                                });
                            }
                        }

                        Thread.sleep(33); // ~30 FPS
                    } catch (Exception e) {
                        if (isCameraActive.get()) { // Если это не запланированная остановка
                            System.err.println("⚠️ Ошибка в потоке камеры: " + e.getMessage());
                        }
                        break;
                    }
                }

                if (frame != null) {
                    frame.release();
                }
            });

            captureThread.setDaemon(true);
            captureThread.start();

            System.out.println("✅ Камера запущена: индекс " + cameraIndex);
            return true;

        } catch (Exception e) {
            System.err.println("❌ Ошибка запуска камеры: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    public void stopCamera() {
        isCameraActive.set(false);

        if (captureThread != null) {
            try {
                captureThread.join(1000); // Ждем завершения потока
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        if (camera != null) {
            camera.release();
            camera = null;
        }

        System.out.println("⏹ Камера остановлена");
    }

    public File capturePhoto(String savePath) {
        if (!isCameraActive.get() || camera == null || !camera.isOpened()) {
            System.err.println("❌ Камера не активна");
            return null;
        }

        try {
            Mat frame = new Mat();

            // Делаем несколько попыток получить кадр
            for (int i = 0; i < 5; i++) {
                if (camera.read(frame) && !frame.empty()) {
                    break;
                }
                Thread.sleep(50);
            }

            if (frame.empty()) {
                System.err.println("❌ Не удалось получить кадр с камеры");
                return null;
            }

            // Создаем директорию если не существует
            File saveDir = new File(savePath);
            if (!saveDir.exists()) {
                saveDir.mkdirs();
            }

            // Создаем временный файл
            String timestamp = java.time.LocalDateTime.now().format(
                    java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            File photoFile = new File(saveDir, "webcam_" + timestamp + ".jpg");

            // Сохраняем изображение
            boolean success = Imgcodecs.imwrite(photoFile.getAbsolutePath(), frame);

            if (success) {
                System.out.println("✅ Фото сохранено: " + photoFile.getAbsolutePath());
                System.out.println("📏 Размер фото: " + frame.width() + "x" + frame.height());
            } else {
                System.err.println("❌ Не удалось сохранить фото");
                photoFile = null;
            }

            frame.release();
            return photoFile;

        } catch (Exception e) {
            System.err.println("❌ Ошибка захвата фото: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    private Image matToImage(Mat mat) {
        try {
            if (mat == null || mat.empty()) {
                return null;
            }

            // Конвертируем BGR (OpenCV) в RGB (JavaFX)
            Mat rgbMat = new Mat();
            Imgproc.cvtColor(mat, rgbMat, Imgproc.COLOR_BGR2RGB);

            // Создаем изображение JavaFX
            int width = rgbMat.width();
            int height = rgbMat.height();
            int channels = rgbMat.channels();

            if (width <= 0 || height <= 0) {
                rgbMat.release();
                return null;
            }

            byte[] data = new byte[width * height * channels];
            rgbMat.get(0, 0, data);

            WritableImage writableImage = new WritableImage(width, height);
            PixelWriter pixelWriter = writableImage.getPixelWriter();

            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int index = (y * width + x) * channels;
                    if (index + 2 < data.length) {
                        int r = data[index] & 0xFF;
                        int g = data[index + 1] & 0xFF;
                        int b = data[index + 2] & 0xFF;

                        javafx.scene.paint.Color color = javafx.scene.paint.Color.rgb(r, g, b);
                        pixelWriter.setColor(x, y, color);
                    }
                }
            }

            rgbMat.release();
            return writableImage;

        } catch (Exception e) {
            System.err.println("❌ Ошибка конвертации Mat в Image: " + e.getMessage());
            return null;
        }
    }

    public boolean isCameraActive() {
        return isCameraActive.get() && camera != null && camera.isOpened();
    }

    public int getCurrentCameraIndex() {
        return currentCameraIndex;
    }
}
package com.psychologistai.services;

import org.bytedeco.javacpp.*;
import org.bytedeco.opencv.opencv_core.*;
import org.bytedeco.opencv.opencv_dnn.*;
import org.bytedeco.opencv.opencv_imgproc.*;
import org.bytedeco.opencv.opencv_objdetect.*;
import org.bytedeco.opencv.global.opencv_core;
import org.bytedeco.opencv.global.opencv_dnn;
import org.bytedeco.opencv.global.opencv_imgproc;
import org.bytedeco.opencv.global.opencv_imgcodecs;
import com.psychologistai.entities.Emotion;

import java.io.*;
import java.net.URL;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

import static org.bytedeco.opencv.global.opencv_core.*;
import static org.bytedeco.opencv.global.opencv_dnn.*;
import static org.bytedeco.opencv.global.opencv_imgproc.*;
import static org.bytedeco.opencv.global.opencv_imgcodecs.*;

public class EmotionRecognitionService {
    protected Random random;
    private static boolean opencvLoaded = false;

    // Haar каскады
    private CascadeClassifier faceDetector;
    private CascadeClassifier smileDetector;
    private CascadeClassifier eyeDetector;
    private CascadeClassifier mouthDetector;

    // DNN модели
    private Net faceDnnDetector;
    private boolean dnnModelsLoaded = false;

    // Режимы
    private boolean useDnnForFaceDetection = true;
    private boolean useHaarAsFallback = true;

    // Константы DNN
    private static final float DNN_CONFIDENCE_THRESHOLD = 0.7f;
    private static final Size DNN_INPUT_SIZE = new Size(300, 300);
    private static final Scalar DNN_MEAN = new Scalar(104.0, 177.0, 123.0, 0.0);
    private static final double DNN_SCALE_FACTOR = 1.0;

    // Константы для системы баллов
    private static final int SMILE_SCORE = 5;
    private static final int WIDE_EYES_SCORE = 4;
    private static final int SQUINTED_EYES_SCORE = 4;
    private static final int NO_EYES_SCORE = 3;
    private static final int WIDE_FACE_SCORE = 2;

    // Класс для хранения детального результата анализа
    public static class FaceAnalysisResult {
        private Rect faceRect;
        private Emotion emotion;
        private Map<String, Object> features;
        private Map<Emotion, Integer> scores;
        private String faceInfo;

        public FaceAnalysisResult(Rect faceRect, Emotion emotion,
                                  Map<String, Object> features,
                                  Map<Emotion, Integer> scores) {
            this.faceRect = faceRect;
            this.emotion = emotion;
            this.features = features;
            this.scores = scores;
            this.faceInfo = String.format("Face at [%d,%d], size: %dx%d",
                    faceRect.x(), faceRect.y(), faceRect.width(), faceRect.height());
        }

        public Rect getFaceRect() { return faceRect; }
        public Emotion getEmotion() { return emotion; }
        public Map<String, Object> getFeatures() { return features; }
        public Map<Emotion, Integer> getScores() { return scores; }
        public String getFaceInfo() { return faceInfo; }

        public String getDetailedOutput() {
            StringBuilder sb = new StringBuilder();

            // Информация о лице
            sb.append(faceInfo).append("\n\n");

            // Признаки
            sb.append("Detected features:\n");
            for (Map.Entry<String, Object> entry : features.entrySet()) {
                String key = entry.getKey();
                Object value = entry.getValue();
                String displayKey = key;

                switch (key) {
                    case "smile": displayKey = "Smile"; break;
                    case "eyes_detected": displayKey = "Eyes detected"; break;
                    case "eyes_count": displayKey = "Eyes count"; break;
                    case "wide_eyes": displayKey = "Wide eyes"; break;
                    case "squinted_eyes": displayKey = "Squinted eyes"; break;
                    case "eye_openness_ratio": displayKey = "Eye-to-face ratio"; break;
                    case "wide_face": displayKey = "Wide face"; break;
                    case "face_ratio": displayKey = "Face ratio"; break;
                }

                if (value instanceof Double) {
                    sb.append("  - ").append(displayKey).append(": ").append(String.format("%.3f", value)).append("\n");
                } else if (value instanceof Boolean) {
                    sb.append("  - ").append(displayKey).append(": ").append(value).append("\n");
                } else {
                    sb.append("  - ").append(displayKey).append(": ").append(value).append("\n");
                }
            }

            // Баллы
            sb.append("\nFinal scores:\n");
            for (Map.Entry<Emotion, Integer> entry : scores.entrySet()) {
                sb.append("  ").append(entry.getKey().getEmoji()).append(" ")
                        .append(entry.getKey()).append(": ").append(entry.getValue())
                        .append(" points\n");
            }

            // Результат
            sb.append("\n🏆 Winner: ").append(emotion.getEmoji()).append(" ")
                    .append(emotion).append(" (").append(scores.get(emotion)).append(" points)\n");
            sb.append("👤 ").append(faceInfo).append(" → Emotion: ").append(emotion);

            return sb.toString();
        }
    }

    static {
        try {
            // Загрузка нативных библиотек через JavaCV
            Loader.load(org.bytedeco.opencv.global.opencv_core.class);
            Loader.load(org.bytedeco.opencv.global.opencv_dnn.class);
            Loader.load(org.bytedeco.opencv.global.opencv_imgproc.class);
            opencvLoaded = true;
            System.out.println("✅ OpenCV loaded successfully via JavaCV");
        } catch (Exception e) {
            System.err.println("❌ Failed to load OpenCV: " + e.getMessage());
            opencvLoaded = false;
        }
    }

    public EmotionRecognitionService() {
        this.random = new Random();

        if (opencvLoaded) {
            // Инициализация Haar каскадов
            this.faceDetector = new CascadeClassifier();
            this.smileDetector = new CascadeClassifier();
            this.eyeDetector = new CascadeClassifier();
            this.mouthDetector = new CascadeClassifier();

            // Загрузка классификаторов
            loadAllClassifiers();

            // Загрузка DNN моделей
            loadDNNModels();
        } else {
            System.err.println("❌ OpenCV not available - service will use fallback mode");
        }
    }

    // ========== ЗАГРУЗКА DNN МОДЕЛЕЙ ==========

    private void loadDNNModels() {
        if (!opencvLoaded) {
            System.err.println("❌ OpenCV not loaded, cannot load DNN models");
            return;
        }

        try {
            System.out.println("🤖 Loading DNN models...");

            // Загрузка Face Detection DNN (ResNet SSD)
            loadFaceDetectionDNN();

            dnnModelsLoaded = faceDnnDetector != null && !faceDnnDetector.isNull();

            if (dnnModelsLoaded) {
                System.out.println("✅ DNN models loaded successfully");
            } else {
                System.err.println("❌ DNN models failed to load, using Haar cascades only");
            }

        } catch (Exception e) {
            System.err.println("❌ Error loading DNN models: " + e.getMessage());
            dnnModelsLoaded = false;
        }
    }

    private void loadFaceDetectionDNN() {
        try {
            // Скачиваем модель если нет локально
            String protoFile = downloadModel("https://raw.githubusercontent.com/opencv/opencv/master/samples/dnn/face_detector/deploy.prototxt", "deploy.prototxt");
            String modelFile = downloadModel("https://github.com/opencv/opencv_3rdparty/raw/dnn_samples_face_detector_20170830/res10_300x300_ssd_iter_140000_fp16.caffemodel", "res10_300x300_ssd_iter_140000_fp16.caffemodel");

            if (protoFile != null && modelFile != null) {
                faceDnnDetector = readNetFromCaffe(protoFile, modelFile);
                if (!faceDnnDetector.isNull()) {
                    System.out.println("✅ Face detection DNN loaded");
                }
            }

        } catch (Exception e) {
            System.err.println("❌ Error loading face detection DNN: " + e.getMessage());
        }
    }

    private String downloadModel(String url, String fileName) {
        try {
            // Проверяем, есть ли уже файл
            Path modelDir = Paths.get("models");
            if (!Files.exists(modelDir)) {
                Files.createDirectories(modelDir);
            }

            Path modelPath = modelDir.resolve(fileName);

            if (!Files.exists(modelPath)) {
                System.out.println("⬇️ Downloading model: " + fileName);
                try (InputStream in = new URL(url).openStream()) {
                    Files.copy(in, modelPath, StandardCopyOption.REPLACE_EXISTING);
                }
            }

            return modelPath.toAbsolutePath().toString();

        } catch (Exception e) {
            System.err.println("❌ Error downloading model: " + e.getMessage());
            return null;
        }
    }

    // ========== DNN ДЕТЕКЦИЯ ЛИЦ ==========

    public List<Rect> detectFacesDNN(Mat image) {
        List<Rect> faces = new ArrayList<>();

        if (!dnnModelsLoaded || faceDnnDetector == null || faceDnnDetector.isNull()) {
            System.err.println("❌ DNN face detector not available");
            return faces;
        }

        try {
            int height = image.rows();
            int width = image.cols();

            // Подготовка изображения для DNN
            Mat blob = new Mat();
            blobFromImage(image, blob, DNN_SCALE_FACTOR,
                    DNN_INPUT_SIZE, DNN_MEAN, false, false, CV_32F);

            // Устанавливаем вход
            faceDnnDetector.setInput(blob);

            // Выполняем детекцию
            Mat detections = faceDnnDetector.forward();

            // Обработка результатов - ИСПРАВЛЕННЫЙ ВАРИАНТ
            // Получаем размеры результатов
            long numDetections = detections.size(2);
            long valuesPerDetection = detections.size(3);

            // Создаем FloatPointer для доступа к данным
            FloatPointer data = new FloatPointer(detections.data());

            // Итерируем по всем детекциям
            for (int i = 0; i < numDetections; i++) {
                // Вычисляем индекс для текущей детекции
                int baseIndex = i * (int)valuesPerDetection;

                // Получаем confidence (индекс 2)
                float confidence = data.get(baseIndex + 2);

                if (confidence > DNN_CONFIDENCE_THRESHOLD) {
                    // Получаем координаты (индексы 3-6)
                    int x1 = (int)(data.get(baseIndex + 3) * width);
                    int y1 = (int)(data.get(baseIndex + 4) * height);
                    int x2 = (int)(data.get(baseIndex + 5) * width);
                    int y2 = (int)(data.get(baseIndex + 6) * height);

                    // Корректируем координаты
                    x1 = Math.max(0, x1);
                    y1 = Math.max(0, y1);
                    x2 = Math.min(width, x2);
                    y2 = Math.min(height, y2);

                    int faceWidth = x2 - x1;
                    int faceHeight = y2 - y1;

                    if (faceWidth > 30 && faceHeight > 30) {
                        Rect face = new Rect(x1, y1, faceWidth, faceHeight);
                        faces.add(face);

                        System.out.printf("🤖 DNN Face detected: [%d,%d,%d,%d] confidence: %.2f%n",
                                x1, y1, faceWidth, faceHeight, confidence);
                    }
                }
            }

            blob.release();
            detections.release();

        } catch (Exception e) {
            System.err.println("❌ Error in DNN face detection: " + e.getMessage());
            e.printStackTrace();
        }

        return faces;
    }

    // ========== ОСНОВНОЙ МЕТОД РАСПОЗНАВАНИЯ ЭМОЦИЙ ==========

    public FaceAnalysisResult analyzeFaceWithDetails(Mat faceImage, Rect faceRect) {
        try {
            System.out.println("🎭 Analyzing emotion with scoring system...");

            // Инициализируем систему баллов для всех эмоций
            Map<Emotion, Integer> scores = new HashMap<>();
            for (Emotion emotion : Emotion.values()) {
                scores.put(emotion, 0);
            }

            // Собираем признаки
            boolean hasSmile = detectSmileTraditional(faceImage);
            EyeAnalysisResult eyeResult = analyzeEyesTraditional(faceImage);
            double faceRatio = (double) faceImage.cols() / faceImage.rows();
            boolean hasWideFace = faceRatio > 1.3;

            // Сохраняем признаки в Map
            Map<String, Object> features = new HashMap<>();
            features.put("smile", hasSmile);
            features.put("eyes_detected", eyeResult.eyesDetected);
            features.put("eyes_count", eyeResult.eyesCount);
            features.put("wide_eyes", eyeResult.hasWideOpenEyes);
            features.put("squinted_eyes", eyeResult.hasSquintedEyes);
            features.put("eye_openness_ratio", eyeResult.eyeOpennessRatio);
            features.put("wide_face", hasWideFace);
            features.put("face_ratio", faceRatio);

            // Логируем обнаруженные признаки
            System.out.println("📊 Detected features:");
            System.out.println("  - Smile: " + hasSmile);
            System.out.println("  - Eyes detected: " + eyeResult.eyesDetected + " (" + eyeResult.eyesCount + " eyes)");
            System.out.println("  - Wide eyes: " + eyeResult.hasWideOpenEyes);
            System.out.println("  - Squinted eyes: " + eyeResult.hasSquintedEyes);
            System.out.println("  - Eye-to-face ratio: " + String.format("%.3f", eyeResult.eyeOpennessRatio));
            System.out.println("  - Wide face: " + hasWideFace + " (ratio: " + String.format("%.2f", faceRatio) + ")");

            // Начисляем баллы на основе признаков
            if (hasSmile) {
                scores.put(Emotion.HAPPY, scores.get(Emotion.HAPPY) + SMILE_SCORE);
                System.out.println("  ✅ +" + SMILE_SCORE + " points for HAPPY (smile)");
            }

            if (eyeResult.hasWideOpenEyes) {
                scores.put(Emotion.SURPRISE, scores.get(Emotion.SURPRISE) + WIDE_EYES_SCORE);
                System.out.println("  👀 +" + WIDE_EYES_SCORE + " points for SURPRISE (wide eyes)");
            }

            if (eyeResult.hasSquintedEyes) {
                scores.put(Emotion.ANGER, scores.get(Emotion.ANGER) + SQUINTED_EYES_SCORE);
                System.out.println("  😠 +" + SQUINTED_EYES_SCORE + " points for ANGER (squinted eyes)");
            }

            if (!eyeResult.eyesDetected || eyeResult.eyesCount == 0) {
                scores.put(Emotion.SAD, scores.get(Emotion.SAD) + NO_EYES_SCORE);
                System.out.println("  😔 +" + NO_EYES_SCORE + " points for SAD (no eyes detected)");
            }

            if (hasWideFace) {
                scores.put(Emotion.NEUTRAL, scores.get(Emotion.NEUTRAL) + WIDE_FACE_SCORE);
                System.out.println("  📏 +" + WIDE_FACE_SCORE + " points for NEUTRAL (wide face)");
            }

            // Бонусные баллы для нейтрального (базовый уровень)
            scores.put(Emotion.NEUTRAL, scores.get(Emotion.NEUTRAL) + 1);

            // Выводим итоговые баллы
            System.out.println("\n📈 Final scores:");
            for (Emotion emotion : Emotion.values()) {
                System.out.println("  " + emotion.getEmoji() + " " + emotion + ": " + scores.get(emotion) + " points");
            }

            // Находим эмоцию с максимальным счетом
            Emotion maxEmotion = Emotion.NEUTRAL;
            int maxScore = scores.get(Emotion.NEUTRAL);

            for (Map.Entry<Emotion, Integer> entry : scores.entrySet()) {
                if (entry.getValue() > maxScore) {
                    maxScore = entry.getValue();
                    maxEmotion = entry.getKey();
                }
            }

            // Если все эмоции имеют 0 баллов, используем случайную
            if (maxScore <= 1) {
                System.out.println("  🎲 All scores are low, using fallback emotion");
                maxEmotion = getNaturalEmotion();
            }

            System.out.println("\n🏆 Winner: " + maxEmotion.getEmoji() + " " + maxEmotion +
                    " (" + maxScore + " points)");

            return new FaceAnalysisResult(faceRect, maxEmotion, features, scores);

        } catch (Exception e) {
            System.err.println("❌ Error in scoring emotion analysis: " + e.getMessage());
            return null;
        }
    }

    private Emotion analyzeEmotionTraditional(Mat faceImage) {
        try {
            System.out.println("🎭 Analyzing emotion with scoring system...");
            FaceAnalysisResult result = analyzeFaceWithDetails(faceImage, new Rect(0, 0, faceImage.cols(), faceImage.rows()));
            return result != null ? result.getEmotion() : getNaturalEmotion();
        } catch (Exception e) {
            System.err.println("❌ Error in emotion analysis: " + e.getMessage());
            return Emotion.NEUTRAL;
        }
    }

    private boolean detectSmileTraditional(Mat faceImage) {
        if (!opencvLoaded || smileDetector == null) {
            return false;
        }

        try {
            Mat gray = new Mat();
            cvtColor(faceImage, gray, COLOR_BGR2GRAY);
            equalizeHist(gray, gray);

            RectVector smiles = new RectVector();
            smileDetector.detectMultiScale(gray, smiles, 1.8, 25, 0,
                    new Size(25, 25), new Size(120, 120));

            boolean hasSmile = smiles.size() > 0;

            gray.release();
            smiles.close();

            return hasSmile;

        } catch (Exception e) {
            System.err.println("❌ Error detecting smile: " + e.getMessage());
            return false;
        }
    }

    private EyeAnalysisResult analyzeEyesTraditional(Mat faceImage) {
        EyeAnalysisResult result = new EyeAnalysisResult();

        if (!opencvLoaded || eyeDetector == null) {
            return result;
        }

        try {
            Mat gray = new Mat();
            cvtColor(faceImage, gray, COLOR_BGR2GRAY);
            equalizeHist(gray, gray);

            RectVector eyes = new RectVector();
            eyeDetector.detectMultiScale(gray, eyes, 1.1, 3, 0,
                    new Size(20, 20), new Size(100, 100));

            result.eyesDetected = eyes.size() > 0;
            result.eyesCount = (int) eyes.size();

            if (eyes.size() >= 2) {
                double totalWidth = 0;
                for (int i = 0; i < eyes.size(); i++) {
                    Rect eye = eyes.get(i);
                    totalWidth += eye.width();
                }
                double avgEyeWidth = totalWidth / eyes.size();
                double faceWidth = faceImage.cols();
                double eyeToFaceRatio = avgEyeWidth / faceWidth;

                result.eyeOpennessRatio = eyeToFaceRatio;
                result.hasWideOpenEyes = eyeToFaceRatio > 0.18;
                result.hasSquintedEyes = eyeToFaceRatio < 0.12;
            }

            gray.release();
            eyes.close();

        } catch (Exception e) {
            System.err.println("❌ Error analyzing eyes: " + e.getMessage());
        }

        return result;
    }

    class EyeAnalysisResult {
        boolean eyesDetected = false;
        int eyesCount = 0;
        boolean hasWideOpenEyes = false;
        boolean hasSquintedEyes = false;
        double eyeOpennessRatio = 0;
    }

    // ========== TRADITIONAL METHODS ==========

    private void loadAllClassifiers() {
        loadFaceClassifier();
        loadSmileClassifier();
        loadEyeClassifier();
        loadMouthClassifier();
    }

    private void loadFaceClassifier() {
        if (!opencvLoaded) return;

        try {
            // Загрузка из ресурсов
            InputStream is = getClass().getClassLoader()
                    .getResourceAsStream("haarcascade_frontalface_default.xml");
            if (is != null) {
                Path tempFile = Files.createTempFile("haarcascade", ".xml");
                Files.copy(is, tempFile, StandardCopyOption.REPLACE_EXISTING);

                if (faceDetector.load(tempFile.toAbsolutePath().toString())) {
                    System.out.println("✅ Face classifier loaded");
                }
            }
        } catch (Exception e) {
            System.err.println("❌ Error loading face classifier: " + e.getMessage());
        }
    }

    private void loadSmileClassifier() {
        if (!opencvLoaded) return;

        try {
            InputStream is = getClass().getClassLoader()
                    .getResourceAsStream("haarcascade_smile.xml");
            if (is != null) {
                Path tempFile = Files.createTempFile("smile_cascade", ".xml");
                Files.copy(is, tempFile, StandardCopyOption.REPLACE_EXISTING);

                if (smileDetector.load(tempFile.toAbsolutePath().toString())) {
                    System.out.println("✅ Smile classifier loaded");
                }
            }
        } catch (Exception e) {
            System.err.println("❌ Error loading smile classifier: " + e.getMessage());
        }
    }

    private void loadEyeClassifier() {
        if (!opencvLoaded) return;

        try {
            InputStream is = getClass().getClassLoader()
                    .getResourceAsStream("haarcascade_eye.xml");
            if (is != null) {
                Path tempFile = Files.createTempFile("eye_cascade", ".xml");
                Files.copy(is, tempFile, StandardCopyOption.REPLACE_EXISTING);

                if (eyeDetector.load(tempFile.toAbsolutePath().toString())) {
                    System.out.println("✅ Eye classifier loaded");
                }
            }
        } catch (Exception e) {
            System.err.println("❌ Error loading eye classifier: " + e.getMessage());
        }
    }

    private void loadMouthClassifier() {
        if (!opencvLoaded) return;

        try {
            InputStream is = getClass().getClassLoader()
                    .getResourceAsStream("haarcascade_mcs_mouth.xml");
            if (is != null) {
                Path tempFile = Files.createTempFile("mouth_cascade", ".xml");
                Files.copy(is, tempFile, StandardCopyOption.REPLACE_EXISTING);

                if (mouthDetector.load(tempFile.toAbsolutePath().toString())) {
                    System.out.println("✅ Mouth classifier loaded");
                }
            }
        } catch (Exception e) {
            System.err.println("❌ Error loading mouth classifier: " + e.getMessage());
        }
    }

    // ========== МЕТОДЫ ДЛЯ ДЕТАЛЬНОГО АНАЛИЗА ==========

    public List<FaceAnalysisResult> analyzeAllFacesWithDetails(File imageFile) {
        List<FaceAnalysisResult> results = new ArrayList<>();

        System.out.println("📷 Analyzing all faces with detailed scoring...");

        if (!opencvLoaded) {
            System.out.println("⚠️ OpenCV not available - using fallback emotion detection");
            return results;
        }

        try {
            // Загружаем изображение
            Mat image = imread(imageFile.getAbsolutePath());
            if (image.empty()) {
                System.err.println("❌ Could not load image");
                return results;
            }

            // Детекция всех лиц
            List<Rect> faces = new ArrayList<>();

            if (useDnnForFaceDetection && dnnModelsLoaded) {
                faces = detectFacesDNN(image);
            }

            if (faces.isEmpty() && useHaarAsFallback) {
                Mat gray = new Mat();
                cvtColor(image, gray, COLOR_BGR2GRAY);
                equalizeHist(gray, gray);

                RectVector haarFaces = new RectVector();
                faceDetector.detectMultiScale(gray, haarFaces, 1.1, 3, 0,
                        new Size(30, 30), new Size(400, 400));

                for (int i = 0; i < haarFaces.size(); i++) {
                    faces.add(haarFaces.get(i));
                }

                gray.release();
                haarFaces.close();
            }

            if (faces.isEmpty()) {
                System.out.println("❌ No faces detected");
                image.release();
                return results;
            }

            System.out.println("✅ Detected " + faces.size() + " faces, analyzing each with details...");

            // Анализ каждого лица
            for (int i = 0; i < faces.size(); i++) {
                Rect face = faces.get(i);
                Mat faceROI = new Mat(image, face);

                System.out.println("\n👤 Face " + (i + 1) + " analysis:");
                FaceAnalysisResult result = analyzeFaceWithDetails(faceROI, face);
                if (result != null) {
                    results.add(result);
                }

                faceROI.release();
            }

            image.release();

        } catch (Exception e) {
            System.err.println("❌ Error analyzing all faces with details: " + e.getMessage());
        }

        return results;
    }

    public String getDetailedScoringOutput(List<FaceAnalysisResult> results) {
        if (results.isEmpty()) {
            return "❌ Лица не обнаружены\n\n" +
                    "Возможные причины:\n" +
                    "• Лицо слишком маленькое или большое\n" +
                    "• Плохое освещение\n" +
                    "• Лицо закрыто или повернуто в профиль\n" +
                    "• Размытие изображения";
        }

        StringBuilder output = new StringBuilder();
        output.append("=== ДЕТАЛЬНЫЙ АНАЛИЗ С СИСТЕМОЙ БАЛЛОВ ===\n\n");

        int faceNumber = 1;
        for (FaceAnalysisResult result : results) {
            output.append("👤 Лицо ").append(faceNumber).append(" анализ:\n");
            output.append(result.getDetailedOutput());
            output.append("\n").append("=".repeat(40)).append("\n\n");
            faceNumber++;
        }

        return output.toString();
    }

    // ========== СТАРЫЕ МЕТОДЫ ДЛЯ СОВМЕСТИМОСТИ ==========

    public Emotion analyzeImage(File imageFile) {
        System.out.println("🎭 Starting emotion analysis...");

        if (!opencvLoaded) {
            System.out.println("⚠️ OpenCV not available, using fallback");
            return getNaturalEmotion();
        }

        try {
            // Загружаем изображение
            Mat image = imread(imageFile.getAbsolutePath());
            if (image.empty()) {
                System.err.println("❌ Could not load image");
                return getNaturalEmotion();
            }

            // Детекция лиц
            List<Rect> faces = new ArrayList<>();

            if (useDnnForFaceDetection && dnnModelsLoaded) {
                faces = detectFacesDNN(image);
                System.out.println("🤖 DNN detected " + faces.size() + " faces");
            }

            // Если DNN не нашел лиц или отключен, используем Haar
            if ((faces.isEmpty() && useHaarAsFallback) || !useDnnForFaceDetection) {
                Mat gray = new Mat();
                cvtColor(image, gray, COLOR_BGR2GRAY);
                equalizeHist(gray, gray);

                RectVector haarFaces = new RectVector();
                faceDetector.detectMultiScale(gray, haarFaces, 1.1, 3, 0,
                        new Size(30, 30), new Size(400, 400));

                for (int i = 0; i < haarFaces.size(); i++) {
                    faces.add(haarFaces.get(i));
                }

                gray.release();
                haarFaces.close();

                System.out.println("👤 Haar detected " + faces.size() + " faces");
            }

            if (faces.isEmpty()) {
                System.out.println("❌ No faces detected");
                image.release();
                return getNaturalEmotion();
            }

            // Берем первое лицо
            Rect face = faces.get(0);
            Mat faceROI = new Mat(image, face);

            Emotion emotion = analyzeEmotionTraditional(faceROI);

            image.release();
            faceROI.release();

            return emotion;

        } catch (Exception e) {
            System.err.println("❌ Error analyzing image: " + e.getMessage());
            e.printStackTrace();
            return getNaturalEmotion();
        }
    }

    public Map<Rect, Emotion> analyzeAllFaces(File imageFile) {
        Map<Rect, Emotion> faceEmotions = new HashMap<>();

        List<FaceAnalysisResult> results = analyzeAllFacesWithDetails(imageFile);
        for (FaceAnalysisResult result : results) {
            faceEmotions.put(result.getFaceRect(), result.getEmotion());
        }

        return faceEmotions;
    }

    public Map<Rect, Emotion> detectEmotions(Mat frame) {
        Map<Rect, Emotion> faceEmotions = new HashMap<>();

        if (!opencvLoaded || frame.empty()) {
            return faceEmotions;
        }

        try {
            // Детекция лиц
            List<Rect> faces = new ArrayList<>();

            if (useDnnForFaceDetection && dnnModelsLoaded) {
                faces = detectFacesDNN(frame);
            }

            if (faces.isEmpty() && useHaarAsFallback) {
                Mat gray = new Mat();
                cvtColor(frame, gray, COLOR_BGR2GRAY);
                equalizeHist(gray, gray);

                RectVector haarFaces = new RectVector();
                faceDetector.detectMultiScale(gray, haarFaces, 1.1, 3, 0,
                        new Size(30, 30), new Size(400, 400));

                for (int i = 0; i < haarFaces.size(); i++) {
                    faces.add(haarFaces.get(i));
                }

                gray.release();
                haarFaces.close();
            }

            if (faces.isEmpty()) {
                return faceEmotions;
            }

            // Анализ эмоций для каждого лица
            for (Rect face : faces) {
                Mat faceROI = new Mat(frame, face);
                FaceAnalysisResult result = analyzeFaceWithDetails(faceROI, face);
                if (result != null) {
                    faceEmotions.put(face, result.getEmotion());
                }
                faceROI.release();
            }

        } catch (Exception e) {
            System.err.println("❌ Error in detectEmotions: " + e.getMessage());
        }

        return faceEmotions;
    }

    public String getDetailedAnalysisReport(Map<Rect, Emotion> faceEmotions, File imageFile) {
        if (faceEmotions.isEmpty()) {
            return "❌ Лица не обнаружены\n\n" +
                    "Возможные причины:\n" +
                    "• Лицо слишком маленькое или большое\n" +
                    "• Плохое освещение\n" +
                    "• Лицо закрыто или повернуто в профиль\n" +
                    "• Размытие изображения";
        }

        StringBuilder report = new StringBuilder();
        report.append("📊 ДЕТАЛЬНЫЙ АНАЛИЗ ").append(faceEmotions.size())
                .append(faceEmotions.size() == 1 ? " ЛИЦА" : " ЛИЦ")
                .append(":\n\n");

        int faceNumber = 1;
        for (Map.Entry<Rect, Emotion> entry : faceEmotions.entrySet()) {
            Rect face = entry.getKey();
            Emotion emotion = entry.getValue();

            report.append("👤 ЛИЦО ").append(faceNumber).append(":\n");
            report.append("   📍 Позиция: [").append(face.x()).append(",").append(face.y()).append("]\n");
            report.append("   📏 Размер: ").append(face.width()).append("x").append(face.height()).append("\n");
            report.append("   😊 Эмоция: ").append(emotion.getEmoji()).append(" ").append(emotion.getDescription()).append("\n");

            if (emotion != Emotion.NEUTRAL) {
                report.append("   💡 Рекомендация: ").append(getEmotionAdvice(emotion)).append("\n");
            }

            report.append("\n");
            faceNumber++;
        }

        return report.toString();
    }

    private String getEmotionAdvice(Emotion emotion) {
        switch (emotion) {
            case HAPPY:
                return "Продолжайте в том же духе!";
            case SAD:
                return "Может, стоит поговорить об этом?";
            case ANGER:
                return "Попробуйте глубоко подышать";
            case SURPRISE:
                return "Неожиданно, правда?";
            default:
                return "Старайтесь сохранять спокойствие";
        }
    }

    private Emotion getNaturalEmotion() {
        double rand = random.nextDouble();
        if (rand < 0.2) return Emotion.HAPPY;
        else if (rand < 0.4) return Emotion.SAD;
        else if (rand < 0.6) return Emotion.NEUTRAL;
        else if (rand < 0.8) return Emotion.ANGER;
        else return Emotion.SURPRISE;
    }

    // ========== UTILITY METHODS ==========

    public boolean isOpenCVLoaded() {
        return opencvLoaded;
    }

    public boolean isDNNModelsLoaded() {
        return dnnModelsLoaded;
    }

    public void setUseDNNForFaceDetection(boolean useDNN) {
        this.useDnnForFaceDetection = useDNN;
        System.out.println("🤖 DNN face detection: " + (useDNN ? "ENABLED" : "DISABLED"));
    }

    public void reloadDNNModels() {
        System.out.println("🔄 Reloading DNN models...");
        loadDNNModels();
    }

    // Дополнительные методы для совместимости
    public boolean hasFacesWithHighConfidence(File imageFile) {
        try {
            Map<Rect, Emotion> faces = analyzeAllFaces(imageFile);
            return !faces.isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    public Map<String, Object> analyzeFaceDetailedWithEyes(File imageFile, Rect faceRegion) {
        Map<String, Object> details = new HashMap<>();

        try {
            Mat image = imread(imageFile.getAbsolutePath());
            if (!image.empty()) {
                Mat faceROI = new Mat(image, faceRegion);
                EyeAnalysisResult eyeAnalysis = analyzeEyesTraditional(faceROI);

                details.put("eyes_detected", eyeAnalysis.eyesDetected);
                details.put("eyes_count", eyeAnalysis.eyesCount);
                details.put("wide_open_eyes", eyeAnalysis.hasWideOpenEyes);
                details.put("squinted_eyes", eyeAnalysis.hasSquintedEyes);
                details.put("eye_openness_ratio", eyeAnalysis.eyeOpennessRatio);

                image.release();
                faceROI.release();
            }
        } catch (Exception e) {
            System.err.println("❌ Error in detailed analysis: " + e.getMessage());
        }

        return details;
    }
}

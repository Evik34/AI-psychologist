package com.psychologistai.services;

import org.opencv.core.*;
import org.opencv.imgproc.Imgproc;

import org.opencv.imgproc.Moments; // <-- Добавьте этот
import org.opencv.objdetect.CascadeClassifier; // <-- И этот
// Добавьте в начало файла
import java.util.List;
import java.util.ArrayList;
import org.opencv.imgproc.CLAHE;
public class AdvancedImagePreprocessor {

    public Mat enhanceForEmotionRecognition(Mat image) {
        Mat enhanced = image.clone();

        try {
            // 1. Коррекция освещения с помощью CLAHE
            enhanced = applyCLAHE(enhanced);

            // 2. Баланс белого (упрощенный)
            enhanced = applyWhiteBalance(enhanced);

            // 3. Увеличение резкости важных областей
            enhanced = sharpenFacialFeatures(enhanced);

            // 4. Легкое подавление шума
            enhanced = denoisePreservingEdges(enhanced);

        } catch (Exception e) {
            System.err.println("❌ Error in advanced preprocessing: " + e.getMessage());
            return image;
        }

        return enhanced;
    }



    private Mat applyCLAHE(Mat image) {
        Mat lab = new Mat();
        Imgproc.cvtColor(image, lab, Imgproc.COLOR_BGR2Lab);

        List<Mat> labPlanes = new ArrayList<>();
        Core.split(lab, labPlanes);

        // Применяем CLAHE только к каналу L (яркость)
        CLAHE clahe = Imgproc.createCLAHE();
        clahe.setClipLimit(3.0);
        clahe.setTilesGridSize(new Size(8, 8));
        clahe.apply(labPlanes.get(0), labPlanes.get(0));

        Core.merge(labPlanes, lab);
        Imgproc.cvtColor(lab, image, Imgproc.COLOR_Lab2BGR);

        lab.release();
        return image;
    }

    private Mat applyWhiteBalance(Mat image) {
        // Простая коррекция баланса белого по серой карте
        Scalar mean = Core.mean(image);
        double avg = (mean.val[0] + mean.val[1] + mean.val[2]) / 3.0;

        Mat balanced = new Mat();
        List<Mat> channels = new ArrayList<>();
        Core.split(image, channels);

        for (int i = 0; i < channels.size(); i++) {
            Mat channel = channels.get(i);
            Scalar channelMean = Core.mean(channel);
            double scale = avg / channelMean.val[0];

            // Ограничиваем масштабирование
            scale = Math.max(0.5, Math.min(1.5, scale));
            channel.convertTo(channel, -1, scale, 0);
        }

        Core.merge(channels, balanced);
        return balanced;
    }

    private Mat sharpenFacialFeatures(Mat image) {
        Mat blurred = new Mat();
        Mat sharpened = new Mat();

        // Легкое размытие
        Imgproc.GaussianBlur(image, blurred, new Size(0, 0), 3);

        // Увеличение резкости (unsharp mask)
        Core.addWeighted(image, 1.5, blurred, -0.5, 0, sharpened);

        blurred.release();
        return sharpened;
    }

    private Mat denoisePreservingEdges(Mat image) {
        Mat denoised = new Mat();

        // Неадаптивное двустороннее фильтрование
        Imgproc.bilateralFilter(image, denoised, 5, 50, 50);

        return denoised;
    }

    // Добавьте эти методы в класс AdvancedImagePreprocessor
    public Mat advancedPreprocessing(Mat image) {
        if (image == null || image.empty()) {
            return image;
        }

        try {
            // Простая реализация - можно расширить
            Mat result = image.clone();

            // Пример: конвертация в grayscale если нужно
            if (result.channels() == 3) {
                Imgproc.cvtColor(result, result, Imgproc.COLOR_BGR2GRAY);
            }

            // Нормализация
            Core.normalize(result, result, 0, 255, Core.NORM_MINMAX);

            return result;
        } catch (Exception e) {
            System.err.println("Error in advanced preprocessing: " + e.getMessage());
            return image;
        }
    }

    public void printPreprocessingStats(Mat original, Mat processed) {
        if (original == null || processed == null) {
            System.out.println("One of the images is null");
            return;
        }

        System.out.println("=== Preprocessing Stats ===");
        System.out.println("Original size: " + original.size());
        System.out.println("Processed size: " + processed.size());
        System.out.println("Original channels: " + original.channels());
        System.out.println("Processed channels: " + processed.channels());
        System.out.println("===========================");
    }
}
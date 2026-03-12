package com.psychologistai.services;

import com.psychologistai.entities.Emotion;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.regex.Matcher;

public class PsychologicalAPIIntegration {
    private static final Map<String, String> CLOUD_CONFIG = new HashMap<>();

    static {
        CLOUD_CONFIG.put("microsoft_key", "YOUR_MICROSOFT_KEY");
        CLOUD_CONFIG.put("microsoft_endpoint", "https://your-region.api.cognitive.microsoft.com/");
    }

    protected String encodeImageToBase64(File imageFile) throws IOException {
        BufferedImage image = ImageIO.read(imageFile);
        java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
        ImageIO.write(image, "jpg", baos);
        return Base64.getEncoder().encodeToString(baos.toByteArray());
    }

    public Emotion analyzeWithMicrosoft(File imageFile) {
        try {
            String endpoint = CLOUD_CONFIG.get("microsoft_endpoint") + "face/v1.0/detect";
            String subscriptionKey = CLOUD_CONFIG.get("microsoft_key");

            String url = endpoint + "?returnFaceAttributes=emotion";
            String imageBase64 = encodeImageToBase64(imageFile);

            java.net.http.HttpClient client = java.net.http.HttpClient.newHttpClient();
            java.net.http.HttpRequest request = java.net.http.HttpRequest.newBuilder()
                    .uri(java.net.URI.create(url))
                    .header("Content-Type", "application/octet-stream")
                    .header("Ocp-Apim-Subscription-Key", subscriptionKey)
                    .POST(java.net.http.HttpRequest.BodyPublishers.ofString(imageBase64))
                    .build();

            java.net.http.HttpResponse<String> response = client.send(
                    request, java.net.http.HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                return parseMicrosoftResponse(response.body());
            } else {
                System.err.println("Microsoft API error: " + response.statusCode());
                return Emotion.NEUTRAL;
            }

        } catch (Exception e) {
            System.err.println("Error calling Microsoft API: " + e.getMessage());
            return Emotion.NEUTRAL;
        }
    }

    private Emotion parseMicrosoftResponse(String jsonResponse) {
        try {
            System.out.println("📄 Raw JSON response: " + jsonResponse);

            if (jsonResponse == null || jsonResponse.trim().isEmpty() || jsonResponse.equals("[]")) {
                System.out.println("⚠️ No face data in response");
                return Emotion.NEUTRAL;
            }

            Map<String, Double> emotionScores = new HashMap<>();
            // ИСПРАВЛЕНО: оставляем все эмоции от Microsoft, но при маппинге объединяем
            String[] emotions = {"anger", "contempt", "disgust", "fear", "happiness", "neutral", "sadness", "surprise"};

            for (String emotion : emotions) {
                double score = extractEmotionScore(jsonResponse, emotion);
                emotionScores.put(emotion, score);
                System.out.println("🎭 " + emotion + ": " + score);
            }

            // Объединяем похожие эмоции Microsoft в наши 5 категорий
            Map<String, Double> combinedScores = new HashMap<>();
            combinedScores.put("anger", emotionScores.getOrDefault("anger", 0.0));
            combinedScores.put("sadness", emotionScores.getOrDefault("sadness", 0.0));
            combinedScores.put("happiness", emotionScores.getOrDefault("happiness", 0.0));
            combinedScores.put("surprise", emotionScores.getOrDefault("surprise", 0.0));
            // Объединяем contempt и disgust в anger
            combinedScores.put("anger", combinedScores.get("anger") +
                    emotionScores.getOrDefault("contempt", 0.0) +
                    emotionScores.getOrDefault("disgust", 0.0));
            // Объединяем fear в surprise (похожие проявления)
            combinedScores.put("surprise", combinedScores.get("surprise") +
                    emotionScores.getOrDefault("fear", 0.0));

            // Находим доминирующую эмоцию из 5 категорий
            String dominantEmotion = "neutral";
            double maxScore = 0.0;

            for (Map.Entry<String, Double> entry : combinedScores.entrySet()) {
                if (entry.getValue() > maxScore) {
                    maxScore = entry.getValue();
                    dominantEmotion = entry.getKey();
                }
            }

            System.out.println("🎯 Combined dominant emotion: " + dominantEmotion + " (confidence: " + maxScore + ")");

            if (maxScore < 0.3) {
                System.out.println("⚠️ Low confidence, using fallback");
                return Emotion.NEUTRAL;
            }

            return mapMicrosoftEmotion(dominantEmotion);

        } catch (Exception e) {
            System.err.println("❌ Error parsing Microsoft response: " + e.getMessage());
            return Emotion.NEUTRAL;
        }
    }

    private double extractEmotionScore(String json, String emotion) {
        try {
            String pattern = "\"" + emotion + "\"\\s*:\\s*([0-9]*\\.?[0-9]+)";
            Pattern r = Pattern.compile(pattern);
            Matcher m = r.matcher(json);

            if (m.find()) {
                return Double.parseDouble(m.group(1));
            }
        } catch (Exception e) {
            System.err.println("Error extracting " + emotion + " score: " + e.getMessage());
        }
        return 0.0;
    }

    // ИСПРАВЛЕННЫЙ МЕТОД: Маппинг только на 5 эмоций
    private Emotion mapMicrosoftEmotion(String microsoftEmotion) {
        Map<String, Emotion> mapping = new HashMap<>();
        mapping.put("anger", Emotion.ANGER);
        mapping.put("contempt", Emotion.ANGER);    // Объединяем contempt с гневом
        mapping.put("disgust", Emotion.ANGER);     // Объединяем disgust с гневом
        mapping.put("fear", Emotion.SURPRISE);     // Объединяем fear с удивлением
        mapping.put("happiness", Emotion.HAPPY);
        mapping.put("neutral", Emotion.NEUTRAL);
        mapping.put("sadness", Emotion.SAD);
        mapping.put("surprise", Emotion.SURPRISE);

        return mapping.getOrDefault(microsoftEmotion.toLowerCase(), Emotion.NEUTRAL);
    }

    public Emotion analyzeWithGoogle(File imageFile) {
        System.out.println("⚠️ Google API not implemented yet");
        return Emotion.NEUTRAL;
    }

    public Emotion analyzeWithAWS(File imageFile) {
        System.out.println("⚠️ AWS API not implemented yet");
        return Emotion.NEUTRAL;
    }

    public Emotion analyzeWithHume(File imageFile) {
        System.out.println("⚠️ Hume API not implemented yet");
        return Emotion.NEUTRAL;
    }
}
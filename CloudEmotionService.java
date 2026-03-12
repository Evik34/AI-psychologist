package com.psychologistai.services;

import com.psychologistai.entities.Emotion;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class CloudEmotionService {
    private PsychologicalAPIIntegration apiIntegration;
    private String preferredProvider = "microsoft";

    public CloudEmotionService() {
        this.apiIntegration = new PsychologicalAPIIntegration();
    }

    public Emotion analyzeWithCloud(File imageFile) {
        System.out.println("☁️ Using cloud API: " + preferredProvider);

        try {
            switch (preferredProvider.toLowerCase()) {
                case "microsoft":
                    return apiIntegration.analyzeWithMicrosoft(imageFile);
                case "google":
                    return apiIntegration.analyzeWithGoogle(imageFile);
                case "aws":
                    return apiIntegration.analyzeWithAWS(imageFile);
                case "hume":
                    return apiIntegration.analyzeWithHume(imageFile);
                default:
                    return Emotion.HAPPY;
            }
        } catch (Exception e) {
            System.err.println("❌ Cloud API error: " + e.getMessage());
            return Emotion.HAPPY;
        }
    }

    public void setPreferredProvider(String provider) {
        this.preferredProvider = provider;
        System.out.println("🔧 Cloud provider set to: " + provider);
    }

    // Метод для тестирования всех провайдеров
    public Map<String, Emotion> analyzeWithAllProviders(File imageFile) {
        Map<String, Emotion> results = new HashMap<>();

        // Пока тестируем только Microsoft
        String[] providers = {"microsoft"};
        for (String provider : providers) {
            try {
                setPreferredProvider(provider);
                Emotion emotion = analyzeWithCloud(imageFile);
                results.put(provider, emotion);
                System.out.println("✅ " + provider + ": " + emotion);
            } catch (Exception e) {
                System.err.println("❌ Error with " + provider + ": " + e.getMessage());
                results.put(provider, Emotion.HAPPY);
            }
        }

        return results;
    }
}
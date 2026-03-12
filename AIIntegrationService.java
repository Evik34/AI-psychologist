package com.psychologistai.services;

import com.psychologistai.entities.Emotion;
import java.io.File;

public class AIIntegrationService {
    private final EmotionRecognitionService localService;

    public AIIntegrationService() {
        this.localService = new EmotionRecognitionService();
    }

    public Emotion analyzeImageWithAI(File imageFile) {
        System.out.println("🤖 Starting image analysis...");
        Emotion emotion = localService.analyzeImage(imageFile);

        if (emotion != null) {
            System.out.println("✅ Emotion result: " + emotion);
            return emotion;
        }

        return Emotion.NEUTRAL;
    }
}
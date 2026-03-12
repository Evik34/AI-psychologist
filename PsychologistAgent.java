package com.psychologistai.services;

import com.psychologistai.entities.Emotion;

public interface PsychologistAgent {
    String generateResponse(String userMessage, Emotion userEmotion);
    Emotion analyzeUserEmotion(String text);
    void resetConversation();
}
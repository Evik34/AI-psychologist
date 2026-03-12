package com.psychologistai.entities;

import java.util.UUID;
import java.util.List;
import java.util.ArrayList;
import java.time.LocalDateTime;

public class ChatSession {
    private UUID sessionId;
    private User user;
    private String id;
    private List<Message> messages;
    private Emotion detectedEmotion;
    private LocalDateTime startTime;
    private LocalDateTime endTime;

    public ChatSession(User user) {
        this.sessionId = UUID.randomUUID();
        this.user = user;
        this.id = UUID.randomUUID().toString();
        this.messages = new ArrayList<>();
        this.startTime = LocalDateTime.now();
        this.detectedEmotion = Emotion.NEUTRAL;
    }

    public void addMessage(Message message) {
        messages.add(message);

        if (message.getType() == Message.MessageType.USER_TEXT) {
            Emotion textEmotion = analyzeTextEmotion(message.getText());
            if (textEmotion != Emotion.NEUTRAL) {
                this.detectedEmotion = textEmotion;
                System.out.println("📝 Обновлена эмоция в сессии: " + textEmotion);
            }
        }
    }

    // ИСПРАВЛЕННЫЙ МЕТОД: Анализ текста на эмоции (только 5 эмоций)
    private Emotion analyzeTextEmotion(String text) {
        if (text == null) return Emotion.NEUTRAL;

        String lowerText = text.toLowerCase();

        // ГРУСТЬ (SAD)
        if (lowerText.contains("плохо") || lowerText.contains("грустно") ||
                lowerText.contains("печаль") || lowerText.contains("несчаст") ||
                lowerText.contains("тоск") || lowerText.contains("плач") ||
                lowerText.contains("унын") || lowerText.contains("депрес") ||
                lowerText.contains("обид") || lowerText.contains("слез") ||
                lowerText.contains("жал") || lowerText.contains("больно")) {
            return Emotion.SAD;
        }
        // ГНЕВ (ANGER)
        else if (lowerText.contains("злюсь") || lowerText.contains("злой") ||
                lowerText.contains("сердит") || lowerText.contains("разоз") ||
                lowerText.contains("злость") || lowerText.contains("ярост") ||
                lowerText.contains("гнев") || lowerText.contains("бешен") ||
                lowerText.contains("раздраж") || lowerText.contains("ненавиж") ||
                lowerText.contains("взбеш") || lowerText.contains("бесит")) {
            return Emotion.ANGER;
        }
        // СЧАСТЬЕ (HAPPY)
        else if (lowerText.contains("рад") || lowerText.contains("счастлив") ||
                lowerText.contains("хорошо") || lowerText.contains("ура") ||
                lowerText.contains("весел") || lowerText.contains("радост") ||
                lowerText.contains("прекрас") || lowerText.contains("отличн") ||
                lowerText.contains("люблю") || lowerText.contains("восторг") ||
                lowerText.contains("удач") || lowerText.contains("победа")) {
            return Emotion.HAPPY;
        }
        // УДИВЛЕНИЕ (SURPRISE)
        else if (lowerText.contains("удив") || lowerText.contains("неожидан") ||
                lowerText.contains("ого") || lowerText.contains("вау") ||
                lowerText.contains("вот эт") || lowerText.contains("ничего себе") ||
                lowerText.contains("потрясен") || lowerText.contains("изум") ||
                lowerText.contains("невероят") || lowerText.contains("шок")) {
            return Emotion.SURPRISE;
        }
        // НЕЙТРАЛЬНОЕ (NEUTRAL) и негативные эмоции без сильной окраски
        else if (lowerText.contains("нормально") || lowerText.contains("обычно") ||
                lowerText.contains("так себе") || lowerText.contains("ничего") ||
                lowerText.contains("спокойно") || lowerText.contains("устал") ||
                lowerText.contains("устало") || lowerText.contains("устала")) {
            return Emotion.NEUTRAL;
        }

        return Emotion.NEUTRAL;
    }

    // УДАЛЕН МЕТОД updateEmotionFromMessage() так как он дублирует логику addMessage()

    public void endSession() {
        this.endTime = LocalDateTime.now();
    }

    // Геттеры и сеттеры
    public UUID getSessionId() { return sessionId; }
    public User getUser() { return user; }
    public String getId() {
        return id;
    }
    public List<Message> getMessages() { return new ArrayList<>(messages); }
    public Emotion getDetectedEmotion() { return detectedEmotion; }
    public void setDetectedEmotion(Emotion emotion) { this.detectedEmotion = emotion; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }

    public List<Message> getRecentMessages(int count) {
        int fromIndex = Math.max(0, messages.size() - count);
        return new ArrayList<>(messages.subList(fromIndex, messages.size()));
    }

    public Message getLastUserMessage() {
        for (int i = messages.size() - 1; i >= 0; i--) {
            Message message = messages.get(i);
            if (message.getType() == Message.MessageType.USER_TEXT) {
                return message;
            }
        }
        return null;
    }
}
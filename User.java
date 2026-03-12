package com.psychologistai.entities;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class User {
    private UUID userId;
    private String name;
    private List<ChatSession> sessions;
    private Emotion predominantEmotion; // ДОБАВЛЕНО: преобладающая эмоция пользователя

    public User(String name) {
        this.userId = UUID.randomUUID();
        this.name = name;
        this.sessions = new ArrayList<>();
        this.predominantEmotion = Emotion.NEUTRAL;
    }

    public void addSession(ChatSession session) {
        sessions.add(session);
        updatePredominantEmotion();
    }

    // НОВЫЙ МЕТОД: Обновление преобладающей эмоции
    private void updatePredominantEmotion() {
        if (sessions.isEmpty()) return;

        // Берем эмоцию из последней сессии
        ChatSession lastSession = sessions.get(sessions.size() - 1);
        this.predominantEmotion = lastSession.getDetectedEmotion();
    }

    // НОВЫЙ МЕТОД: Получить текущую активную сессию
    public ChatSession getCurrentSession() {
        if (sessions.isEmpty()) return null;
        return sessions.get(sessions.size() - 1);
    }

    // Геттеры
    public UUID getUserId() { return userId; }
    public String getName() { return name; }
    public List<ChatSession> getSessions() { return new ArrayList<>(sessions); }
    public Emotion getPredominantEmotion() { return predominantEmotion; }
    public void setPredominantEmotion(Emotion emotion) { this.predominantEmotion = emotion; }
}
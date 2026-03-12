package com.psychologistai.entities;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Message {
    public enum MessageType {
        USER_TEXT,
        AI_RESPONSE,
        IMAGE_ANALYSIS,
        SYSTEM
    }

    private String sender;
    private String text;
    private LocalDateTime timestamp;
    private MessageType type;
    private Emotion detectedEmotion; // ДОБАВЛЕНО: эмоция в сообщении

    public Message(String sender, String text, MessageType type) {
        this.sender = sender;
        this.text = text;
        this.type = type;
        this.timestamp = LocalDateTime.now();
        this.detectedEmotion = Emotion.NEUTRAL;
    }

    // НОВЫЙ КОНСТРУКТОР: с эмоцией
    public Message(String sender, String text, MessageType type, Emotion emotion) {
        this.sender = sender;
        this.text = text;
        this.type = type;
        this.timestamp = LocalDateTime.now();
        this.detectedEmotion = emotion;
    }

    public String getFormattedTimestamp() {
        return timestamp.format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    // Геттеры
    public String getSender() { return sender; }
    public String getText() { return text; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public MessageType getType() { return type; }
    public Emotion getDetectedEmotion() { return detectedEmotion; }
    public void setDetectedEmotion(Emotion emotion) { this.detectedEmotion = emotion; }
}
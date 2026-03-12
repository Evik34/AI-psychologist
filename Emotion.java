package com.psychologistai.entities;

public enum Emotion {
    HAPPY("Радость", "😊", "#4CAF50", "позитивное"),
    SAD("Грусть", "😢", "#2196F3", "негативное"),
    ANGER("Гнев", "😠", "#FF5722", "негативное"),
    SURPRISE("Удивление", "😲", "#FF9800", "нейтральное"),
    NEUTRAL("Нейтрально", "😐", "#9E9E9E", "нейтральное");

    private final String description;
    private final String emoji;
    private final String color;
    private final String category; // ДОБАВЛЕНО: категория эмоции

    Emotion(String description, String emoji, String color, String category) {
        this.description = description;
        this.emoji = emoji;
        this.color = color;
        this.category = category;
    }

    public String getDescription() { return description; }
    public String getEmoji() { return emoji; }
    public String getColor() { return color; }
    public String getCategory() { return category; } // НОВЫЙ геттер

    // НОВЫЙ МЕТОД: Проверка негативной эмоции
    public boolean isNegative() {
        return "негативное".equals(category);
    }

    // НОВЫЙ МЕТОД: Проверка позитивной эмоции
    public boolean isPositive() {
        return "позитивное".equals(category);
    }
}
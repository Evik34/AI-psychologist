package com.psychologistai.services;

import com.psychologistai.entities.Emotion;
import com.psychologistai.entities.ChatSession;

public class IntelligentPsychologist {
    private YandexGPTService yandexGPT;
    private boolean useAIService;

    public IntelligentPsychologist() {
        this.yandexGPT = new YandexGPTService();
        this.useAIService = true;
    }

    public String generateResponse(Emotion currentEmotion, String userMessage, ChatSession session) {
        if (useAIService && isMeaningfulMessage(userMessage)) {
            try {
                return yandexGPT.generatePsychologicalResponse(userMessage, currentEmotion, session);
            } catch (Exception e) {
                System.err.println("AI service failed, using fallback: " + e.getMessage());
                return getSmartFallbackResponse(currentEmotion, userMessage);
            }
        } else {
            return getSmartFallbackResponse(currentEmotion, userMessage);
        }
    }

    private boolean isMeaningfulMessage(String message) {
        if (message == null || message.trim().isEmpty()) return false;
        String lower = message.toLowerCase();
        return !lower.matches("^(привет|здравствуй|hello|hi|пока|до свидания).*");
    }

    private String getSmartFallbackResponse(Emotion emotion, String userMessage) {
        String lowerMessage = userMessage.toLowerCase();

        // Умные ответы на распространенные фразы
        if (lowerMessage.matches(".*(привет|здравствуй|hello|hi).*")) {
            switch (emotion) {
                case HAPPY: return "Привет! 😊 Рад видеть вас в хорошем настроении!";
                case SAD: return "Здравствуйте... 😔 Чувствую, вам непросто. Как ваши дела?";
                case ANGER: return "Привет. 🔥 Заметил некоторое напряжение. Что случилось?";
                case SURPRISE: return "Привет! 😮 Вижу удивление в ваших глазах! Что произошло?";
                default: return "Привет! 👋 Как вы сегодня себя чувствуете?";
            }
        }

        if (lowerMessage.matches(".*(спасибо|благодарю).*")) {
            return "Всегда рад помочь! 💫 Если будут еще вопросы - обращайтесь.";
        }

        if (lowerMessage.matches(".*(как дела|как ты).*")) {
            return "Спасибо, что интересуетесь! 🤖 Я здесь, чтобы помочь вам. А как вы себя чувствуете?";
        }

        if (lowerMessage.matches(".*(помоги|помощь|совет).*")) {
            return "Конечно, помогу! 💡 Расскажите подробнее, что вас беспокоит?";
        }

        // Общие ответы по эмоциям (только 5 эмоций)
        switch (emotion) {
            case SAD:
                return "Понимаю вашу грусть... 🫂 Хотите рассказать, что именно огорчает? Иногда проговаривание помогает.";
            case HAPPY:
                return "Прекрасно! 🌟 Расскажите, что приносит вам радость? Давайте закрепим это позитивное состояние!";
            case ANGER:
                return "Чувствую ваше напряжение. 💢 Давайте разберемся, что вызвало такие эмоции? Иногда помогает техника глубокого дыхания.";
            case SURPRISE:
                return "Вижу удивление! 😮 Что случилось такого неожиданного? Хотите поделиться?";
            case NEUTRAL:
                return "Вы выглядите спокойным. 🧘‍♂️ О чем вы думаете в данный момент?";
            default:
                return "Интересно... 💭 Расскажите подробнее? Хочу понять вас лучше.";
        }
    }

    public String analyzeCombined(Emotion photoEmotion, String textMessage, ChatSession session) {
        Emotion textEmotion = analyzeTextEmotion(textMessage);
        Emotion finalEmotion = resolveEmotionConflict(photoEmotion, textEmotion);

        String analysis = "📊 **Анализ ситуации:** ";

        if (photoEmotion != textEmotion && textEmotion != Emotion.NEUTRAL) {
            analysis += "На фото вижу " + photoEmotion.getDescription().toLowerCase() +
                    ", но в тексте чувствуется " + textEmotion.getDescription().toLowerCase() +
                    ". ";
        } else {
            analysis += "Эмоции согласованы - " + finalEmotion.getDescription().toLowerCase() + ". ";
        }

        String aiResponse = generateResponse(finalEmotion, textMessage, session);

        return analysis + "\n\n" + aiResponse;
    }

    private Emotion analyzeTextEmotion(String text) {
        if (text == null) return Emotion.NEUTRAL;

        String lowerText = text.toLowerCase();

        // ГРУСТЬ
        if (lowerText.matches(".*(плохо|груст|печал|тоск|несчаст|плач|обид|депрес|унын|жал|больно).*")) {
            return Emotion.SAD;
        }
        // СЧАСТЬЕ
        if (lowerText.matches(".*(рад|счастл|хорош|ура|весел|радост|отличн|прекрасн|люблю|восторг|удач|победа).*")) {
            return Emotion.HAPPY;
        }
        // ГНЕВ
        if (lowerText.matches(".*(зл|сердит|разоз|ярост|бесит|раздража|гнев|бешен|ненавиж|взбеш).*")) {
            return Emotion.ANGER;
        }
        // УДИВЛЕНИЕ
        if (lowerText.matches(".*(удив|неожидан|ого|вау|вот эт|ничего себе|потрясен|изум|невероят|шок).*")) {
            return Emotion.SURPRISE;
        }
        // НЕЙТРАЛЬНОЕ (и усталость)
        if (lowerText.matches(".*(нормально|обычно|так себе|ничего|спокойно|устал|устало|устала).*")) {
            return Emotion.NEUTRAL;
        }

        return Emotion.NEUTRAL;
    }

    private Emotion resolveEmotionConflict(Emotion photo, Emotion text) {
        return text != Emotion.NEUTRAL ? text : photo;
    }

    public void setUseAIService(boolean useAIService) {
        this.useAIService = useAIService;
    }
}
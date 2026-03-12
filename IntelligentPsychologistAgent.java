package com.psychologistai.services;

import com.psychologistai.entities.Emotion;
import com.psychologistai.utils.KnowledgeBase;
import java.util.*;

public class IntelligentPsychologistAgent implements PsychologistAgent {
    private int conversationStage;
    private Emotion currentEmotion;
    private String userContext;
    private Map<String, Integer> keywordWeights;

    public IntelligentPsychologistAgent() {
        this.conversationStage = 0;
        this.userContext = "";
        initializeKeywordWeights();
    }

    private void initializeKeywordWeights() {
        keywordWeights = new HashMap<>();
        keywordWeights.put("работа", 3);
        keywordWeights.put("начальник", 2);
        keywordWeights.put("коллеги", 2);
        keywordWeights.put("семья", 3);
        keywordWeights.put("друзья", 2);
        keywordWeights.put("отношения", 3);
        keywordWeights.put("здоровье", 4);
        keywordWeights.put("стресс", 3);
        keywordWeights.put("тревог", 3);
        keywordWeights.put("беспокоит", 2);
        keywordWeights.put("проблем", 2);
        keywordWeights.put("злость", 3);
        keywordWeights.put("злой", 2);
        keywordWeights.put("сердит", 2);
        keywordWeights.put("раздраж", 2);
        keywordWeights.put("удивл", 2);
        keywordWeights.put("неожидан", 2);
        keywordWeights.put("внезап", 2);
        keywordWeights.put("невероят", 2);
        keywordWeights.put("груст", 3);     // ДОБАВЛЕНО для грусти
        keywordWeights.put("печал", 3);     // ДОБАВЛЕНО для грусти
        keywordWeights.put("рад", 3);       // ДОБАВЛЕНО для радости
        keywordWeights.put("счастлив", 3);  // ДОБАВЛЕНО для радости
        keywordWeights.put("весел", 2);     // ДОБАВЛЕНО для радости
        keywordWeights.put("устал", 2);     // ДОБАВЛЕНО для усталости
        keywordWeights.put("устало", 2);    // ДОБАВЛЕНО для усталости
        keywordWeights.put("устала", 2);    // ДОБАВЛЕНО для усталости
        keywordWeights.put("нормально", 1); // ДОБАВЛЕНО для нейтрального
        keywordWeights.put("обычно", 1);    // ДОБАВЛЕНО для нейтрального
    }

    @Override
    public String generateResponse(String userMessage, Emotion userEmotion) {
        this.currentEmotion = userEmotion;
        this.userContext = userMessage.toLowerCase();

        String response;
        switch (conversationStage) {
            case 0:
                response = getGreeting(userEmotion);
                break;
            case 1:
                response = getExplorationQuestion(userEmotion);
                break;
            case 2:
                response = getDeepQuestion();
                break;
            case 3:
                response = getAdvice();
                break;
            default:
                response = getConclusion();
        }

        conversationStage++;
        return response;
    }

    @Override
    public Emotion analyzeUserEmotion(String text) {
        String lowerText = text.toLowerCase();

        // ГРУСТЬ (SAD)
        if (lowerText.contains("груст") || lowerText.contains("печал") || lowerText.contains("плохо") ||
                lowerText.contains("тоск") || lowerText.contains("несчаст") || lowerText.contains("плач") ||
                lowerText.contains("обид") || lowerText.contains("жал")) {
            return Emotion.SAD;
        }
        // ГНЕВ (ANGER)
        else if (lowerText.contains("злость") || lowerText.contains("злой") || lowerText.contains("сердит") ||
                lowerText.contains("раздраж") || lowerText.contains("гнев") || lowerText.contains("бесит") ||
                lowerText.contains("ненавиж") || lowerText.contains("взбеш")) {
            return Emotion.ANGER;
        }
        // СЧАСТЬЕ (HAPPY)
        else if (lowerText.contains("рад") || lowerText.contains("счастлив") || lowerText.contains("хорошо") ||
                lowerText.contains("весел") || lowerText.contains("радост") || lowerText.contains("ура") ||
                lowerText.contains("прекрас") || lowerText.contains("отличн") || lowerText.contains("люблю")) {
            return Emotion.HAPPY;
        }
        // УДИВЛЕНИЕ (SURPRISE)
        else if (lowerText.contains("удивл") || lowerText.contains("неожидан") || lowerText.contains("внезап") ||
                lowerText.contains("невероят") || lowerText.contains("ого") || lowerText.contains("вау") ||
                lowerText.contains("шок") || lowerText.contains("потрясен")) {
            return Emotion.SURPRISE;
        }
        // НЕЙТРАЛЬНОЕ (NEUTRAL)
        else if (lowerText.contains("нормально") || lowerText.contains("обычно") || lowerText.contains("так себе") ||
                lowerText.contains("ничего") || lowerText.contains("спокойно") || lowerText.contains("устал") ||
                lowerText.contains("устало") || lowerText.contains("устала")) {
            return Emotion.NEUTRAL;
        }
        else {
            // Если не нашли явных признаков, возвращаем нейтральную эмоцию
            return Emotion.NEUTRAL;
        }
    }

    private String getGreeting(Emotion emotion) {
        return String.format("%s Привет! Я вижу, вы выглядите %s. Расскажите, что у вас произошло сегодня?",
                emotion.getEmoji(), emotion.getDescription().toLowerCase());
    }

    private String getExplorationQuestion(Emotion emotion) {
        // Используем KnowledgeBase для вопросов
        Map<Emotion, List<String>> questions = KnowledgeBase.getEmotionQuestions();
        List<String> emotionQuestions = questions.get(emotion);

        if (emotionQuestions != null && !emotionQuestions.isEmpty()) {
            return emotionQuestions.get(new Random().nextInt(emotionQuestions.size()));
        }

        // Запасные вопросы по умолчанию (только 5 эмоций)
        switch (emotion) {
            case SAD:
                return "Понимаю, что вам грустно. Хотите рассказать, что именно вызвало эти чувства?";
            case ANGER:
                return "Я вижу напряжение. Что именно вызывает у вас злость или раздражение?";
            case HAPPY:
                return "Рад видеть вас в хорошем настроении! Что принесло вам радость сегодня?";
            case SURPRISE:
                return "Вижу удивление! Что случилось такого неожиданного?";
            case NEUTRAL:
                return "Вы выглядите спокойным. О чем вы думаете в данный момент?";
            default:
                return "Расскажите об этом подробнее?";
        }
    }

    private String getDeepQuestion() {
        String dominantTopic = findDominantTopic();

        switch (dominantTopic) {
            case "работа":
                return "Похоже, это связано с работой. Что именно вызывает у вас трудности или беспокойство?";
            case "семья":
                return "Я понимаю, что это затрагивает семейные отношения. Хотите рассказать об этом подробнее?";
            case "здоровье":
                return "Это связано с вашим самочувствием? Как это влияет на вашу повседневную жизнь?";
            case "отношения":
                return "Речь идет о взаимоотношениях с близкими? Что именно вас беспокоит?";
            case "злость":
                return "Похоже, что-то вызывает у вас сильное раздражение. Хотите рассказать, что именно выводит вас из себя?";
            case "груст":
            case "печал":
                return "Похоже, вас что-то сильно огорчает. Хотите поделиться, что именно задевает ваши чувства?";
            case "рад":
            case "счастлив":
                return "Похоже, вас что-то очень радует! Хотите рассказать, что именно приносит вам такое удовольствие?";
            case "удивл":
            case "неожидан":
                return "Похоже, произошло что-то неожиданное! Хотите рассказать об этой ситуации подробнее?";
            case "устал":
                return "Похоже, вы чувствуете усталость. Как давно вы испытываете такое состояние?";
            default:
                return "Понятно. Что вы чувствуете в этой ситуации? Как это на вас влияет?";
        }
    }

    private String getAdvice() {
        String dominantTopic = findDominantTopic();

        // Базовые советы по темам
        switch (dominantTopic) {
            case "работа":
                return "Попробуйте разбить большие задачи на маленькие шаги. Делайте регулярные перерывы и не забывайте про work-life balance.";
            case "семья":
                return "Открытое общение часто помогает решить семейные вопросы. Попробуйте выражать свои чувства спокойно и ясно.";
            case "здоровье":
                return "Регулярные прогулки, здоровый сон и сбалансированное питание могут значительно улучшить самочувствие.";
            case "отношения":
                return "Взаимопонимание строится на эмпатии. Попробуйте поставить себя на место другого человека.";
            case "злость":
                return "При сильном раздражении помогает техника 'глубокого дыхания' - сделайте 5-10 медленных глубоких вдохов и выдохов.";
            case "груст":
                return "В грустные моменты попробуйте технику 'благодарности': запишите 3 вещи, за которые вы благодарны сегодня.";
            case "удивл":
                return "При неожиданных ситуациях помогает техника 'осознанности': сделайте паузу, глубоко вдохните и постарайтесь осмыслить ситуацию.";
            default:
                return getEmotionSpecificAdvice();
        }
    }

    private String getEmotionSpecificAdvice() {
        switch (currentEmotion) {
            case SAD:
                return "В грустные моменты важно позволять себе чувствовать эмоции. " +
                        "Попробуйте сделать что-то приятное для себя, позвоните близкому другу. " +
                        "Помните, что грусть - это нормальная человеческая эмоция.";
            case ANGER:
                return "Гнев - это естественная эмоция. Попробуйте технику 'конструктивного выражения': " +
                        "направьте энергию злости в физическую активность или творчество. " +
                        "Также помогает техника 'отсрочки реакции' - сосчитайте до 10 прежде чем ответить.";
            case HAPPY:
                return "Прекрасно, что вы чувствуете себя счастливым! " +
                        "Наслаждайтесь этим моментом и делитесь своим настроением с другими. " +
                        "Попробуйте закрепить это состояние, записав в дневник, что именно вызвало радость.";
            case SURPRISE:
                return "Удивление помогает нам адаптироваться к новым ситуациям. " +
                        "Дайте себе время осмыслить происходящее. " +
                        "Попробуйте задать себе вопрос: 'Чему я могу научиться из этой ситуации?'";
            case NEUTRAL:
                return "Спокойное состояние - отличная возможность для саморефлексии. " +
                        "Используйте это время, чтобы подумать о своих целях и приоритетах. " +
                        "Помните, что эмоциональное равновесие - важная часть ментального здоровья.";
            default:
                return "Помните, что забота о своем эмоциональном состоянии - это проявление силы, а не слабости. " +
                        "Все эмоции важны и имеют значение.";
        }
    }

    private String getConclusion() {
        return "Спасибо, что поделились своими чувствами. " +
                "Надеюсь, наш разговор был полезен. Помните, я всегда готов выслушать вас снова! " +
                "Если потребуется, не стесняйтесь обратиться снова.";
    }

    private String findDominantTopic() {
        Map<String, Integer> topicScores = new HashMap<>();

        for (String keyword : keywordWeights.keySet()) {
            if (userContext.contains(keyword)) {
                topicScores.put(keyword, keywordWeights.get(keyword));
            }
        }

        return topicScores.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("общее");
    }

    @Override
    public void resetConversation() {
        this.conversationStage = 0;
        this.userContext = "";
    }
}
package com.psychologistai.services;

import com.psychologistai.entities.ChatSession;
import com.psychologistai.entities.Message;
import com.psychologistai.entities.User;
import java.io.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ArrayList;

public class ChatExportService {

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private String exportDirectory = "chat_exports"; // МОЖЕТ МЕНЯТЬСЯ

    public ChatExportService() {
        // Создаем директорию для сохранения экспортов, если она не существует
        File exportDir = new File(exportDirectory);
        if (!exportDir.exists()) {
            exportDir.mkdirs();
        }
    }

    /**
     * Экспортирует одну сессию чата в TXT файл
     */
    public String exportSessionToTxt(ChatSession session, String customDirectory) throws IOException {
        if (session == null || session.getMessages().isEmpty()) {
            throw new IllegalArgumentException("Сессия чата пуста");
        }

        // Используем кастомную директорию если указана
        String targetDirectory = customDirectory != null ? customDirectory : exportDirectory;

        // Создаем директорию если не существует
        File exportDir = new File(targetDirectory);
        if (!exportDir.exists()) {
            exportDir.mkdirs();
        }

        String fileName = generateFileName(session);
        File exportFile = new File(exportDir, fileName);

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(exportFile))) {
            writeSessionHeader(writer, session);
            writeMessages(writer, session.getMessages());
            writeSessionFooter(writer, session);
        }

        return exportFile.getAbsolutePath();
    }

    public String exportSessionToTxt(ChatSession session) throws IOException {
        return exportSessionToTxt(session, null); // Используем директорию по умолчанию
    }

    /**
     * Экспортирует все сессии пользователя в один TXT файл
     */
    public String exportAllUserSessionsToTxt(User user, String customDirectory) throws IOException {
        if (user == null || user.getSessions().isEmpty()) {
            throw new IllegalArgumentException("У пользователя нет сессий чата");
        }

        // Используем кастомную директорию если указана
        String targetDirectory = customDirectory != null ? customDirectory : exportDirectory;

        // Создаем директорию если не существует
        File exportDir = new File(targetDirectory);
        if (!exportDir.exists()) {
            exportDir.mkdirs();
        }

        String fileName = String.format("user_%s_all_sessions_%s.txt",
                user.getName().replaceAll("[^a-zA-Z0-9]", "_"),
                System.currentTimeMillis());

        File exportFile = new File(exportDir, fileName);

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(exportFile))) {
            writer.write("=".repeat(80));
            writer.newLine();
            writer.write("АРХИВ ВСЕХ СЕССИЙ ЧАТА ПОЛЬЗОВАТЕЛЯ");
            writer.newLine();
            writer.write("=".repeat(80));
            writer.newLine();
            writer.write(String.format("Пользователь: %s", user.getName()));
            writer.newLine();
            writer.write(String.format("ID пользователя: %s", user.getUserId()));
            writer.newLine();
            writer.write(String.format("Экспорт создан: %s",
                    java.time.LocalDateTime.now().format(DATE_FORMATTER)));
            writer.newLine();
            writer.write("=".repeat(80));
            writer.newLine();
            writer.newLine();

            for (int i = 0; i < user.getSessions().size(); i++) {
                ChatSession session = user.getSessions().get(i);
                writer.write(String.format("СЕССИЯ %d из %d", i + 1, user.getSessions().size()));
                writer.newLine();
                writer.write("-".repeat(60));
                writer.newLine();
                writeSessionHeader(writer, session);
                writeMessages(writer, session.getMessages());
                writer.newLine();
            }

            writer.write("=".repeat(80));
            writer.newLine();
            writer.write("КОНЕЦ АРХИВА");
            writer.newLine();
            writer.write(String.format("Всего сессий: %d", user.getSessions().size()));
            writer.newLine();
            writer.write("=".repeat(80));
        }

        return exportFile.getAbsolutePath();
    }

    public String exportAllUserSessionsToTxt(User user) throws IOException {
        return exportAllUserSessionsToTxt(user, null);
    }

    private String generateFileName(ChatSession session) {
        String timestamp = session.getStartTime().format(
                DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        return String.format("chat_session_%s_%s.txt",
                session.getUser().getName().replaceAll("[^a-zA-Z0-9]", "_"),
                timestamp);
    }

    private void writeSessionHeader(BufferedWriter writer, ChatSession session) throws IOException {
        writer.write("=".repeat(80));
        writer.newLine();
        writer.write("СЕССИЯ ЧАТА С ИИ-ПСИХОЛОГОМ");
        writer.newLine();
        writer.write("=".repeat(80));
        writer.newLine();
        writer.write(String.format("Дата начала: %s",
                session.getStartTime().format(DATE_FORMATTER)));
        writer.newLine();
        if (session.getEndTime() != null) {
            writer.write(String.format("Дата окончания: %s",
                    session.getEndTime().format(DATE_FORMATTER)));
            writer.newLine();
        }
        writer.write(String.format("Пользователь: %s", session.getUser().getName()));
        writer.newLine();
        writer.write(String.format("ID сессии: %s", session.getSessionId()));
        writer.newLine();
        writer.write(String.format("Определенная эмоция: %s %s",
                session.getDetectedEmotion().getEmoji(),
                session.getDetectedEmotion().getDescription()));
        writer.newLine();
        writer.write("-".repeat(60));
        writer.newLine();
        writer.newLine();
    }

    private void writeMessages(BufferedWriter writer, List<Message> messages) throws IOException {
        for (Message message : messages) {
            // Форматируем отправителя
            String senderPrefix;
            switch (message.getType()) {
                case USER_TEXT:
                    senderPrefix = "Пользователь";
                    break;
                case AI_RESPONSE:
                    senderPrefix = "ИИ-Психолог";
                    break;
                case IMAGE_ANALYSIS:
                    senderPrefix = "Система (Анализ фото)";
                    break;
                case SYSTEM:
                    senderPrefix = "Система";
                    break;
                default:
                    senderPrefix = "Неизвестно";
            }

            // Пишем сообщение
            writer.write(String.format("[%s] %s:",
                    message.getFormattedTimestamp(), senderPrefix));
            writer.newLine();

            // Если есть эмоция, добавляем ее
            if (message.getDetectedEmotion() != null &&
                    message.getDetectedEmotion() != com.psychologistai.entities.Emotion.NEUTRAL) {
                writer.write(String.format("Эмоция: %s %s",
                        message.getDetectedEmotion().getEmoji(),
                        message.getDetectedEmotion().getDescription()));
                writer.newLine();
            }

            // Текст сообщения (с переносами строк)
            String[] lines = message.getText().split("\n");
            for (String line : lines) {
                writer.write("  " + line);
                writer.newLine();
            }

            writer.newLine();
        }
    }

    private void writeSessionFooter(BufferedWriter writer, ChatSession session) throws IOException {
        writer.write("-".repeat(60));
        writer.newLine();
        writer.write("ИТОГИ СЕССИИ:");
        writer.newLine();
        writer.write(String.format("Всего сообщений: %d", session.getMessages().size()));
        writer.newLine();

        // Подсчет сообщений по типам
        long userMessages = session.getMessages().stream()
                .filter(m -> m.getType() == Message.MessageType.USER_TEXT)
                .count();
        long aiMessages = session.getMessages().stream()
                .filter(m -> m.getType() == Message.MessageType.AI_RESPONSE)
                .count();

        writer.write(String.format("Сообщений пользователя: %d", userMessages));
        writer.newLine();
        writer.write(String.format("Ответов ИИ-психолога: %d", aiMessages));
        writer.newLine();
        writer.write(String.format("Финальная эмоция: %s %s",
                session.getDetectedEmotion().getEmoji(),
                session.getDetectedEmotion().getDescription()));
        writer.newLine();
        writer.write("=".repeat(80));
        writer.newLine();
        writer.write(String.format("Экспорт создан: %s",
                java.time.LocalDateTime.now().format(DATE_FORMATTER)));
        writer.newLine();
        writer.write("=".repeat(80));
    }

    /**
     * Возвращает список всех экспортированных файлов
     */
    public List<File> getExportedFiles() {
        File exportDir = new File(exportDirectory);
        File[] files = exportDir.listFiles((dir, name) -> name.endsWith(".txt"));
        if (files == null) {
            return new ArrayList<>();
        }
        return List.of(files);
    }

    /**
     * Устанавливает кастомную директорию для экспорта
     */
    public void setExportDirectory(String directory) {
        this.exportDirectory = directory;
        File exportDir = new File(directory);
        if (!exportDir.exists()) {
            exportDir.mkdirs();
        }
    }

    /**
     * Получить текущую директорию экспорта
     */
    public String getExportDirectory() {
        return exportDirectory;
    }

    /**
     * Очищает старые экспорты (оставляет только последние N файлов)
     */
    public void cleanupOldExports(int keepLastNFiles) {
        List<File> files = getExportedFiles();
        if (files.size() <= keepLastNFiles) {
            return;
        }

        // Сортируем по дате изменения (самые старые первыми)
        files.sort((f1, f2) -> Long.compare(f1.lastModified(), f2.lastModified()));

        // Удаляем старые файлы
        for (int i = 0; i < files.size() - keepLastNFiles; i++) {
            files.get(i).delete();
        }
    }
}
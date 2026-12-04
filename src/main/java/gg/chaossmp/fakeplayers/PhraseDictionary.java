package gg.chaossmp.fakeplayers;

import java.util.List;
import java.util.Locale;
import java.util.Random;

public final class PhraseDictionary {

    private static final Random RANDOM = new Random();

    public enum Intent {
        GREETING,
        GOODBYE,
        TRADE,
        ALLIANCE,
        PVP,
        QUESTION,
        HELP,
        UNKNOWN
    }

    private static final List<String> GREETINGS = List.of(
            "Привет!",
            "Здорово!",
            "Как дела?",
            "Привет, игрок!",
            "Рад тебя видеть.",
            "Что нового?",
            "Давно тебя не видел."
    );

    private static final List<String> GOODBYES = List.of(
            "Пока!",
            "Увидимся!",
            "Удачи!",
            "До встречи.",
            "Я пошёл исследовать мир."
    );

    private static final List<String> TRADE = List.of(
            "Может, обменяемся ресурсами?",
            "У меня есть кое-что интересное.",
            "Что предлагаешь на обмен?",
            "Я ищу полезные ресурсы."
    );

    private static final List<String> ALLIANCE = List.of(
            "Давай будем союзниками.",
            "Можем работать вместе.",
            "Я не собираюсь нападать на тебя.",
            "Предлагаю сотрудничество."
    );

    private static final List<String> PVP = List.of(
            "Хочешь сразиться?",
            "Посмотрим, кто сильнее.",
            "Я готов к битве.",
            "Не подходи слишком близко."
    );

    private static final List<String> QUESTIONS = List.of(
            "Не знаю, что ответить.",
            "Интересный вопрос.",
            "Нужно подумать.",
            "Возможно."
    );

    private static final List<String> HELP = List.of(
            "Что случилось?",
            "Чем могу помочь?",
            "Попробую помочь.",
            "Расскажи подробнее."
    );

    public Intent analyze(String message) {
        if (message == null || message.isBlank()) {
            return Intent.UNKNOWN;
        }

        String text = message.toLowerCase(Locale.ROOT);

        if (containsAny(text,
                "привет", "здравствуй", "хай", "hello", "hi")) {
            return Intent.GREETING;
        }

        if (containsAny(text,
                "пока", "до встречи", "прощай", "bye")) {
            return Intent.GOODBYE;
        }

        if (containsAny(text,
                "обмен", "торг", "продам", "куплю", "трейд")) {
            return Intent.TRADE;
        }

        if (containsAny(text,
                "союз", "союзник", "вместе", "команда")) {
            return Intent.ALLIANCE;
        }

        if (containsAny(text,
                "пвп", "дуэль", "сражение", "бой", "драться")) {
            return Intent.PVP;
        }

        if (containsAny(text,
                "помоги", "помощь", "помогите", "спаси")) {
            return Intent.HELP;
        }

        if (text.contains("?")) {
            return Intent.QUESTION;
        }

        return Intent.UNKNOWN;
    }

    public String getResponse(Intent intent) {
        if (intent == null) {
            return random(QUESTIONS);
        }

        return switch (intent) {
            case GREETING -> random(GREETINGS);
            case GOODBYE -> random(GOODBYES);
            case TRADE -> random(TRADE);
            case ALLIANCE -> random(ALLIANCE);
            case PVP -> random(PVP);
            case QUESTION -> random(QUESTIONS);
            case HELP -> random(HELP);
            case UNKNOWN -> random(QUESTIONS);
        };
    }

    private boolean containsAny(String text, String... words) {
        for (String word : words) {
            if (text.contains(word)) {
                return true;
            }
        }

        return false;
    }

    private String random(List<String> phrases) {
        return phrases.get(RANDOM.nextInt(phrases.size()));
    }
}

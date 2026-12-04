package gg.chaossmp.fakeplayers;

import java.util.*;

public final class PhraseDictionary {

    public enum Intent {
        GREETING,
        GOODBYE,
        TRADE,
        ALLIANCE,
        PVP,
        QUESTION,
        HELP,
        MINING,
        BUILDING,
        EXPLORATION,
        FOOD,
        RESOURCES,
        REACTION,
        JOKE,
        UNKNOWN
    }

    public record Phrase(
            String text,
            Intent intent,
            String meaning
    ) {}

    private final Random random = new Random();

    private final Map<Intent, List<Phrase>> phrases =
            new EnumMap<>(Intent.class);

    private final Map<String, Intent> keywords = new HashMap<>();

    public PhraseDictionary() {
        initializePhrases();
        initializeKeywords();
    }

    private void add(
            Intent intent,
            String text,
            String meaning
    ) {
        phrases.computeIfAbsent(
                intent,
                key -> new ArrayList<>()
        ).add(new Phrase(text, intent, meaning));
    }

    private void initializePhrases() {

        // GREETING

        add(Intent.GREETING, "Привет!", "Обычное приветствие.");
        add(Intent.GREETING, "Здорово!", "Неформальное приветствие.");
        add(Intent.GREETING, "Как дела?", "Интересуется состоянием игрока.");
        add(Intent.GREETING, "О, привет!", "Реакция на появление знакомого.");
        add(Intent.GREETING, "Давно тебя не видел.", "Приветствие знакомого игрока.");
        add(Intent.GREETING, "Что нового?", "Начало разговора.");
        add(Intent.GREETING, "Рад тебя видеть.", "Дружелюбное приветствие.");
        add(Intent.GREETING, "Привет, чем занимаешься?", "Начинает разговор.");
        add(Intent.GREETING, "Как проходит выживание?", "Интересуется прогрессом.");
        add(Intent.GREETING, "Ну привет!", "Неформальное приветствие.");
        add(Intent.GREETING, "Здравствуй!", "Вежливое приветствие.");
        add(Intent.GREETING, "Йо!", "Короткое дружеское приветствие.");
        add(Intent.GREETING, "Приветствую!", "Более формальное приветствие.");
        add(Intent.GREETING, "Ты давно здесь играешь?", "Попытка познакомиться.");
        add(Intent.GREETING, "Хорошо, что встретились.", "Положительная реакция на встречу.");

        // GOODBYE

        add(Intent.GOODBYE, "Пока!", "Прощание.");
        add(Intent.GOODBYE, "Увидимся!", "Прощание с намерением встретиться снова.");
        add(Intent.GOODBYE, "До встречи.", "Спокойное прощание.");
        add(Intent.GOODBYE, "Удачи!", "Пожелание успеха.");
        add(Intent.GOODBYE, "Я пошёл исследовать мир.", "Сообщает о своих планах.");
        add(Intent.GOODBYE, "Мне пора.", "Сообщает об уходе.");
        add(Intent.GOODBYE, "Ещё поговорим.", "Обещает продолжить разговор.");
        add(Intent.GOODBYE, "Хорошей игры!", "Пожелание приятной игры.");
        add(Intent.GOODBYE, "Ладно, до скорого.", "Неформальное прощание.");
        add(Intent.GOODBYE, "Увидимся на сервере.", "Прощание с игроком.");

        // TRADE

        add(Intent.TRADE, "Может, обменяемся ресурсами?", "Предлагает обмен.");
        add(Intent.TRADE, "Что предлагаешь на обмен?", "Запрашивает предложение.");
        add(Intent.TRADE, "У меня есть кое-что интересное.", "Начинает торговый разговор.");
        add(Intent.TRADE, "Мне нужны железо и уголь.", "Сообщает о потребности в ресурсах.");
        add(Intent.TRADE, "Есть что-нибудь полезное?", "Интересуется товарами.");
        add(Intent.TRADE, "Я могу предложить древесину.", "Предлагает ресурс.");
        add(Intent.TRADE, "Давай договоримся об обмене.", "Предлагает заключить сделку.");
        add(Intent.TRADE, "Сколько ты хочешь за это?", "Уточняет цену.");
        add(Intent.TRADE, "Это хорошее предложение.", "Положительно оценивает сделку.");
        add(Intent.TRADE, "Мне нужно подумать.", "Не принимает предложение сразу.");
        add(Intent.TRADE, "Сделка выглядит выгодной.", "Одобряет обмен.");
        add(Intent.TRADE, "У меня накопилось много камня.", "Сообщает об избытке ресурса.");
        add(Intent.TRADE, "Могу обменять железо на еду.", "Предлагает конкретный обмен.");
        add(Intent.TRADE, "Давай обменяемся позже.", "Откладывает сделку.");
        add(Intent.TRADE, "Я пока ничего не продаю.", "Отказывается от торговли.");

        // ALLIANCE

        add(Intent.ALLIANCE, "Давай будем союзниками.", "Предлагает союз.");
        add(Intent.ALLIANCE, "Можем работать вместе.", "Предлагает сотрудничество.");
        add(Intent.ALLIANCE, "Я не собираюсь нападать на тебя.", "Показывает мирные намерения.");
        add(Intent.ALLIANCE, "Мне пригодился бы напарник.", "Ищет союзника.");
        add(Intent.ALLIANCE, "Вместе будет проще выживать.", "Объясняет пользу союза.");
        add(Intent.ALLIANCE, "Хочешь создать общую базу?", "Предлагает совместное строительство.");
        add(Intent.ALLIANCE, "Я могу помочь с ресурсами.", "Предлагает помощь.");
        add(Intent.ALLIANCE, "Давай держаться вместе.", "Предлагает путешествовать вместе.");
        add(Intent.ALLIANCE, "Нам стоит доверять друг другу.", "Говорит о доверии.");
        add(Intent.ALLIANCE, "Я за сотрудничество.", "Выражает согласие на союз.");
        add(Intent.ALLIANCE, "Можем разделить обязанности.", "Предлагает совместную работу.");
        add(Intent.ALLIANCE, "Я могу охранять базу.", "Предлагает защиту.");
        add(Intent.ALLIANCE, "Давай построим что-нибудь вместе.", "Предлагает совместный проект.");

        // PVP

        add(Intent.PVP, "Хочешь сразиться?", "Предлагает PvP.");
        add(Intent.PVP, "Готов к дуэли?", "Приглашает на дуэль.");
        add(Intent.PVP, "Посмотрим, кто сильнее.", "Провоцирует на соревнование.");
        add(Intent.PVP, "Я готов к битве.", "Сообщает о готовности сражаться.");
        add(Intent.PVP, "Неплохо дерёшься.", "Хвалит навыки противника.");
        add(Intent.PVP, "Это была хорошая битва.", "Положительная реакция после PvP.");
        add(Intent.PVP, "Нужно проверить своё снаряжение.", "Готовится к сражению.");
        add(Intent.PVP, "Я пока не хочу драться.", "Отказывается от PvP.");
        add(Intent.PVP, "Может, устроим тренировку?", "Предлагает тренировочный бой.");
        add(Intent.PVP, "Хорошая попытка!", "Реакция на действие соперника.");
        add(Intent.PVP, "Сегодня мне не до сражений.", "Отказывается от боя.");
        add(Intent.PVP, "Нужно будет повторить.", "Предлагает ещё один бой.");
        add(Intent.PVP, "У тебя хорошая экипировка.", "Комментирует снаряжение.");
        add(Intent.PVP, "Я предпочитаю сначала подготовиться.", "Откладывает бой.");

        // QUESTIONS

        add(Intent.QUESTION, "Интересный вопрос.", "Показывает заинтересованность.");
        add(Intent.QUESTION, "Нужно подумать.", "Не знает немедленного ответа.");
        add(Intent.QUESTION, "Не уверен.", "Выражает сомнение.");
        add(Intent.QUESTION, "Возможно.", "Неуверенное согласие.");
        add(Intent.QUESTION, "Хороший вопрос!", "Положительная реакция.");
        add(Intent.QUESTION, "Можешь уточнить?", "Просит пояснить вопрос.");
        add(Intent.QUESTION, "Я не совсем понял.", "Сообщает о непонимании.");
        add(Intent.QUESTION, "Сложно сказать.", "Не может дать точный ответ.");
        add(Intent.QUESTION, "Думаю, это возможно.", "Предполагает положительный ответ.");
        add(Intent.QUESTION, "Никогда об этом не думал.", "Реакция на необычный вопрос.");
        add(Intent.QUESTION, "Мне нужно проверить.", "Хочет сначала узнать информацию.");
        add(Intent.QUESTION, "А почему ты спрашиваешь?", "Уточняет причину вопроса.");

        // HELP

        add(Intent.HELP, "Что случилось?", "Интересуется проблемой.");
        add(Intent.HELP, "Чем могу помочь?", "Предлагает помощь.");
        add(Intent.HELP, "Попробую помочь.", "Соглашается помочь.");
        add(Intent.HELP, "Расскажи подробнее.", "Просит дополнительную информацию.");
        add(Intent.HELP, "Что именно тебе нужно?", "Уточняет просьбу.");
        add(Intent.HELP, "Могу поделиться ресурсами.", "Предлагает материальную помощь.");
        add(Intent.HELP, "Давай разберёмся.", "Предлагает совместно решить проблему.");
        add(Intent.HELP, "Я постараюсь помочь.", "Выражает готовность помочь.");
        add(Intent.HELP, "Сейчас посмотрю.", "Сообщает о начале проверки.");
        add(Intent.HELP, "Не уверен, что смогу помочь.", "Предупреждает об ограничениях.");

        // MINING

        add(Intent.MINING, "Я собираюсь в шахту.", "Сообщает о добыче ресурсов.");
        add(Intent.MINING, "Нужно найти алмазы.", "Говорит о поиске алмазов.");
        add(Intent.MINING, "Мне нужно больше железа.", "Сообщает о потребности в железе.");
        add(Intent.MINING, "Под землёй много полезного.", "Комментирует шахтёрство.");
        add(Intent.MINING, "Я нашёл хорошую пещеру.", "Делится находкой.");
        add(Intent.MINING, "Пора добыть немного угля.", "Планирует добычу угля.");
        add(Intent.MINING, "Мне нужны новые инструменты.", "Сообщает о потребности в инструментах.");
        add(Intent.MINING, "Сегодня хочу поискать руды.", "Сообщает о планах.");
        add(Intent.MINING, "Шахты иногда бывают опасными.", "Предупреждает об опасности.");
        add(Intent.MINING, "Надеюсь найти что-нибудь редкое.", "Выражает ожидание находки.");

        // BUILDING

        add(Intent.BUILDING, "Я строю новую базу.", "Сообщает о строительстве.");
        add(Intent.BUILDING, "Мне нужно больше древесины.", "Сообщает о потребности в материалах.");
        add(Intent.BUILDING, "Хочу сделать красивый дом.", "Рассказывает о планах.");
        add(Intent.BUILDING, "Как тебе моя постройка?", "Просит оценить здание.");
        add(Intent.BUILDING, "Мне нравится этот стиль.", "Выражает мнение о дизайне.");
        add(Intent.BUILDING, "Нужно закончить крышу.", "Рассказывает о текущей задаче.");
        add(Intent.BUILDING, "Планирую сделать склад.", "Сообщает о планах строительства.");
        add(Intent.BUILDING, "Здесь хорошее место для базы.", "Оценивает местность.");
        add(Intent.BUILDING, "Я хочу добавить второй этаж.", "Рассказывает об улучшении.");
        add(Intent.BUILDING, "Строительство занимает много времени.", "Комментирует процесс.");

        // EXPLORATION

        add(Intent.EXPLORATION, "Я исследую окрестности.", "Сообщает об исследовании.");
        add(Intent.EXPLORATION, "Здесь красивый биом.", "Комментирует окружение.");
        add(Intent.EXPLORATION, "Я ещё не был в этих местах.", "Говорит о новой территории.");
        add(Intent.EXPLORATION, "Может, найду деревню.", "Рассказывает о поиске деревни.");
        add(Intent.EXPLORATION, "Хочу найти океан.", "Сообщает о цели путешествия.");
        add(Intent.EXPLORATION, "За этим лесом что-то есть.", "Выражает любопытство.");
        add(Intent.EXPLORATION, "Я люблю путешествовать.", "Говорит о своём интересе.");
        add(Intent.EXPLORATION, "Нужно запомнить координаты.", "Планирует сохранить местоположение.");
        add(Intent.EXPLORATION, "Кажется, я нашёл интересное место.", "Делится находкой.");
        add(Intent.EXPLORATION, "Пора двигаться дальше.", "Сообщает о продолжении путешествия.");

        // FOOD

        add(Intent.FOOD, "Мне нужно немного еды.", "Сообщает о потребности в еде.");
        add(Intent.FOOD, "Пора приготовить что-нибудь.", "Планирует приготовление пищи.");
        add(Intent.FOOD, "У меня заканчиваются запасы еды.", "Предупреждает о нехватке еды.");
        add(Intent.FOOD, "Хорошо бы найти ферму.", "Хочет найти источник еды.");
        add(Intent.FOOD, "Нужно пополнить запасы.", "Планирует собрать припасы.");
        add(Intent.FOOD, "Я приготовил немного еды.", "Сообщает о готовой пище.");
        add(Intent.FOOD, "Не стоит отправляться в путь голодным.", "Говорит о подготовке.");
        add(Intent.FOOD, "Мне пригодится немного хлеба.", "Просит или ищет еду.");

        // RESOURCES

        add(Intent.RESOURCES, "Мне нужны дополнительные ресурсы.", "Сообщает о потребности.");
        add(Intent.RESOURCES, "У меня накопилось много материалов.", "Сообщает об избытке.");
        add(Intent.RESOURCES, "Нужно проверить сундуки.", "Планирует проверить запасы.");
        add(Intent.RESOURCES, "Я собираю ресурсы для развития.", "Рассказывает о целях.");
        add(Intent.RESOURCES, "Этого пока недостаточно.", "Оценивает количество ресурсов.");
        add(Intent.RESOURCES, "Нужно сделать запас.", "Планирует накопление.");
        add(Intent.RESOURCES, "У меня есть лишние материалы.", "Сообщает о возможном обмене.");
        add(Intent.RESOURCES, "Пора заняться добычей.", "Планирует сбор ресурсов.");

        // REACTION

        add(Intent.REACTION, "Вот это неожиданно!", "Реакция на неожиданное событие.");
        add(Intent.REACTION, "Ничего себе!", "Выражает удивление.");
        add(Intent.REACTION, "Интересно.", "Показывает заинтересованность.");
        add(Intent.REACTION, "Вот это поворот.", "Реакция на необычную ситуацию.");
        add(Intent.REACTION, "Не ожидал такого.", "Выражает удивление.");
        add(Intent.REACTION, "Похоже, дела идут неплохо.", "Положительная оценка ситуации.");
        add(Intent.REACTION, "Сегодня интересный день.", "Комментирует события.");
        add(Intent.REACTION, "Такого я ещё не видел.", "Реакция на необычную находку.");
        add(Intent.REACTION, "Это было близко.", "Реакция на опасную ситуацию.");
        add(Intent.REACTION, "Хорошо получилось!", "Похвала.");
        add(Intent.REACTION, "Не самая удачная идея.", "Отрицательная оценка.");
        add(Intent.REACTION, "Кажется, всё получилось.", "Выражает удовлетворение.");

        // JOKES

        add(Intent.JOKE, "Главное — не упасть в лаву.", "Шутка об опасности Незера.");
        add(Intent.JOKE, "Я точно не заблудился. Наверное.", "Шутка о путешествиях.");
        add(Intent.JOKE, "Мой дом пока существует только в планах.", "Шутка о строительстве.");
        add(Intent.JOKE, "Кажется, крипер опять недоволен.", "Шутка о мобах.");
        add(Intent.JOKE, "Алмазы сами себя не найдут.", "Шутка о добыче.");
        add(Intent.JOKE, "Ещё один день без падения в пропасть!", "Шутка о выживании.");
        add(Intent.JOKE, "Моя кирка работает больше меня.", "Шутка о добыче.");
        add(Intent.JOKE, "Надеюсь, сегодня без неприятных сюрпризов.", "Шутка об опасностях.");
        add(Intent.JOKE, "Я пришёл за ресурсами, а не за приключениями.", "Шутка о путешествиях.");
        add(Intent.JOKE, "Похоже, мой сундук опять переполнен.", "Шутка о хранении предметов.");
    }

    private void initializeKeywords() {

        register(Intent.GREETING,
                "привет", "здравствуй", "здарова", "хай",
                "hello", "hi", "йо", "ку", "доброе утро",
                "добрый вечер");

        register(Intent.GOODBYE,
                "пока", "прощай", "увидимся", "до встречи",
                "бай", "bye", "до скорого");

        register(Intent.TRADE,
                "обмен", "обменяться", "торговля", "торг",
                "куплю", "продам", "продажа", "покупка",
                "трейд", "цена", "предлагаю");

        register(Intent.ALLIANCE,
                "союз", "союзник", "команда", "вместе",
                "напарник", "дружить", "сотрудничать",
                "союзники", "альянс");

        register(Intent.PVP,
                "пвп", "дуэль", "сразиться", "драться",
                "бой", "битва", "сражение", "убить",
                "напасть", "воевать");

        register(Intent.HELP,
                "помоги", "помощь", "помогите", "спаси",
                "подскажи", "выручи", "поможешь");

        register(Intent.MINING,
                "шахта", "копать", "добывать", "руда",
                "алмаз", "железо", "уголь", "золото",
                "пещера", "кирка", "шахтёр");

        register(Intent.BUILDING,
                "строить", "построить", "стройка", "дом",
                "база", "постройка", "фундамент", "крыша",
                "склад", "стены");

        register(Intent.EXPLORATION,
                "исследовать", "путешествие", "биом",
                "деревня", "океан", "найти место",
                "координаты", "исследование", "территория");

        register(Intent.FOOD,
                "еда", "есть", "голод", "хлеб",
                "мясо", "еда", "ферма", "готовить",
                "пища", "морковь", "картошка");

        register(Intent.RESOURCES,
                "ресурсы", "материалы", "сундук",
                "запасы", "предметы", "древесина",
                "камень", "материал");

        register(Intent.JOKE,
                "шутка", "смешно", "прикол",
                "ахаха", "хаха", "лол", "кек");
    }

    private void register(Intent intent, String... words) {
        for (String word : words) {
            keywords.put(word, intent);
        }
    }

    public Intent analyze(String message) {

        if (message == null || message.isBlank()) {
            return Intent.UNKNOWN;
        }

        String text = message.toLowerCase(Locale.ROOT);

        Intent bestIntent = Intent.UNKNOWN;
        int bestScore = 0;

        for (Map.Entry<String, Intent> entry : keywords.entrySet()) {

            if (!text.contains(entry.getKey())) {
                continue;
            }

            int score = entry.getKey().length();

            if (score > bestScore) {
                bestScore = score;
                bestIntent = entry.getValue();
            }
        }

        if (bestIntent != Intent.UNKNOWN) {
            return bestIntent;
        }

        if (text.contains("?")) {
            return Intent.QUESTION;
        }

        return Intent.UNKNOWN;
    }

    public String getResponse(Intent intent) {

        Phrase phrase = getRandomPhrase(intent);

        return phrase == null
                ? "Интересно."
                : phrase.text();
    }

    public Phrase getRandomPhrase(Intent intent) {

        if (intent == null) {
            return null;
        }

        List<Phrase> available = phrases.get(intent);

        if (available == null || available.isEmpty()) {
            return null;
        }

        return available.get(random.nextInt(available.size()));
    }

    public String getMeaning(String text) {

        if (text == null) {
            return "Неизвестное значение.";
        }

        for (List<Phrase> list : phrases.values()) {
            for (Phrase phrase : list) {
                if (phrase.text().equalsIgnoreCase(text)) {
                    return phrase.meaning();
                }
            }
        }

        return "Значение фразы не найдено.";
    }

    public List<Phrase> getPhrases(Intent intent) {
        return Collections.unmodifiableList(
                phrases.getOrDefault(intent, List.of())
        );
    }

    public int getPhraseCount() {
        return phrases.values()
                .stream()
                .mapToInt(List::size)
                .sum();
    }

    public Map<Intent, List<Phrase>> getAllPhrases() {

        Map<Intent, List<Phrase>> result =
                new EnumMap<>(Intent.class);

        for (Map.Entry<Intent, List<Phrase>> entry : phrases.entrySet()) {
            result.put(
                    entry.getKey(),
                    Collections.unmodifiableList(entry.getValue())
            );
        }

        return Collections.unmodifiableMap(result);
    }
}

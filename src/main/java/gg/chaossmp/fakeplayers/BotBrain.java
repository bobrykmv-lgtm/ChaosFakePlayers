package gg.chaossmp.fakeplayers;

import org.bukkit.entity.LivingEntity;

import java.util.*;

public final class BotBrain {

    private final Random random = new Random();

    private final Map<BotGoal, List<String>> thoughts = new EnumMap<>(BotGoal.class);

    private final Map<BotArchetype, List<String>> personalities =
            new EnumMap<>(BotArchetype.class);

    public BotBrain() {
        initializeThoughts();
        initializePersonalities();
    }

    private void initializeThoughts() {

        thoughts.put(BotGoal.IDLE, List.of(
                "Пока ничего интересного не происходит.",
                "Может, стоит куда-нибудь сходить?",
                "Нужно придумать, чем заняться.",
                "Интересно, что сейчас делают другие игроки?",
                "Я немного устал от однообразия.",
                "Может, пора сменить занятие?",
                "Нужно осмотреться.",
                "Вокруг довольно спокойно.",
                "Я пока останусь здесь.",
                "Интересно, что происходит неподалёку.",
                "Нужно проверить свои запасы.",
                "Может, стоит поговорить с кем-нибудь?"
        ));

        thoughts.put(BotGoal.GATHERING_WOOD, List.of(
                "Мне нужно больше дерева.",
                "Дерево всегда пригодится.",
                "Нужно собрать несколько стаков древесины.",
                "Пора найти лес.",
                "Без дерева далеко не уйдёшь.",
                "Мне понадобятся доски для крафта.",
                "Нужно сделать запас брёвен.",
                "Интересно, где здесь ближайший лес?",
                "Стоит собрать немного берёзы.",
                "Дубовая древесина мне пригодится.",
                "Нужно подготовить материалы для строительства.",
                "Пора заняться заготовкой ресурсов.",
                "Дерево понадобится для инструментов.",
                "Я хочу построить себе нормальный дом.",
                "Нужно найти место с большим количеством деревьев."
        ));

        thoughts.put(BotGoal.MINING_ORES, List.of(
                "Нужно найти железо.",
                "Интересно, есть ли поблизости алмазы?",
                "Пора спуститься под землю.",
                "Мне понадобится больше угля.",
                "Нужно проверить ближайшую пещеру.",
                "Без железа сложно развиваться.",
                "Хочу найти хорошие залежи руды.",
                "Нужно подготовить кирку.",
                "Стоит взять с собой еду.",
                "В пещерах могут быть опасные мобы.",
                "Нужно проверить уровень своих ресурсов.",
                "Алмазы были бы очень кстати.",
                "Пора поискать редкие материалы.",
                "Нужно добыть камень для строительства.",
                "Интересно, насколько глубока эта пещера?",
                "Мне нужно улучшить своё снаряжение.",
                "Стоит поискать заброшенную шахту.",
                "Нельзя забывать про факелы.",
                "Нужно вернуться с полезной добычей.",
                "Я хочу найти что-нибудь редкое."
        ));

        thoughts.put(BotGoal.EXPLORING, List.of(
                "Что находится за этим холмом?",
                "Я ещё не исследовал эту территорию.",
                "Нужно посмотреть, что находится дальше.",
                "Интересно, есть ли здесь деревня?",
                "Может, я найду интересную постройку?",
                "Хочу найти новое место для базы.",
                "Нужно запомнить дорогу обратно.",
                "Этот мир намного больше, чем кажется.",
                "Стоит исследовать ближайшие равнины.",
                "Может, за лесом есть океан?",
                "Я хочу увидеть новые биомы.",
                "Нужно проверить эту местность.",
                "Интересно, кто-нибудь уже был здесь?",
                "Может, найду заброшенный портал?",
                "Нужно продолжать путешествие.",
                "Я давно не менял своё местоположение.",
                "Стоит посмотреть на эту гору.",
                "Может, здесь есть редкие ресурсы?",
                "Нужно исследовать окрестности.",
                "Иногда путешествия приносят хорошие находки."
        ));

        thoughts.put(BotGoal.BUILDING_SHELTER, List.of(
                "Мне нужен безопасный дом.",
                "Пора построить укрытие.",
                "Нужно выбрать подходящее место.",
                "Хочу сделать красивую базу.",
                "Дом должен быть защищён от мобов.",
                "Нужно подготовить строительные материалы.",
                "Может, построить дом возле реки?",
                "Мне понадобится несколько сундуков.",
                "Нужно продумать расположение комнат.",
                "Стоит сделать небольшую ферму.",
                "Хочу построить склад.",
                "Нужно освободить место под фундамент.",
                "Может, добавить второй этаж?",
                "Я хочу, чтобы моя база выглядела необычно.",
                "Нужно сделать вход поудобнее."
        ));

        thoughts.put(BotGoal.RAIDING_BASE, List.of(
                "Интересно, есть ли поблизости чужие базы?",
                "Нужно быть осторожным.",
                "Я хочу найти интересную постройку.",
                "Стоит осмотреть окрестности.",
                "Нельзя забывать о собственной безопасности.",
                "Возможно, поблизости есть игроки.",
                "Мне нужно оценить обстановку.",
                "Не стоит действовать бездумно.",
                "Лучше сначала разведать территорию.",
                "Нужно следить за окружением."
        ));

        thoughts.put(BotGoal.TRAVELING_NETHER, List.of(
                "Пора подготовиться к Незеру.",
                "Нужно взять с собой достаточно еды.",
                "Мне понадобится хорошая броня.",
                "В Незере довольно опасно.",
                "Нужно найти древние обломки.",
                "Стоит поискать крепость.",
                "Мне нужны стержни ифрита.",
                "Нужно запомнить координаты портала.",
                "Необходимо подготовить огнестойкость.",
                "Я хочу найти незерит."
        ));

        thoughts.put(BotGoal.TRAVELING_END, List.of(
                "Мне нужно подготовиться к Эндy.",
                "Стоит взять лук.",
                "Нужно подготовить хорошую броню.",
                "Я хочу исследовать города Энда.",
                "Нужно найти элитры.",
                "Перед путешествием проверю запасы.",
                "Энд — опасное место.",
                "Мне понадобятся блоки для строительства.",
                "Нужно быть готовым к неожиданностям.",
                "Хочу найти новые острова."
        ));

        thoughts.put(BotGoal.TRADING, List.of(
                "Может, кто-нибудь хочет обменяться?",
                "У меня есть ресурсы для обмена.",
                "Нужно найти выгодную сделку.",
                "Интересно, что предлагают другие игроки?",
                "Может, стоит продать лишние материалы?",
                "Мне нужны полезные предметы.",
                "Торговля может помочь развитию.",
                "Нужно сравнить цены.",
                "Я могу предложить свои ресурсы.",
                "Надеюсь, получится договориться."
        ));

        thoughts.put(BotGoal.MAKING_ALLIANCE, List.of(
                "Мне нужен надёжный союзник.",
                "Вместе выживать намного проще.",
                "Нужно найти игрока, которому можно доверять.",
                "Может, предложить кому-нибудь сотрудничество?",
                "Хорошая команда может многого добиться.",
                "Мне пригодился бы напарник.",
                "Стоит попробовать завести новые знакомства.",
                "Нужно узнать, кто здесь дружелюбный.",
                "Союзники могут помочь в путешествиях.",
                "Возможно, вместе мы построим большую базу."
        ));

        thoughts.put(BotGoal.HUNTING_PLAYER, List.of(
                "Нужно найти противника.",
                "Интересно, кто сейчас находится поблизости?",
                "Стоит проверить своё снаряжение.",
                "Я должен быть готов к PvP.",
                "Нельзя недооценивать соперника.",
                "Нужно оценить расстояние.",
                "Может, поблизости есть другой боец?",
                "Стоит проверить прочность брони.",
                "Я должен следить за здоровьем.",
                "Нужно выбрать подходящий момент."
        ));

        thoughts.put(BotGoal.DEFENDING, List.of(
                "Нужно защитить свою территорию.",
                "Кто-то находится слишком близко.",
                "Лучше проверить периметр.",
                "Нельзя оставлять базу без внимания.",
                "Нужно убедиться, что всё безопасно.",
                "Стоит вернуться к своим сундукам.",
                "Нужно следить за окружением.",
                "Я должен быть готов защитить свои ресурсы."
        ));

        thoughts.put(BotGoal.ESCAPING, List.of(
                "Сейчас лучше отступить.",
                "У меня мало здоровья.",
                "Нужно найти безопасное место.",
                "Не стоит продолжать бой.",
                "Сначала нужно восстановиться.",
                "Нужно найти укрытие.",
                "Я не хочу потерять свои вещи.",
                "Лучше отойти подальше.",
                "Мне нужно немного времени.",
                "Сейчас выживание важнее."
        ));

        thoughts.put(BotGoal.COLLECTING_ITEMS, List.of(
                "На земле что-то лежит.",
                "Это может мне пригодиться.",
                "Нужно подобрать полезные предметы.",
                "Не стоит оставлять ресурсы без внимания.",
                "Может, здесь есть что-нибудь ценное?",
                "Я проверю, что можно подобрать.",
                "Лишние ресурсы всегда пригодятся.",
                "Нужно собрать всё необходимое."
        ));

        thoughts.put(BotGoal.RETURNING_HOME, List.of(
                "Пора возвращаться домой.",
                "Нужно проверить свои запасы.",
                "Я уже достаточно исследовал территорию.",
                "Стоит вернуться к базе.",
                "Мне нужно отдохнуть.",
                "Дома я смогу подготовиться к следующему походу.",
                "Нужно вспомнить дорогу обратно.",
                "Пора завершить путешествие."
        ));

        thoughts.put(BotGoal.FOLLOWING_PLAYER, List.of(
                "Интересно, куда он направляется?",
                "Я попробую держаться рядом.",
                "Может, он знает интересное место?",
                "Не стоит терять его из виду.",
                "Посмотрим, куда приведёт эта дорога.",
                "Возможно, вместе будет безопаснее."
        ));

        thoughts.put(BotGoal.SOCIALIZING, List.of(
                "Может, стоит с кем-нибудь поговорить?",
                "Здесь довольно интересные игроки.",
                "Нужно познакомиться с местными.",
                "Интересно, какие у них планы?",
                "Я давно ни с кем не общался.",
                "Может, получится найти друзей?",
                "Общение тоже часть выживания."
        ));

        thoughts.put(BotGoal.CRAFTING, List.of(
                "Мне нужно создать новые инструменты.",
                "Пора заняться крафтом.",
                "Нужно проверить рецепт.",
                "Без инструментов далеко не уйдёшь.",
                "Я могу улучшить своё снаряжение.",
                "Стоит сделать несколько факелов.",
                "Мне понадобятся новые материалы.",
                "Нужно подготовить верстак."
        ));

        thoughts.put(BotGoal.EQUIPPING, List.of(
                "Нужно проверить броню.",
                "Мои инструменты нуждаются в улучшении.",
                "Пора подготовиться к путешествию.",
                "Нужно взять подходящее оружие.",
                "Стоит проверить прочность предметов.",
                "Мне нужно обновить экипировку."
        ));

        thoughts.put(BotGoal.RESTING, List.of(
                "Немного передохну.",
                "Сейчас можно спокойно постоять.",
                "Нужно восстановить силы.",
                "Пока всё спокойно.",
                "Я продолжу позже.",
                "Иногда полезно сделать паузу."
        ));
    }

    private void initializePersonalities() {

        personalities.put(BotArchetype.MINER, List.of(
                "Я предпочитаю добывать ресурсы.",
                "Без хорошей кирки я никуда не пойду.",
                "Под землёй можно найти много интересного.",
                "Мне нравится исследовать пещеры.",
                "Ресурсы — основа развития."
        ));

        personalities.put(BotArchetype.EXPLORER, List.of(
                "Мне нравится исследовать новые места.",
                "Я не люблю долго сидеть на одном месте.",
                "В каждом биоме есть что-то интересное.",
                "Путешествия никогда не надоедают.",
                "Я всегда ищу новые горизонты."
        ));

        personalities.put(BotArchetype.BUILDER, List.of(
                "Мне нравится создавать красивые постройки.",
                "Хороший дом должен быть удобным.",
                "Я люблю продумывать детали.",
                "Строительство требует терпения.",
                "Каждая база должна иметь свой стиль."
        ));

        personalities.put(BotArchetype.RAIDER, List.of(
                "Я предпочитаю действовать решительно.",
                "Нужно всегда быть готовым к опасности.",
                "Слабое снаряжение — плохая идея.",
                "Я не люблю терять время.",
                "В этом мире нужно уметь защищаться."
        ));
    }

    public void think(BotSession session, LivingEntity entity) {

        if (session == null || !session.isActive()) {
            return;
        }

        if (entity == null || !entity.isValid() || entity.isDead()) {
            session.setActive(false);
            return;
        }

        long now = System.currentTimeMillis();

        if (now - session.getLastDecision() < 3000) {
            return;
        }

        session.setLastDecision(now);

        double healthPercent =
                entity.getHealth() / entity.getMaxHealth();

        if (healthPercent <= 0.30) {
            session.setGoal(BotGoal.ESCAPING);
            session.setLastThought(randomThought(BotGoal.ESCAPING));
            return;
        }

        if (healthPercent <= 0.55 && random.nextDouble() < 0.65) {
            session.setGoal(BotGoal.RESTING);
            session.setLastThought(
                    "Здоровье постепенно заканчивается. Нужно восстановиться."
            );
            return;
        }

        BotGoal newGoal = chooseGoal(session);

        session.setGoal(newGoal);

        session.setLastThought(randomThought(newGoal));
    }

    private BotGoal chooseGoal(BotSession session) {

        BotArchetype archetype = session.getArchetype();

        List<BotGoal> possibleGoals = new ArrayList<>();

        switch (archetype) {

            case MINER -> {
                possibleGoals.add(BotGoal.MINING_ORES);
                possibleGoals.add(BotGoal.MINING_ORES);
                possibleGoals.add(BotGoal.GATHERING_WOOD);
                possibleGoals.add(BotGoal.COLLECTING_ITEMS);
                possibleGoals.add(BotGoal.CRAFTING);
                possibleGoals.add(BotGoal.RETURNING_HOME);
                possibleGoals.add(BotGoal.EXPLORING);
            }

            case EXPLORER -> {
                possibleGoals.add(BotGoal.EXPLORING);
                possibleGoals.add(BotGoal.EXPLORING);
                possibleGoals.add(BotGoal.COLLECTING_ITEMS);
                possibleGoals.add(BotGoal.TRAVELING_NETHER);
                possibleGoals.add(BotGoal.SOCIALIZING);
                possibleGoals.add(BotGoal.RESTING);
                possibleGoals.add(BotGoal.MAKING_ALLIANCE);
            }

            case BUILDER -> {
                possibleGoals.add(BotGoal.BUILDING_SHELTER);
                possibleGoals.add(BotGoal.BUILDING_SHELTER);
                possibleGoals.add(BotGoal.GATHERING_WOOD);
                possibleGoals.add(BotGoal.CRAFTING);
                possibleGoals.add(BotGoal.RETURNING_HOME);
                possibleGoals.add(BotGoal.COLLECTING_ITEMS);
            }

            case RAIDER -> {
                possibleGoals.add(BotGoal.HUNTING_PLAYER);
                possibleGoals.add(BotGoal.HUNTING_PLAYER);
                possibleGoals.add(BotGoal.RAIDING_BASE);
                possibleGoals.add(BotGoal.COLLECTING_ITEMS);
                possibleGoals.add(BotGoal.EQUIPPING);
                possibleGoals.add(BotGoal.EXPLORING);
            }
        }

        if (random.nextDouble() < 0.12) {
            return BotGoal.SOCIALIZING;
        }

        return possibleGoals.get(random.nextInt(possibleGoals.size()));
    }

    private String randomThought(BotGoal goal) {

        List<String> available = thoughts.get(goal);

        if (available == null || available.isEmpty()) {
            return "Нужно подумать, чем заняться.";
        }

        return available.get(random.nextInt(available.size()));
    }

    public String getPersonalityThought(BotArchetype archetype) {

        List<String> available = personalities.get(archetype);

        if (available == null || available.isEmpty()) {
            return "Интересно, что происходит вокруг.";
        }

        return available.get(random.nextInt(available.size()));
    }

    public int getThoughtCount() {

        return thoughts.values()
                .stream()
                .mapToInt(List::size)
                .sum();
    }

    public List<String> getThoughts(BotGoal goal) {
        return thoughts.getOrDefault(goal, List.of());
    }
}

package gg.chaossmp.fakeplayers;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

public final class PhraseDictionary {

    public enum Intent {
        GREETING,
        ALLIANCE,
        TRADE,
        PVP,
        QUESTION,
        MINING,
        WOODCUTTING,
        BUILDING,
        DIMENSIONS,
        FAREWELL,
        GENERAL
    }

    private static final Pattern SPLIT_PATTERN = Pattern.compile("[^\\p{L}\\p{N}_-]+");

    private final Map<Intent, Set<String>> intentKeywords = new EnumMap<>(Intent.class);
    private final Map<String, Set<String>> topicKeywords = new HashMap<>();
    private final Map<String, List<String>> phrasePools;

    public PhraseDictionary(Map<String, List<String>> phrasePools) {
        this.phrasePools = phrasePools;
        seedKeywords();
    }

    private void seedKeywords() {
        intentKeywords.put(Intent.GREETING, Set.of(
                "привет", "прив", "ку", "куку", "здарова", "здорово", "хай", "йо", "салют"
        ));
        intentKeywords.put(Intent.ALLIANCE, Set.of(
                "союз", "тима", "вместе", "команда", "го", "погнали", "пойдём", "пойдем"
        ));
        intentKeywords.put(Intent.TRADE, Set.of(
                "трейд", "торг", "обмен", "обменять", "куплю", "продам", "дам", "кидай"
        ));
        intentKeywords.put(Intent.PVP, Set.of(
                "пвп", "pvp", "дуэль", "замес", "атака", "нападай", "убью", "рейд", "база"
        ));
        intentKeywords.put(Intent.MINING, Set.of(
                "шахта", "шахту", "копать", "копаю", "руда", "руды", "алмаз", "алмазы", "железо", "пещера"
        ));
        intentKeywords.put(Intent.WOODCUTTING, Set.of(
                "лес", "дерево", "деревья", "рубить", "доски", "брёвна", "бревна", "саженцы", "топор"
        ));
        intentKeywords.put(Intent.BUILDING, Set.of(
                "строить", "строю", "дом", "домик", "укрытие", "базу", "печь", "сундук", "ферма"
        ));
        intentKeywords.put(Intent.DIMENSIONS, Set.of(
                "незер", "ад", "ифрит", "ифриты", "гаст", "энд", "дракон", "перлы", "портал"
        ));
        intentKeywords.put(Intent.FAREWELL, Set.of(
                "пока", "бай", "офф", "выхожу", "спать", "гг"
        ));

        topicKeywords.put("creeper", Set.of("крипер", "криперы"));
        topicKeywords.put("mining", intentKeywords.get(Intent.MINING));
        topicKeywords.put("wood", intentKeywords.get(Intent.WOODCUTTING));
        topicKeywords.put("building", intentKeywords.get(Intent.BUILDING));
        topicKeywords.put("dimensions", intentKeywords.get(Intent.DIMENSIONS));
    }

    public Set<String> tokenize(String text) {
        Set<String> tokens = new HashSet<>();
        if (text == null || text.isBlank()) return tokens;
        for (String token : SPLIT_PATTERN.split(text.toLowerCase(Locale.ROOT))) {
            if (!token.isBlank()) {
                tokens.add(token);
            }
        }
        return tokens;
    }

    public Intent detectIntent(String lowerText, Set<String> tokens) {
        if (matchesIntent(tokens, Intent.FAREWELL)) return Intent.FAREWELL;
        if (matchesIntent(tokens, Intent.ALLIANCE)) return Intent.ALLIANCE;
        if (matchesIntent(tokens, Intent.TRADE)) return Intent.TRADE;
        if (matchesIntent(tokens, Intent.PVP)) return Intent.PVP;
        if (lowerText.contains("?") || containsAny(tokens, Set.of(
                "как", "что", "где", "когда", "почему", "зачем", "подскажи", "подскажите", "можно"
        ))) {
            return Intent.QUESTION;
        }
        if (matchesIntent(tokens, Intent.GREETING)) return Intent.GREETING;
        if (matchesIntent(tokens, Intent.MINING)) return Intent.MINING;
        if (matchesIntent(tokens, Intent.WOODCUTTING)) return Intent.WOODCUTTING;
        if (matchesIntent(tokens, Intent.BUILDING)) return Intent.BUILDING;
        if (matchesIntent(tokens, Intent.DIMENSIONS)) return Intent.DIMENSIONS;
        return Intent.GENERAL;
    }

    public String detectTopic(Set<String> tokens) {
        for (Map.Entry<String, Set<String>> entry : topicKeywords.entrySet()) {
            if (containsAny(tokens, entry.getValue())) {
                return entry.getKey();
            }
        }
        return "general";
    }

    public String buildReply(String senderName, Intent intent, String topic) {
        if (intent == Intent.QUESTION) {
            return switch (topic) {
                case "creeper" -> senderName + ", криперы как обычно — лучше факелов натыкать и не подпускать близко";
                case "mining" -> senderName + ", копай пониже и смотри где есть пещеры с рудами";
                case "wood" -> senderName + ", рубим ближайшие деревья и сажаем саженцы обратно";
                case "building" -> senderName + ", сначала доски, сундук и печь, а дальше по ситуации";
                case "dimensions" -> senderName + ", в незер лучше брать еду, блоки и нормальную защиту";
                default -> senderName + ", хз, смотря что именно интересует";
            };
        }

        String poolKey = switch (intent) {
            case GREETING -> "greetings";
            case ALLIANCE -> "alliance";
            case TRADE -> "trade";
            case PVP -> "pvp";
            case MINING -> "mining";
            case WOODCUTTING -> "woodcutting";
            case BUILDING -> "building";
            case DIMENSIONS -> "dimensions";
            case FAREWELL -> "farewells";
            case QUESTION, GENERAL -> "general";
        };

        List<String> pool = phrasePools.get(poolKey);
        if (pool == null || pool.isEmpty()) {
            return senderName + ", ну погнали глянем что тут";
        }
        String chosen = pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
        return chosen.replace("{player}", senderName);
    }

    public String pickPoolPhrase(String poolKey, String playerName) {
        List<String> pool = phrasePools.get(poolKey);
        if (pool == null || pool.isEmpty()) {
            return playerName != null ? playerName + ", что там?" : "кто чем занят?";
        }
        String line = pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
        return playerName != null ? line.replace("{player}", playerName) : line;
    }

    private boolean matchesIntent(Set<String> tokens, Intent intent) {
        Set<String> keywords = intentKeywords.get(intent);
        return keywords != null && containsAny(tokens, keywords);
    }

    private boolean containsAny(Set<String> tokens, Set<String> keywords) {
        for (String token : tokens) {
            if (keywords.contains(token)) {
                return true;
            }
        }
        return false;
    }
}

package hydrabotanica.ai;

import hydrabotanica.engine.CareConstants;
import hydrabotanica.engine.Plant;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AiPlantAdvisorService {

    public enum Provider {
        GROQ("Groq", "GROQ_API_KEY", "openai/gpt-oss-120b", "llama-3.2-11b-vision-preview"),
        GEMINI("Gemini", "GEMINI_API_KEY", "gemini-2.5-flash", "gemini-2.5-flash"),
        OPENAI("OpenAI", "OPENAI_API_KEY", "gpt-4o-mini", "gpt-4o-mini");

        private final String displayName;
        private final String envVarName;
        private final String defaultChatModel;
        private final String defaultVisionModel;

        Provider(String displayName, String envVarName, String defaultChatModel, String defaultVisionModel) {
            this.displayName = displayName;
            this.envVarName = envVarName;
            this.defaultChatModel = defaultChatModel;
            this.defaultVisionModel = defaultVisionModel;
        }

        public String getDisplayName() { return displayName; }
        public String getEnvVarName() { return envVarName; }
        public String getDefaultChatModel() { return defaultChatModel; }
        public String getDefaultVisionModel() { return defaultVisionModel; }

        public String getApiKey() {
            String val = System.getenv(envVarName);
            if (val == null || val.isBlank()) {
                val = System.getProperty(envVarName);
            }
            return val == null ? "" : val.trim();
        }

        public boolean hasApiKey() {
            return !getApiKey().isEmpty();
        }
    }

    public enum BotAction {
        NONE,
        WATER_PLANT,
        ENRICH_SOIL,
        FERTILIZE_PLANT,
        ADVANCE_DAY,
        APPLY_DROUGHT_DAYS
    }

    public static class PlantScanResult {
        private final String suggestedName;
        private final String detectedSpecies;
        private final int suggestedDroughtDays;
        private final int suggestedWaterEveryDays;
        private final String suggestedReminderDate;
        private final String suggestedReminderTime;

        public PlantScanResult(String suggestedName, String detectedSpecies, int suggestedDroughtDays) {
            this(
                    suggestedName,
                    detectedSpecies,
                    suggestedDroughtDays,
                    defaultWaterFrequencyForSpecies(detectedSpecies, suggestedName, false),
                    fullCycleReminderDate(defaultWaterFrequencyForSpecies(detectedSpecies, suggestedName, false)),
                    fullCycleReminderTime(defaultWaterFrequencyForSpecies(detectedSpecies, suggestedName, false))
            );
        }

        public PlantScanResult(
                String suggestedName,
                String detectedSpecies,
                int suggestedDroughtDays,
                int suggestedWaterEveryDays,
                String suggestedReminderDate,
                String suggestedReminderTime
        ) {
            this.suggestedName = suggestedName;
            this.detectedSpecies = detectedSpecies;
            this.suggestedDroughtDays = suggestedDroughtDays;
            this.suggestedWaterEveryDays = suggestedWaterEveryDays;
            this.suggestedReminderDate = suggestedReminderDate;
            this.suggestedReminderTime = suggestedReminderTime;
        }

        public String getSuggestedName() { return suggestedName; }
        public String getDetectedSpecies() { return detectedSpecies; }
        public int getSuggestedDroughtDays() { return suggestedDroughtDays; }
        public int getSuggestedWaterEveryDays() { return suggestedWaterEveryDays; }
        public String getSuggestedReminderDate() { return suggestedReminderDate; }
        public String getSuggestedReminderTime() { return suggestedReminderTime; }
    }

    public static class ChatReply {
        private final String message;
        private final PlantCareAdvice structuredAdvice;

        public ChatReply(String message, PlantCareAdvice structuredAdvice) {
            this.message = message;
            this.structuredAdvice = structuredAdvice;
        }

        public String getMessage() { return message; }
        public PlantCareAdvice getStructuredAdvice() { return structuredAdvice; }
    }

    private Provider activeProvider = Provider.GROQ;

    public Provider getActiveProvider() { return activeProvider; }

    public String setActiveProvider(Provider provider) {
        if (provider == null) return "Provider unchanged.";
        this.activeProvider = provider;
        if (provider.hasApiKey()) {
            return "Switched to " + provider.getDisplayName() + " (" + provider.getDefaultChatModel() + ").";
        }
        return "Switched to " + provider.getDisplayName() + ", but " + provider.getEnvVarName() + " is not set in Environment Variables.";
    }

    public boolean isPlantFocusedPrompt(String prompt, boolean hasExplicitPlantSelected) {
        if (prompt == null || prompt.isBlank()) return false;
        String lower = prompt.toLowerCase(Locale.ROOT);
        if (lower.contains("full care plan") || lower.contains("soil & feed") || lower.contains("drought limit")
                || lower.contains("water ") || lower.contains("fertiliz") || lower.contains("moisture")
                || lower.contains("hydroponic") || lower.contains("plant") || lower.contains("succulent")
                || lower.contains("leaf") || lower.contains("leaves") || lower.contains("root")) {
            return true;
        }
        return hasExplicitPlantSelected && (lower.contains("care tip") || lower.contains("this plant") || lower.contains("feed it") || lower.contains("water it"));
    }

    public ChatReply askAssistant(
            String userPrompt,
            boolean hasExplicitPlant,
            String plantName,
            String species,
            double soilQuality,
            double moisture,
            int neglectedDays,
            int droughtLimit,
            boolean warmWeather
    ) {
        boolean plantContextActive = hasExplicitPlant && isPlantFocusedPrompt(userPrompt, true);

        if (!activeProvider.hasApiKey()) {
            String missingMsg = "No API key found for " + activeProvider.getDisplayName() + " ("
                    + activeProvider.getEnvVarName() + " is empty).\n"
                    + "• Set " + activeProvider.getEnvVarName() + " in Run Configurations -> Environment variables.";
            if (plantContextActive) {
                PlantCareAdvice fallback = buildFallbackAdvice(plantName, species, soilQuality, moisture, warmWeather);
                return new ChatReply(missingMsg + "\n\n" + formatAdviceBlocks(plantName, species, fallback), fallback);
            }
            return new ChatReply(missingMsg, null);
        }

        try {
            String systemPrompt;
            if (plantContextActive) {
                systemPrompt = "You are HydraBotanica AI. Keep replies SHORT, CLEAR, and TO THE POINT (max 5 concise bullets).\n"
                        + "Never use Markdown tables (no | pipes), never use HTML tags, and never write long paragraphs.\n"
                        + "Plant: " + plantName + " (" + species
                        + ", Soil: " + Math.round(soilQuality) + "%"
                        + ", Moisture: " + Math.round(moisture) + "%"
                        + ", Neglect: " + neglectedDays + "/" + droughtLimit + "d"
                        + ", Warm: " + (warmWeather ? "ON" : "OFF") + ").\n"
                        + "Format each point simply as:\n• Topic: short actionable tip";
            } else {
                systemPrompt = "You are a helpful AI assistant. Keep replies SHORT, CONCISE, and EASY TO READ (3 to 5 short bullets or 2-3 brief sentences).\n"
                        + "Never use Markdown tables (no | pipes), HTML tags, or walls of text. Do NOT mention plants unless asked.";
            }

            String rawReply = callChatCompletion(systemPrompt, userPrompt);
            String cleanedReply = cleanBotText(rawReply);

            PlantCareAdvice advice = null;
            if (plantContextActive) {
                int parsedDays = extractSuggestedDays(cleanedReply, calculateDroughtDays(plantName, species, warmWeather));
                advice = new PlantCareAdvice(
                        parsedDays,
                        "Well-draining " + species + " mix",
                        "Light balanced feeding every 3-4 weeks",
                        "Water when top soil dries" + (warmWeather ? " (+35 mL warm boost)" : ""),
                        cleanedReply
                );
            }
            return new ChatReply(cleanedReply, advice);
        } catch (Exception ex) {
            if (plantContextActive) {
                PlantCareAdvice fallback = buildFallbackAdvice(plantName, species, soilQuality, moisture, warmWeather);
                return new ChatReply(formatAdviceBlocks(plantName, species, fallback), fallback);
            }
            return new ChatReply(
                    activeProvider.getDisplayName() + " Error: " + ex.getMessage(),
                    null
            );
        }
    }

    private String cleanBotText(String raw) {
        if (raw == null || raw.isBlank()) return "No response received.";

        String text = raw
                .replace("**", "")
                .replace("__", "")
                .replace("`", "")
                .replaceAll("(?i)u003c[^\\s]+?u003e", " ")
                .replaceAll("(?i)<[^>]+>", " ");

        List<String> formattedLines = new ArrayList<>();
        for (String line : text.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                if (!formattedLines.isEmpty() && !formattedLines.get(formattedLines.size() - 1).isEmpty()) {
                    formattedLines.add("");
                }
                continue;
            }
            if (trimmed.matches("^\\|?[:\\-\\s|]+\\|?$")) {
                continue;
            }
            if (trimmed.startsWith("|") && trimmed.endsWith("|")) {
                String[] cells = trimmed.substring(1, trimmed.length() - 1).split("\\|");
                List<String> nonEmpty = new ArrayList<>();
                for (String c : cells) {
                    String cell = c.trim();
                    if (!cell.isEmpty()) nonEmpty.add(cell);
                }
                if (!nonEmpty.isEmpty()) {
                    formattedLines.add("• " + String.join(" — ", nonEmpty));
                }
                continue;
            }
            if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) {
                trimmed = "• " + trimmed.substring(2).trim();
            }
            formattedLines.add(trimmed);
        }

        while (!formattedLines.isEmpty() && formattedLines.get(0).isEmpty()) {
            formattedLines.remove(0);
        }
        while (!formattedLines.isEmpty() && formattedLines.get(formattedLines.size() - 1).isEmpty()) {
            formattedLines.remove(formattedLines.size() - 1);
        }
        if (formattedLines.size() > 10) {
            formattedLines = new ArrayList<>(formattedLines.subList(0, 10));
        }

        return String.join("\n", formattedLines);
    }

    public int fetchAutoDroughtLimit(Plant plant, boolean warmWeather) {
        String name = plant == null ? "" : plant.getName();
        String species = plant == null ? "Foliage" : plant.getSpecies();
        int fallback = calculateDroughtDays(name, species, warmWeather);
        if (!activeProvider.hasApiKey()) {
            return fallback;
        }
        try {
            String prompt = "Reply with ONLY a single integer (number of days) for maximum drought survival before death for "
                    + (name.isBlank() ? "a " + species + " plant" : name + " (" + species + ")")
                    + (warmWeather ? " in warm weather." : " in normal indoor conditions.");
            String resp = callChatCompletion("Return only one integer between 5 and 45.", prompt);
            return extractSuggestedDays(resp, fallback);
        } catch (Exception ignored) {
            return fallback;
        }
    }

    public PlantScanResult identifyPlantFromImage(byte[] imageBytes, String mimeType, boolean warmWeather) {
        String defaultName = "Money Plant (Pothos)";
        String defaultSpecies = "Vine";
        int defaultDrought = calculateDroughtDays(defaultName, defaultSpecies, warmWeather);
        int defaultWaterEvery = defaultWaterFrequencyForSpecies(defaultSpecies, defaultName, warmWeather);
        String defaultReminderDate = fullCycleReminderDate(defaultWaterEvery);
        String defaultReminderTime = fullCycleReminderTime(defaultWaterEvery);

        if (activeProvider == Provider.GROQ && activeProvider.hasApiKey()) {
            try {
                String base64 = Base64.getEncoder().encodeToString(imageBytes);
                String dataUrl = "data:" + (mimeType == null ? "image/jpeg" : mimeType) + ";base64," + base64;
                String promptText = "Inspect this plant photo carefully and return the exact common name, exact growth type, "
                        + "exact watering frequency in days (1 to 21), and drought survival days.\n"
                        + "Allowed Type values: Flower, Succulent, Herb, Foliage, Vegetable, Fern, Shrub, Vine, Orchid.\n"
                        + "Respond strictly in this exact format:\n"
                        + "Name: <exact common plant name>\n"
                        + "Type: <Flower|Succulent|Herb|Foliage|Vegetable|Fern|Shrub|Vine|Orchid>\n"
                        + "DroughtDays: <integer>\n"
                        + "WaterEveryDays: <integer between 1 and 21>";
                String userJsonContent = "["
                        + "{\"type\":\"text\",\"text\":" + jsonString(promptText) + "},"
                        + "{\"type\":\"image_url\",\"image_url\":{\"url\":" + jsonString(dataUrl) + "}}"
                        + "]";
                String content = postOpenAiCompatible(
                        "https://api.groq.com/openai/v1/chat/completions",
                        activeProvider.getApiKey(),
                        activeProvider.getDefaultVisionModel(),
                        "You are a precise botanist. Always return exact plant names, exact growth types, and exact watering day intervals.",
                        userJsonContent,
                        true
                );
                String name = cleanPlantName(extractLineValue(content, "Name", defaultName));
                String rawType = extractLineValue(content, "Type", extractLineValue(content, "Species", inferTypeFromName(name)));
                String species = normalizeSpecies(rawType, name);

                int calculatedDrought = calculateDroughtDays(name, species, warmWeather);
                int droughtDays = extractSuggestedDays(extractLineValue(content, "DroughtDays", ""), calculatedDrought);

                int calculatedWaterEvery = defaultWaterFrequencyForSpecies(species, name, warmWeather);
                int waterEveryDays = extractWaterEveryDays(extractLineValue(content, "WaterEveryDays", ""), calculatedWaterEvery);

                // Full-cycle reminder: exactly waterEveryDays full 24-hour cycles from now
                String reminderDate = fullCycleReminderDate(waterEveryDays);
                String reminderTime = fullCycleReminderTime(waterEveryDays);

                return new PlantScanResult(
                        name,
                        species,
                        droughtDays,
                        waterEveryDays,
                        reminderDate,
                        reminderTime
                );
            } catch (Exception ignored) {
                // Fall back to exact full-cycle schedule for the plant
            }
        }
        return new PlantScanResult(
                defaultName,
                defaultSpecies,
                defaultDrought,
                defaultWaterEvery,
                defaultReminderDate,
                defaultReminderTime
        );
    }

    private static int defaultWaterFrequencyForSpecies(String species, String plantName, boolean warmWeather) {
        String lowerName = plantName == null ? "" : plantName.toLowerCase(Locale.ROOT);
        int days;
        if (lowerName.contains("money plant") || lowerName.contains("pothos")) {
            days = 5;
        } else if (lowerName.contains("peace lily") || lowerName.contains("fern") || lowerName.contains("basil") || lowerName.contains("mint")) {
            days = 3;
        } else if (lowerName.contains("cactus") || lowerName.contains("aloe") || lowerName.contains("succulent") || lowerName.contains("snake plant")) {
            days = 10;
        } else {
            String s = species == null ? "" : species.trim().toLowerCase(Locale.ROOT);
            days = switch (s) {
                case "succulent" -> 10;
                case "shrub" -> 6;
                case "vine" -> 5;
                case "foliage" -> 5;
                case "orchid" -> 7;
                case "flower" -> 4;
                case "herb", "vegetable", "fern" -> 3;
                default -> 5;
            };
        }
        if (warmWeather) {
            days = Math.max(1, days - 1);
        }
        return days;
    }

    // Completes full 24-hour day cycles from the current timestamp
    private static LocalDateTime fullCycleTargetTime(int waterEveryDays) {
        int safeDays = Math.max(1, Math.min(30, waterEveryDays));
        return LocalDateTime.now().plusDays(safeDays);
    }

    private static String fullCycleReminderDate(int waterEveryDays) {
        return fullCycleTargetTime(waterEveryDays)
                .format(DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH));
    }

    private static String fullCycleReminderTime(int waterEveryDays) {
        return fullCycleTargetTime(waterEveryDays)
                .format(DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH))
                .toUpperCase(Locale.ROOT);
    }

    private static int extractWaterEveryDays(String text, int fallback) {
        if (text == null || text.isBlank()) return fallback;
        Matcher m = Pattern.compile("\\b(\\d{1,2})\\b").matcher(text);
        if (m.find()) {
            int val = Integer.parseInt(m.group(1));
            if (val >= 1 && val <= 30) return val;
        }
        return fallback;
    }

    private String cleanPlantName(String rawName) {
        if (rawName == null || rawName.isBlank()) return "Money Plant (Pothos)";
        String cleaned = rawName.trim().replaceAll("^[\"']+|[\"']+$", "");
        if (cleaned.equalsIgnoreCase("scanned plant") || cleaned.equalsIgnoreCase("plant")) {
            return "Money Plant (Pothos)";
        }
        return cleaned;
    }

    private String inferTypeFromName(String plantName) {
        if (plantName == null) return "Vine";
        String lower = plantName.toLowerCase(Locale.ROOT);
        if (lower.contains("money plant") || lower.contains("pothos") || lower.contains("ivy") || lower.contains("vine")) {
            return "Vine";
        }
        if (lower.contains("aloe") || lower.contains("cactus") || lower.contains("succulent") || lower.contains("snake plant")) {
            return "Succulent";
        }
        if (lower.contains("basil") || lower.contains("mint") || lower.contains("rosemary") || lower.contains("herb")) {
            return "Herb";
        }
        if (lower.contains("orchid")) return "Orchid";
        if (lower.contains("fern")) return "Fern";
        if (lower.contains("rose") || lower.contains("lily") || lower.contains("flower")) return "Flower";
        if (lower.contains("tomato") || lower.contains("pepper") || lower.contains("vegetable")) return "Vegetable";
        return "Foliage";
    }

    public int calculateDroughtDays(String plantName, String species, boolean warmWeather) {
        int baseDays = defaultDroughtLimitForSpecies(species);
        if (plantName != null) {
            String lower = plantName.toLowerCase(Locale.ROOT);
            if (lower.contains("money plant") || lower.contains("pothos")) {
                baseDays = 14;
            } else if (lower.contains("snake plant") || lower.contains("zz plant")) {
                baseDays = 25;
            } else if (lower.contains("peace lily")) {
                baseDays = 9;
            }
        }
        if (warmWeather) {
            baseDays = Math.max(5, baseDays - 2);
        }
        return baseDays;
    }

    private String callChatCompletion(String systemPrompt, String userPrompt) throws Exception {
        String apiKey = activeProvider.getApiKey();
        if (apiKey.isEmpty()) {
            throw new IllegalStateException("Missing " + activeProvider.getEnvVarName());
        }
        return switch (activeProvider) {
            case GROQ -> postOpenAiCompatible(
                    "https://api.groq.com/openai/v1/chat/completions",
                    apiKey,
                    activeProvider.getDefaultChatModel(),
                    systemPrompt,
                    jsonString(userPrompt),
                    false
            );
            case OPENAI -> postOpenAiCompatible(
                    "https://api.openai.com/v1/chat/completions",
                    apiKey,
                    activeProvider.getDefaultChatModel(),
                    systemPrompt,
                    jsonString(userPrompt),
                    false
            );
            case GEMINI -> {
                String endpoint = "https://generativelanguage.googleapis.com/v1beta/models/"
                        + activeProvider.getDefaultChatModel() + ":generateContent?key=" + apiKey;
                String body = "{"
                        + "\"system_instruction\":{\"parts\":[{\"text\":" + jsonString(systemPrompt) + "}]},"
                        + "\"contents\":[{\"role\":\"user\",\"parts\":[{\"text\":" + jsonString(userPrompt) + "}]}]"
                        + "}";
                String rawJson = postJson(endpoint, body, null);
                String extracted = extractJsonField(rawJson, "text");
                if (extracted == null || extracted.isBlank()) {
                    throw new IllegalStateException("Empty response from Gemini API.");
                }
                yield extracted;
            }
        };
    }

    private String postOpenAiCompatible(
            String endpoint,
            String apiKey,
            String model,
            String systemPrompt,
            String userContentJsonExpr,
            boolean rawArrayContent
    ) throws Exception {
        String body = "{"
                + "\"model\":" + jsonString(model) + ","
                + "\"temperature\":0.4,"
                + "\"messages\":["
                + "{\"role\":\"system\",\"content\":" + jsonString(systemPrompt) + "},"
                + "{\"role\":\"user\",\"content\":" + (rawArrayContent ? userContentJsonExpr : userContentJsonExpr) + "}"
                + "]}";
        String rawJson = postJson(endpoint, body, "Bearer " + apiKey);
        String content = extractJsonField(rawJson, "content");
        if (content == null || content.isBlank()) {
            throw new IllegalStateException("Empty response from " + activeProvider.getDisplayName() + " API.");
        }
        return content;
    }

    private String postJson(String endpoint, String jsonBody, String authHeader) throws Exception {
        URL url = new URL(endpoint);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(25000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        if (authHeader != null && !authHeader.isBlank()) {
            conn.setRequestProperty("Authorization", authHeader);
        }
        try (OutputStream os = conn.getOutputStream()) {
            os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
        }
        int code = conn.getResponseCode();
        InputStream stream = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
        StringBuilder sb = new StringBuilder();
        if (stream != null) {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line).append('\n');
                }
            }
        }
        if (code < 200 || code >= 300) {
            String errBody = sb.toString().trim();
            String errMsg = extractJsonField(errBody, "message");
            throw new RuntimeException("HTTP " + code + (errMsg != null ? ": " + errMsg : ""));
        }
        return sb.toString();
    }

    private PlantCareAdvice buildFallbackAdvice(
            String plantName,
            String species,
            double soilQuality,
            double moisture,
            boolean warmWeather
    ) {
        int days = calculateDroughtDays(plantName, species, warmWeather);
        String soilRec = soilQuality < 50
                ? "Add fresh compost/aerated mix (now " + Math.round(soilQuality) + "%)."
                : "Keep soil loose and well-draining (" + Math.round(soilQuality) + "%).";
        String fertRec = "Light balanced feed every 3-4 weeks.";
        String waterRec = moisture < 35
                ? "Water now until excess drains" + (warmWeather ? " (+35 mL warm boost)." : ".")
                : "Hold watering until top layer dries (" + Math.round(moisture) + "%).";
        return new PlantCareAdvice(days, soilRec, fertRec, waterRec, plantName + " (" + species + ") care plan");
    }

    private String formatAdviceBlocks(String plantName, String species, PlantCareAdvice advice) {
        return "• Watering: " + advice.getWateringRecommendation() + "\n"
                + "• Soil: " + advice.getSoilRecommendation() + "\n"
                + "• Feed: " + advice.getFertilizerRecommendation() + "\n"
                + "• Drought Limit: " + advice.getSuggestedDeathDays() + " days\n"
                + "• Avoid: Standing water in tray or over-watering roots.";
    }

    private int defaultDroughtLimitForSpecies(String species) {
        if (species == null) return CareConstants.MAX_NEGLECT_DAYS_DEAD;
        return switch (species.trim().toLowerCase(Locale.ROOT)) {
            case "succulent" -> 28;
            case "shrub" -> 20;
            case "orchid" -> 16;
            case "foliage" -> 15;
            case "vine" -> 14;
            case "herb" -> 10;
            case "vegetable" -> 9;
            case "fern" -> 8;
            default -> CareConstants.MAX_NEGLECT_DAYS_DEAD;
        };
    }

    private String normalizeSpecies(String raw, String plantName) {
        String combined = ((raw == null ? "" : raw) + " " + (plantName == null ? "" : plantName))
                .trim().toLowerCase(Locale.ROOT);
        if (combined.contains("money plant") || combined.contains("pothos") || combined.contains("vine") || combined.contains("ivy")) {
            return "Vine";
        }
        if (combined.contains("succulent") || combined.contains("cactus") || combined.contains("aloe")) return "Succulent";
        if (combined.contains("herb") || combined.contains("basil") || combined.contains("mint")) return "Herb";
        if (combined.contains("veg") || combined.contains("tomato") || combined.contains("pepper")) return "Vegetable";
        if (combined.contains("fern")) return "Fern";
        if (combined.contains("shrub") || combined.contains("bush")) return "Shrub";
        if (combined.contains("orchid")) return "Orchid";
        if (combined.contains("flower") || combined.contains("rose")) return "Flower";
        return "Foliage";
    }

    private int extractSuggestedDays(String text, int fallback) {
        if (text == null || text.isBlank()) return fallback;
        Matcher m = Pattern.compile("\\b(\\d{1,2})\\b").matcher(text);
        while (m.find()) {
            int val = Integer.parseInt(m.group(1));
            if (val >= 3 && val <= 90) return val;
        }
        return fallback;
    }

    private String extractLineValue(String text, String key, String fallback) {
        if (text == null) return fallback;
        for (String line : text.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.toLowerCase(Locale.ROOT).startsWith(key.toLowerCase(Locale.ROOT) + ":")) {
                String val = trimmed.substring(key.length() + 1).trim();
                if (!val.isEmpty()) return val;
            }
        }
        return fallback;
    }

    private String extractJsonField(String json, String fieldName) {
        if (json == null) return null;
        Pattern p = Pattern.compile("\"" + Pattern.quote(fieldName) + "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");
        Matcher m = p.matcher(json);
        while (m.find()) {
            String unescaped = unescapeJson(m.group(1));
            if (!unescaped.isBlank()) return unescaped;
        }
        return null;
    }

    private String unescapeJson(String s) {
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char next = s.charAt(++i);
                switch (next) {
                    case 'n' -> out.append('\n');
                    case 'r' -> out.append('\r');
                    case 't' -> out.append('\t');
                    case '"' -> out.append('"');
                    case '\\' -> out.append('\\');
                    default -> out.append(next);
                }
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    private String jsonString(String s) {
        if (s == null) return "\"\"";
        StringBuilder sb = new StringBuilder(s.length() + 8);
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        sb.append('"');
        return sb.toString();
    }
}
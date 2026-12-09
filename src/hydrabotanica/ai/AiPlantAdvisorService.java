package hydrabotanica.ai;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AiPlantAdvisorService {

    public enum Provider {
        GROQ,
        GEMINI,
        OPENAI
    }

    private Provider provider = Provider.GROQ;
    private final HttpClient httpClient;

    public AiPlantAdvisorService() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public Provider getProvider() {
        return provider;
    }

    public void setProvider(Provider provider) {
        if (provider != null) {
            this.provider = provider;
        }
    }

    public PlantCareAdvice getAdviceForPlant(
            String plantName,
            String species,
            double soilQuality,
            double moisture,
            int neglectedDays,
            int currentDeathThreshold,
            boolean warmWeather,
            boolean isDead,
            String userPrompt
    ) {
        String apiKey = resolveApiKey();
        if (apiKey != null && !apiKey.isBlank()) {
            try {
                String rawReply = callOnlineModel(
                        apiKey.trim(),
                        plantName, species, soilQuality, moisture,
                        neglectedDays, currentDeathThreshold, warmWeather, isDead, userPrompt
                );
                if (rawReply != null && !rawReply.isBlank()) {
                    int suggestedDays = extractSuggestedDays(rawReply, species, currentDeathThreshold);
                    String soilTip = extractLineValue(rawReply, "Soil", buildDefaultSoilTip(species, soilQuality, moisture));
                    String fertTip = extractLineValue(rawReply, "Fertilizer", buildDefaultFertilizerTip(species));
                    String weatherTip = buildDefaultWeatherTip(species, warmWeather, moisture);
                    return new PlantCareAdvice(
                            plantName,
                            species,
                            suggestedDays,
                            soilTip,
                            fertTip,
                            weatherTip,
                            rawReply.trim(),
                            true
                    );
                }
            } catch (Exception ex) {
                String fallback = buildSmartFallbackResponse(
                        plantName, species, soilQuality, moisture,
                        neglectedDays, currentDeathThreshold, warmWeather, isDead, userPrompt,
                        "Online request note (" + ex.getMessage() + ") — showing smart local response."
                );
                int suggestedDays = defaultSpeciesDeathDays(species, currentDeathThreshold);
                return new PlantCareAdvice(
                        plantName, species, suggestedDays,
                        buildDefaultSoilTip(species, soilQuality, moisture),
                        buildDefaultFertilizerTip(species),
                        buildDefaultWeatherTip(species, warmWeather, moisture),
                        fallback,
                        false
                );
            }
        }

        String fallback = buildSmartFallbackResponse(
                plantName, species, soilQuality, moisture,
                neglectedDays, currentDeathThreshold, warmWeather, isDead, userPrompt,
                null
        );
        int suggestedDays = defaultSpeciesDeathDays(species, currentDeathThreshold);
        return new PlantCareAdvice(
                plantName, species, suggestedDays,
                buildDefaultSoilTip(species, soilQuality, moisture),
                buildDefaultFertilizerTip(species),
                buildDefaultWeatherTip(species, warmWeather, moisture),
                fallback,
                false
        );
    }

    private String resolveApiKey() {
        String[] keys = {
                "HYDRABOTANICA_AI_API_KEY",
                "GROQ_API_KEY",
                "GEMINI_API_KEY",
                "OPENAI_API_KEY"
        };
        for (String k : keys) {
            String val = System.getenv(k);
            if (val != null && !val.isBlank()) {
                return val.trim();
            }
            String prop = System.getProperty(k);
            if (prop != null && !prop.isBlank()) {
                return prop.trim();
            }
        }
        return null;
    }

    private String callOnlineModel(
            String apiKey,
            String plantName,
            String species,
            double soilQuality,
            double moisture,
            int neglectedDays,
            int currentDeathThreshold,
            boolean warmWeather,
            boolean isDead,
            String userPrompt
    ) throws Exception {
        String systemPrompt = "You are HydraBotanica's friendly, clear botanical care assistant. "
                + "Answer conversational questions naturally and politely first, and connect back to plant care only when helpful. "
                + "When asked about plant care, soil, fertilizer, weather, or drought survival, give concise, practical advice "
                + "and include a line 'Suggested Drought Days: <number>' with a realistic number for the species.";

        String contextLine = String.format(Locale.US,
                "Selected Plant: %s (%s) | Health/Soil Quality: %.0f%% | Moisture: %.0f%% | Neglected Days: %d | Current Drought Limit: %d days | Warm Weather: %s | Dead: %s",
                plantName, species, soilQuality, moisture, neglectedDays, currentDeathThreshold,
                warmWeather ? "ON" : "OFF", isDead ? "YES" : "NO"
        );

        String fullUserMessage = contextLine + "\nUser message: " + userPrompt;

        if (provider == Provider.GEMINI) {
            String url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=" + apiKey;
            String body = "{\"contents\":[{\"parts\":[{\"text\":" + escapeJson(systemPrompt + "\n\n" + fullUserMessage) + "}]}]}";
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(20))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                throw new RuntimeException("HTTP " + resp.statusCode());
            }
            return extractJsonTextField(resp.body(), "text");
        }

        String endpoint = (provider == Provider.OPENAI)
                ? "https://api.openai.com/v1/chat/completions"
                : "https://api.groq.com/openai/v1/chat/completions";
        String model = (provider == Provider.OPENAI)
                ? "gpt-4o-mini"
                : "llama-3.3-70b-versatile";

        String body = "{"
                + "\"model\":" + escapeJson(model) + ","
                + "\"temperature\":0.6,"
                + "\"messages\":["
                + "{\"role\":\"system\",\"content\":" + escapeJson(systemPrompt) + "},"
                + "{\"role\":\"user\",\"content\":" + escapeJson(fullUserMessage) + "}"
                + "]}";

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
            throw new RuntimeException("HTTP " + resp.statusCode());
        }
        return extractJsonTextField(resp.body(), "content");
    }

    private String buildSmartFallbackResponse(
            String plantName,
            String species,
            double soilQuality,
            double moisture,
            int neglectedDays,
            int currentDeathThreshold,
            boolean warmWeather,
            boolean isDead,
            String userPrompt,
            String notePrefix
    ) {
        String q = userPrompt == null ? "" : userPrompt.trim().toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder();
        if (notePrefix != null && !notePrefix.isBlank()) {
            sb.append("(").append(notePrefix).append(")\n\n");
        }

        boolean isGreeting = q.matches("^(hi|hello|hey|how are you|how r u|good morning|good evening|yo|sup)[!.?]*$");
        if (isGreeting) {
            sb.append("I'm doing great, thank you for asking! I'm keeping an eye on ")
                    .append(plantName)
                    .append(" (")
                    .append(species)
                    .append("), which currently has ")
                    .append(Math.round(moisture))
                    .append("% moisture and ")
                    .append(Math.round(soilQuality))
                    .append("% soil quality.\n\n")
                    .append("Ask me about watering, soil mix, fertilizer dosage, warm weather adjustments, or drought survival days!");
            return sb.toString();
        }

        int recommendedDays = defaultSpeciesDeathDays(species, currentDeathThreshold);
        sb.append("Overview for ").append(plantName).append(" (").append(species).append("):\n");
        sb.append("• Suggested Drought Days: ").append(recommendedDays)
                .append(" days (currently ").append(neglectedDays).append(" neglected days)\n");
        sb.append("• Soil: ").append(buildDefaultSoilTip(species, soilQuality, moisture)).append("\n");
        sb.append("• Fertilizer: ").append(buildDefaultFertilizerTip(species)).append("\n");
        sb.append("• Weather & Watering: ").append(buildDefaultWeatherTip(species, warmWeather, moisture));
        if (isDead) {
            sb.append("\n• Status: Plant is currently marked dead; water valve is shut off.");
        }
        return sb.toString();
    }

    private int defaultSpeciesDeathDays(String species, int currentThreshold) {
        if ("Succulent".equalsIgnoreCase(species)) {
            return Math.max(currentThreshold, 28);
        }
        if ("Herb".equalsIgnoreCase(species)) {
            return currentThreshold > 0 ? Math.min(currentThreshold, 10) : 10;
        }
        return currentThreshold > 0 ? currentThreshold : 14;
    }

    private String buildDefaultSoilTip(String species, double soilQuality, double moisture) {
        String mix = "Succulent".equalsIgnoreCase(species)
                ? "Fast-draining cactus/succulent gritty mix with perlite"
                : ("Herb".equalsIgnoreCase(species)
                ? "Light, airy loam blended with compost for steady drainage"
                : "Rich, well-draining loamy potting mix");
        return String.format(Locale.US, "%s (Soil: %.0f%%, Moisture: %.0f%%)", mix, soilQuality, moisture);
    }

    private String buildDefaultFertilizerTip(String species) {
        if ("Succulent".equalsIgnoreCase(species)) {
            return "Diluted balanced or low-nitrogen succulent feed once a month in growing season";
        }
        if ("Herb".equalsIgnoreCase(species)) {
            return "Mild organic compost or balanced liquid feed every 3-4 weeks";
        }
        return "Balanced NPK (e.g., 10-10-10) every 3-4 weeks during active growth";
    }

    private String buildDefaultWeatherTip(String species, boolean warmWeather, double moisture) {
        if (warmWeather) {
            return "Warm weather is active: check moisture daily and increase watering volume moderately.";
        }
        if (moisture < 35) {
            return "Moisture is on the low side—water thoroughly once drainage allows.";
        }
        return "Moderate light and steady watering schedule keep " + species + " balanced.";
    }

    private int extractSuggestedDays(String text, String species, int fallbackDays) {
        Matcher m = Pattern.compile("Suggested Drought Days\\s*:\\s*(\\d+)", Pattern.CASE_INSENSITIVE).matcher(text);
        if (m.find()) {
            return Math.max(3, Math.min(60, Integer.parseInt(m.group(1))));
        }
        return defaultSpeciesDeathDays(species, fallbackDays);
    }

    private String extractLineValue(String text, String label, String fallback) {
        for (String line : text.split("\\R")) {
            if (line.toLowerCase(Locale.ROOT).contains(label.toLowerCase(Locale.ROOT))) {
                int idx = line.indexOf(':');
                if (idx >= 0 && idx + 1 < line.length()) {
                    return line.substring(idx + 1).trim();
                }
            }
        }
        return fallback;
    }

    private String extractJsonTextField(String json, String fieldName) {
        Pattern p = Pattern.compile("\"" + Pattern.quote(fieldName) + "\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"");
        Matcher m = p.matcher(json);
        if (m.find()) {
            return unescapeJson(m.group(1));
        }
        return null;
    }

    private String escapeJson(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\\' -> sb.append("\\\\");
                case '"' -> sb.append("\\\"");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> sb.append(c);
            }
        }
        sb.append("\"");
        return sb.toString();
    }

    private String unescapeJson(String s) {
        return s.replace("\\n", "\n")
                .replace("\\r", "\r")
                .replace("\\t", "\t")
                .replace("\\\"", "\"")
                .replace("\\\\", "\\");
    }
}
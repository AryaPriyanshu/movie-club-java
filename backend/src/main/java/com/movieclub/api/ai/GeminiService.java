package com.movieclub.api.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.movieclub.api.moderation.ModerationResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class GeminiService {
    private final RestClient restClient = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com").build();
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String model;

    public GeminiService(ObjectMapper objectMapper,
                         @Value("${gemini.api-key:}") String apiKey,
                         @Value("${gemini.model:gemini-3.5-flash-lite}") String model) {
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.model = model;
    }

    public boolean enabled() { return StringUtils.hasText(apiKey); }
    public String modelName() { return model; }

    public Optional<ModerationResult> moderateText(String text) {
        if (!enabled()) return Optional.empty();
        String prompt = """
                You are a moderation classifier for a movie discussion community. Classify ONLY the user text below.
                Return strict JSON with keys: allowed, profanity, nsfw, harassment, spam, reason.
                Block explicit sexual/NSFW content, targeted harassment/threats, hateful abuse, obvious spam/scams, and strong profanity.
                Normal movie discussion about violence, horror, romance, or plot content should be allowed when it is not abusive or sexually explicit.
                Keep reason short and user-friendly. User text:\n%s
                """.formatted(text);
        try {
            JsonNode json = parseJson(generate(prompt, true));
            return Optional.of(new ModerationResult(
                    json.path("allowed").asBoolean(true),
                    json.path("profanity").asBoolean(false),
                    json.path("nsfw").asBoolean(false),
                    json.path("harassment").asBoolean(false),
                    json.path("spam").asBoolean(false),
                    json.path("reason").asText(""),
                    "gemini"
            ));
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    public List<String> recommendationQueries(String preference) {
        if (!enabled()) return List.of();
        String prompt = """
                Act as a movie recommendation planner. Based on the user's request below, suggest 8 REAL, well-known movie titles that fit.
                Return strict JSON only: {"titles":["Movie 1","Movie 2",...]}. Do not invent titles. User request:\n%s
                """.formatted(preference);
        try {
            JsonNode json = parseJson(generate(prompt, true));
            List<String> titles = new ArrayList<>();
            json.path("titles").forEach(node -> {
                if (node.isTextual() && StringUtils.hasText(node.asText())) titles.add(node.asText().trim());
            });
            return titles.stream().distinct().limit(8).toList();
        } catch (Exception e) {
            System.err.println("Gemini recommendation error: " + e.getMessage());
            return List.of();
        }
    }

    public String explainRecommendations(String preference, List<String> titles) {
        if (!enabled()) return "Gemini is not configured.";
        if (titles.isEmpty()) return "Gemini is enabled, but no AI movie suggestions were returned. Check the backend log for the Gemini API error.";
        String prompt = """
                Briefly explain why these movies fit the user's request. Use 2-4 concise sentences total, no markdown table.
                User request: %s\nMovies: %s
                """.formatted(preference, String.join(", ", titles));
        try { return generate(prompt, false).trim(); }
        catch (Exception ignored) { return "These picks were matched to your request and verified against the live TMDB catalog."; }
    }

    public String summarizeDiscussion(String title, String body, List<String> comments) {
        if (!enabled()) return "Gemini is not configured yet. Add GEMINI_API_KEY to enable AI summaries.";
        String prompt = """
                Summarize this Movie Club discussion in a neutral, spoiler-aware way. Capture the main opinions, disagreements, and consensus in 4-6 sentences. Do not add facts not present.
                Title: %s\nPost: %s\nComments:\n%s
                """.formatted(title, body, String.join("\n- ", comments));
        return generate(prompt, false).trim();
    }

    private String generate(String prompt, boolean jsonMode) {
        Map<String, Object> generationConfig = jsonMode
                ? Map.of("temperature", 0.1, "responseMimeType", "application/json")
                : Map.of("temperature", 0.35);
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", prompt)))),
                "generationConfig", generationConfig
        );

        String responseBody = restClient.post()
                .uri(uriBuilder -> uriBuilder.path("/v1beta/models/{model}:generateContent")
                        .queryParam("key", apiKey).build(model))
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);

        if (!StringUtils.hasText(responseBody)) {
            throw new IllegalStateException("Gemini returned an empty response");
        }

        JsonNode response;
        try {
            response = objectMapper.readTree(responseBody);
        } catch (Exception e) {
            throw new IllegalStateException("Could not parse Gemini response", e);
        }

        JsonNode text = response.path("candidates").path(0).path("content").path("parts").path(0).path("text");
        if (!text.isTextual()) throw new IllegalStateException("Gemini returned no text");
        return text.asText();
    }

    private JsonNode parseJson(String text) throws Exception {
        String cleaned = text.trim();
        if (cleaned.startsWith("```")) {
            cleaned = cleaned.replaceFirst("^```(?:json)?\\s*", "").replaceFirst("\\s*```$", "");
        }
        return objectMapper.readTree(cleaned);
    }
}

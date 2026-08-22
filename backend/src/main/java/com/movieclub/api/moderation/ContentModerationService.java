package com.movieclub.api.moderation;

import com.movieclub.api.ai.GeminiService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class ContentModerationService {
    private final GeminiService geminiService;
    private static final List<String> PROFANITY = List.of(
            "fuck", "fucking", "fucker", "shit", "bullshit", "bitch", "asshole", "bastard", "motherfucker", "cunt"
    );
    private static final List<String> NSFW = List.of(
            "porn", "pornography", "nudes", "nude pics", "explicit sex", "sexual content", "onlyfans leak"
    );

    public ContentModerationService(GeminiService geminiService) { this.geminiService = geminiService; }

    public ModerationResult moderate(String text) {
        if (!StringUtils.hasText(text)) return new ModerationResult(true, false, false, false, false, "", "local");
        String lower = text.toLowerCase(Locale.ROOT);
        boolean profanity = PROFANITY.stream().anyMatch(word -> containsWord(lower, word));
        boolean nsfw = NSFW.stream().anyMatch(lower::contains);
        if (nsfw) return new ModerationResult(false, profanity, true, false, false, "Explicit/NSFW content is not allowed.", "local");
        if (profanity) return new ModerationResult(false, true, false, false, false, "Please remove profanity before posting.", "local");
        return geminiService.moderateText(text).orElse(new ModerationResult(true, false, false, false, false, "", "local"));
    }

    public void requireAllowed(String text) {
        ModerationResult result = moderate(text);
        if (!result.allowed()) throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.BAD_REQUEST,
                StringUtils.hasText(result.reason()) ? result.reason() : "This content did not pass moderation."
        );
    }

    private boolean containsWord(String text, String word) {
        if (word.contains(" ")) return text.contains(word);
        return Pattern.compile("(^|[^a-z0-9])" + Pattern.quote(word) + "([^a-z0-9]|$)").matcher(text).find();
    }
}

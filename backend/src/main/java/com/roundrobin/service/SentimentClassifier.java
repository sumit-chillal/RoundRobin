package com.roundrobin.service;

import com.roundrobin.domain.SentimentTag;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

@Component
public class SentimentClassifier {

    private static final List<String> BUG_KEYWORDS = List.of(
            "bug", "crash", "crashes", "crashing", "error", "broken", "fail", "fails", "failed",
            "failure", "exception", "500", "404", "doesn't work", "does not work", "not working",
            "freeze", "freezes", "glitch", "regression", "defect"
    );

    private static final List<String> NEGATIVE_KEYWORDS = List.of(
            "hate", "terrible", "awful", "worst", "slow", "frustrating", "annoying", "confusing",
            "useless", "disappointed", "angry", "bad", "poor", "unusable", "painful"
    );

    private static final List<String> FEATURE_KEYWORDS = List.of(
            "feature", "add ", "support", "would love", "please add", "wish", "integration",
            "option", "ability to", "allow ", "export", "import", "dark mode", "webhook",
            "sso", "suggestion", "request", "enhancement", "plugin", "shortcut"
    );

    private static final List<String> POSITIVE_KEYWORDS = List.of(
            "love", "great", "awesome", "amazing", "excellent", "fantastic", "helpful", "nice",
            "thank", "thanks", "appreciate", "wonderful", "best", "smooth", "clean"
    );

    public SentimentTag classify(String title, String description, String category) {
        String normalizedCategory = category == null ? "" : category.trim().toLowerCase(Locale.ROOT);
        String text = ((title == null ? "" : title) + " "
                + (description == null ? "" : description) + " "
                + normalizedCategory).toLowerCase(Locale.ROOT);

        if ("bug".equals(normalizedCategory) || containsAny(text, BUG_KEYWORDS)) {
            return SentimentTag.BUG;
        }
        if (containsAny(text, NEGATIVE_KEYWORDS)) {
            return SentimentTag.NEGATIVE;
        }
        if ("feature".equals(normalizedCategory) || "enhancement".equals(normalizedCategory)
                || containsAny(text, FEATURE_KEYWORDS)) {
            return SentimentTag.FEATURE_REQUEST;
        }
        if (containsAny(text, POSITIVE_KEYWORDS)) {
            return SentimentTag.POSITIVE;
        }
        return SentimentTag.NEUTRAL;
    }

    private boolean containsAny(String text, List<String> keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }
}

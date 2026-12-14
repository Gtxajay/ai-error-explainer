package com.aiexplainer.backend;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public abstract class LanguageRules {

    private final Map<String, ExplanationDetails> rules = new LinkedHashMap<>();

    /** Receives the language already trimmed and lowercased. */
    public abstract boolean supports(String language);

    public abstract String displayName();

    protected void rule(String pattern, String explanation) {
        rule(pattern, explanation, "", "", "");
    }

    protected void rule(String pattern, String explanation,
                        String cause, String solution, String example) {
        // patterns must be lowercase because the error text is lowercased
        rules.put(pattern.toLowerCase(Locale.ROOT),
                new ExplanationDetails(explanation, cause, solution, example));
    }

    /** The longest matching pattern wins. */
    public Optional<ExplanationDetails> find(String errorMessage) {
        String normalized = errorMessage.toLowerCase(Locale.ROOT);

        ExplanationDetails best = null;
        int bestLength = 0;

        for (Map.Entry<String, ExplanationDetails> entry : rules.entrySet()) {
            String pattern = entry.getKey();
            if (normalized.contains(pattern) && pattern.length() > bestLength) {
                bestLength = pattern.length();
                best = entry.getValue();
            }
        }
        return Optional.ofNullable(best);
    }
}
package com.aiexplainer.backend;

import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;

@Service
public class ErrorExplanationService {

    private final List<LanguageRules> languages;
    private final AIExplanationService aiExplanationService;

    public ErrorExplanationService(List<LanguageRules> languages,
                                   AIExplanationService aiExplanationService) {
        this.languages = languages;
        this.aiExplanationService = aiExplanationService;
    }

    public ErrorExplanationResponse explain(String language, String errorMessage) {

        if (language == null || language.isBlank()) {
            return message(language, "Please choose a language.");
        }
        if (errorMessage == null || errorMessage.isBlank()) {
            return message(language, "Please provide an error message.");
        }

        String key = language.trim().toLowerCase(Locale.ROOT);
        String cleaned = errorMessage.trim();

        LanguageRules rules = languages.stream()
                .filter(l -> l.supports(key))
                .findFirst()
                .orElse(null);

        if (rules == null) {
            return message(language,
                    "Sorry, this language is not supported yet. Supported: Java, Python, C++.");
        }

        ExplanationDetails details = rules.find(cleaned)
                .orElseGet(() -> aiExplanationService.explain(rules.displayName(), cleaned));

        return new ErrorExplanationResponse(rules.displayName(), details);
    }

    private ErrorExplanationResponse message(String language, String text) {
        return new ErrorExplanationResponse(language, new ExplanationDetails(text, "", "", ""));
    }
}

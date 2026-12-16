package com.aiexplainer.backend;

import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;

@Service
public class ErrorExplanationService {

    private final List<LanguageRules> languages;
    private final AIExplanationService aiExplanationService;

    public ErrorExplanationService(
            List<LanguageRules> languages,
            AIExplanationService aiExplanationService) {

        this.languages = languages;
        this.aiExplanationService = aiExplanationService;
    }

    public ErrorExplanationResponse explain(
            String language,
            String errorMessage,
            String sourceCode) {

        if (language == null || language.isBlank()) {
            return message(language, "Please choose a language.");
        }

        String cleaned = errorMessage == null ? "" : errorMessage.trim();

        String cleanedSourceCode =
                sourceCode == null ? "" : sourceCode.trim();

        if (cleaned.isEmpty() && cleanedSourceCode.isEmpty()) {
            return message(
                    language,
                    "Enter an error message or paste your source code first."
            );
        }

        String key = language.trim().toLowerCase(Locale.ROOT);

        LanguageRules rules = languages.stream()
                .filter(l -> l.supports(key))
                .findFirst()
                .orElse(null);

        if (rules == null) {
            return message(
                    language,
                    "Sorry, this language is not supported yet. "
                            + "Supported: Java, Python, C++."
            );
        }


        ExplanationDetails details;

        if (!cleanedSourceCode.isEmpty()) {
            // Source code is available: let AI analyse both inputs together.
            details = aiExplanationService.explain(
                    rules.displayName(),
                    cleaned,
                    cleanedSourceCode
            );

        } else {
            // Error-only requests can use built-in rules first.
            details = rules.find(cleaned)
                    .orElseGet(() -> aiExplanationService.explain(
                            rules.displayName(),
                            cleaned,
                            ""
                    ));
        }


        return new ErrorExplanationResponse(
                rules.displayName(),
                details
        );
    }

    private ErrorExplanationResponse message(
            String language,
            String text) {

        return new ErrorExplanationResponse(
                language,
                new ExplanationDetails(text, "", "", "")
        );
    }
}

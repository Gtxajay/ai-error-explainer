package com.aiexplainer.backend;

import java.util.Objects;

public class ErrorExplanationResponse {

    private final String language;
    private final ExplanationDetails details;

    public ErrorExplanationResponse(
            String language,
            ExplanationDetails details) {

        this.language = language;
        this.details = Objects.requireNonNull(details, "details must not be null");
    }

    public String getLanguage() {
        return language;
    }

    public String getExplanation() {
        return details.getExplanation();
    }

    public String getCause() {
        return details.getCause();
    }

    public String getSolution() {
        return details.getSolution();
    }

    public String getExample() {
        return details.getExample();
    }
}
package com.aiexplainer.backend;

public class ErrorExplanationResponse {

    private String language;
    private String explanation;

    public ErrorExplanationResponse(String language, String explanation) {
        this.language = language;
        this.explanation = explanation;
    }

    public String getLanguage() {
        return language;
    }

    public String getExplanation() {
        return explanation;
    }
}
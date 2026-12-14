package com.aiexplainer.backend;

public class ExplanationDetails {

    private final String explanation;
    private final String cause;
    private final String solution;
    private final String example;

    public ExplanationDetails(
            String explanation,
            String cause,
            String solution,
            String example) {

        this.explanation = explanation;
        this.cause = cause;
        this.solution = solution;
        this.example = example;
    }

    public String getExplanation() {
        return explanation;
    }

    public String getCause() {
        return cause;
    }

    public String getSolution() {
        return solution;
    }

    public String getExample() {
        return example;
    }
}
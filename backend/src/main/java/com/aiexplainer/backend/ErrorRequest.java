package com.aiexplainer.backend;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ErrorRequest {

    @NotBlank(message = "Programming language is required")
    private String language;

    @NotBlank(message = "Error message cannot be empty")
    @Size(max = 5000, message = "Error message is too long")
    private String errorMessage;

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
}
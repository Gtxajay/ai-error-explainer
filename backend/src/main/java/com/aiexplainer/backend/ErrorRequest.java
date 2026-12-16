
package com.aiexplainer.backend;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class ErrorRequest {

    @NotBlank(message = "Programming language is required")
    @Pattern(
            regexp = "(?i)^\\s*(java|python|py|c\\+\\+|cpp)\\s*$",
            message = "Unsupported language. Supported languages: Java, Python, C++."
    )
    private String language;

    @Size(max = 5000, message = "Error message is too long")
    private String errorMessage;

    // Optional source code. Maximum 20,000 characters.
    @Size(max = 20000, message = "Source code is too long")
    private String sourceCode;

    @AssertTrue(message = "Enter an error message or paste your source code first.")
    public boolean isAtLeastOneInputPresent() {
        return (errorMessage != null && !errorMessage.isBlank())
                || (sourceCode != null && !sourceCode.isBlank());
    }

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

    public String getSourceCode() {
        return sourceCode;
    }

    public void setSourceCode(String sourceCode) {
        this.sourceCode = sourceCode;
    }
}

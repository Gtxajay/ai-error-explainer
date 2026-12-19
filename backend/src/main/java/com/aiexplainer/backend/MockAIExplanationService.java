
package com.aiexplainer.backend;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(
        name = "gemini.enabled",
        havingValue = "false",
        matchIfMissing = true
)
public class MockAIExplanationService implements AIExplanationService {

    @Override
    public ExplanationDetails explain(
            String language,
            String errorMessage,
            String sourceCode
    ) {
        boolean hasError = errorMessage != null && !errorMessage.isBlank();
        boolean hasSource = sourceCode != null && !sourceCode.isBlank();

        if (!hasError && hasSource) {
            return new ExplanationDetails(
                    "[MOCK RESPONSE] Source code received for " + language + " analysis.",
                    "A real AI model will inspect your " + language + " code to identify the cause.",
                    "A real AI model will suggest step-by-step fixes for your code.",
                    ""
            );
        }

        String message = "[MOCK RESPONSE] This " + language
                + " error is not in our known error list: "
                + (errorMessage == null ? "" : errorMessage);

        if (hasSource) {
            message += "\nSource code was also provided for analysis.";
        }

        return new ExplanationDetails(
                message,
                "A real AI model will analyze the cause in a future version.",
                "A real AI model will suggest a fix in a future version.",
                ""
        );
    }
}

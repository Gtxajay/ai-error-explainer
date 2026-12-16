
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
        String message = "[MOCK RESPONSE] This " + language
                + " error is not in our known error list: "
                + errorMessage;

        if (sourceCode != null && !sourceCode.isBlank()) {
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

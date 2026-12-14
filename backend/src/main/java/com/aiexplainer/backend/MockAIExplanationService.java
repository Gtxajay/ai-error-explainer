package com.aiexplainer.backend;

import org.springframework.stereotype.Service;

@Service
public class MockAIExplanationService implements AIExplanationService {

    @Override
    public ExplanationDetails explain(String language, String errorMessage) {
        return new ExplanationDetails(
                "[MOCK RESPONSE] This " + language + " error is not in our known error list: "
                        + errorMessage,
                "A real AI model will analyze the cause in a future version.",
                "A real AI model will suggest a fix in a future version.",
                "");
    }
}

package com.aiexplainer.backend;

public interface AIExplanationService {

    ExplanationDetails explain(
            String language,
            String errorMessage,
            String sourceCode);
}

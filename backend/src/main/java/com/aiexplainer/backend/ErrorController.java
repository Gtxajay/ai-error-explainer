
package com.aiexplainer.backend;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
public class ErrorController {

    private final ErrorExplanationService errorService;

    public ErrorController(ErrorExplanationService errorService) {
        this.errorService = errorService;
    }

    @PostMapping("/api/errors/explain")
    public ErrorExplanationResponse explainError(
            @RequestBody @Valid ErrorRequest request) {

        return errorService.explain(
                request.getLanguage(),
                request.getErrorMessage(),
                request.getSourceCode()
        );
    }
}

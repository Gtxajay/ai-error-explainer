package com.aiexplainer.backend;

import org.springframework.web.bind.annotation.*;

@RestController
public class ErrorController {

    private final ErrorExplanationService errorService;

    public ErrorController(ErrorExplanationService errorService) {
        this.errorService = errorService;
    }

    @PostMapping("/api/errors/explain")
    public ErrorExplanationResponse explainError(
            @RequestBody @jakarta.validation.Valid ErrorRequest request) {

        return errorService.explain(
                request.getLanguage(),
                request.getErrorMessage()
        );
    }
}
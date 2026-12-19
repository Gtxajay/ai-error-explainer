package com.aiexplainer.backend;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({ ErrorController.class, HealthController.class })
class ApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ErrorExplanationService errorExplanationService;

    @Test
    void healthEndpointShouldReturnUpAndExpectedJson() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.message").value("AI Error Explainer backend is running!"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "Java", "Python", "C++" })
    void explainShouldReturn200ForValidLanguages(String language) throws Exception {
        ExplanationDetails details = new ExplanationDetails(
                "Explanation for " + language,
                "Cause for " + language,
                "1. Fix it",
                "code();"
        );
        when(errorExplanationService.explain(eq(language), eq("some error"), eq("")))
                .thenReturn(new ErrorExplanationResponse(language, details));

        String body = """
                {"language":"%s","errorMessage":"some error","sourceCode":""}
                """.formatted(language);

        mockMvc.perform(post("/api/errors/explain")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.language").value(language))
                .andExpect(jsonPath("$.explanation").value("Explanation for " + language))
                .andExpect(jsonPath("$.cause").value("Cause for " + language))
                .andExpect(jsonPath("$.solution").value("1. Fix it"))
                .andExpect(jsonPath("$.example").value("code();"));

        verify(errorExplanationService).explain(language, "some error", "");
    }

    @ParameterizedTest
    @ValueSource(strings = { "Java", "Python", "C++" })
    void explainShouldReturn200ForSourceCodeOnly(String language) throws Exception {
        ExplanationDetails details = new ExplanationDetails(
                "Source explanation for " + language,
                "Source cause",
                "1. Fix code",
                "fixed();"
        );
        when(errorExplanationService.explain(eq(language), eq(""), eq("int x = 1")))
                .thenReturn(new ErrorExplanationResponse(language, details));

        String body = """
                {"language":"%s","errorMessage":"","sourceCode":"int x = 1"}
                """.formatted(language);

        mockMvc.perform(post("/api/errors/explain")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.language").value(language))
                .andExpect(jsonPath("$.explanation").value("Source explanation for " + language));

        verify(errorExplanationService).explain(language, "", "int x = 1");
    }

    @Test
    void explainShouldReturn200WhenBothErrorMessageAndSourceCodeAreProvided() throws Exception {
        ExplanationDetails details = new ExplanationDetails(
                "Combined explanation",
                "Combined cause",
                "1. Fix both",
                "fixed();"
        );
        when(errorExplanationService.explain("Java", "';' expected", "int x = 1"))
                .thenReturn(new ErrorExplanationResponse("Java", details));

        mockMvc.perform(post("/api/errors/explain")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"language\":\"Java\",\"errorMessage\":\"';' expected\",\"sourceCode\":\"int x = 1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.language").value("Java"))
                .andExpect(jsonPath("$.explanation").value("Combined explanation"));

        verify(errorExplanationService).explain("Java", "';' expected", "int x = 1");
    }

    @Test
    void explainShouldRejectEmptyObjectAndBlankInputsWith400() throws Exception {
        mockMvc.perform(post("/api/errors/explain")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Enter an error message or paste your source code first."));

        mockMvc.perform(post("/api/errors/explain")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"language\":\"Java\",\"errorMessage\":\"   \",\"sourceCode\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Enter an error message or paste your source code first."));

        verifyNoInteractions(errorExplanationService);
    }

    @Test
    void explainShouldAccept5000CharErrorMessageAndReject5001Chars() throws Exception {
        String valid5000 = "e".repeat(5000);
        when(errorExplanationService.explain("Java", valid5000, null))
                .thenReturn(new ErrorExplanationResponse(
                        "Java", new ExplanationDetails("ok", "c", "s", "ex")));

        mockMvc.perform(post("/api/errors/explain")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"language\":\"Java\",\"errorMessage\":\"" + valid5000 + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.explanation").value("ok"));

        String invalid5001 = "e".repeat(5001);
        mockMvc.perform(post("/api/errors/explain")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"language\":\"Java\",\"errorMessage\":\"" + invalid5001 + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Error message is too long"));
    }

    @Test
    void explainShouldAccept20000CharSourceCodeAndReject20001Chars() throws Exception {
        String valid20000 = "c".repeat(20000);
        when(errorExplanationService.explain("Java", null, valid20000))
                .thenReturn(new ErrorExplanationResponse(
                        "Java", new ExplanationDetails("ok", "c", "s", "ex")));

        mockMvc.perform(post("/api/errors/explain")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"language\":\"Java\",\"sourceCode\":\"" + valid20000 + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.explanation").value("ok"));

        String invalid20001 = "c".repeat(20001);
        mockMvc.perform(post("/api/errors/explain")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"language\":\"Java\",\"sourceCode\":\"" + invalid20001 + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Source code is too long"));
    }

    @Test
    void explainShouldRejectUnsupportedAndBlankLanguageWith400() throws Exception {
        mockMvc.perform(post("/api/errors/explain")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"language\":\"Rust\",\"errorMessage\":\"borrow error\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Unsupported language. Supported languages: Java, Python, C++."));

        mockMvc.perform(post("/api/errors/explain")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"language\":\"\",\"errorMessage\":\"some error\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Programming language is required"));

        verifyNoInteractions(errorExplanationService);
    }

    @Test
    void explainShouldReturn400ForMalformedJson() throws Exception {
        mockMvc.perform(post("/api/errors/explain")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bad json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("The request body is not valid JSON."));

        verifyNoInteractions(errorExplanationService);
    }

    @Test
    void explainShouldReturn405ForUnsupportedHttpMethod() throws Exception {
        mockMvc.perform(get("/api/errors/explain"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.message").value("Method Not Allowed"));

        verifyNoInteractions(errorExplanationService);
    }

    @Test
    void explainShouldReturn415ForUnsupportedContentType() throws Exception {
        mockMvc.perform(post("/api/errors/explain")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("{\"language\":\"Java\",\"errorMessage\":\"err\"}"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415))
                .andExpect(jsonPath("$.message").value("Unsupported Media Type"));

        verifyNoInteractions(errorExplanationService);
    }

    @Test
    void explainShouldReturn503WhenAiProviderIsUnavailable() throws Exception {
        String providerMessage = "The AI service is busy right now. Please try again in a minute.";
        when(errorExplanationService.explain(anyString(), anyString(), anyString()))
                .thenThrow(new AiProviderUnavailableException(providerMessage));

        mockMvc.perform(post("/api/errors/explain")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"language\":\"Java\",\"errorMessage\":\"err\",\"sourceCode\":\"\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message").value(providerMessage));
    }

    @Test
    void explainShouldReturn500WithGenericMessageOnUnexpectedException() throws Exception {
        when(errorExplanationService.explain(anyString(), anyString(), anyString()))
                .thenThrow(new RuntimeException("sensitive internal detail"));

        mockMvc.perform(post("/api/errors/explain")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"language\":\"Java\",\"errorMessage\":\"err\",\"sourceCode\":\"\"}"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Something went wrong on the server. Please try again."));
    }
}

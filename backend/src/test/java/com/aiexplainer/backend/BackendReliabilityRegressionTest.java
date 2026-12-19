package com.aiexplainer.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServiceUnavailable;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.lang.reflect.Method;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.ObjectMapper;

class BackendReliabilityRegressionTest {

    private static final String GEMINI_ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-test:generateContent";

    @Test
    void errorExplanationResponseShouldRejectNullDetails() {
        NullPointerException ex = assertThrows(NullPointerException.class,
                () -> new ErrorExplanationResponse("Java", null));

        assertEquals("details must not be null", ex.getMessage());
    }

    @Test
    void globalExceptionHandlerShouldSelectValidationErrorDeterministically() throws Exception {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        Method method = ErrorController.class.getMethod("explainError", ErrorRequest.class);
        MethodParameter param = new MethodParameter(method, 0);

        FieldError errLang = new FieldError("errorRequest", "language", "Programming language is required");
        FieldError errInput = new FieldError("errorRequest", "atLeastOneInputPresent", "Enter an error message or paste your source code first.");

        BeanPropertyBindingResult bindingA = new BeanPropertyBindingResult(new ErrorRequest(), "errorRequest");
        bindingA.addError(errLang);
        bindingA.addError(errInput);

        BeanPropertyBindingResult bindingB = new BeanPropertyBindingResult(new ErrorRequest(), "errorRequest");
        bindingB.addError(errInput);
        bindingB.addError(errLang);

        ResponseEntity<ErrorResponse> resA = handler.handleValidationError(new MethodArgumentNotValidException(param, bindingA));
        ResponseEntity<ErrorResponse> resB = handler.handleValidationError(new MethodArgumentNotValidException(param, bindingB));

        assertEquals(HttpStatus.BAD_REQUEST, resA.getStatusCode());
        assertEquals(resA.getBody().getMessage(), resB.getBody().getMessage());
        assertEquals("Enter an error message or paste your source code first.", resA.getBody().getMessage());
    }

    @Test
    void geminiServiceShouldRejectInvalidReadTimeoutAndTotalBudget() {
        ObjectMapper mapper = new ObjectMapper();
        RestClient client = RestClient.builder().build();

        assertThrows(IllegalArgumentException.class,
                () -> new GeminiAIExplanationService(mapper, "test-key", "gemini-test", 0, 2048));
        assertThrows(IllegalArgumentException.class,
                () -> new GeminiAIExplanationService(mapper, "test-key", "gemini-test", -1, 2048));
        assertThrows(IllegalArgumentException.class,
                () -> new GeminiAIExplanationService(client, mapper, "test-key", "gemini-test", 15_000, 2048, 0L, System::nanoTime, ms -> {}));
        assertThrows(IllegalArgumentException.class,
                () -> new GeminiAIExplanationService(client, mapper, "test-key", "gemini-test", 15_000, 2048, -100L, System::nanoTime, ms -> {}));
    }

    @Test
    void geminiServiceShouldRetryTemporaryErrorWithinBudgetAndSucceed() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        AtomicLong clockNanos = new AtomicLong(0L);

        GeminiAIExplanationService service = new GeminiAIExplanationService(
                builder.build(),
                new ObjectMapper(),
                "test-key",
                "gemini-test",
                15_000,
                2048,
                45_000L,
                clockNanos::get,
                ms -> clockNanos.addAndGet(TimeUnit.MILLISECONDS.toNanos(ms))
        );

        String okBody = """
                {
                  "candidates": [{
                    "finishReason": "STOP",
                    "content": {
                      "parts": [{
                        "text": "{\\"explanation\\":\\"Fixed\\",\\"cause\\":\\"Missing ;\\",\\"solution\\":\\"1. Add ;\\",\\"example\\":\\"int x = 1;\\"}"
                      }]
                    }
                  }]
                }
                """;

        server.expect(requestTo(GEMINI_ENDPOINT)).andExpect(method(HttpMethod.POST)).andRespond(withServiceUnavailable());
        server.expect(requestTo(GEMINI_ENDPOINT)).andExpect(method(HttpMethod.POST)).andRespond(withSuccess(okBody, MediaType.APPLICATION_JSON));

        ExplanationDetails details = service.explain("Java", "';' expected", "");

        assertEquals("Fixed", details.getExplanation());
        server.verify();
    }

    @Test
    void geminiServiceShouldNotRetryWhenRemainingBudgetCannotCoverNextRequest() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        AtomicLong clockNanos = new AtomicLong(0L);

        // Next attempt needs 1000ms delay + 5000ms connect + 15000ms read = 21000ms; 20500ms is insufficient.
        GeminiAIExplanationService service = new GeminiAIExplanationService(
                builder.build(),
                new ObjectMapper(),
                "test-key",
                "gemini-test",
                15_000,
                2048,
                20_500L,
                clockNanos::get,
                ms -> clockNanos.addAndGet(TimeUnit.MILLISECONDS.toNanos(ms))
        );

        server.expect(requestTo(GEMINI_ENDPOINT)).andExpect(method(HttpMethod.POST)).andRespond(withServiceUnavailable());

        assertThrows(AiProviderUnavailableException.class,
                () -> service.explain("Java", "';' expected", ""));

        server.verify();
    }

    @Test
    void geminiServiceShouldNotRetryIfDeadlineExpiresDuringSleep() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        AtomicLong clockNanos = new AtomicLong(0L);

        // Budget is 22000ms (>= 21000ms before sleep), but sleep overshoots by 2500ms leaving 19500ms (< 20000ms).
        GeminiAIExplanationService service = new GeminiAIExplanationService(
                builder.build(),
                new ObjectMapper(),
                "test-key",
                "gemini-test",
                15_000,
                2048,
                22_000L,
                clockNanos::get,
                ms -> clockNanos.addAndGet(TimeUnit.MILLISECONDS.toNanos(ms + 1_500L))
        );

        server.expect(requestTo(GEMINI_ENDPOINT)).andExpect(method(HttpMethod.POST)).andRespond(withServiceUnavailable());

        assertThrows(AiProviderUnavailableException.class,
                () -> service.explain("Java", "';' expected", ""));

        server.verify();
    }

    @Test
    void mockServiceShouldHandleSourceCodeOnlyErrorOnlyAndCombinedInputs() {
        MockAIExplanationService mock = new MockAIExplanationService();

        ExplanationDetails sourceOnly = mock.explain("Python", "", "print(x)");
        assertEquals("[MOCK RESPONSE] Source code received for Python analysis.", sourceOnly.getExplanation());

        ExplanationDetails errorOnly = mock.explain("Java", "custom error", "");
        assertEquals("[MOCK RESPONSE] This Java error is not in our known error list: custom error", errorOnly.getExplanation());

        ExplanationDetails combined = mock.explain("C++", "custom error", "int main() {}");
        assertEquals("[MOCK RESPONSE] This C++ error is not in our known error list: custom error\nSource code was also provided for analysis.",
                combined.getExplanation());
    }
}

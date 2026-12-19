package com.aiexplainer.backend;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

@Service
@ConditionalOnProperty(
        name = "gemini.enabled",
        havingValue = "true"
)
public class GeminiAIExplanationService implements AIExplanationService {

    private static final Logger log =
            LoggerFactory.getLogger(GeminiAIExplanationService.class);

    private static final String MSG_BUSY =
            "The AI service is busy right now. Please try again in a minute.";

    private static final String MSG_FAILED =
            "The AI service could not answer right now. Please try again later.";

    private static final String MSG_UNREADABLE =
            "The AI service sent an answer that could not be read. Please try again.";

    private static final int MAX_ATTEMPTS = 2;
    private static final int CONNECT_TIMEOUT_MS = 5000;
    private static final long DEFAULT_MAX_TOTAL_BUDGET_MS = 45_000L;

    @FunctionalInterface
    interface Sleeper {
        void sleep(long millis) throws InterruptedException;
    }

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String model;
    private final int maxOutputTokens;
    private final int readTimeoutMs;
    private final long maxTotalBudgetMs;
    private final LongSupplier nanoTimeSource;
    private final Sleeper sleeper;

    @org.springframework.beans.factory.annotation.Autowired
    public GeminiAIExplanationService(
            ObjectMapper objectMapper,
            @Value("${gemini.api-key:}") String apiKey,
            @Value("${gemini.model:gemini-3.5-flash-lite}") String model,
            @Value("${gemini.read-timeout-ms:15000}") int readTimeoutMs,
            @Value("${gemini.max-output-tokens:2048}") int maxOutputTokens) {
        this(
                buildRestClient(validateReadTimeout(readTimeoutMs)),
                objectMapper,
                apiKey,
                model,
                readTimeoutMs,
                maxOutputTokens,
                DEFAULT_MAX_TOTAL_BUDGET_MS,
                System::nanoTime,
                Thread::sleep
        );
    }

    GeminiAIExplanationService(
            RestClient restClient,
            ObjectMapper objectMapper,
            String apiKey,
            String model,
            int readTimeoutMs,
            int maxOutputTokens,
            long maxTotalBudgetMs,
            LongSupplier nanoTimeSource,
            Sleeper sleeper) {

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "gemini.enabled=true but GEMINI_API_KEY is not set. "
                            + "Set the key, or set GEMINI_ENABLED=false to use the mock.");
        }
        validateReadTimeout(readTimeoutMs);
        if (maxTotalBudgetMs <= 0) {
            throw new IllegalArgumentException("maxTotalBudgetMs must be positive");
        }

        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.model = model;
        this.readTimeoutMs = readTimeoutMs;
        this.maxOutputTokens = maxOutputTokens;
        this.maxTotalBudgetMs = maxTotalBudgetMs;
        this.nanoTimeSource = nanoTimeSource;
        this.sleeper = sleeper;
    }

    private static int validateReadTimeout(int readTimeoutMs) {
        if (readTimeoutMs <= 0) {
            throw new IllegalArgumentException("gemini.read-timeout-ms must be positive");
        }
        return readTimeoutMs;
    }

    private static RestClient buildRestClient(int readTimeoutMs) {
        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(CONNECT_TIMEOUT_MS);
        factory.setReadTimeout(readTimeoutMs);

        return RestClient.builder()
                .requestFactory(factory)
                .build();
    }

    @Override
    public ExplanationDetails explain(
            String language,
            String errorMessage,
            String sourceCode) {

        Map<String, Object> requestBody = Map.of(
                "systemInstruction", Map.of(
                        "parts", List.of(
                                Map.of("text", AiPrompt.INSTRUCTIONS)
                        )
                ),
                "contents", List.of(
                        Map.of("parts", List.of(
                                Map.of(
                                        "text",
                                        AiPrompt.userMessage(
                                                language,
                                                errorMessage,
                                                sourceCode
                                        )
                                )
                        ))
                ),
                "generationConfig", Map.of(
                        "responseMimeType", "application/json",
                        "temperature", 0.2,
                        "maxOutputTokens", maxOutputTokens
                )
        );

        String endpoint =
                "https://generativelanguage.googleapis.com/v1beta/models/"
                        + model + ":generateContent";

        long deadlineNanos = nanoTimeSource.getAsLong()
                + TimeUnit.MILLISECONDS.toNanos(maxTotalBudgetMs);

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            if (attempt > 1 && !hasBudgetForAttempt(deadlineNanos)) {
                throw new AiProviderUnavailableException(MSG_BUSY);
            }

            try {
                JsonNode response = restClient.post()
                        .uri(endpoint)
                        .header("x-goog-api-key", apiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(requestBody)
                        .retrieve()
                        .body(JsonNode.class);

                return parseExplanation(extractText(response));

            } catch (RestClientResponseException e) {
                int status = e.getStatusCode().value();

                log.warn("Gemini ({}) returned HTTP {} on attempt {}: {}",
                        model, status, attempt,
                        shorten(e.getResponseBodyAsString()));

                boolean temporaryError = status == 429 || status == 503;

                if (temporaryError && attempt < MAX_ATTEMPTS
                        && hasBudgetToRetry(attempt, deadlineNanos)) {
                    waitBeforeRetry(attempt);
                    if (!hasBudgetForAttempt(deadlineNanos)) {
                        throw new AiProviderUnavailableException(MSG_BUSY, e);
                    }
                    continue;
                }

                throw new AiProviderUnavailableException(
                        temporaryError ? MSG_BUSY : MSG_FAILED, e);

            } catch (RestClientException e) {
                log.warn("Gemini ({}) request failed: {}", model, e.getMessage());
                throw new AiProviderUnavailableException(MSG_FAILED, e);
            }
        }

        throw new AiProviderUnavailableException(MSG_FAILED);
    }

    private boolean hasBudgetToRetry(int attempt, long deadlineNanos) {
        long delayMs = 1000L * (1L << (attempt - 1));
        long requiredMs = delayMs + CONNECT_TIMEOUT_MS + readTimeoutMs;
        long remainingMs = TimeUnit.NANOSECONDS
                .toMillis(deadlineNanos - nanoTimeSource.getAsLong());
        return remainingMs >= requiredMs;
    }

    private boolean hasBudgetForAttempt(long deadlineNanos) {
        long remainingMs = TimeUnit.NANOSECONDS
                .toMillis(deadlineNanos - nanoTimeSource.getAsLong());
        return remainingMs >= (long) CONNECT_TIMEOUT_MS + readTimeoutMs;
    }

    private void waitBeforeRetry(int attempt) {
        long delay = 1000L * (1L << (attempt - 1));

        try {
            sleeper.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AiProviderUnavailableException(MSG_FAILED, e);
        }
    }

    private String extractText(JsonNode response) {

        if (response == null) {
            log.warn("Gemini ({}) returned an empty body", model);
            throw new AiProviderUnavailableException(MSG_FAILED);
        }

        JsonNode candidate = response.path("candidates").path(0);
        String finishReason = candidate.path("finishReason").asString("");
        JsonNode parts = candidate.path("content").path("parts");

        StringBuilder generatedText = new StringBuilder();

        if (parts.isArray()) {
            for (JsonNode part : parts) {
                if (part.hasNonNull("text")) {
                    generatedText.append(part.get("text").asString(""));
                }
            }
        }

        if (generatedText.isEmpty()) {
            log.warn("Gemini ({}) returned no text. finishReason={}, blockReason={}",
                    model,
                    finishReason,
                    response.path("promptFeedback")
                            .path("blockReason").asString(""));

            throw new AiProviderUnavailableException(MSG_FAILED);
        }

        if ("MAX_TOKENS".equals(finishReason)) {
    log.warn("Gemini ({}) answer was cut off at {} tokens.",
            model, maxOutputTokens);

    throw new AiProviderUnavailableException(MSG_UNREADABLE);
}
        return generatedText.toString();
    }

    private ExplanationDetails parseExplanation(String text) {

        try {
            JsonNode result = objectMapper.readTree(stripCodeFence(text));

            String explanation = result.path("explanation").asString("");

            if (explanation.isBlank()) {
                log.warn("Gemini ({}) JSON had no explanation", model);
                throw new AiProviderUnavailableException(MSG_UNREADABLE);
            }

            return new ExplanationDetails(
                    explanation,
                    result.path("cause").asString(""),
                    result.path("solution").asString(""),
                    result.path("example").asString("")
            );

        } catch (JacksonException e) {
            log.warn("Gemini ({}) answer was not valid JSON: {}",
                    model, e.getMessage());

            throw new AiProviderUnavailableException(MSG_UNREADABLE, e);
        }
    }

    private String stripCodeFence(String text) {
        String t = text.trim();

        if (t.startsWith("```")) {
            int firstNewline = t.indexOf('\n');

            if (firstNewline != -1) {
                t = t.substring(firstNewline + 1);
            }

            if (t.endsWith("```")) {
                t = t.substring(0, t.length() - 3);
            }
        }

        return t.trim();
    }

    private String shorten(String body) {
        if (body == null) {
            return "";
        }

        String oneLine = body.replaceAll("\\s+", " ").trim();

        return oneLine.length() > 300
                ? oneLine.substring(0, 300) + "..."
                : oneLine;
    }
}
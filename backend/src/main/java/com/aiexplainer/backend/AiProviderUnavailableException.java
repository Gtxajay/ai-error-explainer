package com.aiexplainer.backend;

/**
 * Thrown when the AI provider cannot give a usable answer
 * (timeout, rate limit, server error, unreadable reply).
 *
 * The message is shown to the user, so keep it free of internal details.
 * The technical reason goes in the cause and in the log.
 */
public class AiProviderUnavailableException extends RuntimeException {

    public AiProviderUnavailableException(String message) {
        super(message);
    }

    public AiProviderUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
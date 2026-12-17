package com.cyb3rcr4t.aigateway.llm;

public class LlmTransientException extends RuntimeException {

    public LlmTransientException(String message, Throwable cause) {
        super(message, cause);
    }

    public LlmTransientException(String message) {
        super(message);
    }
}

package com.example.aviation.exception;

public class ClientRateLimitExceededException extends RuntimeException {
    public ClientRateLimitExceededException(String message) {
        super(message);
    }
}

package com.example.aviation.exception;

public class InvalidIcaoException extends RuntimeException {
    public InvalidIcaoException(String message) {
        super(message);
    }
}

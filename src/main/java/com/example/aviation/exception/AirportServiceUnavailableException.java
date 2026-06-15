package com.example.aviation.exception;

public class AirportServiceUnavailableException extends RuntimeException {
    public AirportServiceUnavailableException(String message) {
        super(message);
    }
}

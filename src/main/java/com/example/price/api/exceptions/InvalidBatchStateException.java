package com.example.price.api.exceptions;

public class InvalidBatchStateException extends RuntimeException {
    public InvalidBatchStateException(String message) { super(message); }
}

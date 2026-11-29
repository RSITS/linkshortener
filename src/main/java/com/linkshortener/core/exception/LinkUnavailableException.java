package com.linkshortener.core.exception;

public class LinkUnavailableException extends RuntimeException {
    public LinkUnavailableException(String message) {
        super(message);
    }
}
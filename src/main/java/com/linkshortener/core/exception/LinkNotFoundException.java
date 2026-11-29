package com.linkshortener.core.exception;

public class LinkNotFoundException extends RuntimeException {
    public LinkNotFoundException(String code) {
        super("Ссылка с кодом '" + code + "' не найдена");
    }
}
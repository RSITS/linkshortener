package com.linkshortener.core.service;

public record RedirectResult(String originalUrl, boolean browserOpened, boolean limitJustReached) { }
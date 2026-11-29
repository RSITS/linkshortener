package com.linkshortener.core.service;

import com.linkshortener.core.exception.ValidationException;
import com.linkshortener.core.validation.UrlValidator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UrlValidatorTest {

    @Test
    void acceptsHttpAndHttps() {
        assertEquals("http://example.com", UrlValidator.validate("http://example.com", 2048));
        assertEquals("https://example.com/path?q=1", UrlValidator.validate("https://example.com/path?q=1", 2048));
    }

    @Test
    void trimsWhitespace() {
        assertEquals("https://example.com", UrlValidator.validate("  https://example.com  ", 2048));
    }

    @Test
    void rejectsBlank() {
        assertThrows(ValidationException.class, () -> UrlValidator.validate("   ", 2048));
    }

    @Test
    void rejectsNonHttpScheme() {
        assertThrows(ValidationException.class, () -> UrlValidator.validate("ftp://example.com", 2048));
    }

    @Test
    void rejectsMissingHost() {
        assertThrows(ValidationException.class, () -> UrlValidator.validate("https://", 2048));
    }

    @Test
    void rejectsTooLongUrl() {
        assertThrows(ValidationException.class, () -> UrlValidator.validate("https://example.com", 10));
    }

    @Test
    void rejectsMalformedUrl() {
        assertThrows(ValidationException.class, () -> UrlValidator.validate("https://exa mple.com", 2048));
    }
}
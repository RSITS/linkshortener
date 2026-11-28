package com.linkshortener.core.generator;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HashCodeGeneratorTest {

    private final HashCodeGenerator generator = new HashCodeGenerator(6);
    private final String url = "https://www.baeldung.com/java-9-http-client";
    private final long now = 1_700_000_000_000L; // фиксированный "момент времени" для тестов

    @Test
    void codeHasConfiguredLengthAndBase62Alphabet() {
        String code = generator.generate(url, UUID.randomUUID(), now, 0);
        assertEquals(6, code.length());
        assertTrue(code.matches("[0-9A-Za-z]{6}"), "Недопустимые символы в коде: " + code);
    }

    @Test
    void sameInputProducesSameCode() {
        UUID user = UUID.randomUUID();
        assertEquals(generator.generate(url, user, now, 0),
                generator.generate(url, user, now, 0));
    }

    @Test
    void differentUsersGetDifferentCodesForSameUrl() {
        String code1 = generator.generate(url, UUID.randomUUID(), now, 0);
        String code2 = generator.generate(url, UUID.randomUUID(), now, 0);
        assertNotEquals(code1, code2, "Разные пользователи получили одинаковый код");
    }

    @Test
    void nonceChangesCode() {
        UUID user = UUID.randomUUID();
        assertNotEquals(generator.generate(url, user, now, 0),
                generator.generate(url, user, now, 1));
    }

    @Test
    void thousandCodesForSameUrlAreUnique() {
        UUID user = UUID.randomUUID();
        Set<String> codes = new HashSet<>();
        for (int nonce = 0; nonce < 1000; nonce++) {
            codes.add(generator.generate(url, user, now, nonce));
        }
        assertEquals(1000, codes.size(), "Обнаружены коллизии среди 1000 кодов");
    }
}
package com.linkshortener.core.generator;

import com.linkshortener.core.exception.ValidationException;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;

public final class HashCodeGenerator implements ShortCodeGenerator {

    private static final char[] ALPHABET =
            "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz".toCharArray();
    private static final BigInteger BASE = BigInteger.valueOf(ALPHABET.length); // 62

    private final int codeLength;

    public HashCodeGenerator(int codeLength) {
        if (codeLength < 4 || codeLength > 10) {
            throw new ValidationException("Длина кода должна быть в диапазоне 4..10, получено: " + codeLength);
        }
        this.codeLength = codeLength;
    }

    @Override
    public String generate(String originalUrl, UUID ownerUuid, long createdAtMillis, int nonce) {
        String input = originalUrl + "|" + ownerUuid + "|" + createdAtMillis + "|" + nonce;
        byte[] hash = sha256(input);
        return toBase62(hash);
    }

    private byte[] sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return digest.digest(input.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 недоступен в этой JVM", e);
        }
    }

    private String toBase62(byte[] hash) {
        BigInteger number = new BigInteger(1, hash); // 1 = трактуем байты как положительное число
        StringBuilder code = new StringBuilder(codeLength);
        for (int i = 0; i < codeLength; i++) {
            BigInteger[] divRem = number.divideAndRemainder(BASE);
            code.append(ALPHABET[divRem[1].intValue()]); // остаток 0..61 -> символ алфавита
            number = divRem[0];                          // продолжаем с частным
        }
        return code.toString();
    }
}
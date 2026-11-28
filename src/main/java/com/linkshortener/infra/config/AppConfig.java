package com.linkshortener.infra.config;

import com.linkshortener.core.exception.ValidationException;
import java.io.InputStream;
import java.util.Properties;

public class AppConfig {
    private final Properties properties;

    public AppConfig() {
        this.properties = new Properties();
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("application.properties")) {
            if (input == null) {
                throw new IllegalStateException("Не удалось найти файл application.properties");
            }
            properties.load(input);
        } catch (Exception e) {
            throw new RuntimeException("Ошибка при загрузке конфигурации", e);
        }
    }

    private int getInt(String key, String defaultValue) {
        String raw = properties.getProperty(key, defaultValue).trim();
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new ValidationException("Параметр '" + key + "' должен быть целым числом, получено: '" + raw + "'");
        }
    }

    public int getTtlSeconds() {
        return getInt("link.ttl.seconds", "86400");
    }

    public String getBaseUrl() {
        return properties.getProperty("link.base.url", "clck.ru/");
    }

    public int getDefaultMaxClicks() {
        return getInt("link.default.max.clicks", "0");
    }

    public String getUserStorageFile() {
        return properties.getProperty("user.storage.file", "user.json");
    }

    public int getCodeLength() {
        return getInt("link.code.length", "6");
    }

    public String getLinkStorageFile() {
        return properties.getProperty("link.storage.file", "links.json");
    }

    public String getNotificationStorageFile() {
        return properties.getProperty("notification.storage.file", "notifications.json");
    }

    public int getCleanupIntervalSeconds() {
        return getInt("cleanup.interval.seconds", "60");
    }

    public int getMaxUrlLength() {
        return getInt("link.max.url.length", "2048");
    }

    public String getStorageDir() {
        return properties.getProperty("storage.dir", "data");
    }
}
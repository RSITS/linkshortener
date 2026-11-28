package com.linkshortener.infra.persistence;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.linkshortener.core.exception.StorageException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

final class JsonFileStore {

    private final Path file;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    JsonFileStore(Path file) {
        this.file = file;
    }

    <T> T read(Class<T> type) {
        if (!Files.exists(file)) {
            return null;
        }
        try {
            return gson.fromJson(Files.readString(file, StandardCharsets.UTF_8), type);
        } catch (IOException | RuntimeException e) {
            System.err.println("[storage] Файл " + file + " повреждён: " + e.getMessage()
                    + ". Начинаем с пустого хранилища.");
            backupCorruptedFile();
            return null;
        }
    }

    void write(Object data) {
        Path dir = file.toAbsolutePath().getParent();
        try {
            Files.createDirectories(dir);
            Path temp = Files.createTempFile(dir, "store-", ".tmp");
            Files.writeString(temp, gson.toJson(data), StandardCharsets.UTF_8);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new StorageException("Не удалось сохранить данные в файл: " + file, e);
        }
    }

    private void backupCorruptedFile() {
        try {
            Files.move(file, file.resolveSibling(file.getFileName() + ".corrupted"),
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.err.println("[storage] Не удалось сделать копию повреждённого файла: " + e.getMessage());
        }
    }
}
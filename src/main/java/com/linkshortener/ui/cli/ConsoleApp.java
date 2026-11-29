package com.linkshortener.ui.cli;

import com.linkshortener.core.exception.LinkNotFoundException;
import com.linkshortener.core.exception.LinkUnavailableException;
import com.linkshortener.core.exception.StorageException;
import com.linkshortener.core.exception.ValidationException;
import com.linkshortener.core.model.ShortLink;
import com.linkshortener.core.service.LinkService;
import com.linkshortener.core.service.RedirectResult;

import java.util.Scanner;

public final class ConsoleApp {

    private final LinkService linkService;
    private final String baseUrl;

    public ConsoleApp(LinkService linkService, String baseUrl) {
        this.linkService = linkService;
        this.baseUrl = baseUrl;
    }

    public void run() {
        Scanner scanner = new Scanner(System.in);
        System.out.println("Сервис сокращения ссылок. Введите help для списка команд.");
        while (true) {
            System.out.print("> ");
            if (!scanner.hasNextLine()) {
                break;
            }
            String line = scanner.nextLine().trim();
            if (line.isEmpty()) {
                continue;
            }
            String[] parts = line.split("\\s+");
            String command = parts[0].toLowerCase();
            try {
                switch (command) {
                    case "create" -> handleCreate(parts);
                    case "go" -> handleGo(parts);
                    case "help" -> printHelp();
                    case "exit" -> {
                        System.out.println("До встречи!");
                        return;
                    }
                    default -> System.out.println("Неизвестная команда: " + command + ". Введите help.");
                }
            } catch (ValidationException | LinkNotFoundException | LinkUnavailableException | StorageException e) {
                System.out.println("Ошибка: " + e.getMessage());
            }
        }
    }

    private void handleCreate(String[] parts) {
        if (parts.length < 2) {
            System.out.println("Использование: create <url> [max-clicks N]");
            return;
        }
        Integer maxClicks = null;
        for (int i = 2; i < parts.length; i++) {
            if ("max-clicks".equals(parts[i])) {
                if (i + 1 >= parts.length) {
                    System.out.println("После --max-clicks нужно число. Пример: create https://example.com --max-clicks 5");
                    return;
                }
                try {
                    maxClicks = Integer.parseInt(parts[i + 1]);
                } catch (NumberFormatException e) {
                    System.out.println("max-clicks должен быть целым числом, получено: " + parts[i + 1]);
                    return;
                }
                i++;
            } else {
                System.out.println("Неизвестный параметр: " + parts[i] + ". Использование: create <url> [max-clicks N]");
                return;
            }
        }
        ShortLink link = linkService.create(parts[1], maxClicks);
        System.out.println("Короткая ссылка: " + baseUrl + link.getCode());
        System.out.println("Переход: go click.ru/" + link.getCode() + " или go " + link.getCode());
    }

    private void handleGo(String[] parts) {
        if (parts.length != 2) {
            System.out.println("Использование: go <код или короткая ссылка>");
            return;
        }
        String code = parts[1].startsWith(baseUrl) ? parts[1].substring(baseUrl.length()) : parts[1];
        RedirectResult result = linkService.go(code);
        if (result.browserOpened()) {
            System.out.println("Открываю в браузере: " + result.originalUrl());
        } else {
            System.out.println("Браузер недоступен. Скопируйте ссылку вручную: " + result.originalUrl());
        }
        if (result.limitJustReached()) {
            System.out.println("Лимит переходов исчерпан — ссылка больше недоступна. Создайте новую командой create.");
        }
    }

    private void printHelp() {
        System.out.println("""
                Команды:
                  create <url> [max-clicks N]  — сократить ссылку (0 = безлимит)
                  go <код|короткая ссылка>       — перейти по ссылке
                  help                           — справка
                  exit                           — выход
                Примеры:
                  create https://habr.com/ru/feed/
                  create https://example.com max-clicks 3
                  go Ab3xK9
                """);
    }
}
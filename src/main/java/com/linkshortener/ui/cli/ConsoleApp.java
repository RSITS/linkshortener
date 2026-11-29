package com.linkshortener.ui.cli;

import com.linkshortener.core.exception.AccessDeniedException;
import com.linkshortener.core.exception.LinkNotFoundException;
import com.linkshortener.core.exception.LinkUnavailableException;
import com.linkshortener.core.exception.StorageException;
import com.linkshortener.core.exception.ValidationException;
import com.linkshortener.core.model.Notification;
import com.linkshortener.core.model.ShortLink;
import com.linkshortener.core.model.User;
import com.linkshortener.core.service.LinkService;
import com.linkshortener.core.service.NotificationService;
import com.linkshortener.core.service.RedirectResult;
import com.linkshortener.core.service.UserService;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;
import java.util.UUID;

public final class ConsoleApp {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private final LinkService linkService;
    private final NotificationService notificationService;
    private final UserService userService;
    private final String baseUrl;

    public ConsoleApp(LinkService linkService, NotificationService notificationService,
                      UserService userService, String baseUrl) {
        this.linkService = linkService;
        this.notificationService = notificationService;
        this.userService = userService;
        this.baseUrl = baseUrl;
    }

    public void run() {
        Scanner scanner = new Scanner(System.in);
        System.out.println("Сервис сокращения ссылок. Введите help для списка команд.");
        while (true) {
            showUnreadHint();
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
                    case "list" -> handleList();
                    case "info" -> handleInfo(parts);
                    case "delete" -> handleDelete(parts);
                    case "edit" -> handleEdit(parts);
                    case "user" -> handleUser(parts);
                    case "notifications" -> handleNotifications();
                    case "help" -> printHelp();
                    case "exit" -> {
                        System.out.println("До встречи!");
                        return;
                    }
                    default -> System.out.println("Неизвестная команда: " + command + ". Введите help.");
                }
            } catch (ValidationException | LinkNotFoundException | LinkUnavailableException
                     | AccessDeniedException | StorageException e) {
                System.out.println("Ошибка: " + e.getMessage());
            }
        }
    }

    private void showUnreadHint() {
        UUID current = userService.getCurrentUserUuid();
        if (current == null) {
            return;
        }
        int unread = notificationService.findUnread(current).size();
        if (unread > 0) {
            System.out.println("У вас " + unread + " непрочитанных уведомлений (команда notifications).");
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
                    System.out.println("После max-clicks нужно число. Пример: create https://example.com max-clicks 5");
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
        System.out.println("Переход: go " + link.getCode());
    }

    private void handleGo(String[] parts) {
        if (parts.length != 2) {
            System.out.println("Использование: go <код или короткая ссылка>");
            return;
        }
        RedirectResult result = linkService.go(normalizeCode(parts[1]));
        if (result.browserOpened()) {
            System.out.println("Открываю в браузере: " + result.originalUrl());
        } else {
            System.out.println("Браузер недоступен. Скопируйте ссылку вручную: " + result.originalUrl());
        }
        if (result.limitJustReached()) {
            System.out.println("Лимит переходов исчерпан — ссылка больше недоступна. Создайте новую командой create.");
        }
    }

    private void handleList() {
        List<ShortLink> my = linkService.listMyLinks();
        if (my.isEmpty()) {
            System.out.println("У вас пока нет ссылок.");
            return;
        }
        for (ShortLink link : my) {
            String clicks = link.getMaxClicks() == 0
                    ? link.getClickCount() + "/безлимит"
                    : link.getClickCount() + "/" + link.getMaxClicks();
            System.out.println(baseUrl + link.getCode()
                    + "  переходы: " + clicks
                    + "  статус: " + link.getStatus()
                    + "  истекает: " + formatMillis(link.getExpiresAtMillis()));
        }
    }

    private void handleInfo(String[] parts) {
        if (parts.length != 2) {
            System.out.println("Использование: info <код>");
            return;
        }
        ShortLink link = linkService.info(normalizeCode(parts[1]));
        System.out.println("Код: " + link.getCode());
        System.out.println("Короткая ссылка: " + baseUrl + link.getCode());
        System.out.println("Исходный URL: " + link.getOriginalUrl());
        System.out.println("Переходы: " + link.getClickCount()
                + "/" + (link.getMaxClicks() == 0 ? "безлимит" : link.getMaxClicks()));
        System.out.println("Статус: " + link.getStatus());
        System.out.println("Создана: " + formatMillis(link.getCreatedAtMillis()));
        System.out.println("Истекает: " + formatMillis(link.getExpiresAtMillis()));
    }

    private void handleDelete(String[] parts) {
        if (parts.length != 2) {
            System.out.println("Использование: delete <код>");
            return;
        }
        String code = normalizeCode(parts[1]);
        linkService.delete(code);
        System.out.println("Ссылка " + code + " удалена.");
    }

    private void handleEdit(String[] parts) {
        if (parts.length < 2) {
            System.out.println("Использование: edit <код> max-clicks N");
            return;
        }
        Integer maxClicks = null;
        for (int i = 2; i < parts.length; i++) {
            if ("max-clicks".equals(parts[i])) {
                if (i + 1 >= parts.length) {
                    System.out.println("После max-clicks нужно число. Пример: edit Ab3xK9 max-clicks 5");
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
                System.out.println("Неизвестный параметр: " + parts[i] + ". Использование: edit <код> max-clicks N");
                return;
            }
        }
        if (maxClicks == null) {
            System.out.println("Использование: edit <код> max-clicks N");
            return;
        }
        ShortLink link = linkService.editMaxClicks(normalizeCode(parts[1]), maxClicks);
        String limit = link.getMaxClicks() == 0 ? "безлимит" : String.valueOf(link.getMaxClicks());
        System.out.println("Лимит обновлён: " + link.getCode() + " -> " + limit);
        System.out.println("Статус: " + link.getStatus());
        if (link.isLimitReached()) {
            System.out.println("Лимит исчерпан — ссылка заблокирована. Повысьте лимит или создайте новую ссылку.");
        }
    }

    private void handleUser(String[] parts) {
        if (parts.length == 1) {
            UUID current = userService.getCurrentUserUuid();
            System.out.println(current == null
                    ? "Пользователь ещё не создан (появится при первом create)."
                    : "Текущий пользователь: " + current);
            return;
        }
        String sub = parts[1].toLowerCase();
        switch (sub) {
            case "new" -> {
                UUID uuid = userService.createNewUser();
                System.out.println("Создан новый пользователь: " + uuid);
            }
            case "switch" -> {
                if (parts.length != 3) {
                    System.out.println("Использование: user switch <uuid>");
                    return;
                }
                UUID uuid = parseUuid(parts[2]);
                userService.switchUser(uuid);
                System.out.println("Переключились на пользователя: " + uuid);
            }
            case "list" -> {
                List<User> all = userService.listUsers();
                if (all.isEmpty()) {
                    System.out.println("Пользователей пока нет.");
                    return;
                }
                UUID current = userService.getCurrentUserUuid();
                for (User u : all) {
                    System.out.println(u.getUuid() + (u.getUuid().equals(current) ? "  (текущий)" : ""));
                }
            }
            default -> System.out.println("Использование: user [new|switch <uuid>|list]");
        }
    }

    private void handleNotifications() {
        UUID current = userService.getCurrentUserUuid();
        if (current == null) {
            System.out.println("Уведомлений нет: вы ещё не создали ни одной ссылки.");
            return;
        }
        List<Notification> all = notificationService.findByUser(current);
        if (all.isEmpty()) {
            System.out.println("Уведомлений нет.");
            return;
        }
        for (Notification n : all) {
            System.out.println("[" + n.getType() + "] " + n.getMessage() + (n.isRead() ? "" : "  (новое)"));
        }
        notificationService.markAllRead(current);
    }

    private UUID parseUuid(String text) {
        try {
            return UUID.fromString(text);
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Некорректный UUID: " + text);
        }
    }

    private String normalizeCode(String input) {
        return input.startsWith(baseUrl) ? input.substring(baseUrl.length()) : input;
    }

    private static String formatMillis(long millis) {
        return DATE_FORMAT.format(Instant.ofEpochMilli(millis));
    }

    private void printHelp() {
        System.out.println("""
                Команды:
                  create <url> [max-clicks N]    — сократить ссылку (0 = безлимит)
                  go <код|короткая ссылка>       — перейти по ссылке
                  list                           — мои ссылки
                  info <код>                     — подробности моей ссылки
                  delete <код>                   — удалить мою ссылку
                  edit <код> max-clicks N      — изменить лимит переходов
                  user                           — текущий пользователь
                  user new                       — создать нового пользователя
                  user switch <uuid>             — переключиться на пользователя
                  user list                      — список пользователей
                  notifications                  — мои уведомления (помечает прочитанными)
                  help                           — справка
                  exit                           — выход
                Пример работы с приложением:
                  create https://habr.com/ru/feed/
                  create https://example.com max-clicks 3
                  go Ab3xK9
                """);
    }
}
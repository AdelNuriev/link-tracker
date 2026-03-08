package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.dto.ReturningLinkResponse;
import backend.academy.linktracker.bot.model.CommandType;
import java.net.URL;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class TelegramBotCommandService {

    private final LinkService linkService;
    private final Map<String, BiFunction<Long, String, String>> commandHandlers;

    public TelegramBotCommandService(LinkService linkService) {
        this.linkService = linkService;
        this.commandHandlers = Map.of(
                CommandType.START.getCommandSyntax(), this::handleStart,
                CommandType.HELP.getCommandSyntax(), this::handleHelp,
                CommandType.TRACK.getCommandSyntax(), this::handleTrack,
                CommandType.UNTRACK.getCommandSyntax(), this::handleUntrack,
                CommandType.LIST.getCommandSyntax(), this::handleList);
    }

    public String handleCommand(Long chatId, String message) {
        log.debug("Обработка команды от {}: {}", chatId, message);

        String trimmedCommand = message.toLowerCase().trim();

        for (Map.Entry<String, BiFunction<Long, String, String>> entry : commandHandlers.entrySet()) {
            if (trimmedCommand.startsWith(entry.getKey())) {
                return entry.getValue().apply(chatId, message);
            }
        }

        return String.format("Неизвестная команда '%s'. Воспользуйтесь /help, чтобы узнать доступные команды", message);
    }

    private String handleStart(Long chatId, String message) {
        return "Добро пожаловать! Я бот для отслеживания ссылок. Используйте /help для списка команд.";
    }

    private String handleHelp(Long chatId, String message) {
        StringBuilder sb = new StringBuilder("Доступные команды:\n");
        for (CommandType type : CommandType.values()) {
            sb.append("• ")
                    .append(type.getCommandSyntax())
                    .append(" - ")
                    .append(type.getDescription())
                    .append("\n");
        }
        sb.append("\nИспользование:\n");
        sb.append("/track <ссылка> [теги через запятую]\n");
        sb.append("/untrack <ссылка>\n");
        sb.append("/list [тег]");
        return sb.toString();
    }

    private String handleTrack(Long chatId, String message) {
        String[] parts = message.split("\\s+", 3);
        if (parts.length < 2) {
            return "Использование: /track <ссылка> [теги через запятую]";
        }

        String url = parts[1];
        List<String> tags = parts.length > 2
                ? Arrays.stream(parts[2].split(","))
                        .map(String::trim)
                        .filter(t -> !t.isEmpty())
                        .collect(Collectors.toList())
                : List.of();

        if (!isValidUrl(url)) {
            return "Некорректная ссылка. Пожалуйста, отправьте валидный URL.";
        }

        if (linkService.isLinkTrackedByUser(chatId, url)) {
            return "Вы уже отслеживаете эту ссылку: " + url;
        }

        try {
            linkService.trackLink(chatId, url, tags);
            String tagsStr = tags.isEmpty() ? "без тегов" : "теги: " + String.join(", ", tags);
            return "Ссылка успешно добавлена: " + url + " (" + tagsStr + ")";
        } catch (Exception e) {
            log.error("Ошибка при добавлении ссылки для {}: {}", chatId, url, e);
            return "Произошла ошибка при добавлении ссылки. Попробуйте позже.";
        }
    }

    private String handleUntrack(Long chatId, String message) {
        String[] parts = message.split("\\s+", 2);
        if (parts.length < 2) {
            return "Использование: /untrack <ссылка>";
        }

        String url = parts[1];

        if (!linkService.isLinkTrackedByUser(chatId, url)) {
            return "Вы не отслеживаете эту ссылку: " + url;
        }

        try {
            linkService.untrackLink(chatId, url);
            return "Ссылка удалена: " + url;
        } catch (Exception e) {
            log.error("Ошибка при удалении ссылки для {}: {}", chatId, url, e);
            return "Произошла ошибка при удалении ссылки. Попробуйте позже.";
        }
    }

    private String handleList(Long chatId, String message) {
        String[] parts = message.split("\\s+", 2);
        String tag = parts.length > 1 ? parts[1].trim() : null;

        List<ReturningLinkResponse> links;
        if (tag != null && !tag.isEmpty()) {
            links = linkService.getLinksByTag(tag);
        } else {
            links = linkService.getAllLinks();
        }

        if (links == null || links.isEmpty()) {
            return "Список отслеживаемых ссылок пуст.";
        }

        StringBuilder response = new StringBuilder("Отслеживаемые ссылки:\n");
        for (int i = 0; i < links.size(); i++) {
            ReturningLinkResponse link = links.get(i);
            response.append(i + 1).append(". ").append(link.url());
            if (link.tags() != null && !link.tags().isEmpty()) {
                response.append(" [").append(String.join(", ", link.tags())).append("]");
            }
            response.append("\n");
        }
        return response.toString();
    }

    private boolean isValidUrl(String url) {
        try {
            new URL(url).toURI();
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}

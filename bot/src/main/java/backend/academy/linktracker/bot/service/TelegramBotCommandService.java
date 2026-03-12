package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.dto.ReturningLinkResponse;
import backend.academy.linktracker.bot.model.CommandType;
import backend.academy.linktracker.bot.model.BotState;
import java.net.URL;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.stream.Collectors;
import backend.academy.linktracker.bot.model.UserSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class TelegramBotCommandService {

    private final LinkService linkService;
    private final UserStateService userStateService;
    private final Map<String, BiFunction<Long, String, String>> commandHandlers;

    public TelegramBotCommandService(LinkService linkService,
                                     UserStateService userStateService) {
        this.linkService = linkService;
        this.userStateService = userStateService;
        this.commandHandlers = Map.of(
            CommandType.START.getCommandSyntax(), this::handleStart,
            CommandType.HELP.getCommandSyntax(), this::handleHelp,
            CommandType.TRACK.getCommandSyntax(), this::handleTrack,
            CommandType.UNTRACK.getCommandSyntax(), this::handleUntrack,
            CommandType.LIST.getCommandSyntax(), this::handleList,
            "/cancel", this::handleCancel
        );
    }

    public String handleCommand(Long chatId, String message) {
        String trimmedCommand = message.toLowerCase().trim();

        if (userStateService.isAwaitingInput(chatId)) {
            return handleUserInput(chatId, message);
        }

        for (Map.Entry<String, BiFunction<Long, String, String>> entry : commandHandlers.entrySet()) {
            if (trimmedCommand.startsWith(entry.getKey())) {
                return entry.getValue().apply(chatId, message);
            }
        }

        return "Неизвестная команда. Воспользуйтесь /help, чтобы узнать доступные команды";
    }

    private String handleUserInput(Long chatId, String message) {
        UserSession state = userStateService.getState(chatId);

        if (message.equalsIgnoreCase("/cancel")) {
            userStateService.resetState(chatId);
            return "Операция отменена.";
        }

        return switch (state.getState()) {
            case AWAITING_LINK_FOR_TRACK -> handleLinkInput(chatId, message);
            case AWAITING_TAGS_FOR_TRACK -> handleTagsInput(chatId, message);
            default -> {
                userStateService.resetState(chatId);
                yield "Что-то пошло не так. Попробуйте снова.";
            }
        };
    }

    private String handleLinkInput(Long chatId, String link) {
        if (!isValidUrl(link)) {
            return "Некорректная ссылка. Пожалуйста, отправьте валидный URL или /cancel для отмены.";
        }

        List<ReturningLinkResponse> existingLinks = linkService.getAllLinks(chatId);
        boolean alreadyTracked = existingLinks.stream()
            .anyMatch(l -> l.url().equals(link));

        if (alreadyTracked) {
            userStateService.resetState(chatId);
            return "Ссылка уже отслеживается: " + link;
        }

        userStateService.setPendingLink(chatId, link);
        userStateService.setState(chatId, BotState.AWAITING_TAGS_FOR_TRACK);

        return "Ссылка принята: " + link + "\n" +
            "Теперь введите теги через запятую (или отправьте /skip, чтобы пропустить):\n" +
            "Пример: работа, важное, баг";
    }

    private String handleTagsInput(Long chatId, String tagsInput) {
        String link = userStateService.getState(chatId).getPendingLink();

        List<String> tags = List.of();
        if (!tagsInput.equalsIgnoreCase("/skip") && !tagsInput.trim().isEmpty()) {
            tags = Arrays.stream(tagsInput.split(","))
                .map(String::trim)
                .filter(t -> !t.isEmpty())
                .collect(Collectors.toList());
        }

        try {
            linkService.trackLink(chatId, link, tags);
            String tagsStr = tags.isEmpty() ? "без тегов" : "теги: " + String.join(", ", tags);
            userStateService.resetState(chatId);
            return "Ссылка успешно добавлена для отслеживания: " + link + " (" + tagsStr + ")";
        } catch (Exception e) {
            log.error("Failed to track link: {}", link, e);
            userStateService.resetState(chatId);
            return "Ошибка при добавлении ссылки. Попробуйте позже.";
        }
    }

    private String handleStart(Long chatId, String message) {
        userStateService.resetState(chatId);
        return "Добро пожаловать! Я бот для отслеживания ссылок.\n" +
            "Используйте /track для добавления новой ссылки или /help для списка команд.";
    }

    private String handleHelp(Long chatId, String message) {
        StringBuilder sb = new StringBuilder("Доступные команды:\n");
        for (CommandType type : CommandType.values()) {
            sb.append("• ").append(type.getCommandSyntax()).append(" - ").append(type.getDescription()).append("\n");
        }
        sb.append("• /cancel - отменить текущую операцию\n\n");
        sb.append("Как работать с ботом:\n");
        sb.append("1. /track - начать добавление ссылки (в диалоговом режиме)\n");
        sb.append("2. /untrack <ссылка> - удалить ссылку\n");
        sb.append("3. /list [тег] - показать все ссылки или отфильтрованные по тегу\n");
        sb.append("4. /cancel - отменить добавление ссылки");
        return sb.toString();
    }

    private String handleCancel(Long chatId, String message) {
        if (userStateService.isAwaitingInput(chatId)) {
            userStateService.resetState(chatId);
            return "Операция отменена.";
        }
        return "Нет активной операции для отмены.";
    }

    private String handleTrack(Long chatId, String message) {
        userStateService.setState(chatId, BotState.AWAITING_LINK_FOR_TRACK);
        return "Отправьте ссылку, которую хотите отслеживать:\n" +
            "Например: https://github.com/username/repo или https://stackoverflow.com/questions/12345\n" +
            "Или отправьте /cancel для отмены.";
    }

    private String handleUntrack(Long chatId, String message) {
        String[] parts = message.split("\\s+", 2);
        if (parts.length < 2) {
            return "Использование: /untrack <ссылка>";
        }

        String url = parts[1];

        try {
            linkService.untrackLink(chatId, url);
            return "Ссылка удалена: " + url;
        } catch (Exception e) {
            String errorMessage = e.getMessage();
            if (errorMessage != null && errorMessage.contains("not found")) {
                return "Эта ссылка не отслеживается: " + url;
            }
            return "Ошибка при удалении ссылки. Попробуйте позже.";
        }
    }

    private String handleList(Long chatId, String message) {
        String[] parts = message.split("\\s+", 2);
        String tag = parts.length > 1 ? parts[1].trim() : null;

        List<ReturningLinkResponse> links;
        if (tag != null && !tag.isEmpty()) {
            links = linkService.getLinksByTag(chatId, tag);
            if (links.isEmpty()) {
                return "Нет отслеживаемых ссылок с тегом \"" + tag + "\".";
            }
        } else {
            links = linkService.getAllLinks(chatId);
            if (links.isEmpty()) {
                return "Список отслеживаемых ссылок пуст.";
            }
        }

        List<ReturningLinkResponse> validLinks = links.stream()
            .filter(link -> link.url() != null)
            .toList();

        StringBuilder response = new StringBuilder("📋 Отслеживаемые ссылки:\n");
        for (int i = 0; i < validLinks.size(); i++) {
            ReturningLinkResponse link = validLinks.get(i);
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

package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.dto.ReturningLinkResponse;
import backend.academy.linktracker.bot.dto.TrackLinkRequest;
import backend.academy.linktracker.bot.dto.UntrackLinkRequest;
import backend.academy.linktracker.bot.formatters.TagFormatter;
import backend.academy.linktracker.bot.formatters.UrlFormatter;
import backend.academy.linktracker.bot.model.BotState;
import backend.academy.linktracker.bot.model.CommandType;
import backend.academy.linktracker.bot.model.UserSession;
import backend.academy.linktracker.bot.model.ValidationResult;
import backend.academy.linktracker.bot.validation.validator.ValidationService;
import jakarta.validation.ValidationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

@Slf4j
@Service
public class TelegramBotCommandService {

    private final LinkService linkService;
    private final UserStateService userStateService;
    private final ValidationService validationService;
    private final TagFormatter tagsFormatter;
    private final UrlFormatter urlFormatter;
    private final Map<String, BiFunction<Long, String, String>> commandHandlers;

    public TelegramBotCommandService(LinkService linkService,
                                     UserStateService userStateService,
                                     ValidationService validationService,
                                     TagFormatter tagsFormatter,
                                     UrlFormatter urlFormatter) {
        this.linkService = linkService;
        this.userStateService = userStateService;
        this.validationService = validationService;
        this.tagsFormatter = tagsFormatter;
        this.urlFormatter = urlFormatter;
        this.commandHandlers = Map.of(
            CommandType.START.getCommandSyntax(), this::handleStart,
            CommandType.HELP.getCommandSyntax(), this::handleHelp,
            CommandType.TRACK.getCommandSyntax(), this::handleTrack,
            CommandType.UNTRACK.getCommandSyntax(), this::handleUntrack,
            CommandType.LIST.getCommandSyntax(), this::handleList,
            CommandType.CANCEL.getCommandSyntax(), this::handleCancel
        );
    }

    public String handleCommand(Long chatId, String message) {
        String trimmedCommand = message.toLowerCase().trim();
        log.atDebug()
            .setMessage("Обработка комманды от пользователя с номером чата")
            .addKeyValue("trimmedCommand", trimmedCommand)
            .addKeyValue("chatId", chatId)
            .log();

        if (userStateService.isAwaitingInput(chatId)) {
            return handleUserInput(chatId, message);
        }

        for (Map.Entry<String, BiFunction<Long, String, String>> entry : commandHandlers.entrySet()) {
            if (trimmedCommand.startsWith(entry.getKey())) {
                return entry.getValue().apply(chatId, message);
            }
        }

        log.atDebug()
            .setMessage("Неизвестная комманда от пользователя с номером чата")
            .addKeyValue("trimmedCommand", trimmedCommand)
            .addKeyValue("chatId", chatId)
            .log();
        return "Неизвестная команда. Воспользуйтесь /help, чтобы узнать доступные команды";
    }

    private String handleUserInput(Long chatId, String message) {
        UserSession state = userStateService.getState(chatId);
        log.atDebug()
            .setMessage("Обработка пользовательского состояния с номером чата")
            .addKeyValue("state", state.getState())
            .addKeyValue("chatId", chatId)
            .log();

        if (message.equalsIgnoreCase("/cancel")) {
            userStateService.resetState(chatId);
            log.atInfo()
                .setMessage("Пользователь с номером чата отменил операцию")
                .addKeyValue("chatId", chatId)
                .log();
            return "Операция отменена.";
        }

        return switch (state.getState()) {
            case AWAITING_LINK_FOR_TRACK -> handleLinkInput(chatId, message);
            case AWAITING_TAGS_FOR_TRACK -> handleTagsInput(chatId, message);
            default -> {
                log.atWarn()
                    .setMessage("Неизвестное состояния для пользователя c номером чата")
                    .addKeyValue("state", state.getState())
                    .addKeyValue("chatId", chatId)
                    .log();
                userStateService.resetState(chatId);
                yield "Что-то пошло не так. Попробуйте снова.";
            }
        };
    }

    private String handleLinkInput(Long chatId, String link) {
        log.debug("Processing link input from user {}: {}", chatId, link);

        String normalizedLink = urlFormatter.normalize(link);

        TrackLinkRequest validationRequest = new TrackLinkRequest(chatId, normalizedLink, null);
        ValidationResult validationResult = validationService.validateWithDetails(validationRequest);

        if (validationResult.isInvalid()) {
            log.warn("Invalid link from user {}: {} - {}", chatId, link, validationResult.getMessage());
            return "Некорректная ссылка. Пожалуйста, отправьте валидный URL или /cancel для отмены.";
        }

        List<ReturningLinkResponse> existingLinks = linkService.getAllLinks(chatId);
        boolean alreadyTracked = existingLinks.stream()
            .anyMatch(l -> l.url().equals(normalizedLink));

        if (alreadyTracked) {
            log.info("User {} tried to track already existing link: {}", chatId, normalizedLink);
            userStateService.resetState(chatId);
            return "Ссылка уже отслеживается: " + normalizedLink;
        }

        userStateService.setPendingLink(chatId, normalizedLink);
        userStateService.setState(chatId, BotState.AWAITING_TAGS_FOR_TRACK);

        log.debug("User {} started tracking link: {}", chatId, normalizedLink);

        return "Ссылка принята: " + normalizedLink + "\n" +
            "Теперь введите теги через запятую (или отправьте /skip, чтобы пропустить):\n" +
            "Пример: работа, важное, баг";
    }

    private String handleTagsInput(Long chatId, String tagsInput) {
        String link = userStateService.getState(chatId).getPendingLink();
        log.debug("Processing tags input from user {} for link {}: {}", chatId, link, tagsInput);

        List<String> tags = tagsFormatter.parse(tagsInput);

        try {
            TrackLinkRequest request = new TrackLinkRequest(chatId, link, tags);
            validationService.validateAndThrow(request);

            linkService.trackLink(chatId, link, tags);
            String tagsStr = tagsFormatter.format(tags);
            userStateService.resetState(chatId);

            log.info("User {} successfully added link: {} with tags: {}", chatId, link, tags);
            return "Ссылка успешно добавлена для отслеживания: " + link + " (" + tagsStr + ")";

        } catch (ValidationException e) {
            log.warn("Tag validation failed for user {}: {}", chatId, e.getMessage());
            return "Ошибка валидации тегов: " + e.getMessage() +
                "\nТеги должны содержать только буквы, цифры и символы _-";
        } catch (Exception e) {
            log.error("Failed to track link: {} for user {}", link, chatId, e);
            userStateService.resetState(chatId);
            return "Ошибка при добавлении ссылки. Попробуйте позже.";
        }
    }

    private String handleStart(Long chatId, String message) {
        log.info("User {} started bot", chatId);
        userStateService.resetState(chatId);
        return "Добро пожаловать! Я бот для отслеживания ссылок.\n" +
            "Используйте /track для добавления новой ссылки или /help для списка команд.";
    }

    private String handleHelp(Long chatId, String message) {
        log.debug("User {} requested help", chatId);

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
            log.info("User {} cancelled active operation", chatId);
            userStateService.resetState(chatId);
            return "Операция отменена.";
        }
        log.debug("User {} tried to cancel but no active operation", chatId);
        return "Нет активной операции для отмены.";
    }

    private String handleTrack(Long chatId, String message) {
        log.info("User {} started track command", chatId);
        userStateService.setState(chatId, BotState.AWAITING_LINK_FOR_TRACK);

        return "Отправьте ссылку, которую хотите отслеживать:\n" +
            "Например: https://github.com/username/repo или https://stackoverflow.com/questions/12345\n" +
            "Или отправьте /cancel для отмены.";
    }

    private String handleUntrack(Long chatId, String message) {
        log.debug("User {} executed untrack command with message: {}", chatId, message);

        String[] parts = message.split("\\s+", 2);
        if (parts.length < 2) {
            return "Использование: /untrack <ссылка>";
        }

        String url = urlFormatter.normalize(parts[1]);

        try {
            UntrackLinkRequest request = new UntrackLinkRequest(chatId, url);
            ValidationResult validationResult = validationService.validateWithDetails(request);

            if (validationResult.isInvalid()) {
                log.warn("Invalid untrack request from user {}: {}", chatId, validationResult.getMessage());
                return "Некорректная ссылка: " + validationResult.getMessage();
            }

            linkService.untrackLink(chatId, url);
            log.info("User {} successfully untracked link: {}", chatId, url);
            return "Ссылка удалена: " + url;

        } catch (Exception e) {
            String errorMessage = e.getMessage();
            if (errorMessage != null && errorMessage.contains("not found")) {
                log.debug("User {} tried to untrack non-existent link: {}", chatId, url);
                return "Эта ссылка не отслеживается: " + url;
            }
            log.error("Failed to untrack link: {} for user {}", url, chatId, e);
            return "Ошибка при удалении ссылки. Попробуйте позже.";
        }
    }

    private String handleList(Long chatId, String message) {
        log.debug("User {} requested link list with message: {}", chatId, message);

        String[] parts = message.split("\\s+", 2);
        String tag = parts.length > 1 ? parts[1].trim() : null;

        List<ReturningLinkResponse> links;
        if (tag != null && !tag.isEmpty()) {
            links = linkService.getLinksByTag(chatId, tag);
            if (links.isEmpty()) {
                log.debug("No links found for user {} with tag: {}", chatId, tag);
                return "Нет отслеживаемых ссылок с тегом \"" + tag + "\".";
            }
            log.debug("Found {} links for user {} with tag: {}", links.size(), chatId, tag);
        } else {
            links = linkService.getAllLinks(chatId);
            if (links.isEmpty()) {
                log.debug("No links found for user {}", chatId);
                return "Список отслеживаемых ссылок пуст.";
            }
            log.debug("Found {} links for user {}", links.size(), chatId);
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

        log.debug("Prepared list response for user {} with {} links", chatId, validLinks.size());
        return response.toString();
    }
}

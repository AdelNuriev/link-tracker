package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.dto.ReturningLinkResponse;
import backend.academy.linktracker.bot.dto.TrackLinkRequest;
import backend.academy.linktracker.bot.dto.UntrackLinkRequest;
import backend.academy.linktracker.bot.formatters.TagFormatter;
import backend.academy.linktracker.bot.formatters.UrlFormatter;
import backend.academy.linktracker.bot.model.BotState;
import backend.academy.linktracker.bot.model.CommandType;
import backend.academy.linktracker.bot.model.UserSession;
import backend.academy.linktracker.bot.model.ValidationResult;
import jakarta.validation.ValidationException;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class TelegramBotCommandService {

    private final LinkService linkService;
    private final UserStateService userStateService;
    private final ValidationService validationService;
    private final TagFormatter tagsFormatter;
    private final UrlFormatter urlFormatter;
    private final ScrapperClient scrapperClient;
    private final Map<String, BiFunction<Long, String, String>> commandHandlers;

    public TelegramBotCommandService(
            LinkService linkService,
            UserStateService userStateService,
            ValidationService validationService,
            TagFormatter tagsFormatter,
            UrlFormatter urlFormatter,
            ScrapperClient scrapperClient) {
        this.linkService = linkService;
        this.userStateService = userStateService;
        this.validationService = validationService;
        this.tagsFormatter = tagsFormatter;
        this.urlFormatter = urlFormatter;
        this.scrapperClient = scrapperClient;
        this.commandHandlers = Map.of(
                CommandType.START.getCommandSyntax(), (chatId, inputMessage) -> handleStart(chatId),
                CommandType.HELP.getCommandSyntax(), (chatId, inputMessage) -> handleHelp(chatId),
                CommandType.TRACK.getCommandSyntax(), (chatId, inputMessage) -> handleTrack(chatId),
                CommandType.UNTRACK.getCommandSyntax(), this::handleUntrack,
                CommandType.LIST.getCommandSyntax(), this::handleList,
                CommandType.CANCEL.getCommandSyntax(), (chatId, inputMessage) -> handleCancel(chatId),
                CommandType.SKIP.getCommandSyntax(), (chatId, inputMessage) -> handleSkip(chatId));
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

    private String handleUserInput(Long chatId, String inputMessage) {
        UserSession state = userStateService.getState(chatId);
        log.atDebug()
                .setMessage("Обработка пользовательского состояния с номером чата")
                .addKeyValue("state", state.getState())
                .addKeyValue("chatId", chatId)
                .log();

        if (inputMessage.equalsIgnoreCase("/cancel")) {
            userStateService.resetState(chatId);
            log.atInfo()
                    .setMessage("Пользователь с номером чата отменил операцию")
                    .addKeyValue("chatId", chatId)
                    .log();
            return "Операция отменена.";
        }

        return switch (state.getState()) {
            case AWAITING_LINK_FOR_TRACK -> handleLinkInput(chatId, inputMessage);
            case AWAITING_TAGS_FOR_TRACK -> handleTagsInput(chatId, inputMessage);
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
        log.atDebug()
                .setMessage("Обработка принятой ссылки от пользователя с номером чата")
                .addKeyValue("link", link)
                .addKeyValue("chatId", chatId)
                .log();

        String normalizedLink = urlFormatter.normalize(link);

        TrackLinkRequest validationRequest = new TrackLinkRequest(chatId, normalizedLink, null);
        ValidationResult validationResult = validationService.validateWithDetails(validationRequest);

        if (validationResult.isInvalid()) {
            log.atWarn()
                    .setMessage("Невалидная ссылка")
                    .addKeyValue("link", link)
                    .setMessage("От пользователя с номером чата")
                    .addKeyValue("chatId", chatId)
                    .setMessage("Выполнено с результатом")
                    .addKeyValue("validationResult", validationResult.getMessage())
                    .log();
            return "Некорректная ссылка. Пожалуйста, отправьте валидный URL или /cancel для отмены.";
        }

        List<ReturningLinkResponse> existingLinks = linkService.getAllLinks(chatId);
        boolean alreadyTracked = existingLinks.stream().anyMatch(l -> l.url().equals(normalizedLink));

        if (alreadyTracked) {
            log.atInfo()
                    .setMessage("Пользователь с номером чата")
                    .addKeyValue("chatId", chatId)
                    .setMessage("Попытался отследить уже существуюющую ссылку")
                    .addKeyValue("link", normalizedLink)
                    .log();
            userStateService.resetState(chatId);
            return "Ссылка уже отслеживается: " + normalizedLink;
        }

        userStateService.setPendingLink(chatId, normalizedLink);
        userStateService.setState(chatId, BotState.AWAITING_TAGS_FOR_TRACK);

        log.atDebug()
                .setMessage("Пользователь с номером чата")
                .addKeyValue("chatId", chatId)
                .setMessage("Начал отслеживать ссылку")
                .addKeyValue("link", normalizedLink)
                .log();

        return "Ссылка принята: " + normalizedLink + "\n"
                + "Теперь введите теги через запятую (или отправьте /skip, чтобы пропустить):\n"
                + "Пример: работа, важное, баг";
    }

    private String handleTagsInput(Long chatId, String tagsInput) {
        String link = userStateService.getState(chatId).getPendingLink();

        if (tagsInput.equalsIgnoreCase("/skip")) {
            log.atDebug()
                    .setMessage("Пользователь с номером чата пропустил добавление тегов")
                    .addKeyValue("chatId", chatId)
                    .setMessage("Для ссылок")
                    .addKeyValue("link", link)
                    .log();

            try {
                TrackLinkRequest request = new TrackLinkRequest(chatId, link, List.of());
                validationService.validateAndThrow(request);
                linkService.trackLink(chatId, link, List.of());
                userStateService.resetState(chatId);

                log.atInfo()
                        .setMessage("Пользователь с номером чата")
                        .addKeyValue("chatId", chatId)
                        .setMessage("Успешно добавил ссылку без тега")
                        .addKeyValue("link", link)
                        .log();
                return "Ссылка успешно добавлена для отслеживания: " + link + " (без тегов)";
            } catch (Exception e) {
                log.atError()
                        .setMessage("Сбой в отслеживании ссылки")
                        .addKeyValue("link", link)
                        .setMessage("Для пользователя с номером чата")
                        .addKeyValue("chatId", chatId)
                        .setCause(e)
                        .log();
                userStateService.resetState(chatId);
                return "Ошибка при добавлении ссылки. Попробуйте позже.";
            }
        }

        log.atDebug()
                .setMessage("Обработка тегов от пользователя с номером чата")
                .addKeyValue("chatId", chatId)
                .setMessage("Для ссылки")
                .addKeyValue("link", link)
                .setMessage("Следующих тегов")
                .addKeyValue("tagsInput", tagsInput)
                .log();
        List<String> tags = tagsFormatter.parse(tagsInput);

        try {
            TrackLinkRequest request = new TrackLinkRequest(chatId, link, tags);
            validationService.validateAndThrow(request);

            linkService.trackLink(chatId, link, tags);
            String tagsStr = tagsFormatter.format(tags);
            userStateService.resetState(chatId);

            log.atInfo()
                    .setMessage("Пользователь с номером чата")
                    .addKeyValue("chatId", chatId)
                    .setMessage("Для ссылки")
                    .addKeyValue("link", link)
                    .setMessage("Успешно добавил следующие теги")
                    .addKeyValue("tags", tags)
                    .log();
            return "Ссылка успешно добавлена для отслеживания: " + link + " (" + tagsStr + ")";

        } catch (ValidationException e) {
            log.atWarn()
                    .setMessage("Не пройдена валидация тегов для пользователя с номером чата")
                    .addKeyValue("chatId", chatId)
                    .setCause(e)
                    .log();
            return "Ошибка валидации тегов: " + e.getMessage()
                    + "\nТеги должны содержать только буквы, цифры и символы _-\n"
                    + "Или отправьте /skip, чтобы пропустить добавление тегов";
        } catch (Exception e) {
            log.atError()
                    .setMessage("Сбой в отслеживании ссылки")
                    .addKeyValue("link", link)
                    .setMessage("Для пользователя с номером чата")
                    .addKeyValue("chatId", chatId)
                    .setCause(e)
                    .log();
            userStateService.resetState(chatId);
            return "Ошибка при добавлении ссылки. Попробуйте позже.";
        }
    }

    private String handleSkip(Long chatId) {
        UserSession state = userStateService.getState(chatId);

        if (state.getState() != BotState.AWAITING_TAGS_FOR_TRACK) {
            log.atDebug()
                    .setMessage("Пользователь с номером чата попытался пропустить теги вне режима ожидания")
                    .addKeyValue("chatId", chatId)
                    .addKeyValue("currentState", state.getState())
                    .log();
            return "Команда /skip доступна только при добавлении тегов после отправки ссылки.\n"
                    + "Используйте /track для добавления новой ссылки.";
        }

        String link = state.getPendingLink();
        log.atDebug()
                .setMessage("Пользователь с номером чата пропустил добавление тегов")
                .addKeyValue("chatId", chatId)
                .setMessage("Для ссылки")
                .addKeyValue("link", link)
                .log();

        try {
            TrackLinkRequest request = new TrackLinkRequest(chatId, link, List.of());
            validationService.validateAndThrow(request);
            linkService.trackLink(chatId, link, List.of());
            userStateService.resetState(chatId);

            log.atInfo()
                    .setMessage("Пользователь с номером чата")
                    .addKeyValue("chatId", chatId)
                    .setMessage("Успешно добавил ссылку без тегов")
                    .addKeyValue("link", link)
                    .log();
            return "Ссылка успешно добавлена для отслеживания: " + link + " (без тегов)";
        } catch (Exception e) {
            log.atError()
                    .setMessage("Сбой в отслеживании ссылки при пропуске тегов")
                    .addKeyValue("link", link)
                    .setMessage("Для пользователя с номером чата")
                    .addKeyValue("chatId", chatId)
                    .setCause(e)
                    .log();
            userStateService.resetState(chatId);
            return "Ошибка при добавлении ссылки. Попробуйте позже.";
        }
    }

    private String handleStart(Long chatId) {
        log.atInfo()
                .setMessage("Пользователь с номером чата")
                .addKeyValue("chatId", chatId)
                .setMessage("Зашел в бот")
                .log();

        scrapperClient.registerChat(chatId);

        userStateService.resetState(chatId);
        return "Добро пожаловать! Я бот для отслеживания ссылок.\n"
                + "Используйте /track для добавления новой ссылки или /help для списка команд.";
    }

    private String handleHelp(Long chatId) {
        log.atDebug()
                .setMessage("Пользователь с номером чата")
                .addKeyValue("chatId", chatId)
                .setMessage("Попросил о помощи")
                .log();

        StringBuilder sb = new StringBuilder("Доступные команды:\n");
        for (CommandType type : CommandType.values()) {
            sb.append("• ")
                    .append(type.getCommandSyntax())
                    .append(" - ")
                    .append(type.getDescription())
                    .append("\n");
        }
        sb.append("\nКак работать с ботом:\n");
        sb.append("1. /track - начать добавление ссылки (в диалоговом режиме)\n");
        sb.append("2. /untrack <ссылка> - удалить ссылку\n");
        sb.append("3. /list [тег] - показать все ссылки или отфильтрованные по тегу\n");
        sb.append("4. /skip - пропустить добавление тегов при добавлении ссылки\n");
        sb.append("5. /cancel - отменить добавление ссылки");

        return sb.toString();
    }

    private String handleCancel(Long chatId) {
        if (userStateService.isAwaitingInput(chatId)) {
            log.atInfo()
                    .setMessage("Пользователь с номером чата")
                    .addKeyValue("chatId", chatId)
                    .setMessage("Остановил операцию")
                    .log();
            userStateService.resetState(chatId);
            return "Операция отменена.";
        }
        log.atDebug()
                .setMessage("Пользователь с номером чата")
                .addKeyValue("chatId", chatId)
                .setMessage("Попытался отменить не активную операцию")
                .log();
        return "Нет активной операции для отмены.";
    }

    private String handleTrack(Long chatId) {
        log.atInfo()
                .setMessage("Пользователь с номером чата")
                .addKeyValue("chatId", chatId)
                .setMessage("Нажал на отслеживание ссылки")
                .log();
        userStateService.setState(chatId, BotState.AWAITING_LINK_FOR_TRACK);

        return """
            Отправьте ссылку, которую хотите отслеживать:
            Например: https://github.com/username/repo или https://stackoverflow.com/questions/12345
            Или отправьте /cancel для отмены.""";
    }

    private String handleUntrack(Long chatId, String inputMessage) {
        log.atDebug()
                .setMessage("Пользователь с номером чата")
                .addKeyValue("chatId", chatId)
                .setMessage("Начал прекращение отслеживания ссылки с сообщением")
                .addKeyValue("message", inputMessage)
                .log();

        String[] parts = inputMessage.split("\\s+", 2);
        if (parts.length < 2) {
            return "Использование: /untrack <ссылка>";
        }

        String url = urlFormatter.normalize(parts[1]);

        try {
            UntrackLinkRequest request = new UntrackLinkRequest(chatId, url);
            ValidationResult validationResult = validationService.validateWithDetails(request);

            if (validationResult.isInvalid()) {
                log.atWarn()
                        .setMessage(
                                "Невалидный запрос на прекращение отслеживания ссылки от пользователя с номером чата")
                        .addKeyValue("chatId", chatId)
                        .setMessage("С сообщением")
                        .addKeyValue("message", validationResult.getMessage())
                        .log();
                return "Некорректная ссылка: " + validationResult.getMessage();
            }

            linkService.untrackLink(chatId, url);
            log.atInfo()
                    .setMessage("Пользователь с номером чата")
                    .addKeyValue("chatId", chatId)
                    .setMessage("Успешно прекратил отслеживание ссылки")
                    .addKeyValue("link", url)
                    .log();
            return "Ссылка удалена: " + url;

        } catch (Exception e) {
            String errorMessage = e.getMessage();
            if (errorMessage != null && errorMessage.contains("not found")) {
                log.atDebug()
                        .setMessage("Пользователь с номером чата")
                        .addKeyValue("chatId", chatId)
                        .setMessage("Пытался прекратить отслеживанием не существующей ссылки")
                        .addKeyValue("link", url)
                        .log();
                return "Эта ссылка не отслеживается: " + url;
            }
            log.atError()
                    .setMessage("Сбой в отслеживании ссылки")
                    .addKeyValue("link", url)
                    .setMessage("Пользователь с номером чата")
                    .addKeyValue("chatId", chatId)
                    .setCause(e)
                    .log();
            return "Ошибка при удалении ссылки. Попробуйте позже.";
        }
    }

    private String handleList(Long chatId, String inputMessage) {
        log.atDebug()
                .setMessage("Пользователь с номером чата")
                .addKeyValue("chatId", chatId)
                .setMessage("Запросил список отслеживаемых ссылок с сообщением")
                .addKeyValue("message", inputMessage)
                .log();

        String[] parts = inputMessage.split("\\s+", 2);
        String tag = parts.length > 1 ? parts[1].trim() : null;

        List<ReturningLinkResponse> links;
        if (tag != null && !tag.isEmpty()) {
            links = linkService.getLinksByTag(chatId, tag);
            if (links.isEmpty()) {
                log.atDebug()
                        .setMessage("Не найдено сслыок для пользователя с номером чата")
                        .addKeyValue("chatId", chatId)
                        .setMessage("С тегами")
                        .addKeyValue("tag", tag)
                        .log();
                return "Нет отслеживаемых ссылок с тегом \"" + tag + "\".";
            }
            log.atDebug()
                    .setMessage("Найдено ссылки")
                    .addKeyValue("count", links.size())
                    .setMessage("Для пользователя с номером чата")
                    .addKeyValue("chatId", chatId)
                    .setMessage("С тегом")
                    .addKeyValue("tag", tag)
                    .log();
        } else {
            links = linkService.getAllLinks(chatId);
            if (links.isEmpty()) {
                log.atDebug()
                        .setMessage("Нет ссылок для пользователя с номером чата")
                        .addKeyValue("chatId", chatId)
                        .log();
                return "Список отслеживаемых ссылок пуст.";
            }
            log.atDebug()
                    .setMessage("Найдено ссылок")
                    .addKeyValue("count", links.size())
                    .setMessage("Для пользователя с номером чата")
                    .addKeyValue("chatId", chatId)
                    .log();
        }

        List<ReturningLinkResponse> validLinks =
                links.stream().filter(link -> link.url() != null).toList();

        StringBuilder response = new StringBuilder("Отслеживаемые ссылки:\n");
        for (int i = 0; i < validLinks.size(); i++) {
            ReturningLinkResponse link = validLinks.get(i);
            response.append(i + 1).append(". ").append(link.url());
            if (link.tags() != null && !link.tags().isEmpty()) {
                response.append(" [").append(String.join(", ", link.tags())).append("]");
            }
            response.append("\n");
        }

        log.atDebug()
                .setMessage("Подготовлены ссылки")
                .addKeyValue("count", validLinks.size())
                .setMessage("Для пользователя с номером чата")
                .addKeyValue("chatId", chatId)
                .log();
        return response.toString();
    }
}

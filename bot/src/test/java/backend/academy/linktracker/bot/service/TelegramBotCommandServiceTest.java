package backend.academy.linktracker.bot.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.dto.ReturningLinkResponse;
import backend.academy.linktracker.bot.dto.TrackLinkRequest;
import backend.academy.linktracker.bot.dto.UntrackLinkRequest;
import backend.academy.linktracker.bot.formatters.TagFormatter;
import backend.academy.linktracker.bot.formatters.UrlFormatter;
import backend.academy.linktracker.bot.model.BotState;
import backend.academy.linktracker.bot.model.UserSession;
import backend.academy.linktracker.bot.model.ValidationResult;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Тесты сервиса команд Telegram бота")
class TelegramBotCommandServiceTest {

    @Mock
    private LinkService linkService;

    @Mock
    private UserStateService userStateService;

    @Mock
    private ValidationService validationService;

    @Mock
    private TagFormatter tagsFormatter;

    @Mock
    private UrlFormatter urlFormatter;

    @Mock
    private ScrapperClient scrapperClient;

    private TelegramBotCommandService commandService;

    @BeforeEach
    void setUp() {
        commandService = new TelegramBotCommandService(
                linkService, userStateService, validationService, tagsFormatter, urlFormatter, scrapperClient);
    }

    @Test
    @DisplayName("Команда /start должна зарегистрировать чат и вернуть приветственное сообщение")
    void testHandleStart() {
        Long chatId = 12345L;

        String response = commandService.handleCommand(chatId, "/start");

        verify(scrapperClient).registerChat(chatId);
        verify(userStateService).resetState(chatId);
        assertThat(response)
                .as("Приветственное сообщение должно содержать информацию о командах")
                .contains("Добро пожаловать")
                .contains("/track")
                .contains("/help");
    }

    @Test
    @DisplayName("Команда /help должна вернуть список всех команд")
    void testHandleHelp() {
        Long chatId = 12345L;

        String response = commandService.handleCommand(chatId, "/help");

        assertThat(response)
                .as("Сообщение помощи должно содержать все команды")
                .contains("/start", "/track", "/untrack", "/list", "/help", "/cancel", "/skip");
    }

    @Test
    @DisplayName("Команда /track должна перевести пользователя в состояние ожидания ссылки")
    void testHandleTrack() {
        Long chatId = 12345L;

        String response = commandService.handleCommand(chatId, "/track");

        verify(userStateService).setState(chatId, BotState.AWAITING_LINK_FOR_TRACK);
        assertThat(response)
                .as("Ответ должен содержать инструкцию по отправке ссылки")
                .contains("Отправьте ссылку")
                .contains("/cancel");
    }

    @Test
    @DisplayName("Команда /cancel без активной операции должна вернуть сообщение об отсутствии операции")
    void testHandleCancelWithoutActiveOperation() {
        Long chatId = 12345L;
        when(userStateService.isAwaitingInput(chatId)).thenReturn(false);

        String response = commandService.handleCommand(chatId, "/cancel");

        verify(userStateService, never()).resetState(chatId);
        assertThat(response).isEqualTo("Нет активной операции для отмены.");
    }

    @Test
    @DisplayName("Команда /cancel с активной операцией должна отменить её")
    void testHandleCancelWithActiveOperation() {
        Long chatId = 12345L;
        UserSession session = UserSession.builder()
                .chatId(chatId)
                .state(BotState.AWAITING_LINK_FOR_TRACK)
                .build();
        when(userStateService.isAwaitingInput(chatId)).thenReturn(true);
        when(userStateService.getState(chatId)).thenReturn(session);

        String response = commandService.handleCommand(chatId, "/cancel");

        verify(userStateService).resetState(chatId);
        assertThat(response).isEqualTo("Операция отменена.");
    }

    @Test
    @DisplayName("Ввод валидной ссылки после /track должен перевести в состояние ожидания тегов")
    void testHandleValidLinkInput() {
        Long chatId = 12345L;
        String link = "https://github.com/user/repo";
        String normalizedLink = "https://github.com/user/repo";
        UserSession session = UserSession.builder()
                .chatId(chatId)
                .state(BotState.AWAITING_LINK_FOR_TRACK)
                .build();

        when(userStateService.isAwaitingInput(chatId)).thenReturn(true);
        when(userStateService.getState(chatId)).thenReturn(session);
        when(urlFormatter.normalize(link)).thenReturn(normalizedLink);
        when(validationService.validateWithDetails(any(TrackLinkRequest.class))).thenReturn(ValidationResult.valid());
        when(linkService.getAllLinks(chatId)).thenReturn(List.of());

        String response = commandService.handleCommand(chatId, link);

        verify(userStateService).setPendingLink(chatId, normalizedLink);
        verify(userStateService).setState(chatId, BotState.AWAITING_TAGS_FOR_TRACK);
        assertThat(response)
                .as("Ответ должен содержать запрос на ввод тегов")
                .contains("Ссылка принята")
                .contains("теги");
    }

    @Test
    @DisplayName("Ввод невалидной ссылки должен вернуть сообщение об ошибке")
    void testHandleInvalidLinkInput() {
        Long chatId = 12345L;
        String link = "invalid-url";
        UserSession session = UserSession.builder()
                .chatId(chatId)
                .state(BotState.AWAITING_LINK_FOR_TRACK)
                .build();

        when(userStateService.isAwaitingInput(chatId)).thenReturn(true);
        when(userStateService.getState(chatId)).thenReturn(session);
        when(urlFormatter.normalize(link)).thenReturn(link);
        when(validationService.validateWithDetails(any(TrackLinkRequest.class)))
                .thenReturn(ValidationResult.invalid("Некорректный URL"));

        String response = commandService.handleCommand(chatId, link);

        assertThat(response)
                .as("Ответ должен содержать сообщение о некорректной ссылке")
                .contains("Некорректная ссылка");
    }

    @Test
    @DisplayName("Ввод уже отслеживаемой ссылки должен вернуть сообщение о дубликате")
    void testHandleAlreadyTrackedLink() {
        Long chatId = 12345L;
        String link = "https://github.com/user/repo";
        String normalizedLink = "https://github.com/user/repo";
        ReturningLinkResponse existingLink = new ReturningLinkResponse(1L, normalizedLink, List.of());
        UserSession session = UserSession.builder()
                .chatId(chatId)
                .state(BotState.AWAITING_LINK_FOR_TRACK)
                .build();

        when(userStateService.isAwaitingInput(chatId)).thenReturn(true);
        when(userStateService.getState(chatId)).thenReturn(session);
        when(urlFormatter.normalize(link)).thenReturn(normalizedLink);
        when(validationService.validateWithDetails(any(TrackLinkRequest.class))).thenReturn(ValidationResult.valid());
        when(linkService.getAllLinks(chatId)).thenReturn(List.of(existingLink));

        String response = commandService.handleCommand(chatId, link);

        verify(userStateService).resetState(chatId);
        assertThat(response).as("Ответ должен содержать сообщение о дубликате").contains("Ссылка уже отслеживается");
    }

    @Test
    @DisplayName("Ввод валидных тегов после ссылки должен успешно добавить ссылку")
    void testHandleValidTagsInput() {
        Long chatId = 12345L;
        String link = "https://github.com/user/repo";
        String tagsInput = "work, important";
        List<String> tags = List.of("work", "important");
        UserSession session = UserSession.builder()
                .chatId(chatId)
                .state(BotState.AWAITING_TAGS_FOR_TRACK)
                .pendingLink(link)
                .build();

        when(userStateService.isAwaitingInput(chatId)).thenReturn(true);
        when(userStateService.getState(chatId)).thenReturn(session);
        when(tagsFormatter.parse(tagsInput)).thenReturn(tags);
        when(tagsFormatter.format(tags)).thenReturn("теги: work, important");
        doNothing().when(validationService).validateAndThrow(any(TrackLinkRequest.class));
        doNothing().when(linkService).trackLink(chatId, link, tags);

        String response = commandService.handleCommand(chatId, tagsInput);

        verify(linkService).trackLink(chatId, link, tags);
        verify(userStateService).resetState(chatId);
        assertThat(response)
                .as("Ответ должен содержать подтверждение добавления")
                .contains("Ссылка успешно добавлена")
                .contains(link);
    }

    @Test
    @DisplayName("Команда /skip должна добавить ссылку без тегов")
    void testHandleSkipCommand() {
        Long chatId = 12345L;
        String link = "https://github.com/user/repo";
        UserSession session = UserSession.builder()
                .chatId(chatId)
                .state(BotState.AWAITING_TAGS_FOR_TRACK)
                .pendingLink(link)
                .build();

        when(userStateService.isAwaitingInput(chatId)).thenReturn(true);
        when(userStateService.getState(chatId)).thenReturn(session);
        doNothing().when(validationService).validateAndThrow(any(TrackLinkRequest.class));
        doNothing().when(linkService).trackLink(eq(chatId), eq(link), eq(List.of()));

        String response = commandService.handleCommand(chatId, "/skip");

        verify(linkService).trackLink(chatId, link, List.of());
        verify(userStateService).resetState(chatId);
        assertThat(response)
                .as("Ответ должен содержать подтверждение добавления без тегов")
                .contains("без тегов");
    }

    @Test
    @DisplayName("Команда /untrack с валидной ссылкой должна удалить ссылку")
    void testHandleUntrackValidLink() {
        Long chatId = 12345L;
        String link = "https://github.com/user/repo";
        String normalizedLink = "https://github.com/user/repo";
        String message = "/untrack " + link;

        when(urlFormatter.normalize(link)).thenReturn(normalizedLink);
        when(validationService.validateWithDetails(any(UntrackLinkRequest.class)))
                .thenReturn(ValidationResult.valid());
        doNothing().when(linkService).untrackLink(chatId, normalizedLink);

        String response = commandService.handleCommand(chatId, message);

        verify(linkService).untrackLink(chatId, normalizedLink);
        assertThat(response)
                .as("Ответ должен содержать подтверждение удаления")
                .contains("Ссылка удалена")
                .contains(normalizedLink);
    }

    @Test
    @DisplayName("Команда /untrack без ссылки должна вернуть сообщение об использовании")
    void testHandleUntrackWithoutLink() {
        Long chatId = 12345L;

        String response = commandService.handleCommand(chatId, "/untrack");

        assertThat(response)
                .as("Ответ должен содержать инструкцию по использованию")
                .contains("Использование: /untrack <ссылка>");
    }

    @Test
    @DisplayName("Команда /list без параметров должна вернуть список всех ссылок")
    void testHandleListWithoutTag() {
        Long chatId = 12345L;
        List<ReturningLinkResponse> links = List.of(
                new ReturningLinkResponse(1L, "https://github.com/user/repo1", List.of("work")),
                new ReturningLinkResponse(2L, "https://github.com/user/repo2", List.of("study")));

        when(linkService.getAllLinks(chatId)).thenReturn(links);

        String response = commandService.handleCommand(chatId, "/list");

        assertThat(response)
                .as("Ответ должен содержать список ссылок")
                .contains("Отслеживаемые ссылки:")
                .contains("repo1")
                .contains("repo2")
                .contains("[work]")
                .contains("[study]");
    }

    @Test
    @DisplayName("Команда /list с тегом должна вернуть отфильтрованный список")
    void testHandleListWithTag() {
        Long chatId = 12345L;
        String tag = "work";
        List<ReturningLinkResponse> filteredLinks =
                List.of(new ReturningLinkResponse(1L, "https://github.com/user/repo1", List.of("work")));

        when(linkService.getLinksByTag(chatId, tag)).thenReturn(filteredLinks);

        String response = commandService.handleCommand(chatId, "/list " + tag);

        assertThat(response)
                .as("Ответ должен содержать отфильтрованные ссылки")
                .contains("Отслеживаемые ссылки:")
                .contains("repo1");
    }

    @Test
    @DisplayName("Неизвестная команда должна вернуть сообщение о помощи")
    void testHandleUnknownCommand() {
        Long chatId = 12345L;

        String response = commandService.handleCommand(chatId, "/unknown");

        assertThat(response)
                .as("Ответ должен содержать сообщение о неизвестной команде")
                .contains("Неизвестная команда")
                .contains("/help");
    }
}

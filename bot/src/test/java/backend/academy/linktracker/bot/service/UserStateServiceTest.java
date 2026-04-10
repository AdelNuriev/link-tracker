package backend.academy.linktracker.bot.service;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.bot.model.BotState;
import backend.academy.linktracker.bot.model.UserSession;
import backend.academy.linktracker.bot.repository.UserStateRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Тесты сервиса состояний пользователя")
class UserStateServiceTest {

    private UserStateService userStateService;

    @BeforeEach
    void setUp() {
        userStateService = new UserStateService(new UserStateRepository());
    }

    @Test
    @DisplayName("Новый пользователь должен иметь состояние NONE")
    void testNewUserState() {
        Long chatId = 12345L;

        UserSession session = userStateService.getState(chatId);

        assertThat(session).as("Сессия не должна быть null").isNotNull();

        assertThat(session.getChatId()).as("ID чата должен соответствовать").isEqualTo(chatId);

        assertThat(session.getState())
                .as("Начальное состояние должно быть NONE")
                .isEqualTo(BotState.NONE);

        assertThat(session.getPendingLink())
                .as("Ожидаемая ссылка должна быть null")
                .isNull();
    }

    @Test
    @DisplayName("Установка состояния пользователя")
    void testSetState() {
        Long chatId = 12345L;

        userStateService.setState(chatId, BotState.AWAITING_LINK_FOR_TRACK);
        UserSession session = userStateService.getState(chatId);

        assertThat(session.getState()).as("Состояние должно быть изменено").isEqualTo(BotState.AWAITING_LINK_FOR_TRACK);
    }

    @Test
    @DisplayName("Установка ожидаемой ссылки")
    void testSetPendingLink() {
        Long chatId = 12345L;
        String link = "https://github.com/user/repo";

        userStateService.setPendingLink(chatId, link);
        UserSession session = userStateService.getState(chatId);

        assertThat(session.getPendingLink())
                .as("Ожидаемая ссылка должна быть установлена")
                .isEqualTo(link);
    }

    @Test
    @DisplayName("Сброс состояния пользователя")
    void testResetState() {
        Long chatId = 12345L;
        userStateService.setState(chatId, BotState.AWAITING_LINK_FOR_TRACK);
        userStateService.setPendingLink(chatId, "https://github.com/user/repo");

        userStateService.resetState(chatId);
        UserSession session = userStateService.getState(chatId);

        assertThat(session.getState())
                .as("Состояние должно быть сброшено к NONE")
                .isEqualTo(BotState.NONE);

        assertThat(session.getPendingLink())
                .as("Ожидаемая ссылка должна быть сброшена")
                .isNull();
    }

    @Test
    @DisplayName("Проверка ожидания ввода")
    void testIsAwaitingInput() {
        Long chatId = 12345L;

        assertThat(userStateService.isAwaitingInput(chatId))
                .as("Пользователь без активного состояния не должен ожидать ввод")
                .isFalse();

        userStateService.setState(chatId, BotState.AWAITING_LINK_FOR_TRACK);

        assertThat(userStateService.isAwaitingInput(chatId))
                .as("Пользователь с активным состоянием должен ожидать ввод")
                .isTrue();
    }

    @Test
    @DisplayName("Несколько пользователей должны иметь независимые состояния")
    void testMultipleUsers() {
        Long chatId1 = 11111L;
        Long chatId2 = 22222L;

        userStateService.setState(chatId1, BotState.AWAITING_LINK_FOR_TRACK);
        userStateService.setPendingLink(chatId1, "link1");

        userStateService.setState(chatId2, BotState.AWAITING_TAGS_FOR_TRACK);
        userStateService.setPendingLink(chatId2, "link2");

        UserSession session1 = userStateService.getState(chatId1);
        UserSession session2 = userStateService.getState(chatId2);

        assertThat(session1.getState()).isEqualTo(BotState.AWAITING_LINK_FOR_TRACK);
        assertThat(session1.getPendingLink()).isEqualTo("link1");

        assertThat(session2.getState()).isEqualTo(BotState.AWAITING_TAGS_FOR_TRACK);
        assertThat(session2.getPendingLink()).isEqualTo("link2");
    }
}

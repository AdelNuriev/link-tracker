// package backend.academy.linktracker.scrapper.service;
//
// import backend.academy.linktracker.scrapper.exceptions.ChatNotFoundException;
// import backend.academy.linktracker.scrapper.repository.orm.ChatRepository;
// import org.junit.jupiter.api.BeforeEach;
// import org.junit.jupiter.api.Disabled;
// import org.junit.jupiter.api.DisplayName;
// import org.junit.jupiter.api.Test;
//
// import static org.assertj.core.api.Assertions.assertThat;
// import static org.assertj.core.api.Assertions.assertThatThrownBy;
//
// @Disabled
// @DisplayName("Тесты сервиса чатов")
// class ChatServiceTest {
//
//    private ChatService chatService;
//
//    @BeforeEach
//    void setUp() {
//        chatService = new ChatService(new ChatRepository());
//    }
//
//    @Test
//    @DisplayName("Регистрация нового чата")
//    void testRegisterNewChat() {
//        Long chatId = 12345L;
//
//        chatService.register(chatId);
//
//        assertThat(chatService.chatExists(chatId)).isTrue();
//    }
//
//    @Test
//    @DisplayName("Регистрация уже существующего чата не должна вызывать ошибку")
//    void testRegisterExistingChat() {
//        Long chatId = 12345L;
//        chatService.register(chatId);
//
//        chatService.register(chatId);
//
//        assertThat(chatService.chatExists(chatId)).isTrue();
//    }
//
//    @Test
//    @DisplayName("Удаление существующего чата")
//    void testDeleteExistingChat() {
//        Long chatId = 12345L;
//        chatService.register(chatId);
//
//        chatService.delete(chatId);
//
//        assertThat(chatService.chatExists(chatId)).isFalse();
//    }
//
//    @Test
//    @DisplayName("Удаление несуществующего чата должно выбросить исключение")
//    void testDeleteNonExistingChat() {
//        Long chatId = 99999L;
//
//        assertThatThrownBy(() -> chatService.delete(chatId))
//            .isInstanceOf(ChatNotFoundException.class);
//    }
//
//    @Test
//    @DisplayName("Проверка существования чата")
//    void testChatExists() {
//        Long chatId = 12345L;
//
//        assertThat(chatService.chatExists(chatId)).isFalse();
//
//        chatService.register(chatId);
//
//        assertThat(chatService.chatExists(chatId)).isTrue();
//    }
// }
//

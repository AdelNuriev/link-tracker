package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.exceptions.ChatNotFoundException;
import backend.academy.linktracker.scrapper.model.Chat;
import backend.academy.linktracker.scrapper.repository.orm.ChatRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatRepository chatRepository;

    public void register(Long chatId) {
        log.atInfo()
                .setMessage("Начало регистрации чата с номером")
                .addKeyValue("chatId", chatId)
                .log();

        if (chatExists(chatId)) {
            log.atDebug()
                    .setMessage("Чат с номером уже зарезервирован")
                    .addKeyValue("chatId", chatId)
                    .log();
            return;
        }

        Chat chat = new Chat();
        chat.setId(chatId);
        chat.setTitle(String.format("Чат %s", chatId));
        chat.setLinks(List.of());

        chatRepository.save(chat);
        log.atInfo()
                .setMessage("Чат с номером зарегистрирован успешно")
                .addKeyValue("chatId", chatId)
                .log();
    }

    public void delete(Long chatId) {
        log.atInfo()
                .setMessage("Начало удаления чата с номером")
                .addKeyValue("chatId", chatId)
                .log();

        Chat chat = chatRepository.findById(chatId).orElseThrow(() -> new ChatNotFoundException(chatId.toString()));

        chatRepository.delete(chat);
        log.atInfo()
                .setMessage("Чат с номером удален успешно")
                .addKeyValue("chatId", chatId)
                .log();
    }

    public boolean chatExists(Long chatId) {
        return chatRepository.findById(chatId).isPresent();
    }
}

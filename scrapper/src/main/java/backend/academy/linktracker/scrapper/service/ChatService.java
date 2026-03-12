package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.exceptions.ChatNotFoundException;
import backend.academy.linktracker.scrapper.model.Chat;
import backend.academy.linktracker.scrapper.repository.ChatRepository;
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
        log.info("Registering chat: {}", chatId);

        if (chatExists(chatId)) {
            log.debug("Chat {} already registered", chatId);
            return;
        }

        Chat chat = new Chat();
        chat.setId(chatId);
        chat.setTitle("Chat " + chatId);
        chat.setLinks(List.of());

        chatRepository.add(chat);
        log.info("Chat {} registered successfully", chatId);
    }

    public void delete(Long chatId) {
        log.info("Deleting chat: {}", chatId);

        Chat chat = chatRepository.getChat(chatId)
            .orElseThrow(() -> new ChatNotFoundException("Chat not found: " + chatId));

        chatRepository.remove(chat);
        log.info("Chat {} deleted successfully", chatId);
    }

    public Chat getChat(Long chatId) {
        return chatRepository.getChat(chatId)
            .orElseThrow(() -> new ChatNotFoundException("Chat not found: " + chatId));
    }

    public boolean chatExists(Long chatId) {
        return chatRepository.getChat(chatId).isPresent();
    }

    public List<Chat> getAllChats() {
        return chatRepository.getChats();
    }
}

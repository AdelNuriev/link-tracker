package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.model.Chat;
import backend.academy.linktracker.scrapper.repository.ChatRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatRepository chatRepository;

    public void register(Long chatId) {}

    public void delete(Long chatId) {}

    public Chat getChat(Long chatId) {
        return null;
    }

    public boolean chatExists(Long chatId) {
        return false;
    }

    public List<Chat> getAllChats() {
        return List.of();
    }
}

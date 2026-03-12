package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.model.Chat;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class ChatRepository {

    private final List<Chat> chats;

    public ChatRepository() {
        this.chats = new ArrayList<>();
    }

    public void add(Chat chat) {
        this.chats.add(chat);
    }

    public List<Chat> getChats() {
        return chats;
    }

    public void remove(Chat chat) {
        this.chats.remove(chat);
    }

    public Optional<Chat> getChat(long id) {
        for (Chat chat : chats) {
            if (chat.getId() == id) {
                return Optional.of(chat);
            }
        }
        return Optional.empty();
    }
}

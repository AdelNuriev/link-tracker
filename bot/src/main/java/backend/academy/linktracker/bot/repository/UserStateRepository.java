package backend.academy.linktracker.bot.repository;

import backend.academy.linktracker.bot.model.BotState;
import backend.academy.linktracker.bot.model.UserSession;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

@Slf4j
@Repository
public class UserStateRepository {

    private final Map<Long, UserSession> userStates = new ConcurrentHashMap<>();

    public UserSession findById(Long chatId) {
        return userStates.computeIfAbsent(
                chatId,
                id -> UserSession.builder().chatId(id).state(BotState.NONE).build());
    }

    public void save(UserSession session) {
        userStates.put(session.getChatId(), session);
        log.atDebug()
                .setMessage("Сохранена сессия пользователя")
                .addKeyValue("chatId", session.getChatId())
                .addKeyValue("state", session.getState())
                .log();
    }

    public void delete(Long chatId) {
        userStates.remove(chatId);
        log.atDebug()
                .setMessage("Удалена сессия пользователя")
                .addKeyValue("chatId", chatId)
                .log();
    }

    public boolean exists(Long chatId) {
        return userStates.containsKey(chatId);
    }

    public void clear() {
        userStates.clear();
        log.atDebug().setMessage("Очищены все сессии пользователей").log();
    }
}

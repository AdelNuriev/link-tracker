package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.model.UserSession;
import backend.academy.linktracker.bot.model.BotState;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class UserStateService {

    private final Map<Long, UserSession> userStates = new ConcurrentHashMap<>();

    public UserSession getState(Long chatId) {
        return userStates.computeIfAbsent(chatId, id ->
            UserSession.builder()
                .chatId(id)
                .state(BotState.NONE)
                .build()
        );
    }

    public void setState(Long chatId, BotState state) {
        UserSession userState = getState(chatId);
        userState.setState(state);
        userStates.put(chatId, userState);
        log.atInfo()
            .setMessage("Пользователь с номером чата поменял состояние на")
            .addKeyValue("chatId", chatId)
            .addKeyValue("state", state)
            .log();
    }

    public void setPendingLink(Long chatId, String link) {
        UserSession userState = getState(chatId);
        userState.setPendingLink(link);
        userStates.put(chatId, userState);
    }

    public void resetState(Long chatId) {
        UserSession userState = getState(chatId);
        userState.setState(BotState.NONE);
        userState.setPendingLink(null);
        userStates.put(chatId, userState);
        log.atInfo()
            .setMessage("Пользователь с номером чата резетнул состояние")
            .addKeyValue("chatId", chatId)
            .log();
    }

    public boolean isAwaitingInput(Long chatId) {
        return getState(chatId).getState() != BotState.NONE;
    }
}

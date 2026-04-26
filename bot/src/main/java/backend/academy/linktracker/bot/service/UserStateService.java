package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.model.BotState;
import backend.academy.linktracker.bot.model.UserSession;
import backend.academy.linktracker.bot.repository.UserStateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserStateService {

    private final UserStateRepository repository;

    public UserSession getState(Long chatId) {
        return repository.findById(chatId);
    }

    public void setState(Long chatId, BotState state) {
        UserSession session = repository.findById(chatId);
        session.setState(state);
        repository.save(session);

        log.info("Пользователь {} изменил состояние на {}", chatId, state);
    }

    public void setPendingLink(Long chatId, String link) {
        UserSession session = repository.findById(chatId);
        session.setPendingLink(link);
        repository.save(session);

        log.debug("Установлена ожидаемая ссылка {} для пользователя {}", link, chatId);
    }

    public void resetState(Long chatId) {
        UserSession session = repository.findById(chatId);
        session.setState(BotState.NONE);
        session.setPendingLink(null);
        repository.save(session);

        log.info("Состояние пользователя {} сброшено", chatId);
    }

    public boolean isAwaitingInput(Long chatId) {
        return repository.findById(chatId).getState() != BotState.NONE;
    }
}

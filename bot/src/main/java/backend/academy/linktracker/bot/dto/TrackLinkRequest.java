package backend.academy.linktracker.bot.dto;

import backend.academy.linktracker.bot.validation.ValidTag;
import backend.academy.linktracker.bot.validation.ValidUrl;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record TrackLinkRequest(
        @NotNull(message = "ChatId не может быть пустым") @Positive(message = "ChatId должен быть положительным числом")
        Long chatId,

        @NotNull(message = "Ссылка не может быть пустой") @ValidUrl
        String link,

        @ValidTag List<String> tags) {}

package backend.academy.linktracker.scrapper.dto.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record UntrackLinkRequest(
        @NotNull(message = "ChatId не может быть пустым")
        @Positive(message = "ChatId должен быть положительным числом")
        @JsonProperty("chatId")
        Long chatId,

        @NotNull(message = "Ссылка не может быть пустой") @JsonProperty("link")
        String link) {}

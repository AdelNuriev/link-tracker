package backend.academy.linktracker.scrapper.dto.service;

import backend.academy.linktracker.scrapper.validation.SupportedLink;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record TrackLinkRequest(
        @NotNull(message = "ChatId не может быть пустым")
        @Positive(message = "ChatId должен быть положительным числом")
        @JsonProperty("chatId")
        Long chatId,

        @NotNull(message = "Ссылка не может быть пустой") @SupportedLink @JsonProperty("link")
        String link,

        @JsonProperty("tags") List<String> tags) {}

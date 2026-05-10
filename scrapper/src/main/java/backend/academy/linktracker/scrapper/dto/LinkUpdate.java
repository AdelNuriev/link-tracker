package backend.academy.linktracker.scrapper.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

@Builder
public record LinkUpdate(
        @JsonProperty("id") Long id,
        @JsonProperty("url") String url,
        @JsonProperty("chatId") Long chatId,
        @JsonProperty("description") String description,
        @JsonProperty("details") Object details) {}

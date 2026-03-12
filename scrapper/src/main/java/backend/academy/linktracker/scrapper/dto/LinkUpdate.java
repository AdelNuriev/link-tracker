package backend.academy.linktracker.scrapper.dto;

import lombok.Builder;

@Builder
public record LinkUpdate(Long id, String url, Long chatId, String description) {}

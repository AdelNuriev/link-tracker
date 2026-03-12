package backend.academy.linktracker.bot.dto;

import java.util.List;

public record TrackLinkRequest(Long chatId, String link, List<String> tags) {}

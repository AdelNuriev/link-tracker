package backend.academy.linktracker.bot.dto;

import java.util.List;

public record TrackLinkRequest(String link, List<String> tags) {}

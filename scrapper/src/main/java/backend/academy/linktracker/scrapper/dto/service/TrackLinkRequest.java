package backend.academy.linktracker.scrapper.dto.service;

import java.util.List;

public record TrackLinkRequest(String link, List<String> tags) {}

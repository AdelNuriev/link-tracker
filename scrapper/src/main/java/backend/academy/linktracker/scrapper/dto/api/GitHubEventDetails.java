package backend.academy.linktracker.scrapper.dto.api;

import java.time.OffsetDateTime;

public record GitHubEventDetails(
        String eventType, String title, String userLogin, OffsetDateTime createdAt, String previewBody) {}

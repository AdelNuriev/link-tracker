package backend.academy.linktracker.scrapper.dto.api;

import java.time.OffsetDateTime;

public record StackOverflowEventDetails(
        String questionTitle,
        String previewBody,
        String userDisplayName,
        OffsetDateTime creationDate) {}

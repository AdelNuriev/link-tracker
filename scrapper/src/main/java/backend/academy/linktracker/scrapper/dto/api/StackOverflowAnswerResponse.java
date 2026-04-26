package backend.academy.linktracker.scrapper.dto.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.OffsetDateTime;
import java.util.List;

public record StackOverflowAnswerResponse(
        @JsonProperty("items") List<StackOverflowAnswerItem> items) {}

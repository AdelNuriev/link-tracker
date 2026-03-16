package backend.academy.linktracker.scrapper.dto.api;

import backend.academy.linktracker.scrapper.model.StackOverflowQuestionItem;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record StackOverflowQuestionResponse(
    @JsonProperty("items")
    List<StackOverflowQuestionItem> items
) {}

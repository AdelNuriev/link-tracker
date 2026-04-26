package backend.academy.linktracker.scrapper.dto.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.OffsetDateTime;

public record StackOverflowCommentItem(
        @JsonProperty("comment_id") Long commentId,
        @JsonProperty("body") String body,
        @JsonProperty("creation_date") OffsetDateTime creationDate,
        @JsonProperty("owner") Owner owner,
        @JsonProperty("question_title") String questionTitle) {

    public record Owner(@JsonProperty("display_name") String displayName) {}
}

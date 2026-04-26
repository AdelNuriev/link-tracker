package backend.academy.linktracker.scrapper.dto.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.OffsetDateTime;

public record GitHubPullRequestResponse(
        @JsonProperty("id") Long id,
        @JsonProperty("title") String title,
        @JsonProperty("body") String body,
        @JsonProperty("updated_at") OffsetDateTime updatedAt,
        @JsonProperty("user") User user) {

    public record User(@JsonProperty("login") String login) {}
}

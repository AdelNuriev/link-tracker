package backend.academy.linktracker.scrapper.dto.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record ReturningLinkResponse(
    @JsonProperty("id")
    Long id,

    @JsonProperty("url")
    String url,

    @JsonProperty("tags")
    List<String> tags
) {}

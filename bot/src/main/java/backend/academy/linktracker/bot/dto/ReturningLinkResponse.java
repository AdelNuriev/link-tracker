package backend.academy.linktracker.bot.dto;

import java.util.List;

public record ReturningLinkResponse(
    Long id,
    String url,
    List<String> tags
) {}

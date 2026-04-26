package backend.academy.linktracker.scrapper.model;

import java.util.List;

public record FailedLinkReport(Long linkId, String url, String errorMessage) {}

package backend.academy.linktracker.scrapper.model;

public record FailedLinkReport(Long linkId, String url, String errorMessage) {}

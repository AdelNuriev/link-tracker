package backend.academy.linktracker.scrapper.model;

import lombok.Getter;

@Getter
public class ValidationResult {
    @Getter
    private final boolean valid;

    private final LinkType type;
    private final String errorMessage;
    private final String owner;
    private final String repository;
    private final Long questionId;

    private ValidationResult(
            boolean valid, LinkType type, String errorMessage, String owner, String repository, Long questionId) {
        this.valid = valid;
        this.type = type;
        this.errorMessage = errorMessage;
        this.owner = owner;
        this.repository = repository;
        this.questionId = questionId;
    }

    public static ValidationResult validGitHub(String owner, String repo) {
        return new ValidationResult(true, LinkType.GITHUB, null, owner, repo, null);
    }

    public static ValidationResult validStackOverflow(Long questionId) {
        return new ValidationResult(true, LinkType.STACKOVERFLOW, null, null, null, questionId);
    }

    public static ValidationResult invalid(String errorMessage) {
        return new ValidationResult(false, LinkType.UNKNOWN, errorMessage, null, null, null);
    }

    public boolean isGitHub() {
        return type == LinkType.GITHUB;
    }

    public boolean isStackOverflow() {
        return type == LinkType.STACKOVERFLOW;
    }
}

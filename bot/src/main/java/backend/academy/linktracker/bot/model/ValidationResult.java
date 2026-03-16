package backend.academy.linktracker.bot.model;

import lombok.Getter;

@Getter
public class ValidationResult {
    private final boolean valid;
    private final String message;
    private final String detailedMessage;

    private ValidationResult(boolean valid, String message, String detailedMessage) {
        this.valid = valid;
        this.message = message;
        this.detailedMessage = detailedMessage;
    }

    public static ValidationResult valid() {
        return new ValidationResult(true, null, null);
    }

    public static ValidationResult invalid(String message, String detailedMessage) {
        return new ValidationResult(false, message, detailedMessage);
    }

    public static ValidationResult invalid(String message) {
        return new ValidationResult(false, message, message);
    }

    public boolean isInvalid() {
        return !valid;
    }
}

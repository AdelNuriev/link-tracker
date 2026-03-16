package backend.academy.linktracker.bot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record LinkUpdate(
    @Positive
    Long id,

    @NotBlank
    String url,

    @NotBlank
    String description,

    @NotBlank
    String chatId
) {}

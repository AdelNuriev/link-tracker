package backend.academy.linktracker.bot.dto;

public record LinkUpdate(Long id, String url, String description, String chatId) {}

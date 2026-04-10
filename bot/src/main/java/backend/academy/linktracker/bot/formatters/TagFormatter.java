package backend.academy.linktracker.bot.formatters;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class TagFormatter {

    public String format(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return "без тегов";
        }
        return String.format("теги: %s", String.join(", ", tags));
    }

    public List<String> parse(String tagsInput) {
        if (tagsInput == null || tagsInput.trim().isEmpty()) {
            return List.of();
        }

        return Arrays.stream(tagsInput.split(","))
                .map(String::trim)
                .filter(tag -> !tag.isEmpty())
                .map(String::toLowerCase)
                .collect(Collectors.toList());
    }
}

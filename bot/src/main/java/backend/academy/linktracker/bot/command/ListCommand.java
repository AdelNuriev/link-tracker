package backend.academy.linktracker.bot.command;

import backend.academy.linktracker.bot.dto.ReturningLinkResponse;
import java.util.List;
import backend.academy.linktracker.bot.service.LinkService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ListCommand implements BotCommand {

    private final LinkService linkService;

    @Override
    public String getCommandSyntax() {
        return "/list";
    }

    @Override
    public boolean supports(String command) {
        return "/list".equalsIgnoreCase(command);
    }

    @Override
    public String execute(Long chatId, String args) {
        String tag = (args != null && !args.isBlank()) ? args.trim() : null;
        List<ReturningLinkResponse> links;

        if (tag != null) {
            links = linkService.getLinksByTag(chatId, tag);
            if (links.isEmpty()) {
                return "Нет отслеживаемых ссылок с тегом \"" + tag + "\".";
            }
        } else {
            links = linkService.getAllLinks(chatId);
            if (links.isEmpty()) {
                return "Список отслеживаемых ссылок пуст.";
            }
        }

        List<ReturningLinkResponse> validLinks = links.stream()
            .filter(link -> link.url() != null)
            .toList();

        StringBuilder response = new StringBuilder("Отслеживаемые ссылки:\n");
        for (int i = 0; i < validLinks.size(); i++) {
            ReturningLinkResponse link = validLinks.get(i);
            response.append(i + 1).append(". ").append(link.url());
            if (link.tags() != null && !link.tags().isEmpty()) {
                response.append(" [").append(String.join(", ", link.tags())).append("]");
            }
            response.append("\n");
        }

        return response.toString();
    }
}

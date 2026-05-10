package backend.academy.linktracker.scrapper.repository.pureSql;

import backend.academy.linktracker.scrapper.model.Link;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface JdbcLinkRepository {
    Long save(Link link);

    Optional<Link> findByUrl(String url);

    List<Link> findLinksByChatId(Long chatId);

    List<Link> findLinksToCheck(OffsetDateTime threshold);

    List<Link> findLinksByChatIdAndTag(Long chatId, String tag);

    void delete(Link link);
}

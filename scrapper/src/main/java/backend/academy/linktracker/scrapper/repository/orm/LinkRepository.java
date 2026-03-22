package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.model.Link;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface LinkRepository extends JpaRepository<Link, Long> {

    Optional<Link> findByUrl(String url);

    @Query("SELECT l FROM Link l WHERE l.checkedAt < :threshold")
    List<Link> findLinksToCheck(@Param("threshold") OffsetDateTime threshold);

    @Query("SELECT l FROM Link l JOIN l.chats c WHERE c.id = :chatId")
    List<Link> findLinksByChatId(@Param("chatId") Long chatId);

    @Query("SELECT l FROM Link l JOIN l.chats c WHERE c.id = :chatId AND :tag MEMBER OF l.tags")
    List<Link> findLinksByChatIdAndTag(@Param("chatId") Long chatId, @Param("tag") String tag);
}

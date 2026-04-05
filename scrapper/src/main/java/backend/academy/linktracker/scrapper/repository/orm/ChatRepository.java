package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.model.Chat;
import backend.academy.linktracker.scrapper.model.Link;
import org.jetbrains.annotations.NotNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChatRepository extends JpaRepository<Chat, Long> {

    @Query("SELECT c FROM Chat c LEFT JOIN FETCH c.links WHERE c.id = :chatId")
    Optional<Chat> findByIdWithLinks(@Param("chatId") Long chatId);

    @Query("SELECT c FROM Chat c JOIN c.links l WHERE l = :link")
    List<Chat> getSubscribedChats(@Param("link") Link link);

    boolean existsById(@NotNull Long chatId);
}

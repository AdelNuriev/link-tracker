package backend.academy.linktracker.scrapper.repository.pureSql;

import backend.academy.linktracker.scrapper.model.Chat;
import java.util.List;
import java.util.Optional;

public interface JdbcChatRepository {
    void save(Chat chat);

    Optional<Chat> findById(Long id);

    Optional<Chat> findByIdWithLinks(Long id);

    void deleteById(Long id);

    boolean existsById(Long id);

    List<Chat> findAll();
}

package backend.academy.linktracker.scrapper.repository.pureSql;

import backend.academy.linktracker.scrapper.model.Chat;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.repository.pureSql.dataSource.DatabaseConnection;
import java.sql.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

@Slf4j
@Repository
public class JdbcChatRepositoryImpl implements JdbcChatRepository {

    private final DatabaseConnection databaseConnection;
    private final JdbcLinkRepository linkRepository;

    private static final String SAVE_QUERY = """
        INSERT INTO chats (id, title, created_at, updated_at)
        VALUES (?, ?, ?, ?)
        ON CONFLICT (id) DO UPDATE SET
            title = EXCLUDED.title,
            updated_at = EXCLUDED.updated_at
        """;

    private static final String FIND_BY_ID_QUERY = """
        SELECT id, title, created_at, updated_at
        FROM chats
        WHERE id = ?
        """;

    private static final String FIND_BY_ID_WITH_LINKS_QUERY = """
        SELECT c.id, c.title, c.created_at, c.updated_at,
               l.id as link_id, l.url, l.type, l.checked_at, l.updated_at as link_updated_at, l.created_at as link_created_at,
               lt.tag
        FROM chats c
        LEFT JOIN chat_links cl ON c.id = cl.chat_id
        LEFT JOIN links l ON cl.link_id = l.id
        LEFT JOIN link_tags lt ON l.id = lt.link_id
        WHERE c.id = ?
        """;

    private static final String DELETE_BY_ID_QUERY = """
        DELETE FROM chats WHERE id = ?
        """;

    private static final String EXISTS_BY_ID_QUERY = """
        SELECT COUNT(*) FROM chats WHERE id = ?
        """;

    private static final String FIND_ALL_QUERY = """
        SELECT id, title, created_at, updated_at
        FROM chats
        ORDER BY id
        """;

    private static final String INSERT_CHAT_LINK_QUERY = """
        INSERT INTO chat_links (chat_id, link_id, created_at)
        VALUES (?, ?, ?)
        ON CONFLICT DO NOTHING
        """;

    private static final String DELETE_CHAT_LINKS_QUERY = """
        DELETE FROM chat_links WHERE chat_id = ?
        """;

    public JdbcChatRepositoryImpl(DatabaseConnection databaseConnection, JdbcLinkRepository linkRepository) {
        this.databaseConnection = databaseConnection;
        this.linkRepository = linkRepository;
    }

    @Override
    public void save(Chat chat) {
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(SAVE_QUERY)) {

            statement.setLong(1, chat.getId());
            statement.setString(2, chat.getTitle());
            statement.setTimestamp(3, Timestamp.from(chat.getCreatedAt().toInstant()));
            statement.setTimestamp(4, Timestamp.from(chat.getUpdatedAt().toInstant()));

            statement.executeUpdate();

            if (chat.getLinks() != null && !chat.getLinks().isEmpty()) {
                saveChatLinks(connection, chat);
            }

            log.debug("Чат {} успешно сохранен", chat.getId());

        } catch (SQLException e) {
            log.error("Ошибка при сохранении чата: {}", chat.getId(), e);
            throw new RuntimeException("Error saving chat", e);
        }
    }

    @Override
    public Optional<Chat> findById(Long id) {
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(FIND_BY_ID_QUERY)) {

            statement.setLong(1, id);
            ResultSet resultSet = statement.executeQuery();

            if (resultSet.next()) {
                Chat chat = mapResultSetToChat(resultSet);
                chat.setLinks(new ArrayList<>(linkRepository.findLinksByChatId(id)));
                return Optional.of(chat);
            }
            return Optional.empty();

        } catch (SQLException e) {
            log.error("Ошибка при поиске чата по id: {}", id, e);
            throw new RuntimeException("Error finding chat by id", e);
        }
    }

    @Override
    public Optional<Chat> findByIdWithLinks(Long id) {
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(FIND_BY_ID_WITH_LINKS_QUERY)) {

            statement.setLong(1, id);
            ResultSet resultSet = statement.executeQuery();

            Chat chat = null;
            java.util.Map<Long, Link> linksMap = new java.util.HashMap<>();

            while (resultSet.next()) {
                if (chat == null) {
                    chat = mapResultSetToChat(resultSet);
                    chat.setLinks(new ArrayList<>());
                }

                Long linkId = resultSet.getLong("link_id");
                if (linkId != 0 && !linksMap.containsKey(linkId)) {
                    Link link = mapResultSetToLink(resultSet);
                    linksMap.put(linkId, link);
                    chat.getLinks().add(link);
                }
            }

            return Optional.ofNullable(chat);

        } catch (SQLException e) {
            log.error("Ошибка при поиске чата с ссылками по id: {}", id, e);
            throw new RuntimeException("Error finding chat with links by id", e);
        }
    }

    @Override
    public void deleteById(Long id) {
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(DELETE_BY_ID_QUERY)) {

            statement.setLong(1, id);
            statement.executeUpdate();
            log.debug("Чат {} успешно удален", id);

        } catch (SQLException e) {
            log.error("Ошибка при удалении чата: {}", id, e);
            throw new RuntimeException("Error deleting chat", e);
        }
    }

    @Override
    public boolean existsById(Long id) {
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(EXISTS_BY_ID_QUERY)) {

            statement.setLong(1, id);
            ResultSet resultSet = statement.executeQuery();

            if (resultSet.next()) {
                return resultSet.getInt(1) > 0;
            }
            return false;

        } catch (SQLException e) {
            log.error("Ошибка при проверке существования чата: {}", id, e);
            throw new RuntimeException("Error checking chat existence", e);
        }
    }

    @Override
    public List<Chat> findAll() {
        List<Chat> chats = new ArrayList<>();
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(FIND_ALL_QUERY)) {

            ResultSet resultSet = statement.executeQuery();

            while (resultSet.next()) {
                Chat chat = mapResultSetToChat(resultSet);
                chat.setLinks(new ArrayList<>(linkRepository.findLinksByChatId(chat.getId())));
                chats.add(chat);
            }
            return chats;

        } catch (SQLException e) {
            log.error("Ошибка при получении всех чатов", e);
            throw new RuntimeException("Error finding all chats", e);
        }
    }

    private void saveChatLinks(Connection connection, Chat chat) throws SQLException {
        deleteChatLinks(connection, chat.getId());

        try (PreparedStatement statement = connection.prepareStatement(INSERT_CHAT_LINK_QUERY)) {
            for (Link link : chat.getLinks()) {
                statement.setLong(1, chat.getId());
                statement.setLong(2, link.getId());
                statement.setTimestamp(3, Timestamp.from(OffsetDateTime.now().toInstant()));
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private void deleteChatLinks(Connection connection, Long chatId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(DELETE_CHAT_LINKS_QUERY)) {
            statement.setLong(1, chatId);
            statement.executeUpdate();
        }
    }

    private Chat mapResultSetToChat(ResultSet resultSet) throws SQLException {
        Chat chat = new Chat();
        chat.setId(resultSet.getLong("id"));
        chat.setTitle(resultSet.getString("title"));
        chat.setCreatedAt(resultSet.getTimestamp("created_at").toInstant().atOffset(ZoneOffset.UTC));
        chat.setUpdatedAt(resultSet.getTimestamp("updated_at").toInstant().atOffset(ZoneOffset.UTC));
        return chat;
    }

    private Link mapResultSetToLink(ResultSet resultSet) throws SQLException {
        Link link = new Link();
        link.setId(resultSet.getLong("link_id"));
        link.setUrl(resultSet.getString("url"));
        link.setType(backend.academy.linktracker.scrapper.model.LinkType.valueOf(resultSet.getString("type")));
        link.setCheckedAt(resultSet.getTimestamp("checked_at").toInstant().atOffset(ZoneOffset.UTC));
        if (resultSet.getTimestamp("link_updated_at") != null) {
            link.setUpdatedAt(
                    resultSet.getTimestamp("link_updated_at").toInstant().atOffset(ZoneOffset.UTC));
        }
        link.setCreatedAt(resultSet.getTimestamp("link_created_at").toInstant().atOffset(ZoneOffset.UTC));
        return link;
    }
}

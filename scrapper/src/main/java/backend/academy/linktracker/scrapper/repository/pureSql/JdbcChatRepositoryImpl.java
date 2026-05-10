package backend.academy.linktracker.scrapper.repository.pureSql;

import backend.academy.linktracker.scrapper.model.Chat;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.model.LinkType;
import backend.academy.linktracker.scrapper.repository.pureSql.dataSource.DatabaseConnection;
import java.sql.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;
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

    private static final String DELETE_BY_ID_QUERY = "DELETE FROM chats WHERE id = ?";
    private static final String EXISTS_BY_ID_QUERY = "SELECT COUNT(*) FROM chats WHERE id = ?";
    private static final String FIND_ALL_QUERY = "SELECT id, title, created_at, updated_at FROM chats ORDER BY id";
    private static final String INSERT_CHAT_LINK_QUERY =
            "INSERT INTO chat_links (chat_id, link_id, created_at) VALUES (?, ?, ?) ON CONFLICT DO NOTHING";
    private static final String DELETE_CHAT_LINKS_QUERY = "DELETE FROM chat_links WHERE chat_id = ?";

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

            log.atDebug()
                    .setMessage("Чат успешно сохранен")
                    .addKeyValue("chatId", chat.getId())
                    .log();
        } catch (SQLException e) {
            log.atError()
                    .setMessage("Ошибка при сохранении чата")
                    .addKeyValue("chatId", chat.getId())
                    .setCause(e)
                    .log();
            throw new RuntimeException("Ошибка сохранения чата", e);
        }
    }

    @Override
    public Optional<Chat> findById(Long id) {
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(FIND_BY_ID_QUERY)) {

            statement.setLong(1, id);
            ResultSet rs = statement.executeQuery();

            if (rs.next()) {
                Chat chat = mapResultSetToChat(rs);
                chat.setLinks(new ArrayList<>(linkRepository.findLinksByChatId(id)));
                return Optional.of(chat);
            }
            return Optional.empty();
        } catch (SQLException e) {
            log.atError()
                    .setMessage("Ошибка при поиске чата по id")
                    .addKeyValue("chatId", id)
                    .setCause(e)
                    .log();
            throw new RuntimeException("Ошибка поиска чата", e);
        }
    }

    @Override
    public Optional<Chat> findByIdWithLinks(Long id) {
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(FIND_BY_ID_WITH_LINKS_QUERY)) {

            statement.setLong(1, id);
            ResultSet rs = statement.executeQuery();

            Chat chat = null;
            Map<Long, Link> linksMap = new LinkedHashMap<>();

            while (rs.next()) {
                if (chat == null) {
                    chat = mapResultSetToChat(rs);
                    chat.setLinks(new ArrayList<>());
                }

                Long linkId = rs.getLong("link_id");
                if (linkId != 0 && !linksMap.containsKey(linkId)) {
                    Link link = mapResultSetToLink(rs);
                    linksMap.put(linkId, link);
                    chat.getLinks().add(link);
                }
            }

            return Optional.ofNullable(chat);
        } catch (SQLException e) {
            log.atError()
                    .setMessage("Ошибка при поиске чата с ссылками по id")
                    .addKeyValue("chatId", id)
                    .setCause(e)
                    .log();
            throw new RuntimeException("Ошибка поиска чата с ссылками", e);
        }
    }

    @Override
    public void deleteById(Long id) {
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(DELETE_BY_ID_QUERY)) {

            statement.setLong(1, id);
            statement.executeUpdate();

            log.atDebug()
                    .setMessage("Чат успешно удален")
                    .addKeyValue("chatId", id)
                    .log();
        } catch (SQLException e) {
            log.atError()
                    .setMessage("Ошибка при удалении чата")
                    .addKeyValue("chatId", id)
                    .setCause(e)
                    .log();
            throw new RuntimeException("Ошибка удаления чата", e);
        }
    }

    @Override
    public boolean existsById(Long id) {
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(EXISTS_BY_ID_QUERY)) {

            statement.setLong(1, id);
            ResultSet rs = statement.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        } catch (SQLException e) {
            log.atError()
                    .setMessage("Ошибка при проверке существования чата")
                    .addKeyValue("chatId", id)
                    .setCause(e)
                    .log();
            throw new RuntimeException("Ошибка проверки существования чата", e);
        }
    }

    @Override
    public List<Chat> findAll() {
        List<Chat> chats = new ArrayList<>();
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(FIND_ALL_QUERY)) {

            ResultSet rs = statement.executeQuery();
            while (rs.next()) {
                Chat chat = mapResultSetToChat(rs);
                chat.setLinks(new ArrayList<>(linkRepository.findLinksByChatId(chat.getId())));
                chats.add(chat);
            }
            return chats;
        } catch (SQLException e) {
            log.atError()
                    .setMessage("Ошибка при получении всех чатов")
                    .setCause(e)
                    .log();
            throw new RuntimeException("Ошибка получения всех чатов", e);
        }
    }

    private void saveChatLinks(Connection connection, Chat chat) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement(DELETE_CHAT_LINKS_QUERY)) {
            stmt.setLong(1, chat.getId());
            stmt.executeUpdate();
        }

        try (PreparedStatement stmt = connection.prepareStatement(INSERT_CHAT_LINK_QUERY)) {
            for (Link link : chat.getLinks()) {
                stmt.setLong(1, chat.getId());
                stmt.setLong(2, link.getId());
                stmt.setTimestamp(3, Timestamp.from(OffsetDateTime.now().toInstant()));
                stmt.addBatch();
            }
            stmt.executeBatch();
        }
    }

    private Chat mapResultSetToChat(ResultSet rs) throws SQLException {
        Chat chat = new Chat();
        chat.setId(rs.getLong("id"));
        chat.setTitle(rs.getString("title"));
        chat.setCreatedAt(rs.getTimestamp("created_at").toInstant().atOffset(ZoneOffset.UTC));
        chat.setUpdatedAt(rs.getTimestamp("updated_at").toInstant().atOffset(ZoneOffset.UTC));
        return chat;
    }

    private Link mapResultSetToLink(ResultSet rs) throws SQLException {
        Link link = new Link();
        link.setId(rs.getLong("link_id"));
        link.setUrl(rs.getString("url"));
        link.setType(LinkType.valueOf(rs.getString("type")));
        link.setCheckedAt(rs.getTimestamp("checked_at").toInstant().atOffset(ZoneOffset.UTC));
        if (rs.getTimestamp("link_updated_at") != null) {
            link.setUpdatedAt(rs.getTimestamp("link_updated_at").toInstant().atOffset(ZoneOffset.UTC));
        }
        link.setCreatedAt(rs.getTimestamp("link_created_at").toInstant().atOffset(ZoneOffset.UTC));
        return link;
    }
}

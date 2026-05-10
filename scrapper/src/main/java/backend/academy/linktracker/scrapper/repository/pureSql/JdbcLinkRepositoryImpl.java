package backend.academy.linktracker.scrapper.repository.pureSql;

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
public class JdbcLinkRepositoryImpl implements JdbcLinkRepository {

    private final DatabaseConnection databaseConnection;

    private static final String SAVE_QUERY = """
        INSERT INTO links (url, type, checked_at, updated_at, created_at)
        VALUES (?, ?::varchar, ?, ?, ?)
        RETURNING id
        """;

    private static final String FIND_BY_URL_QUERY = """
        SELECT id, url, type, checked_at, updated_at, created_at
        FROM links
        WHERE url = ?
        """;

    private static final String FIND_BY_CHAT_ID_QUERY = """
        SELECT l.id, l.url, l.type, l.checked_at, l.updated_at, l.created_at, lt.tag
        FROM links l
        JOIN chat_links cl ON l.id = cl.link_id
        LEFT JOIN link_tags lt ON l.id = lt.link_id
        WHERE cl.chat_id = ?
        ORDER BY l.id
        """;

    private static final String FIND_LINKS_TO_CHECK_QUERY = """
        SELECT id, url, type, checked_at, updated_at, created_at
        FROM links
        WHERE checked_at < ?
        ORDER BY checked_at
        """;

    private static final String FIND_BY_CHAT_AND_TAG_QUERY = """
        SELECT l.id, l.url, l.type, l.checked_at, l.updated_at, l.created_at, lt.tag
        FROM links l
        JOIN chat_links cl ON l.id = cl.link_id
        JOIN link_tags lt ON l.id = lt.link_id
        WHERE cl.chat_id = ? AND lt.tag = ?
        ORDER BY l.id
        """;

    private static final String DELETE_QUERY = "DELETE FROM links WHERE id = ?";
    private static final String INSERT_TAG_QUERY =
            "INSERT INTO link_tags (link_id, tag) VALUES (?, ?) ON CONFLICT DO NOTHING";
    private static final String FIND_TAGS_QUERY = "SELECT tag FROM link_tags WHERE link_id = ?";

    public JdbcLinkRepositoryImpl(DatabaseConnection databaseConnection) {
        this.databaseConnection = databaseConnection;
    }

    @Override
    public Long save(Link link) {
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(SAVE_QUERY)) {

            statement.setString(1, link.getUrl());
            statement.setString(2, link.getType().name());
            statement.setTimestamp(3, Timestamp.from(link.getCheckedAt().toInstant()));
            statement.setTimestamp(
                    4,
                    link.getUpdatedAt() != null
                            ? Timestamp.from(link.getUpdatedAt().toInstant())
                            : null);
            statement.setTimestamp(5, Timestamp.from(link.getCreatedAt().toInstant()));

            ResultSet rs = statement.executeQuery();
            if (rs.next()) {
                Long id = rs.getLong("id");
                link.setId(id);
                saveTags(connection, id, link.getTags());

                log.atDebug()
                        .setMessage("Ссылка успешно сохранена")
                        .addKeyValue("linkId", id)
                        .addKeyValue("url", link.getUrl())
                        .log();
                return id;
            }
            throw new SQLException("Не удалось создать ссылку");
        } catch (SQLException e) {
            log.atError()
                    .setMessage("Ошибка при сохранении ссылки")
                    .addKeyValue("url", link.getUrl())
                    .setCause(e)
                    .log();
            throw new RuntimeException("Ошибка сохранения ссылки", e);
        }
    }

    @Override
    public Optional<Link> findByUrl(String url) {
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(FIND_BY_URL_QUERY)) {

            statement.setString(1, url);
            ResultSet rs = statement.executeQuery();

            if (rs.next()) {
                Link link = mapResultSetToLink(rs);
                loadTags(connection, link);
                return Optional.of(link);
            }
            return Optional.empty();
        } catch (SQLException e) {
            log.atError()
                    .setMessage("Ошибка при поиске ссылки по URL")
                    .addKeyValue("url", url)
                    .setCause(e)
                    .log();
            throw new RuntimeException("Ошибка поиска ссылки", e);
        }
    }

    @Override
    public List<Link> findLinksByChatId(Long chatId) {
        Map<Long, Link> linksMap = new LinkedHashMap<>();

        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(FIND_BY_CHAT_ID_QUERY)) {

            statement.setLong(1, chatId);
            ResultSet rs = statement.executeQuery();

            while (rs.next()) {
                Long linkId = rs.getLong("id");
                Link link = linksMap.get(linkId);

                if (link == null) {
                    link = mapResultSetToLink(rs);
                    link.setTags(new ArrayList<>());
                    linksMap.put(linkId, link);
                }

                String tag = rs.getString("tag");
                if (tag != null) {
                    link.getTags().add(tag);
                }
            }

            return new ArrayList<>(linksMap.values());
        } catch (SQLException e) {
            log.atError()
                    .setMessage("Ошибка при поиске ссылок по chatId")
                    .addKeyValue("chatId", chatId)
                    .setCause(e)
                    .log();
            throw new RuntimeException("Ошибка поиска ссылок по чату", e);
        }
    }

    @Override
    public List<Link> findLinksToCheck(OffsetDateTime threshold) {
        List<Link> links = new ArrayList<>();

        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(FIND_LINKS_TO_CHECK_QUERY)) {

            statement.setTimestamp(1, Timestamp.from(threshold.toInstant()));
            ResultSet rs = statement.executeQuery();

            while (rs.next()) {
                Link link = mapResultSetToLink(rs);
                loadTags(connection, link);
                links.add(link);
            }

            log.atDebug()
                    .setMessage("Найдены ссылки для проверки")
                    .addKeyValue("count", links.size())
                    .log();

            return links;
        } catch (SQLException e) {
            log.atError()
                    .setMessage("Ошибка при поиске ссылок для проверки")
                    .setCause(e)
                    .log();
            throw new RuntimeException("Ошибка поиска ссылок для проверки", e);
        }
    }

    @Override
    public List<Link> findLinksByChatIdAndTag(Long chatId, String tag) {
        Map<Long, Link> linksMap = new LinkedHashMap<>();

        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(FIND_BY_CHAT_AND_TAG_QUERY)) {

            statement.setLong(1, chatId);
            statement.setString(2, tag);
            ResultSet rs = statement.executeQuery();

            while (rs.next()) {
                Long linkId = rs.getLong("id");
                Link link = linksMap.get(linkId);

                if (link == null) {
                    link = mapResultSetToLink(rs);
                    link.setTags(new ArrayList<>());
                    linksMap.put(linkId, link);
                }

                String tagValue = rs.getString("tag");
                if (tagValue != null) {
                    link.getTags().add(tagValue);
                }
            }

            return new ArrayList<>(linksMap.values());
        } catch (SQLException e) {
            log.atError()
                    .setMessage("Ошибка при поиске ссылок по чату и тегу")
                    .addKeyValue("chatId", chatId)
                    .addKeyValue("tag", tag)
                    .setCause(e)
                    .log();
            throw new RuntimeException("Ошибка поиска ссылок по чату и тегу", e);
        }
    }

    @Override
    public void delete(Link link) {
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(DELETE_QUERY)) {

            statement.setLong(1, link.getId());
            statement.executeUpdate();

            log.atDebug()
                    .setMessage("Ссылка успешно удалена")
                    .addKeyValue("linkId", link.getId())
                    .addKeyValue("url", link.getUrl())
                    .log();
        } catch (SQLException e) {
            log.atError()
                    .setMessage("Ошибка при удалении ссылки")
                    .addKeyValue("linkId", link.getId())
                    .setCause(e)
                    .log();
            throw new RuntimeException("Ошибка удаления ссылки", e);
        }
    }

    private void saveTags(Connection connection, Long linkId, List<String> tags) throws SQLException {
        if (tags == null || tags.isEmpty()) {
            return;
        }

        try (PreparedStatement statement = connection.prepareStatement(INSERT_TAG_QUERY)) {
            for (String tag : tags) {
                statement.setLong(1, linkId);
                statement.setString(2, tag);
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private void loadTags(Connection connection, Link link) throws SQLException {
        List<String> tags = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(FIND_TAGS_QUERY)) {
            statement.setLong(1, link.getId());
            ResultSet rs = statement.executeQuery();

            while (rs.next()) {
                tags.add(rs.getString("tag"));
            }
        }

        link.setTags(tags);
    }

    private Link mapResultSetToLink(ResultSet rs) throws SQLException {
        Link link = new Link();
        link.setId(rs.getLong("id"));
        link.setUrl(rs.getString("url"));
        link.setType(LinkType.valueOf(rs.getString("type")));
        link.setCheckedAt(rs.getTimestamp("checked_at").toInstant().atOffset(ZoneOffset.UTC));
        if (rs.getTimestamp("updated_at") != null) {
            link.setUpdatedAt(rs.getTimestamp("updated_at").toInstant().atOffset(ZoneOffset.UTC));
        }
        link.setCreatedAt(rs.getTimestamp("created_at").toInstant().atOffset(ZoneOffset.UTC));
        return link;
    }
}

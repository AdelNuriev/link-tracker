package backend.academy.linktracker.scrapper.repository.pureSql;

import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.model.LinkType;
import backend.academy.linktracker.scrapper.repository.pureSql.dataSource.DatabaseConnection;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;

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
        SELECT l.id, l.url, l.type, l.checked_at, l.updated_at, l.created_at,
               lt.tag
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
        SELECT l.id, l.url, l.type, l.checked_at, l.updated_at, l.created_at,
               lt.tag
        FROM links l
        JOIN chat_links cl ON l.id = cl.link_id
        JOIN link_tags lt ON l.id = lt.link_id
        WHERE cl.chat_id = ? AND lt.tag = ?
        ORDER BY l.id
        """;

    private static final String UPDATE_QUERY = """
        UPDATE links
        SET url = ?, type = ?::varchar, checked_at = ?, updated_at = ?
        WHERE id = ?
        """;

    private static final String DELETE_QUERY = """
        DELETE FROM links WHERE id = ?
        """;

    private static final String INSERT_TAG_QUERY = """
        INSERT INTO link_tags (link_id, tag) VALUES (?, ?)
        ON CONFLICT DO NOTHING
        """;

    private static final String DELETE_TAGS_QUERY = """
        DELETE FROM link_tags WHERE link_id = ?
        """;

    private static final String FIND_TAGS_QUERY = """
        SELECT tag FROM link_tags WHERE link_id = ?
        """;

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
            statement.setTimestamp(4, link.getUpdatedAt() != null ?
                Timestamp.from(link.getUpdatedAt().toInstant()) : null);
            statement.setTimestamp(5, Timestamp.from(link.getCreatedAt().toInstant()));

            ResultSet resultSet = statement.executeQuery();
            if (resultSet.next()) {
                Long id = resultSet.getLong("id");
                link.setId(id);
                saveTags(connection, id, link.getTags());
                return id;
            }
            throw new SQLException("Link creation failed");

        } catch (SQLException e) {
            log.error("Ошибка при сохранении ссылки: {}", link.getUrl(), e);
            throw new RuntimeException("Error saving link", e);
        }
    }

    @Override
    public Optional<Link> findByUrl(String url) {
        try (Connection connection = databaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_BY_URL_QUERY)) {

            statement.setString(1, url);
            ResultSet resultSet = statement.executeQuery();

            if (resultSet.next()) {
                Link link = mapResultSetToLink(resultSet);
                loadTags(connection, link);
                return Optional.of(link);
            }
            return Optional.empty();

        } catch (SQLException e) {
            log.error("Ошибка при поиске ссылки по URL: {}", url, e);
            throw new RuntimeException("Error finding link by url", e);
        }
    }

    @Override
    public List<Link> findLinksByChatId(Long chatId) {
        Map<Long, Link> linksMap = new LinkedHashMap<>();

        try (Connection connection = databaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_BY_CHAT_ID_QUERY)) {

            statement.setLong(1, chatId);
            ResultSet resultSet = statement.executeQuery();

            while (resultSet.next()) {
                Long linkId = resultSet.getLong("id");
                Link link = linksMap.get(linkId);

                if (link == null) {
                    link = mapResultSetToLink(resultSet);
                    link.setTags(new ArrayList<>());
                    linksMap.put(linkId, link);
                }

                String tag = resultSet.getString("tag");
                if (tag != null) {
                    link.getTags().add(tag);
                }
            }

            return new ArrayList<>(linksMap.values());

        } catch (SQLException e) {
            log.error("Ошибка при поиске ссылок по chatId: {}", chatId, e);
            throw new RuntimeException("Error finding links by chat id", e);
        }
    }

    @Override
    public List<Link> findLinksToCheck(OffsetDateTime threshold) {
        List<Link> links = new ArrayList<>();

        try (Connection connection = databaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_LINKS_TO_CHECK_QUERY)) {

            statement.setTimestamp(1, Timestamp.from(threshold.toInstant()));
            ResultSet resultSet = statement.executeQuery();

            while (resultSet.next()) {
                Link link = mapResultSetToLink(resultSet);
                loadTags(connection, link);
                links.add(link);
            }
            return links;

        } catch (SQLException e) {
            log.error("Ошибка при поиске ссылок для проверки", e);
            throw new RuntimeException("Error finding links to check", e);
        }
    }

    @Override
    public List<Link> findLinksByChatIdAndTag(Long chatId, String tag) {
        Map<Long, Link> linksMap = new LinkedHashMap<>();

        try (Connection connection = databaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_BY_CHAT_AND_TAG_QUERY)) {

            statement.setLong(1, chatId);
            statement.setString(2, tag);
            ResultSet resultSet = statement.executeQuery();

            while (resultSet.next()) {
                Long linkId = resultSet.getLong("id");
                Link link = linksMap.get(linkId);

                if (link == null) {
                    link = mapResultSetToLink(resultSet);
                    link.setTags(new ArrayList<>());
                    linksMap.put(linkId, link);
                }

                String tagValue = resultSet.getString("tag");
                if (tagValue != null) {
                    link.getTags().add(tagValue);
                }
            }

            return new ArrayList<>(linksMap.values());

        } catch (SQLException e) {
            log.error("Ошибка при поиске ссылок по чату {} и тегу {}", chatId, tag, e);
            throw new RuntimeException("Error finding links by chat and tag", e);
        }
    }

    @Override
    public void delete(Link link) {
        try (Connection connection = databaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(DELETE_QUERY)) {

            statement.setLong(1, link.getId());
            statement.executeUpdate();
            log.debug("Ссылка {} успешно удалена", link.getId());

        } catch (SQLException e) {
            log.error("Ошибка при удалении ссылки: {}", link.getId(), e);
            throw new RuntimeException("Error deleting link", e);
        }
    }

    @Override
    public void update(Link link) {
        try (Connection connection = databaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(UPDATE_QUERY)) {

            statement.setString(1, link.getUrl());
            statement.setString(2, link.getType().name());
            statement.setTimestamp(3, Timestamp.from(link.getCheckedAt().toInstant()));
            statement.setTimestamp(4, link.getUpdatedAt() != null ?
                Timestamp.from(link.getUpdatedAt().toInstant()) : null);
            statement.setLong(5, link.getId());

            statement.executeUpdate();

            updateTags(connection, link);
            log.debug("Ссылка {} успешно обновлена", link.getId());

        } catch (SQLException e) {
            log.error("Ошибка при обновлении ссылки: {}", link.getId(), e);
            throw new RuntimeException("Error updating link", e);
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

    private void updateTags(Connection connection, Link link) throws SQLException {
        deleteTags(connection, link.getId());
        saveTags(connection, link.getId(), link.getTags());
    }

    private void deleteTags(Connection connection, Long linkId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(DELETE_TAGS_QUERY)) {
            statement.setLong(1, linkId);
            statement.executeUpdate();
        }
    }

    private void loadTags(Connection connection, Link link) throws SQLException {
        List<String> tags = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(FIND_TAGS_QUERY)) {
            statement.setLong(1, link.getId());
            ResultSet resultSet = statement.executeQuery();

            while (resultSet.next()) {
                tags.add(resultSet.getString("tag"));
            }
        }

        link.setTags(tags);
    }

    private Link mapResultSetToLink(ResultSet resultSet) throws SQLException {
        Link link = new Link();
        link.setId(resultSet.getLong("id"));
        link.setUrl(resultSet.getString("url"));
        link.setType(LinkType.valueOf(resultSet.getString("type")));
        link.setCheckedAt(resultSet.getTimestamp("checked_at").toInstant().atOffset(ZoneOffset.UTC));
        if (resultSet.getTimestamp("updated_at") != null) {
            link.setUpdatedAt(resultSet.getTimestamp("updated_at").toInstant().atOffset(ZoneOffset.UTC));
        }
        link.setCreatedAt(resultSet.getTimestamp("created_at").toInstant().atOffset(ZoneOffset.UTC));
        return link;
    }
}

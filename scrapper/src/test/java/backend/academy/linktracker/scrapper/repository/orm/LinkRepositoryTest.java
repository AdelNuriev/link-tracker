package backend.academy.linktracker.scrapper.repository.orm;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.model.LinkType;
import backend.academy.linktracker.scrapper.repository.BaseIntegrationTest;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

@Transactional
@DisplayName("Тесты репозитория ссылок")
class LinkRepositoryTest extends BaseIntegrationTest {

    @Autowired
    private LinkRepository linkRepository;

    private Link testLink;

    @BeforeEach
    void setUp() {
        testLink = new Link();
        testLink.setUrl("https://github.com/user/repo");
        testLink.setType(LinkType.GITHUB);
        testLink.setTags(List.of("work", "important"));
        testLink.setCheckedAt(OffsetDateTime.now());
        testLink.setUpdatedAt(OffsetDateTime.now());
        testLink = linkRepository.save(testLink);
    }

    @Test
    @DisplayName("Сохранение и поиск ссылки по URL")
    void testFindByUrl() {
        Optional<Link> found = linkRepository.findByUrl("https://github.com/user/repo");

        assertThat(found).isPresent();
        assertThat(found.get().getUrl()).isEqualTo("https://github.com/user/repo");
        assertThat(found.get().getType()).isEqualTo(LinkType.GITHUB);
        assertThat(found.get().getTags()).contains("work", "important");
    }

    @Test
    @DisplayName("Поиск несуществующей ссылки по URL")
    void testFindByUrlNotFound() {
        Optional<Link> found = linkRepository.findByUrl("https://github.com/not/exists");
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Поиск ссылок для проверки по времени")
    void testFindLinksToCheck() {
        OffsetDateTime threshold = OffsetDateTime.now().minusHours(1);

        List<Link> linksToCheck = linkRepository.findLinksToCheck(threshold);

        assertThat(linksToCheck).isNotNull();
    }

    @Test
    @DisplayName("Обновление существующей ссылки")
    void testUpdateLink() {
        OffsetDateTime newDate = OffsetDateTime.now().plusDays(1);
        testLink.setUpdatedAt(newDate);
        testLink.setTags(new ArrayList<>(List.of("new-tag")));

        Link saved = linkRepository.save(testLink);
        Optional<Link> found = linkRepository.findById(saved.getId());

        assertThat(found).isPresent();
        assertThat(found.get().getUpdatedAt()).isEqualTo(newDate);
        assertThat(found.get().getTags()).contains("new-tag");
    }

    @Test
    @DisplayName("Удаление ссылки")
    void testDeleteLink() {
        linkRepository.delete(testLink);
        Optional<Link> found = linkRepository.findById(testLink.getId());

        assertThat(found).isEmpty();
    }
}

// package backend.academy.linktracker.scrapper.repository;
//
// import backend.academy.linktracker.scrapper.model.Link;
// import org.junit.jupiter.api.BeforeEach;
// import org.junit.jupiter.api.Disabled;
// import org.junit.jupiter.api.DisplayName;
// import org.junit.jupiter.api.Test;
//
// import java.time.OffsetDateTime;
// import java.util.List;
// import java.util.Optional;
//
// import static org.assertj.core.api.Assertions.assertThat;
//
// @Disabled
// @DisplayName("Тесты репозитория ссылок")
// class LinkRepositoryTest {
//
//    private LinkRepository linkRepository;
//
//    @BeforeEach
//    void setUp() {
//        linkRepository = new LinkRepository();
//    }
//
//    @Test
//    @DisplayName("Добавление ссылки")
//    void testAddLink() {
//        Link link = new Link(1L, "https://github.com/user/repo", List.of(), OffsetDateTime.now(),
// OffsetDateTime.now());
//
//        linkRepository.add(link);
//        List<Link> links = linkRepository.getLinks();
//
//        assertThat(links).hasSize(1);
//        assertThat(links.getFirst().getUrl()).isEqualTo("https://github.com/user/repo");
//    }
//
//    @Test
//    @DisplayName("Удаление ссылки")
//    void testRemoveLink() {
//        Link link = new Link(1L, "https://github.com/user/repo", List.of(), OffsetDateTime.now(),
// OffsetDateTime.now());
//        linkRepository.add(link);
//
//        linkRepository.remove(link);
//        List<Link> links = linkRepository.getLinks();
//
//        assertThat(links).isEmpty();
//    }
//
//    @Test
//    @DisplayName("Поиск ссылки по URL")
//    void testGetLinkByUrl() {
//        Link link = new Link(1L, "https://github.com/user/repo", List.of(), OffsetDateTime.now(),
// OffsetDateTime.now());
//        linkRepository.add(link);
//
//        Optional<Link> found = linkRepository.getLinkByUrl("https://github.com/user/repo");
//
//        assertThat(found).isPresent();
//        assertThat(found.get().getId()).isEqualTo(1L);
//    }
//
//    @Test
//    @DisplayName("Поиск несуществующей ссылки по URL")
//    void testGetLinkByUrlNotFound() {
//        Optional<Link> found = linkRepository.getLinkByUrl("https://github.com/not/exists");
//        assertThat(found).isEmpty();
//    }
//
//    @Test
//    @DisplayName("Обновление существующей ссылки")
//    void testUpdateExistingLink() {
//        Link link = new Link(1L, "https://github.com/user/repo", List.of(), OffsetDateTime.now(),
// OffsetDateTime.now());
//        linkRepository.add(link);
//
//        OffsetDateTime newDate = OffsetDateTime.now().plusDays(1);
//        Link updatedLink = new Link(1L, "https://github.com/user/repo", List.of("work"), newDate, newDate);
//
//        linkRepository.update(updatedLink);
//        Optional<Link> found = linkRepository.getLinkByUrl("https://github.com/user/repo");
//
//        assertThat(found).isPresent();
//        assertThat(found.get().getTags()).contains("work");
//        assertThat(found.get().getUpdatedAt()).isEqualTo(newDate);
//    }
//
//    @Test
//    @DisplayName("Обновление несуществующей ссылки должно добавить её")
//    void testUpdateNonExistingLink() {
//        Link link = new Link(1L, "https://github.com/user/repo", List.of(), OffsetDateTime.now(),
// OffsetDateTime.now());
//
//        linkRepository.update(link);
//        List<Link> links = linkRepository.getLinks();
//
//        assertThat(links).hasSize(1);
//        assertThat(links.getFirst().getUrl()).isEqualTo("https://github.com/user/repo");
//    }
// }

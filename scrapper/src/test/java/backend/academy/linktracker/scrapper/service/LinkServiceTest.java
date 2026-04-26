package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.dto.service.ReturningLinkResponse;
import backend.academy.linktracker.scrapper.dto.service.TrackLinkRequest;
import backend.academy.linktracker.scrapper.dto.service.UntrackLinkRequest;
import backend.academy.linktracker.scrapper.exceptions.LinkAlreadyExistsException;
import backend.academy.linktracker.scrapper.exceptions.LinkNotExistsOrInaccessibleException;
import backend.academy.linktracker.scrapper.exceptions.UnsupportedLinkException;
import backend.academy.linktracker.scrapper.model.Chat;
import backend.academy.linktracker.scrapper.model.LinkType;
import backend.academy.linktracker.scrapper.model.ValidationResult;
import backend.academy.linktracker.scrapper.repository.orm.ChatRepository;
import backend.academy.linktracker.scrapper.repository.orm.LinkRepository;
import backend.academy.linktracker.scrapper.repository.BaseIntegrationTest;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@Transactional
@DisplayName("Тесты сервиса ссылок")
class LinkServiceTest extends BaseIntegrationTest {

    @Autowired
    private LinkService linkService;

    @Autowired
    private LinkRepository linkRepository;

    @Autowired
    private ChatRepository chatRepository;

    @MockitoBean
    private LinkValidationService validationService;

    @MockitoBean
    private LinkCheckerService linkCheckerService;

    private Long chatId;

    @BeforeEach
    void setUp() {
        chatId = 12345L;
        Chat chat = new Chat();
        chat.setId(chatId);
        chat.setTitle(String.format("Чат %s", chatId));
        chat.setLinks(new ArrayList<>());
        chatRepository.save(chat);
    }

    @Test
    @DisplayName("Отслеживание новой ссылки")
    void testTrackNewLink() {
        String url = "https://github.com/user/repo";
        TrackLinkRequest request = new TrackLinkRequest(chatId, url, List.of("work"));

        ValidationResult validationResult = ValidationResult.valid(LinkType.GITHUB, "user", "repo");
        when(validationService.validateLink(url)).thenReturn(validationResult);
        when(linkCheckerService.doesLinkExists(url)).thenReturn(true);

        ReturningLinkResponse response = linkService.trackLink(request);

        assertThat(response).isNotNull();
        assertThat(response.url()).isEqualTo(url);
        assertThat(response.tags()).contains("work");

        assertThat(linkRepository.findByUrl(url)).isPresent();
    }

    @Test
    @DisplayName("Отслеживание уже существующей ссылки должно выбросить исключение")
    void testTrackExistingLink() {
        String url = "https://github.com/user/repo";

        TrackLinkRequest firstRequest = new TrackLinkRequest(chatId, url, List.of("work"));
        ValidationResult validationResult = ValidationResult.valid(LinkType.GITHUB, "user", "repo");
        when(validationService.validateLink(url)).thenReturn(validationResult);
        when(linkCheckerService.doesLinkExists(url)).thenReturn(true);
        linkService.trackLink(firstRequest);

        TrackLinkRequest secondRequest = new TrackLinkRequest(chatId, url, List.of("work"));
        assertThatThrownBy(() -> linkService.trackLink(secondRequest))
            .isInstanceOf(LinkAlreadyExistsException.class);
    }

    @Test
    @DisplayName("Отслеживание неподдерживаемой ссылки должно выбросить исключение")
    void testTrackUnsupportedLink() {
        String url = "https://example.com/page";
        TrackLinkRequest request = new TrackLinkRequest(chatId, url, List.of());

        when(validationService.validateLink(url))
            .thenReturn(ValidationResult.invalid("Неподдерживаемый тип"));

        assertThatThrownBy(() -> linkService.trackLink(request))
            .isInstanceOf(UnsupportedLinkException.class);
    }

    @Test
    @DisplayName("Отслеживание недоступной ссылки должно выбросить исключение")
    void testTrackInaccessibleLink() {
        String url = "https://github.com/user/repo";
        TrackLinkRequest request = new TrackLinkRequest(chatId, url, List.of());

        ValidationResult validationResult = ValidationResult.valid(LinkType.GITHUB, "user", "repo");
        when(validationService.validateLink(url)).thenReturn(validationResult);
        when(linkCheckerService.doesLinkExists(url)).thenReturn(false);

        assertThatThrownBy(() -> linkService.trackLink(request))
            .isInstanceOf(LinkNotExistsOrInaccessibleException.class);
    }

    @Test
    @DisplayName("Прекращение отслеживания ссылки")
    void testUntrackLink() {
        String url = "https://github.com/user/repo";

        TrackLinkRequest trackRequest = new TrackLinkRequest(chatId, url, List.of("work"));
        ValidationResult validationResult = ValidationResult.valid(LinkType.GITHUB, "user", "repo");
        when(validationService.validateLink(url)).thenReturn(validationResult);
        when(linkCheckerService.doesLinkExists(url)).thenReturn(true);
        linkService.trackLink(trackRequest);

        UntrackLinkRequest untrackRequest = new UntrackLinkRequest(chatId, url);
        ReturningLinkResponse response = linkService.untrackLink(untrackRequest);

        assertThat(response).isNotNull();
        assertThat(response.url()).isEqualTo(url);

        List<ReturningLinkResponse> links = linkService.listLinks(chatId);
        assertThat(links).isEmpty();
    }

    @Test
    @DisplayName("Прекращение отслеживания несуществующей ссылки должно выбросить исключение")
    void testUntrackNonExistingLink() {
        String url = "https://github.com/user/repo";
        UntrackLinkRequest request = new UntrackLinkRequest(chatId, url);

        assertThatThrownBy(() -> linkService.untrackLink(request))
            .isInstanceOf(backend.academy.linktracker.scrapper.exceptions.LinkNotFoundException.class);
    }

    @Test
    @DisplayName("Получение списка ссылок для чата")
    void testListLinks() {
        String url = "https://github.com/user/repo";
        TrackLinkRequest request = new TrackLinkRequest(chatId, url, List.of("work"));

        ValidationResult validationResult = ValidationResult.valid(LinkType.GITHUB, "user", "repo");
        when(validationService.validateLink(url)).thenReturn(validationResult);
        when(linkCheckerService.doesLinkExists(url)).thenReturn(true);
        linkService.trackLink(request);

        List<ReturningLinkResponse> result = linkService.listLinks(chatId);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().url()).isEqualTo(url);
        assertThat(result.getFirst().tags()).contains("work");
    }

    @Test
    @DisplayName("Получение списка ссылок для несуществующего чата должно вернуть пустой список")
    void testListLinksForNonExistingChat() {
        Long nonExistingChatId = 99999L;

        List<ReturningLinkResponse> result = linkService.listLinks(nonExistingChatId);

        assertThat(result).isEmpty();
    }
}

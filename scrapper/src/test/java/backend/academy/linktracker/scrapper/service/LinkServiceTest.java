package backend.academy.linktracker.scrapper.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.configuration.TestKafkaConfig;
import backend.academy.linktracker.scrapper.dto.service.ReturningLinkResponse;
import backend.academy.linktracker.scrapper.dto.service.TrackLinkRequest;
import backend.academy.linktracker.scrapper.dto.service.UntrackLinkRequest;
import backend.academy.linktracker.scrapper.exceptions.LinkAlreadyExistsException;
import backend.academy.linktracker.scrapper.exceptions.LinkNotExistsOrInaccessibleException;
import backend.academy.linktracker.scrapper.exceptions.UnsupportedLinkException;
import backend.academy.linktracker.scrapper.model.Chat;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.model.ValidationResult;
import backend.academy.linktracker.scrapper.repository.BaseIntegrationTest;
import backend.academy.linktracker.scrapper.repository.orm.ChatRepository;
import backend.academy.linktracker.scrapper.repository.orm.LinkRepository;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

@Transactional
@DisplayName("Тесты сервиса ссылок")
@Import(TestKafkaConfig.class)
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

        ValidationResult validationResult = ValidationResult.validGitHub("user", "repo");
        when(validationService.validateLink(url)).thenReturn(validationResult);
        when(linkCheckerService.doesLinkExist(url)).thenReturn(true);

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
        ValidationResult validationResult = ValidationResult.validGitHub("user", "repo");
        when(validationService.validateLink(url)).thenReturn(validationResult);
        when(linkCheckerService.doesLinkExist(url)).thenReturn(true);
        linkService.trackLink(firstRequest);

        TrackLinkRequest secondRequest = new TrackLinkRequest(chatId, url, List.of("work"));
        assertThatThrownBy(() -> linkService.trackLink(secondRequest)).isInstanceOf(LinkAlreadyExistsException.class);
    }

    @Test
    @DisplayName("Отслеживание неподдерживаемой ссылки должно выбросить исключение")
    void testTrackUnsupportedLink() {
        String url = "https://example.com/page";
        TrackLinkRequest request = new TrackLinkRequest(chatId, url, List.of());

        when(validationService.validateLink(url)).thenReturn(ValidationResult.invalid("Неподдерживаемый тип"));

        assertThatThrownBy(() -> linkService.trackLink(request)).isInstanceOf(UnsupportedLinkException.class);
    }

    @Test
    @DisplayName("Отслеживание недоступной ссылки должно выбросить исключение")
    void testTrackInaccessibleLink() {
        String url = "https://github.com/user/repo";
        TrackLinkRequest request = new TrackLinkRequest(chatId, url, List.of());

        ValidationResult validationResult = ValidationResult.validGitHub("user", "repo");
        when(validationService.validateLink(url)).thenReturn(validationResult);
        when(linkCheckerService.doesLinkExist(url)).thenReturn(false);

        assertThatThrownBy(() -> linkService.trackLink(request))
                .isInstanceOf(LinkNotExistsOrInaccessibleException.class);
    }

    @Test
    @DisplayName("Прекращение отслеживания ссылки")
    void testUntrackLink() {
        String url = "https://github.com/user/repo";

        TrackLinkRequest trackRequest = new TrackLinkRequest(chatId, url, List.of("work"));
        ValidationResult validationResult = ValidationResult.validGitHub("user", "repo");
        when(validationService.validateLink(url)).thenReturn(validationResult);
        when(linkCheckerService.doesLinkExist(url)).thenReturn(true);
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

        ValidationResult validationResult = ValidationResult.validGitHub("user", "repo");
        when(validationService.validateLink(url)).thenReturn(validationResult);
        when(linkCheckerService.doesLinkExist(url)).thenReturn(true);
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

    @Test
    @DisplayName("Отслеживание ссылки с тегами должно сохранять теги")
    void testTrackLinkWithTags() {
        String url = "https://github.com/user/repo2";
        List<String> tags = List.of("important", "urgent", "backend");
        TrackLinkRequest request = new TrackLinkRequest(chatId, url, tags);

        ValidationResult validationResult = ValidationResult.validGitHub("user", "repo2");
        when(validationService.validateLink(url)).thenReturn(validationResult);
        when(linkCheckerService.doesLinkExist(url)).thenReturn(true);

        ReturningLinkResponse response = linkService.trackLink(request);

        assertThat(response.tags()).hasSize(3);
        assertThat(response.tags()).containsExactlyInAnyOrder("important", "urgent", "backend");
    }

    @Test
    @DisplayName("Отслеживание ссылки без тегов должно сохранять пустой список тегов")
    void testTrackLinkWithoutTags() {
        String url = "https://github.com/user/repo3";
        TrackLinkRequest request = new TrackLinkRequest(chatId, url, null);

        ValidationResult validationResult = ValidationResult.validGitHub("user", "repo3");
        when(validationService.validateLink(url)).thenReturn(validationResult);
        when(linkCheckerService.doesLinkExist(url)).thenReturn(true);

        ReturningLinkResponse response = linkService.trackLink(request);

        assertThat(response.tags()).isNotNull();
        assertThat(response.tags()).isEmpty();
    }

    @Test
    @DisplayName("Ссылка, отслеживаемая несколькими чатами, не удаляется при отписке одного чата")
    void testLinkNotDeletedWhenOtherChatsStillTracking() {
        Long secondChatId = 54321L;
        Chat secondChat = new Chat();
        secondChat.setId(secondChatId);
        secondChat.setTitle(String.format("Чат %s", secondChatId));
        secondChat.setLinks(new ArrayList<>());
        chatRepository.save(secondChat);

        String url = "https://github.com/user/shared-repo";
        TrackLinkRequest requestForFirst = new TrackLinkRequest(chatId, url, List.of("shared"));
        TrackLinkRequest requestForSecond = new TrackLinkRequest(secondChatId, url, List.of("shared"));

        ValidationResult validationResult = ValidationResult.validGitHub("user", "shared-repo");
        when(validationService.validateLink(anyString())).thenReturn(validationResult);
        when(linkCheckerService.doesLinkExist(anyString())).thenReturn(true);

        linkService.trackLink(requestForFirst);
        linkService.trackLink(requestForSecond);

        UntrackLinkRequest untrackRequest = new UntrackLinkRequest(chatId, url);
        linkService.untrackLink(untrackRequest);

        List<ReturningLinkResponse> firstChatLinks = linkService.listLinks(chatId);
        List<ReturningLinkResponse> secondChatLinks = linkService.listLinks(secondChatId);

        assertThat(firstChatLinks).isEmpty();
        assertThat(secondChatLinks).hasSize(1);
        assertThat(linkRepository.findByUrl(url)).isPresent();
    }

    @Test
    @DisplayName("Ссылка удаляется из БД когда отписывается последний чат")
    void testLinkDeletedWhenLastChatUnsubscribes() {
        String url = "https://github.com/user/unique-repo";
        TrackLinkRequest request = new TrackLinkRequest(chatId, url, List.of("unique"));

        ValidationResult validationResult = ValidationResult.validGitHub("user", "unique-repo");
        when(validationService.validateLink(url)).thenReturn(validationResult);
        when(linkCheckerService.doesLinkExist(url)).thenReturn(true);

        linkService.trackLink(request);

        assertThat(linkRepository.findByUrl(url)).isPresent();

        UntrackLinkRequest untrackRequest = new UntrackLinkRequest(chatId, url);
        linkService.untrackLink(untrackRequest);

        assertThat(linkRepository.findByUrl(url)).isEmpty();
    }

    @Test
    @DisplayName("Обновление тегов существующей ссылки при добавлении новым чатом")
    void testTagsUpdatedWhenSameLinkAddedByDifferentChat() {
        String url = "https://github.com/user/multi-tag-repo";
        List<String> firstTags = List.of("first");
        List<String> secondTags = List.of("second", "new");

        TrackLinkRequest firstRequest = new TrackLinkRequest(chatId, url, firstTags);
        ValidationResult validationResult = ValidationResult.validGitHub("user", "multi-tag-repo");
        when(validationService.validateLink(url)).thenReturn(validationResult);
        when(linkCheckerService.doesLinkExist(url)).thenReturn(true);

        ReturningLinkResponse firstResponse = linkService.trackLink(firstRequest);

        Long secondChatId = 11111L;
        Chat secondChat = new Chat();
        secondChat.setId(secondChatId);
        secondChat.setTitle(String.format("Чат %s", secondChatId));
        secondChat.setLinks(new ArrayList<>());
        chatRepository.save(secondChat);

        TrackLinkRequest secondRequest = new TrackLinkRequest(secondChatId, url, secondTags);
        ReturningLinkResponse secondResponse = linkService.trackLink(secondRequest);

        assertThat(firstResponse.tags()).containsExactly("first");
        assertThat(secondResponse.tags()).containsExactlyInAnyOrder("second", "new");

        Link savedLink = linkRepository.findByUrl(url).orElseThrow();
        assertThat(savedLink.getTags()).containsExactlyInAnyOrder("second", "new");
    }
}

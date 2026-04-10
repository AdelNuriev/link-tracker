// package backend.academy.linktracker.scrapper.service;
//
// import backend.academy.linktracker.scrapper.dto.service.ReturningLinkResponse;
// import backend.academy.linktracker.scrapper.dto.service.TrackLinkRequest;
// import backend.academy.linktracker.scrapper.dto.service.UntrackLinkRequest;
// import backend.academy.linktracker.scrapper.exceptions.LinkAlreadyExistsException;
// import backend.academy.linktracker.scrapper.exceptions.LinkNotExistsOrInaccessibleException;
// import backend.academy.linktracker.scrapper.exceptions.UnsupportedLinkException;
// import backend.academy.linktracker.scrapper.model.Chat;
// import backend.academy.linktracker.scrapper.model.Link;
// import backend.academy.linktracker.scrapper.model.ValidationResult;
// import backend.academy.linktracker.scrapper.repository.orm.ChatRepository;
// import backend.academy.linktracker.scrapper.repository.orm.LinkRepository;
// import org.junit.jupiter.api.BeforeEach;
// import org.junit.jupiter.api.Disabled;
// import org.junit.jupiter.api.DisplayName;
// import org.junit.jupiter.api.Test;
// import org.junit.jupiter.api.extension.ExtendWith;
// import org.mockito.Mock;
// import org.mockito.junit.jupiter.MockitoExtension;
//
// import java.time.OffsetDateTime;
// import java.util.ArrayList;
// import java.util.List;
// import java.util.Optional;
//
// import static org.assertj.core.api.Assertions.assertThat;
// import static org.assertj.core.api.Assertions.assertThatThrownBy;
// import static org.mockito.ArgumentMatchers.any;
// import static org.mockito.Mockito.*;
//
// @Disabled
// @ExtendWith(MockitoExtension.class)
// @DisplayName("Тесты сервиса ссылок")
// class LinkServiceTest {
//
//    @Mock
//    private LinkRepository linkRepository;
//
//    @Mock
//    private ChatRepository chatRepository;
//
//    @Mock
//    private LinkValidationService validationService;
//
//    @Mock
//    private LinkCheckerService linkCheckerService;
//
//    private LinkService linkService;
//
//    @BeforeEach
//    void setUp() {
//        linkService = new LinkService(linkRepository, chatRepository, validationService, linkCheckerService);
//    }
//
//    @Test
//    @DisplayName("Отслеживание новой ссылки")
//    void testTrackNewLink() {
//        Long chatId = 12345L;
//        String url = "https://github.com/user/repo";
//        TrackLinkRequest request = new TrackLinkRequest(chatId, url, List.of("work"));
//
//        when(validationService.validateLink(url)).thenReturn(ValidationResult.valid(null, null, null));
//        when(linkCheckerService.validateLinkExists(url)).thenReturn(true);
//        when(chatRepository.getChat(chatId)).thenReturn(Optional.empty());
//        when(linkRepository.getLinkByUrl(url)).thenReturn(Optional.empty());
//
//        ReturningLinkResponse response = linkService.trackLink(request);
//
//        assertThat(response).isNotNull();
//        assertThat(response.url()).isEqualTo(url);
//        verify(linkRepository).add(any(Link.class));
//        verify(chatRepository, atLeastOnce()).add(any(Chat.class));
//    }
//
//    @Test
//    @DisplayName("Отслеживание уже существующей ссылки должно выбросить исключение")
//    void testTrackExistingLink() {
//        Long chatId = 12345L;
//        String url = "https://github.com/user/repo";
//        TrackLinkRequest request = new TrackLinkRequest(chatId, url, List.of("work"));
//
//        Chat chat = new Chat();
//        chat.setId(chatId);
//        Link existingLink = new Link(1L, url, List.of(), OffsetDateTime.now(), OffsetDateTime.now());
//        List<Link> links = new ArrayList<>();
//        links.add(existingLink);
//        chat.setLinks(links);
//
//        when(validationService.validateLink(url)).thenReturn(ValidationResult.valid(null, null, null));
//        when(linkCheckerService.validateLinkExists(url)).thenReturn(true);
//        when(chatRepository.getChat(chatId)).thenReturn(Optional.of(chat));
//
//        assertThatThrownBy(() -> linkService.trackLink(request))
//            .isInstanceOf(LinkAlreadyExistsException.class);
//    }
//
//    @Test
//    @DisplayName("Отслеживание неподдерживаемой ссылки должно выбросить исключение")
//    void testTrackUnsupportedLink() {
//        Long chatId = 12345L;
//        String url = "https://example.com/page";
//        TrackLinkRequest request = new TrackLinkRequest(chatId, url, List.of());
//
//        when(validationService.validateLink(url)).thenReturn(ValidationResult.invalid("Неподдерживаемый тип"));
//
//        assertThatThrownBy(() -> linkService.trackLink(request))
//            .isInstanceOf(UnsupportedLinkException.class);
//    }
//
//    @Test
//    @DisplayName("Отслеживание недоступной ссылки должно выбросить исключение")
//    void testTrackInaccessibleLink() {
//        Long chatId = 12345L;
//        String url = "https://github.com/user/repo";
//        TrackLinkRequest request = new TrackLinkRequest(chatId, url, List.of());
//
//        when(validationService.validateLink(url)).thenReturn(ValidationResult.valid(null, null, null));
//        when(linkCheckerService.validateLinkExists(url)).thenReturn(false);
//
//        assertThatThrownBy(() -> linkService.trackLink(request))
//            .isInstanceOf(LinkNotExistsOrInaccessibleException.class);
//    }
//
//    @Test
//    @DisplayName("Прекращение отслеживания ссылки")
//    void testUntrackLink() {
//        Long chatId = 12345L;
//        String url = "https://github.com/user/repo";
//        UntrackLinkRequest request = new UntrackLinkRequest(chatId, url);
//
//        Link link = new Link(1L, url, List.of(), OffsetDateTime.now(), OffsetDateTime.now());
//        Chat chat = new Chat();
//        chat.setId(chatId);
//        List<Link> links = new ArrayList<>();
//        links.add(link);
//        chat.setLinks(links);
//
//        List<Chat> chats = new ArrayList<>();
//        chats.add(chat);
//
//        when(chatRepository.getChat(chatId)).thenReturn(Optional.of(chat));
//        when(chatRepository.getChats()).thenReturn(chats);
//
//        ReturningLinkResponse response = linkService.untrackLink(request);
//
//        assertThat(response).isNotNull();
//        assertThat(response.url()).isEqualTo(url);
//        verify(linkRepository).remove(link);
//    }
//
//    @Test
//    @DisplayName("Прекращение отслеживания несуществующей ссылки должно выбросить исключение")
//    void testUntrackNonExistingLink() {
//        Long chatId = 12345L;
//        String url = "https://github.com/user/repo";
//        UntrackLinkRequest request = new UntrackLinkRequest(chatId, url);
//
//        Chat chat = new Chat();
//        chat.setId(chatId);
//        chat.setLinks(new ArrayList<>());
//
//        when(chatRepository.getChat(chatId)).thenReturn(Optional.of(chat));
//
//        assertThatThrownBy(() -> linkService.untrackLink(request))
//            .isInstanceOf(backend.academy.linktracker.scrapper.exceptions.LinkNotFoundException.class);
//    }
//
//    @Test
//    @DisplayName("Получение списка ссылок для чата")
//    void testListLinks() {
//        Long chatId = 12345L;
//        Link link = new Link(1L, "https://github.com/user/repo", List.of("work"), OffsetDateTime.now(),
// OffsetDateTime.now());
//        Chat chat = new Chat();
//        chat.setId(chatId);
//        List<Link> links = new ArrayList<>();
//        links.add(link);
//        chat.setLinks(links);
//
//        when(chatRepository.getChat(chatId)).thenReturn(Optional.of(chat));
//
//        List<ReturningLinkResponse> result = linkService.listLinks(chatId);
//
//        assertThat(result).hasSize(1);
//        assertThat(result.getFirst().url()).isEqualTo("https://github.com/user/repo");
//        assertThat(result.getFirst().tags()).contains("work");
//    }
//
//    @Test
//    @DisplayName("Получение списка ссылок для несуществующего чата должно вернуть пустой список")
//    void testListLinksForNonExistingChat() {
//        Long chatId = 99999L;
//
//        when(chatRepository.getChat(chatId)).thenReturn(Optional.empty());
//
//        List<ReturningLinkResponse> result = linkService.listLinks(chatId);
//
//        assertThat(result).isEmpty();
//    }
// }
//

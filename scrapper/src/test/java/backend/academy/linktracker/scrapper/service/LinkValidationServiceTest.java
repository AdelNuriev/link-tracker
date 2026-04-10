package backend.academy.linktracker.scrapper.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.model.LinkType;
import backend.academy.linktracker.scrapper.model.ValidationResult;
import backend.academy.linktracker.scrapper.validation.validator.GitHubUrlValidator;
import backend.academy.linktracker.scrapper.validation.validator.StackOverflowUrlValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Disabled
@ExtendWith(MockitoExtension.class)
@DisplayName("Тесты сервиса валидации ссылок")
class LinkValidationServiceTest {

    @Mock
    private GitHubUrlValidator gitHubValidator;

    @Mock
    private StackOverflowUrlValidator stackOverflowValidator;

    private LinkValidationService validationService;

    @BeforeEach
    void setUp() {
        validationService = new LinkValidationService(gitHubValidator, stackOverflowValidator);
    }

    @Test
    @DisplayName("Определение типа ссылки GitHub")
    void testDetectGitHubLink() {
        String url = "https://github.com/user/repo";
        LinkType type = validationService.detectLinkType(url);
        assertThat(type).isEqualTo(LinkType.GITHUB);
    }

    @Test
    @DisplayName("Определение типа ссылки StackOverflow")
    void testDetectStackOverflowLink() {
        String url = "https://stackoverflow.com/questions/12345";
        LinkType type = validationService.detectLinkType(url);
        assertThat(type).isEqualTo(LinkType.STACKOVERFLOW);
    }

    @Test
    @DisplayName("Определение типа неизвестной ссылки")
    void testDetectUnknownLink() {
        String url = "https://example.com/page";
        LinkType type = validationService.detectLinkType(url);
        assertThat(type).isEqualTo(LinkType.UNKNOWN);
    }

    @Test
    @DisplayName("Определение типа ссылки с неверным хостом")
    void testDetectInvalidHost() {
        String url = "https://";
        LinkType type = validationService.detectLinkType(url);
        assertThat(type).isEqualTo(LinkType.INVALID);
    }

    @Test
    @DisplayName("Извлечение владельца из GitHub ссылки")
    void testExtractGitHubOwner() {
        String url = "https://github.com/octocat/Hello-World";
        String owner = validationService.extractGitHubOwner(url);
        assertThat(owner).isEqualTo("octocat");
    }

    @Test
    @DisplayName("Извлечение владельца из GitHub ссылки с .git")
    void testExtractGitHubOwnerWithGit() {
        String url = "https://github.com/octocat/Hello-World.git";
        String owner = validationService.extractGitHubOwner(url);
        assertThat(owner).isEqualTo("octocat");
    }

    @Test
    @DisplayName("Извлечение репозитория из GitHub ссылки")
    void testExtractGitHubRepository() {
        String url = "https://github.com/octocat/Hello-World";
        String repo = validationService.extractGitHubRepository(url);
        assertThat(repo).isEqualTo("Hello-World");
    }

    @Test
    @DisplayName("Извлечение репозитория из GitHub ссылки с .git")
    void testExtractGitHubRepositoryWithGit() {
        String url = "https://github.com/octocat/Hello-World.git";
        String repo = validationService.extractGitHubRepository(url);
        assertThat(repo).isEqualTo("Hello-World");
    }

    @Test
    @DisplayName("Извлечение ID вопроса из StackOverflow ссылки")
    void testExtractQuestionId() {
        String url = "https://stackoverflow.com/questions/12345/how-to-do-something";
        Long questionId = validationService.extractQuestionId(url);
        assertThat(questionId).isEqualTo(12345L);
    }

    @Test
    @DisplayName("Извлечение ID вопроса из StackOverflow ссылки с дополнительными сегментами")
    void testExtractQuestionIdWithExtraPath() {
        String url = "https://stackoverflow.com/questions/67890/some-title/12345";
        Long questionId = validationService.extractQuestionId(url);
        assertThat(questionId).isEqualTo(67890L);
    }

    @Test
    @DisplayName("Извлечение ID вопроса из невалидной ссылки должно вернуть null")
    void testExtractQuestionIdInvalid() {
        String url = "https://stackoverflow.com/not-questions/12345";
        Long questionId = validationService.extractQuestionId(url);
        assertThat(questionId).isNull();
    }

    @Test
    @DisplayName("Валидация валидной GitHub ссылки")
    void testValidateGitHubLink() {
        String url = "https://github.com/octocat/Hello-World";
        when(gitHubValidator.isValid(url, null)).thenReturn(true);

        ValidationResult result = validationService.validateLink(url);

        assertThat(result.isValid()).isTrue();
        assertThat(result.isGitHub()).isTrue();
        assertThat(result.getOwner()).isEqualTo("octocat");
        assertThat(result.getRepository()).isEqualTo("Hello-World");
    }

    @Test
    @DisplayName("Валидация валидной StackOverflow ссылки")
    void testValidateStackOverflowLink() {
        String url = "https://stackoverflow.com/questions/12345/question-title";
        when(stackOverflowValidator.isValid(url, null)).thenReturn(true);

        ValidationResult result = validationService.validateLink(url);

        assertThat(result.isValid()).isTrue();
        assertThat(result.isStackOverflow()).isTrue();
        assertThat(result.getQuestionId()).isEqualTo(12345L);
    }

    @Test
    @DisplayName("Валидация невалидной ссылки должна вернуть invalid")
    void testValidateInvalidLink() {
        String url = "not-a-valid-url";

        ValidationResult result = validationService.validateLink(url);

        assertThat(result.isValid()).isFalse();
        assertThat(result.getErrorMessage()).isNotNull();
    }
}

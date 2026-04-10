package backend.academy.linktracker.scrapper.validation.validator;

import backend.academy.linktracker.scrapper.properties.ValidationProperties;
import backend.academy.linktracker.scrapper.validation.ValidGitHubRepository;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class GitHubRepositoryValidator implements ConstraintValidator<ValidGitHubRepository, String[]> {

    private final ValidationProperties properties;

    @Override
    public boolean isValid(String[] ownerAndRepo, ConstraintValidatorContext context) {
        if (ownerAndRepo == null || ownerAndRepo.length != 2) {
            return false;
        }

        String owner = ownerAndRepo[0];
        String repository = ownerAndRepo[1];

        if (owner == null || owner.isEmpty() || repository == null || repository.isEmpty()) {
            log.atWarn()
                    .setMessage("Владелец или репозиторий пусты")
                    .addKeyValue("owner", owner)
                    .addKeyValue("repository", repository)
                    .log();
            return false;
        }

        if (owner.length() < properties.getGithub().getMinOwnerLength()
                || owner.length() > properties.getGithub().getMaxOwnerLength()) {
            log.atWarn()
                    .setMessage("Значение длины имени владельца GitHub не валидна")
                    .addKeyValue("owner", owner)
                    .log();
            return false;
        }

        if (repository.length() < properties.getGithub().getMinRepositoryLength()
                || repository.length() > properties.getGithub().getMaxRepositoryLength()) {
            log.atWarn()
                    .setMessage("Значение длины названия репозитория GitHub не валидна")
                    .addKeyValue("repository", repository)
                    .log();
            return false;
        }

        if (!Pattern.compile(properties.getGithub().getOwnerPattern())
                .matcher(owner)
                .matches()) {
            log.atWarn()
                    .setMessage("Невалидный формат имени владельца")
                    .addKeyValue("owner", owner)
                    .log();
            return false;
        }

        if (!Pattern.compile(properties.getGithub().getRepositoryPattern())
                .matcher(repository)
                .matches()) {
            log.atWarn()
                    .setMessage("Невалидный формат названия репозитория")
                    .addKeyValue("repository", repository)
                    .log();
            return false;
        }

        if (repository.endsWith(".git")) {
            log.atDebug()
                    .setMessage("Названия репозитория оканчивается на .git")
                    .addKeyValue("repository", repository)
                    .log();
        }

        return true;
    }
}

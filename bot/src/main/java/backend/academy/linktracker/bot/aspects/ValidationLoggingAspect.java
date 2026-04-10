package backend.academy.linktracker.bot.aspects;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Slf4j
@Aspect
@Component
public class ValidationLoggingAspect {

    @Before("@annotation(validated)")
    public void logBeforeValidation(JoinPoint joinPoint, Validated validated) {
        Object[] args = joinPoint.getArgs();
        for (Object arg : args) {
            log.atDebug()
                    .setMessage("Validating object")
                    .addKeyValue("class", arg.getClass().getSimpleName())
                    .addKeyValue("object", arg)
                    .log();
        }
    }

    @AfterThrowing(pointcut = "@annotation(validated)", throwing = "exception")
    public void logValidationException(JoinPoint joinPoint, Validated validated, Exception exception) {
        log.atError()
                .setMessage("Произошел сбой в валидации в методе")
                .addKeyValue("method", joinPoint.getSignature().getName())
                .addKeyValue("error", exception.getMessage())
                .setCause(exception)
                .log();
    }
}

package backend.academy.linktracker.bot.configuration;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

@Configuration
@ComponentScan("backend.academy.linktracker.bot")
@EnableAspectJAutoProxy
public class AspectConfiguration {
}

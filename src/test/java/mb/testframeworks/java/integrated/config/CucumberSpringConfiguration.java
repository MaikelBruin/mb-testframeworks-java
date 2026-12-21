package mb.testframeworks.java.integrated.config;

import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Starts the Spring context for the Cucumber scenarios. Without explicit classes, {@code @SpringBootTest} uses the
 * {@code @SpringBootConfiguration} it finds in a parent package: {@code TestFrameworkConfiguration}.
 */
@CucumberContextConfiguration
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
public class CucumberSpringConfiguration {
}

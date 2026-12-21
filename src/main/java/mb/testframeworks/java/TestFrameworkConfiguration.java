package mb.testframeworks.java;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.context.annotation.ComponentScan;

/**
 * Root Spring configuration of the test framework: the counterpart of an application class, for a project that
 * isn't a deployable app. {@code @SpringBootTest} finds it by itself, because it is in the root package.
 * <p>
 * Deliberately not {@code @SpringBootApplication}: that also enables auto-configuration, which would create beans
 * next to the framework's own (e.g. a DataSource besides {@code DatabaseConfiguration}).
 */
@SpringBootConfiguration
@ComponentScan
public class TestFrameworkConfiguration {
}

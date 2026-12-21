package mb.testframeworks.java.config;

import io.cucumber.spring.ScenarioScope;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.MutableCapabilities;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;

import java.net.MalformedURLException;
import java.net.URI;
import java.util.Map;

/**
 * Browser for the UI scenarios: Chrome or Firefox (BROWSER). By default it runs in Docker, in a Selenium container
 * started with Testcontainers, so every machine and the pipeline use the same pinned browser version. Alternatively
 * on a Selenium Grid (SELENIUM_REMOTE_URL), or on a browser installed on this machine (BROWSER_LOCAL=true), which is
 * handy for debugging.
 */
@Configuration
@Slf4j
public class WebdriverConfiguration {
    private static final int SELENIUM_PORT = 4444;
    private static final int NO_VNC_PORT = 7900;
    /** Browser sessions at the same time: one per parallel scenario, see junit-platform.properties. */
    private static final int MAX_SESSIONS = 4;

    @Value("${mb-testframeworks-java.is-ci}")
    private boolean isCi;

    @Value("${mb-testframeworks-java.webdriver.browser}")
    private String browser;

    @Value("${mb-testframeworks-java.webdriver.local}")
    private boolean local;

    @Value("${mb-testframeworks-java.webdriver.remote-url}")
    private String remoteUrl;

    @Value("${mb-testframeworks-java.webdriver.chrome-image}")
    private String chromeImage;

    @Value("${mb-testframeworks-java.webdriver.firefox-image}")
    private String firefoxImage;

    private GenericContainer<?> browserContainer;

    /**
     * One browser per scenario. The bean is lazy (scenario scoped proxy), so API-only scenarios never start a browser,
     * and runs without UI scenarios never start the browser container.
     */
    @Bean(destroyMethod = "quit")
    @ScenarioScope
    public RemoteWebDriver webDriver() throws MalformedURLException {
        MutableCapabilities options = switch (browser) {
            case "chrome" -> chromeOptions();
            case "firefox" -> firefoxOptions();
            default -> throw new IllegalStateException(
                    "unknown mb-testframeworks-java.webdriver.browser '" + browser + "': use chrome or firefox");
        };

        if (local) {
            log.info("starting local {} (headless: {})", browser, isCi);
            return options instanceof ChromeOptions chromeOptions
                    ? new ChromeDriver(chromeOptions)
                    : new FirefoxDriver((FirefoxOptions) options);
        }

        String url = remoteUrl.isBlank() ? browserContainerUrl() : remoteUrl;
        log.info("starting remote {} on '{}'", browser, url);
        return new RemoteWebDriver(URI.create(url).toURL(), options);
    }

    private ChromeOptions chromeOptions() {
        ChromeOptions chromeOptions = new ChromeOptions();
        chromeOptions.setCapability("webSocketUrl", true);
        chromeOptions.addArguments("--window-size=1920,1080");
        chromeOptions.setAcceptInsecureCerts(true);
        // No password manager popups ("save password", "password found in a data breach"): they can block the page
        chromeOptions.setExperimentalOption("prefs", Map.of(
                "credentials_enable_service", false,
                "profile.password_manager_enabled", false,
                "profile.password_manager_leak_detection", false));
        // a local browser on a CI machine has no screen; the browser container has one of its own
        if (local && isCi) {
            chromeOptions.addArguments("--headless", "--no-sandbox", "--disable-gpu", "--disable-dev-shm-usage");
        }
        return chromeOptions;
    }

    private FirefoxOptions firefoxOptions() {
        FirefoxOptions firefoxOptions = new FirefoxOptions();
        firefoxOptions.setCapability("webSocketUrl", true);
        firefoxOptions.addArguments("--width=1920", "--height=1080");
        firefoxOptions.setAcceptInsecureCerts(true);
        // No "save password" popups: they can block the page
        firefoxOptions.addPreference("signon.rememberSignons", false);
        if (local && isCi) {
            firefoxOptions.addArguments("-headless");
        }
        return firefoxOptions;
    }

    /** Starts the browser container once, for the first UI scenario, and returns its Selenium URL. */
    private synchronized String browserContainerUrl() {
        if (browserContainer == null) {
            if (!DockerClientFactory.instance().isDockerAvailable()) {
                throw new IllegalStateException("The UI scenarios start the browser in Docker, but Docker is not available. "
                        + "Start Docker, or set BROWSER_LOCAL=true to use a browser installed on this machine.");
            }
            String image = "firefox".equals(browser) ? firefoxImage : chromeImage;
            log.info("starting browser container '{}'", image);
            browserContainer = new GenericContainer<>(image)
                    .withExposedPorts(SELENIUM_PORT, NO_VNC_PORT)
                    // browsers need more shared memory than Docker's default 64 MB
                    .withSharedMemorySize(2L * 1024 * 1024 * 1024)
                    .withEnv("SE_NODE_MAX_SESSIONS", String.valueOf(MAX_SESSIONS))
                    .withEnv("SE_NODE_OVERRIDE_MAX_SESSIONS", "true")
                    .withEnv("SE_VNC_NO_PASSWORD", "true")
                    .waitingFor(Wait.forHttp("/status").forPort(SELENIUM_PORT)
                            .forResponsePredicate(body -> body.matches("(?s).*\"ready\"\\s*:\\s*true.*")));
            browserContainer.start();
            log.info("watch the browser at http://{}:{}/?autoconnect=1&resize=scale",
                    browserContainer.getHost(), browserContainer.getMappedPort(NO_VNC_PORT));
        }
        return "http://" + browserContainer.getHost() + ":" + browserContainer.getMappedPort(SELENIUM_PORT);
    }

    @PreDestroy
    public void stopBrowserContainer() {
        // Testcontainers also removes the container when the JVM exits, this just does it sooner
        if (browserContainer != null) {
            browserContainer.stop();
        }
    }
}

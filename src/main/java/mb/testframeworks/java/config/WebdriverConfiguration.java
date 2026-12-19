package mb.testframeworks.java.config;

import io.cucumber.spring.ScenarioScope;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.MalformedURLException;
import java.net.URI;
import java.util.Map;

@Configuration
public class WebdriverConfiguration {
    private static final Logger log = LoggerFactory.getLogger(WebdriverConfiguration.class);

    @Value("${mb-testframeworks-java.is-ci}")
    private boolean isCi;

    @Value("${mb-testframeworks-java.webdriver.chromeVersion}")
    private String webdriverChromeVersion;

    @Value("${mb-testframeworks-java.webdriver.remote-url}")
    private String remoteUrl;

    /**
     * One browser per scenario. The bean is lazy (scenario scoped proxy), so API-only scenarios never start a browser.
     * Uses a local Chrome (headless in CI); set SELENIUM_REMOTE_URL to run against a Selenium Grid instead.
     */
    @Bean(destroyMethod = "quit")
    @ScenarioScope
    public RemoteWebDriver webDriver() throws MalformedURLException {
        ChromeOptions chromeOptions = new ChromeOptions();
        chromeOptions.setCapability("webSocketUrl", true);
        chromeOptions.addArguments("--window-size=1920,1080");
        chromeOptions.setAcceptInsecureCerts(true);
        // No password manager popups ("save password", "password found in a data breach"): they can block the page
        chromeOptions.setExperimentalOption("prefs", Map.of(
                "credentials_enable_service", false,
                "profile.password_manager_enabled", false,
                "profile.password_manager_leak_detection", false));
        if (isCi) {
            chromeOptions.addArguments("--headless");
            chromeOptions.addArguments("--no-sandbox");
            chromeOptions.addArguments("--disable-gpu");
            chromeOptions.addArguments("--disable-dev-shm-usage");
            chromeOptions.setBrowserVersion(webdriverChromeVersion);
        }

        if (remoteUrl != null && !remoteUrl.isBlank()) {
            log.info("starting remote Chrome on '{}'", remoteUrl);
            return new RemoteWebDriver(URI.create(remoteUrl).toURL(), chromeOptions);
        }

        log.info("starting local Chrome (headless: {})", isCi);
        return new ChromeDriver(chromeOptions);
    }

}

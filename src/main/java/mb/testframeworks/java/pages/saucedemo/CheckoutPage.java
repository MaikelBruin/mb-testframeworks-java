package mb.testframeworks.java.pages.saucedemo;

import mb.testframeworks.java.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.time.Duration;

/** Covers the three checkout steps: your information, overview and complete. */
public class CheckoutPage extends BasePage {
    private static final By FIRST_NAME = dataTest("firstName");
    private static final By LAST_NAME = dataTest("lastName");
    private static final By POSTAL_CODE = dataTest("postalCode");
    private static final By CONTINUE = dataTest("continue");
    private static final By FINISH = dataTest("finish");
    private static final By COMPLETE_HEADER = dataTest("complete-header");

    public CheckoutPage(WebDriver driver, Duration timeout) {
        super(driver, timeout);
        waitForUrlContaining("/checkout-step-one.html");
    }

    public CheckoutPage enterDetails(String firstName, String lastName, String postalCode) {
        type(FIRST_NAME, firstName);
        type(LAST_NAME, lastName);
        type(POSTAL_CODE, postalCode);
        click(CONTINUE);
        waitForUrlContaining("/checkout-step-two.html");
        return this;
    }

    public CheckoutPage finish() {
        click(FINISH);
        waitForUrlContaining("/checkout-complete.html");
        return this;
    }

    public String completeHeader() {
        return text(COMPLETE_HEADER);
    }
}

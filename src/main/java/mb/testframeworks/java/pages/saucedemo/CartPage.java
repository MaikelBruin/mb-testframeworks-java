package mb.testframeworks.java.pages.saucedemo;

import mb.testframeworks.java.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.time.Duration;
import java.util.List;

public class CartPage extends BasePage {
    private static final By ITEM_NAMES = dataTest("inventory-item-name");
    private static final By CHECKOUT = dataTest("checkout");

    public CartPage(WebDriver driver, Duration timeout) {
        super(driver, timeout);
        // the cart and inventory pages share locators: make sure the navigation has happened
        waitForUrlContaining("/cart.html");
    }

    public List<String> itemNames() {
        return allVisible(ITEM_NAMES).stream().map(WebElement::getText).toList();
    }

    public CheckoutPage checkout() {
        click(CHECKOUT);
        return new CheckoutPage(driver, timeout);
    }
}

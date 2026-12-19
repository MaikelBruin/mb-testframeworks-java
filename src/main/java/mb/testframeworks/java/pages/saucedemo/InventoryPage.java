package mb.testframeworks.java.pages.saucedemo;

import mb.testframeworks.java.pages.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;

public class InventoryPage extends BasePage {
    private static final By TITLE = dataTest("title");
    private static final By ITEM_NAMES = dataTest("inventory-item-name");
    private static final By ITEM_PRICES = dataTest("inventory-item-price");
    private static final By SORT = dataTest("product-sort-container");
    private static final By CART_BADGE = dataTest("shopping-cart-badge");
    private static final By CART_LINK = dataTest("shopping-cart-link");

    public InventoryPage(WebDriver driver, Duration timeout) {
        super(driver, timeout);
    }

    /** Waits for the inventory page, e.g. right after logging in. */
    public InventoryPage waitUntilLoaded() {
        waitForUrlContaining("/inventory.html");
        return this;
    }

    public String title() {
        return text(TITLE);
    }

    /** Saucedemo buttons are named after the product, e.g. "Sauce Labs Backpack" -> add-to-cart-sauce-labs-backpack. */
    public InventoryPage addToCart(String productName) {
        click(dataTest("add-to-cart-" + slug(productName)));
        return this;
    }

    public int cartCount() {
        return isPresent(CART_BADGE) ? Integer.parseInt(text(CART_BADGE)) : 0;
    }

    public InventoryPage sortBy(String visibleText) {
        new Select(visible(SORT)).selectByVisibleText(visibleText);
        return this;
    }

    public List<String> productNames() {
        return allVisible(ITEM_NAMES).stream().map(WebElement::getText).toList();
    }

    public List<BigDecimal> productPrices() {
        return allVisible(ITEM_PRICES).stream()
                .map(price -> new BigDecimal(price.getText().replace("$", "").trim()))
                .toList();
    }

    public CartPage openCart() {
        click(CART_LINK);
        return new CartPage(driver, timeout);
    }

    private static String slug(String productName) {
        return productName.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    }
}

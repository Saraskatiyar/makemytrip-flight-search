package flights;

import java.time.Duration;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Reporter;

final class Ui {
    final WebDriver driver;
    final WebDriverWait wait;

    Ui(WebDriver driver, int seconds) {
        this.driver = driver;
        wait = new WebDriverWait(driver, Duration.ofSeconds(seconds));
        wait.ignoring(StaleElementReferenceException.class);
    }

    WebElement visible(String selector) {
        return driver.findElements(By.cssSelector(selector)).stream()
                .filter(WebElement::isDisplayed).findFirst().orElse(null);
    }

    boolean dismissAd() {
        WebElement close = visible(".commonModal__close, [data-cy='closeModal']");
        if (close == null) return false;
        close.click();
        Reporter.log("Dismissed the optional MakeMyTrip promotion", true);
        return true;
    }

    WebElement find(String selector) {
        return wait.until(d -> dismissAd() ? null : visible(selector));
    }

    void click(String selector) {
        wait.until(d -> {
            try {
                if (dismissAd()) return false;
                WebElement target = visible(selector);
                if (target == null || !target.isEnabled()) return false;
                target.click();
                return true;
            } catch (ElementClickInterceptedException blocked) {
                return false;
            }
        });
    }
}

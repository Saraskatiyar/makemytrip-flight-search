package flights;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.Reporter;

final class SearchPage {
    private final Ui ui;
    private static final String SEARCH = "p[data-cy='submit'] button";
    private static final String SUGGESTIONS = ".revampedSearchSuggestionMain, li.react-autosuggest__suggestion:not(:has(.revampedSearchSuggestionMain))";
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE MMM dd yyyy", Locale.ENGLISH);

    SearchPage(Ui ui) { this.ui = ui; }

    void open() {
        ui.driver.get("https://www.makemytrip.com/flights/");

        try {
            new WebDriverWait(ui.driver, java.time.Duration.ofSeconds(3)).until(d -> ui.dismissAd());
        } catch (TimeoutException absent) {
            Reporter.log("No promotion appeared during the initial wait", true);
        }
        ui.find(SEARCH);
        String tab = "li[data-cy='oneWayTrip']";
        if (ui.visible(tab + ".selected") == null) ui.click(tab);
        ui.find(tab + ".selected");
    }

    void airport(String field, String city, String code) {
        String label = "label[for='" + field.toLowerCase(Locale.ROOT) + "City']";
        WebElement current = ui.visible(label + " .airPortName");
        if (current != null && current.getText().trim().startsWith(code + ",")) {
            Reporter.log(field + " airport already selected: " + code, true);
            return;
        }
        ui.click(label);
        WebElement input = ui.find("input[placeholder='" + field + "']");
        input.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.BACK_SPACE, city);
        ui.wait.until(d -> {
            if (ui.dismissAd()) return false;
            for (WebElement row : d.findElements(By.cssSelector(SUGGESTIONS))) {
                String text = row.getText().replaceAll("\\s+", " ").trim();
                if (row.isDisplayed() && text.startsWith(code + " ")
                        && text.toLowerCase(Locale.ROOT).contains(city.toLowerCase(Locale.ROOT))) {
                    row.click();
                    return true;
                }
            }
            return false;
        });
        ui.wait.until(d -> d.findElement(By.cssSelector(label + " .airPortName"))
                .getText().trim().split("[,\\s]", 2)[0].equals(code));
        Reporter.log(field + " airport selected: " + code, true);
    }

    void departure(LocalDate date) {
        try {
            new WebDriverWait(ui.driver, java.time.Duration.ofSeconds(2))
                    .until(d -> ui.visible(".DayPicker-Day") != null);
        } catch (TimeoutException closed) {
            ui.click("label[for='departure']");
        }
        String cell = ".DayPicker-Day[aria-label='" + DAY.format(date) + "']:not(.DayPicker-Day--outside):not(.DayPicker-Day--disabled):not([aria-disabled='true'])";
        for (int i = 0; i < 12; i++) {
            WebElement first = ui.find(".DayPicker-Day:not(.DayPicker-Day--outside)");
            if (ui.visible(cell) != null) {
                ui.click(cell);
                ui.wait.until(d -> ui.visible(".DayPicker-Day") == null);
                Reporter.log("Departure selected: " + date, true);
                return;
            }
            String previous = first.getDomAttribute("aria-label");
            ui.click(".DayPicker-NavButton--next");
            ui.wait.until(d -> {
                var current = ui.visible(".DayPicker-Day:not(.DayPicker-Day--outside)");
                return current != null && !Objects.equals(previous, current.getDomAttribute("aria-label"));
            });
        }
        throw new AssertionError("Departure not offered: " + date);
    }

    void oneAdultEconomy() {
        if (ui.find("label[for='travellers']").getText().matches("(?is).*\\b1\\s+Adult\\b.*")) {
            ui.click("label[for='cabinClass']");
        } else {
            ui.click("label[for='travellers']");
            for (String key : List.of("adults-1", "children-0", "infants-0", "travellerApplyBtn")) {
                ui.click("[data-cy='" + key + "']");
            }
        }
        for (String key : List.of("cabinClassCard-0", "cabinClassDoneBtn")) {
            ui.click("[data-cy='" + key + "']");
        }
        ui.wait.until(d -> ui.visible("[data-cy='cabinClassDoneBtn']") == null);
        Reporter.log("Selected one adult, economy", true);
    }

    void search(String from, String to, LocalDate date) {
        ui.click(SEARCH);
        URI result = ui.wait.until(d -> {
            URI uri = URI.create(d.getCurrentUrl());
            return "https".equals(uri.getScheme()) && "www.makemytrip.com".equals(uri.getHost())
                    && "/flight/search".equals(uri.getPath()) && uri.getRawQuery() != null ? uri : null;
        });
        Reporter.log("Browser tabs after Search: " + ui.driver.getWindowHandles().size(), true);
        Object metrics = ((JavascriptExecutor)ui.driver).executeScript("""
            const n = performance.getEntriesByType('navigation')[0];
            return [document.contentType, n.responseStatus, n.nextHopProtocol,
                    n.decodedBodySize, document.scripts.length];
            """);
        Reporter.log("Search document [type, HTTP status, protocol, decoded bytes, scripts] " + metrics, true);
        var query = new HashMap<String,String>();
        for (String pair : result.getRawQuery().split("&")) {
            String[] parts = pair.split("=", 2);
            if (parts.length == 2) query.put(parts[0], URLDecoder.decode(parts[1], StandardCharsets.UTF_8));
        }
        for (String key : List.of("itinerary", "tripType", "paxType", "intl", "cabinClass", "lang")) {
            Reporter.log(key + "=" + query.get(key), true);
        }
        Assert.assertEquals(query.get("itinerary"), from + "-" + to + "-" + date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        Assert.assertEquals(query.get("paxType"), "A-1_C-0_I-0");
        Assert.assertEquals(query.get("cabinClass"), "E");
        Assert.assertEquals(query.get("tripType"), "O");
        Reporter.log("Search submitted with the requested itinerary and travellers", true);
    }
}

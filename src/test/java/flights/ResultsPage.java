package flights;

import java.util.List;
import java.util.ArrayList;
import java.util.regex.Pattern;
import org.openqa.selenium.*;
import org.openqa.selenium.interactions.Actions;
import org.testng.Reporter;

final class ResultsPage {
    private final Ui ui;
    private static final Pattern TIME = Pattern.compile("\\b\\d{2}:\\d{2}\\b");
    private static final Pattern PRICE = Pattern.compile("\u20b9\\s*[1-9][0-9,]*");

    ResultsPage(Ui ui) { this.ui = ui; }

    List<String> searchListings(String from, String to) {
        return ui.wait.until(d -> {
            if (ui.dismissAd()) return null;
            String body = d.findElement(By.tagName("body")).getText().trim();
            if (body.matches("(?is)(Pretty-print\\s*)?\"?200\\s*-?\\s*OK\"?")) {
                throw new AssertionError("MakeMyTrip returned only 200-OK instead of flight results");
            }
            if (body.matches("(?is).*(access denied|verify you are human|request blocked).*")) {
                throw new AssertionError("MakeMyTrip did not allow the search");
            }
            var results = listings("#listing-id .flightCard", ".flightCard__airlineHeading", from, to);
            if (results == null && from.equals("DEL") && to.equals("BOM")) {
                return listings(".listingCard, #listing-id .flightCard", ".airlineName, .flightCard__airlineHeading",
                        "New Delhi", "\nMumbai\n");
            }
            return results;
        });
    }

    private List<String> listings(String selector, String airline, String from, String to) {
        List<String> offers = new ArrayList<>();
        for (var card : ui.driver.findElements(By.cssSelector(selector))) {
            if (!card.isDisplayed()) continue;
            String text = card.getText().replace("\r", "");
            var times = TIME.matcher(text);
            var price = PRICE.matcher(text);
            if (!text.contains(from) || !text.contains(to) || !times.find() || !price.find()) continue;
            String depart = times.group();
            if (!times.find()) continue;
            var carriers = card.findElements(By.cssSelector(airline));
            if (carriers.isEmpty() || carriers.get(0).getText().isBlank()) continue;
            offers.add(carriers.get(0).getText() + " | " + depart + " to " + times.group()
                    + " | " + "INR " + price.group().substring(1).trim());
        }
        return offers.isEmpty() ? null : offers;
    }

    List<String> publishedDelhiMumbai(java.time.LocalDate departure) {
        ui.driver.get("https://www.makemytrip.com/flights/new_delhi-mumbai-cheap-airtickets.html");
        var heading = ui.find("h1");
        if (!heading.getText().startsWith("Delhi to Mumbai Flights")) {
            throw new AssertionError("Unexpected route heading");
        }
        ui.wait.until(d -> !d.findElement(By.id("travellerAndClass")).getDomProperty("value").isBlank());
        if (!ui.driver.findElements(By.id("departureCalendar-backDrop")).isEmpty()) {
            new Actions(ui.driver).moveToElement(heading, -heading.getSize().getWidth()/2 + 12, 0)
                    .click().perform();
            ui.wait.until(d -> d.findElements(By.id("departureCalendar-backDrop")).isEmpty());
        }
        String date = ui.find(".weeklyFareItems.active p:first-child").getText();
        String expected = departure.format(java.time.format.DateTimeFormatter.ofPattern("EEE, MMM d", java.util.Locale.ENGLISH));
        if (!expected.equals(date)) {
            throw new AssertionError("Published date " + date + " differs from requested " + expected);
        }
        Reporter.log("Separate MakeMyTrip published fares for Delhi to Mumbai on " + date, true);
        return ui.wait.until(d -> listings(".listingCard", ".airlineName", "New Delhi", "\nMumbai\n"));
    }
}

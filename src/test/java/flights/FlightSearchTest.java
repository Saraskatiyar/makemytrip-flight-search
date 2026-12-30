package flights;

import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.testng.Assert;
import org.testng.Reporter;
import org.testng.annotations.Test;

public class FlightSearchTest extends BrowserTest {
    private LocalDate departureDate() {
        return LocalDate.now(ZoneId.of("Asia/Kolkata")).plusDays(Integer.parseInt(setting("daysAhead")));
    }

    @Test(priority = 1, description = "Search live flights and verify visible offers for the selected airports")
    public void searchFlights() throws IOException {
        var page = new SearchPage(ui);
        LocalDate date = departureDate();
        page.open();
        capture("opened");
        page.airport("From", setting("from"), setting("fromCode"));
        page.airport("To", setting("to"), setting("toCode"));
        capture("airports");
        page.departure(date);
        page.oneAdultEconomy();
        capture("filled-form");
        page.search(setting("fromCode"), setting("toCode"), date);
        show(new ResultsPage(ui).searchListings(setting("fromCode"), setting("toCode")));
    }

    @Test(priority = 2, description = "Independent published Delhi to Mumbai fares for the highlighted date")
    public void publishedFares() throws IOException {
        if (!setting("fromCode").equals("DEL") || !setting("toCode").equals("BOM")) {
            throw new org.testng.SkipException("Published fares check supports DEL to BOM only");
        }
        show(new ResultsPage(ui).publishedDelhiMumbai(departureDate()));
    }

    private void show(List<String> rows) throws IOException {
        Assert.assertFalse(rows.isEmpty(), "No visible flight offers");
        Reporter.log("Flights listed: " + rows.size(), true);
        rows.forEach(row -> Reporter.log(row, true));
        capture("listings");
    }
}

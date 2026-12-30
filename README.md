# MakeMyTrip flight search

Install JDK 17 or later and Chrome or Edge. The Maven wrapper and Selenium Manager need internet access on first run.

## Run the live TestNG suite

Double-click run.cmd or run one of these commands in PowerShell from the project directory.

    .\mvnw.cmd test
    .\mvnw.cmd test "-Dbrowser=edge"
    .\mvnw.cmd test "-DdisplaySeconds=20"

In Eclipse with the TestNG plugin, import as an existing Maven project. Right-click testng.xml and choose Run As > TestNG Suite.

The default suite runs only searchFlights. It opens MakeMyTrip Flights, closes the optional promotion, enters the route, selects a date and one economy adult, and clicks Search. It checks the submitted parameters and requires visible offers with airline, route, departure and arrival times and a rupee fare. No tickets are booked.

Edit src/test/resources/search.properties to change the cities and matching IATA codes, daysAhead (India time), waitSeconds and displaySeconds. The default is Delhi to Mumbai 26 days ahead.

## Evidence

Open target/surefire-reports/index.html and target/screenshots. Maven clean removes previous screenshots. The report includes navigation metrics for the search document. If the response contains only 200-OK, the test fails because no results were delivered.

An independent check of the public Delhi to Mumbai fares page is available separately. Its highlighted date must match the configured weekday, month and day. This test is excluded from testng.xml and cannot satisfy the search assertion.

    .\mvnw.cmd test "-Dtest=FlightSearchTest#publishedFares"

## Comparing browser sessions

The form keeps airports and traveller settings that already match. The report records six search parameters to compare against the regular Chrome address bar.

    .\mvnw.cmd test "-DreuseTestProfile=true"

This optional diagnostic stores Chrome state in target/test-chrome-profile for subsequent test runs. It does not use your personal Chrome profile. Keep this directory private and out of version control. Running Maven clean removes it. Default runs use a temporary profile.

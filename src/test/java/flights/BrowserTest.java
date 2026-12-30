package flights;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Properties;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.testng.ITestResult;
import org.testng.Reporter;
import org.testng.annotations.*;

abstract class BrowserTest {
    protected WebDriver driver;
    protected Ui ui;
    private final Properties settings = new Properties();
    private String test;

    protected String setting(String key) {
        return System.getProperty(key, settings.getProperty(key));
    }

    @BeforeMethod
    public void identify(Method method) {
        test = method.getName();
    }

    @BeforeClass
    public void start() throws IOException {
        try (var stream = getClass().getResourceAsStream("/search.properties")) {
            settings.load(stream);
        }
        driver = switch (System.getProperty("browser", "chrome")) {
            case "chrome" -> {
                var options = new org.openqa.selenium.chrome.ChromeOptions();
                if (Boolean.getBoolean("reuseTestProfile")) {
                    Path profile = Files.createDirectories(Path.of("target", "test-chrome-profile"));
                    options.addArguments("--user-data-dir=" + profile.toAbsolutePath());
                }
                yield new ChromeDriver(options);
            }
            case "edge" -> new org.openqa.selenium.edge.EdgeDriver();
            default -> throw new IllegalArgumentException("Use -Dbrowser=chrome or -Dbrowser=edge");
        };
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(60));
        driver.manage().window().maximize();
        ui = new Ui(driver, Integer.parseInt(setting("waitSeconds")));
    }

    protected void capture(String step) throws IOException {
        Path folder = Files.createDirectories(Path.of("target", "screenshots"));
        Path file = folder.resolve(test + "-" + step + ".png");
        Files.write(file, ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES));
        Reporter.log("Screenshot saved to " + file, true);
    }

    @AfterMethod(alwaysRun = true)
    public void finish(ITestResult result) {
        if (driver == null) return;
        try {
            if (!result.isSuccess()) capture("failed");
            Thread.sleep(1000L * Math.max(0, Integer.parseInt(setting("displaySeconds"))));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException | WebDriverException e) {
            Reporter.log("Screenshot unavailable: " + e.getClass().getSimpleName(), true);
        }
    }

    @AfterClass(alwaysRun = true)
    public void close() {
        if (driver != null) driver.quit();
    }
}

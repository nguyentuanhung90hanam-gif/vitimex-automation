package vn.edu.sof309;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VietjetSearchTest {
    private WebDriver driver;

    @BeforeEach
    void setUp() {
        driver = new ChromeDriver();
        driver.manage().window().setSize(new Dimension(1536, 960));
    }

    @AfterEach
    void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }

    @Test
    void timVeMayBayVaHienThiKetQua() {
        try {
            WebElement flightResults = new VietjetSearch().searchFlights(driver);

            assertNotNull(flightResults);
            assertTrue(flightResults.isDisplayed(),
                    "Kết quả chuyến bay hoặc thông báo không có chuyến bay phải hiển thị.");
        } catch (RuntimeException | AssertionError failure) {
            logFailureAndCaptureScreenshot(failure);
            throw failure;
        }
    }

    private void logFailureAndCaptureScreenshot(Throwable failure) {
        System.err.println("Vietjet Selenium test thất bại: " + failure);
        failure.printStackTrace(System.err);
        if (driver == null) {
            return;
        }

        try {
            System.err.println("URL tại thời điểm lỗi: " + driver.getCurrentUrl());
            String pageText = driver.findElement(org.openqa.selenium.By.tagName("body")).getText();
            System.err.println("Nội dung trang tại thời điểm lỗi: "
                    + pageText.substring(0, Math.min(3000, pageText.length())));

            Path screenshotDirectory = Paths.get("target", "selenium-failures");
            Files.createDirectories(screenshotDirectory);
            Path screenshotPath = screenshotDirectory.resolve("VietjetSearchTest.png");
            Files.copy(
                    ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE).toPath(),
                    screenshotPath,
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            System.err.println("Screenshot đã lưu tại: " + screenshotPath.toAbsolutePath());
        } catch (IOException | org.openqa.selenium.WebDriverException captureFailure) {
            System.err.println("Không thể lưu screenshot/log bổ sung: " + captureFailure);
        }
    }
}

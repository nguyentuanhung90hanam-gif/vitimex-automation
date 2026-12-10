package vn.edu.sof309;

import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class VietjetSearch {
    private static final String SEARCH_URL =
            "https://www.vietjetair.com/vi/ve-may-bay/bay-dang-cap-boss-gia-chi-eco-uu-dai-20-ngay-20-hang-thang/";
    private static final By DEPARTURE_INPUT =
            By.cssSelector("input[placeholder='Điểm khởi hành']");
    private static final By DESTINATION_INPUT =
            By.cssSelector("input[placeholder='Điểm đến']");
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public static void main(String[] args) {
        WebDriver driver = new ChromeDriver();
        try {
            driver.manage().window().maximize();
            new VietjetSearch().searchFlights(driver);
        } finally {
            driver.quit();
        }
    }

    public WebElement searchFlights(WebDriver driver) {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(30));
        driver.get(SEARCH_URL);
        wait.until(ExpectedConditions.presenceOfElementLocated(By.id("search_flights")));
        closeCookieBanner(driver, wait);
        closeWelcomeDialogs(driver);

        boolean roundTrip = selectRoundTrip(driver);
        chooseAirport(driver, wait, DEPARTURE_INPUT,
                By.cssSelector("#select-departure .origin-top.bk-ap__item[data-code='SGN']"),
                "SGN");
        chooseAirport(driver, wait, DESTINATION_INPUT,
                By.cssSelector("#select-departure-2 .destination-top.bk-ap__item[data-code='DAD']"),
                "DAD");

        LocalDate departureDate = LocalDate.now().plusDays(14);
        LocalDate returnDate = departureDate.plusDays(2);
        chooseDate(driver, wait, "booking-date-origin", "departureDate", departureDate);
        if (roundTrip) {
            chooseDate(driver, wait, "booking-date-destination", "returnDate", returnDate);
        }
        confirmPassengersAndOptionalFields(driver, wait);

        if (hasVisibleManualVerification(driver)) {
            waitForManualVerification(driver);
        }

        WebElement searchButton = wait.until(ExpectedConditions.elementToBeClickable(By.id("search_flights")));
        try {
            searchButton.click();
        } catch (ElementClickInterceptedException exception) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", searchButton);
        }

        if (hasVisibleManualVerification(driver)) {
            waitForManualVerification(driver);
        }

        Map<?, ?> outcome;
        try {
            outcome = new WebDriverWait(driver, Duration.ofSeconds(60))
                    .until(VietjetSearch::findVisibleFlightOutcome);
        } catch (org.openqa.selenium.TimeoutException exception) {
            String pageText = driver.findElement(By.tagName("body")).getText();
            System.err.println("Không tìm thấy vùng kết quả hoặc thông báo không có chuyến bay.");
            System.err.println("URL hiện tại: " + driver.getCurrentUrl());
            System.err.println("Nội dung trang: "
                    + pageText.substring(0, Math.min(3000, pageText.length())));
            throw new IllegalStateException(
                    "Website không hiển thị kết quả chuyến bay hoặc trạng thái không có chuyến bay trong 60 giây.",
                    exception);
        }

        WebElement resultElement = (WebElement) outcome.get("element");
        System.out.println("Trạng thái tìm kiếm: " + outcome.get("kind"));
        System.out.println("DOM kết quả thực tế: " + describeElement(resultElement));
        System.out.println("URL phản hồi: " + driver.getCurrentUrl());
        return resultElement;
    }

    private static void closeCookieBanner(WebDriver driver, WebDriverWait wait) {
        By rejectAll = By.xpath("//button[contains(normalize-space(.), 'Từ chối tất cả')]");
        List<WebElement> rejectButtons = driver.findElements(rejectAll);
        if (!rejectButtons.isEmpty() && rejectButtons.get(0).isDisplayed()) {
            try {
                wait.until(ExpectedConditions.elementToBeClickable(rejectAll)).click();
            } catch (Exception ignored) {
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", rejectButtons.get(0));
            }
        }
    }

    private static void closeWelcomeDialogs(WebDriver driver) {
        By dismissSelectors = By.xpath(
                "//button[normalize-space()='Đồng ý' or normalize-space()='Để sau' or normalize-space()='Tiếp tục' or @aria-label='Đóng thông báo' or @aria-label='Close']"
        );
        for (WebElement btn : driver.findElements(dismissSelectors)) {
            try {
                if (btn.isDisplayed()) {
                    ((JavascriptExecutor) driver).executeScript("arguments[0].click();", btn);
                }
            } catch (Exception ignored) {
            }
        }
    }

    private static boolean selectRoundTrip(WebDriver driver) {
        List<WebElement> labels =
                driver.findElements(By.cssSelector("label[for='tripType1']"));
        if (labels.isEmpty() || !labels.get(0).isDisplayed()) {
            WebElement tripRadio = driver.findElement(By.id("tripType1"));
            System.out.println(
                    "Không thể chọn Khứ hồi: label hiển thị="
                            + (!labels.isEmpty() && labels.get(0).isDisplayed())
                            + ", radio hiển thị=" + tripRadio.isDisplayed()
                            + ". Chỉ kiểm tra form Một chiều đang được website hiển thị.");
            return false;
        }

        try {
            labels.get(0).click();
        } catch (ElementClickInterceptedException e) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", labels.get(0));
        }
        if (!driver.findElement(By.id("tripType1")).isSelected()) {
            throw new IllegalStateException("Website không xác nhận lựa chọn Khứ hồi.");
        }
        return true;
    }

    private static void chooseAirport(
            WebDriver driver,
            WebDriverWait wait,
            By inputLocator,
            By airportLocator,
            String expectedCode) {
        closeWelcomeDialogs(driver);
        if (hasVisibleManualVerification(driver)) {
            waitForManualVerification(driver);
        }

        WebElement input = wait.until(
                ExpectedConditions.visibilityOfElementLocated(inputLocator));
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block:'center'});", input);
        try {
            input.click();
        } catch (ElementClickInterceptedException exception) {
            ((JavascriptExecutor) driver).executeScript(
                    "arguments[0].focus(); arguments[0].click();", input);
        }

        input = driver.findElement(inputLocator);
        input.sendKeys(Keys.CONTROL, "a");
        input.sendKeys(expectedCode);

        if (hasVisibleManualVerification(driver)) {
            waitForManualVerification(driver);
        }

        WebElement airport = wait.until(
                ExpectedConditions.elementToBeClickable(airportLocator));
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block:'center'});", airport);
        try {
            airport.click();
        } catch (ElementClickInterceptedException exception) {
            if (hasVisibleManualVerification(driver)) {
                waitForManualVerification(driver);
                airport = wait.until(ExpectedConditions.elementToBeClickable(airportLocator));
                airport.click();
            } else {
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", airport);
            }
        }

        String selectedValue = driver.findElement(inputLocator).getAttribute("value");
        if (selectedValue == null || !selectedValue.contains(expectedCode)) {
            throw new IllegalStateException(
                    "Chọn sân bay thất bại cho " + inputLocator + ": " + selectedValue);
        }
    }

    private static void chooseDate(
            WebDriver driver,
            WebDriverWait wait,
            String dateFieldId,
            String dateInputId,
            LocalDate date) {
        WebElement dateField = wait.until(ExpectedConditions.elementToBeClickable(By.id(dateFieldId)));
        try {
            dateField.click();
        } catch (ElementClickInterceptedException exception) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", dateField);
        }

        String compactMonthHeading = "Tháng" + date.getMonthValue() + date.getYear();
        String day = date.format(DateTimeFormatter.ofPattern("dd"));
        String dateCellXpath = "//table[.//th[contains(translate(normalize-space(.), ' ', ''), '"
                + compactMonthHeading
                + "')]]//td[contains(concat(' ', normalize-space(@class), ' '), ' available ')]"
                + "[.//span[normalize-space()='"
                + day
                + "'] or normalize-space()='"
                + day
                + "']";
        WebElement cell = wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(dateCellXpath)));
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", cell);
        try {
            wait.until(ExpectedConditions.elementToBeClickable(cell)).click();
        } catch (Exception exception) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", cell);
        }

        String selectedDate = driver.findElement(By.id(dateInputId)).getAttribute("value");
        if (!date.format(DATE_FORMAT).equals(selectedDate)) {
            throw new IllegalStateException(
                    "Ngày chọn không khớp. Mong đợi " + date.format(DATE_FORMAT)
                            + ", nhận được " + selectedDate);
        }
    }

    private static void confirmPassengersAndOptionalFields(
            WebDriver driver,
            WebDriverWait wait) {
        WebElement passengerField = wait.until(
                ExpectedConditions.visibilityOfElementLocated(By.id("input-passenger-mb")));
        String passengerValue = passengerField.getAttribute("value");
        if (passengerValue == null || !passengerValue.contains("1 Người lớn")) {
            throw new IllegalStateException("Không xác nhận được một hành khách người lớn.");
        }

        List<WebElement> promoFields = driver.findElements(By.id("ldr_promoCode"));
        if (!promoFields.isEmpty() && promoFields.get(0).isDisplayed()) {
            promoFields.get(0).clear();
        }

        List<WebElement> cheapestCheckboxes = driver.findElements(By.id("flexCheckDefault"));
        if (!cheapestCheckboxes.isEmpty()
                && cheapestCheckboxes.get(0).isDisplayed()
                && cheapestCheckboxes.get(0).isSelected()) {
            cheapestCheckboxes.get(0).click();
        }
    }

    private static boolean hasVisibleManualVerification(WebDriver driver) {
        try {
            for (WebElement el : driver.findElements(By.cssSelector("[data-silent-challenge='captcha']"))) {
                if (el.isDisplayed()) {
                    return true;
                }
            }
            for (WebElement frame : driver.findElements(By.tagName("iframe"))) {
                if (!frame.isDisplayed()) {
                    continue;
                }
                String title = frame.getAttribute("title");
                String source = frame.getAttribute("src");
                if ((title != null && title.toLowerCase(Locale.ROOT).contains("captcha"))
                        || (source != null && source.toLowerCase(Locale.ROOT).contains("captcha"))) {
                    return true;
                }
            }
        } catch (StaleElementReferenceException exception) {
            return false;
        }
        return false;
    }

    private static void waitForManualVerification(WebDriver driver) {
        if (!hasVisibleManualVerification(driver)) {
            return;
        }

        System.out.println(
                "CAPTCHA đang hiển thị. Hãy hoàn tất thủ công trong cửa sổ Chrome hiện tại; "
                        + "Selenium sẽ chờ tối đa 120 giây.");
        try {
            new WebDriverWait(driver, Duration.ofSeconds(120))
                    .until(currentDriver -> !hasVisibleManualVerification(currentDriver));
        } catch (org.openqa.selenium.TimeoutException exception) {
            throw new IllegalStateException(
                    "Hết 120 giây nhưng CAPTCHA vẫn còn. Test dừng, không báo PASS.",
                    exception);
        }
    }

    private static Map<?, ?> findVisibleFlightOutcome(WebDriver driver) {
        Object outcome = ((JavascriptExecutor) driver).executeScript(
                "const emptyPattern = /(không có|không tìm thấy|no )[^.\\n]{0,100}"
                        + "(chuyến bay|kết quả|flight|result)/i;"
                        + "const nodes = Array.from(document.body.querySelectorAll('*'));"
                        + "const candidates = [];"
                        + "for (const node of nodes) {"
                        + "const style = getComputedStyle(node);"
                        + "const rect = node.getBoundingClientRect();"
                        + "if (style.display === 'none' || style.visibility === 'hidden' ||"
                        + "rect.width === 0 || rect.height === 0) continue;"
                        + "const text = (node.innerText || '').replace(/\\s+/g, ' ').trim();"
                        + "if (!text || text.length > 1500) continue;"
                        + "let kind = null;"
                        + "if (emptyPattern.test(text)) kind = 'NO_FLIGHTS';"
                        + "else {"
                        + "const times = text.match(/\\b\\d{1,2}:\\d{2}\\b/g) || [];"
                        + "const hasAirports = /\\bSGN\\b/i.test(text) && /\\bDAD\\b/i.test(text);"
                        + "if (times.length >= 2 && hasAirports) kind = 'FLIGHTS';"
                        + "}"
                        + "if (kind) candidates.push({element: node, kind: kind, length: text.length});"
                        + "}"
                        + "candidates.sort((a, b) => a.length - b.length);"
                        + "return candidates.length ? candidates[0] : null;");
        return (Map<?, ?>) outcome;
    }

    private static String describeElement(WebElement element) {
        String tagName = element.getTagName();
        String id = element.getAttribute("id");
        String className = element.getAttribute("class");
        String text = element.getText().replaceAll("\\s+", " ").trim();
        return "<" + tagName
                + (id == null || id.isEmpty() ? "" : " id='" + id + "'")
                + (className == null || className.isEmpty() ? "" : " class='" + className + "'")
                + "> " + text.substring(0, Math.min(300, text.length()));
    }
}
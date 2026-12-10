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
        closeWelcomeDialogs(driver, wait);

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

        wait.until(ExpectedConditions.elementToBeClickable(By.id("search_flights"))).click();

        if (hasManualVerification(driver)) {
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
        By cookieHeading = By.id("id-cookie-banner-datatrust-banner-heading");
        List<WebElement> headings = driver.findElements(cookieHeading);
        if (headings.isEmpty() || !headings.get(0).isDisplayed()) {
            return;
        }

        By rejectAll = By.xpath("//button[normalize-space()='Từ chối tất cả']");
        List<WebElement> rejectButtons = driver.findElements(rejectAll);
        if (rejectButtons.isEmpty() || !rejectButtons.get(0).isDisplayed()) {
            throw new IllegalStateException(
                    "Popup cookie đang chặn form nhưng không thấy nút 'Từ chối tất cả'.");
        }
        wait.until(ExpectedConditions.elementToBeClickable(rejectAll)).click();
        wait.until(ExpectedConditions.invisibilityOfElementLocated(cookieHeading));
    }

    private static void closeWelcomeDialogs(WebDriver driver, WebDriverWait wait) {
        List<WebElement> languageButtons = driver.findElements(By.id("vjnav-lang-continue"));
        if (!languageButtons.isEmpty() && languageButtons.get(0).isDisplayed()) {
            languageButtons.get(0).click();
            wait.until(ExpectedConditions.invisibilityOfElementLocated(
                    By.id("vjnav-lang-continue")));
        }

        List<WebElement> noticeButtons =
                driver.findElements(By.cssSelector("button[aria-label='Đóng thông báo']"));
        if (!noticeButtons.isEmpty() && noticeButtons.get(0).isDisplayed()) {
            noticeButtons.get(0).click();
        }

        By dialogs = By.cssSelector(".MuiDialog-container");
        for (WebElement dialog : driver.findElements(dialogs)) {
            if (dialog.isDisplayed()) {
                String dialogText = dialog.getText().toLowerCase(Locale.ROOT);
                if (!dialogText.contains("cookie")) {
                    throw new IllegalStateException(
                            "Hộp thoại không phải cookie đang chặn form: "
                                    + dialog.getText().replaceAll("\\s+", " "));
                }

                WebElement agreeToCookies = dialog.findElement(
                        By.xpath(".//button[normalize-space()='Đồng ý']"));
                wait.until(ExpectedConditions.elementToBeClickable(agreeToCookies)).click();
                wait.until(ExpectedConditions.invisibilityOf(dialog));
            }
        }
        wait.until(currentDriver -> {
            for (WebElement dialog : currentDriver.findElements(dialogs)) {
                if (dialog.isDisplayed()) {
                    return false;
                }
            }
            return true;
        });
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

        labels.get(0).click();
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
        closeBlockingMuiDialogs(driver, wait);
        WebElement input = wait.until(
                ExpectedConditions.elementToBeClickable(inputLocator));
        try {
            input.click();
        } catch (ElementClickInterceptedException exception) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", input);
        }
        waitForManualVerification(driver);
        WebElement airport = wait.until(
                ExpectedConditions.elementToBeClickable(airportLocator));
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block:'center'});", airport);
        wait.until(ExpectedConditions.elementToBeClickable(airportLocator)).click();

        String selectedValue = input.getAttribute("value");
        if (selectedValue == null || !selectedValue.contains(expectedCode)) {
            throw new IllegalStateException(
                    "Chọn sân bay thất bại cho " + inputLocator + ": " + selectedValue);
        }
    }

    private static void closeBlockingMuiDialogs(WebDriver driver, WebDriverWait wait) {
        By closeButtonLocator = By.cssSelector(
                "button[aria-label='Close'], .MuiDialog-container button");
        for (WebElement closeButton : driver.findElements(closeButtonLocator)) {
            try {
                if (closeButton.isDisplayed()) {
                    closeButton.click();
                    break;
                }
            } catch (StaleElementReferenceException exception) {
                // The button or dialog disappeared while the page updated.
            } catch (ElementClickInterceptedException exception) {
                break;
            }
        }
        ((JavascriptExecutor) driver).executeScript(
                "document.querySelectorAll('.MuiDialog-container, .MuiBackdrop-root')"
                        + ".forEach(el => el.style.display = 'none');");
    }

    private static void chooseDate(
            WebDriver driver,
            WebDriverWait wait,
            String dateFieldId,
            String dateInputId,
            LocalDate date) {
        wait.until(ExpectedConditions.elementToBeClickable(By.id(dateFieldId))).click();

        String monthHeading = "Tháng " + date.getMonthValue() + " " + date.getYear();
        String day = date.format(DateTimeFormatter.ofPattern("dd"));
        String dateCellXpath = "//table[.//th[contains(normalize-space(.), '"
                + monthHeading
                + "')]]//td[contains(concat(' ', normalize-space(@class), ' '), ' available ')]"
                + "[.//span[normalize-space()='"
                + day
                + "']]";
        wait.until(ExpectedConditions.elementToBeClickable(By.xpath(dateCellXpath))).click();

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

    private static boolean hasManualVerification(WebDriver driver) {
        try {
            for (WebElement challenge : driver.findElements(
                    By.cssSelector("[data-silent-challenge='captcha']"))) {
                if (challenge.isDisplayed()) {
                    return true;
                }
            }

            String pageText = driver.findElement(By.tagName("body"))
                    .getText()
                    .toLowerCase(Locale.ROOT);
            if (pageText.contains("captcha")
                    || pageText.contains("mã otp")
                    || pageText.contains("mã xác thực")
                    || pageText.contains("xác minh bạn")) {
                return true;
            }

            for (WebElement frame : driver.findElements(By.tagName("iframe"))) {
                String title = frame.getAttribute("title");
                String source = frame.getAttribute("src");
                if ((title != null && title.toLowerCase(Locale.ROOT).contains("captcha"))
                        || (source != null && source.toLowerCase(Locale.ROOT).contains("captcha"))) {
                    return true;
                }
            }
        } catch (StaleElementReferenceException exception) {
            return true;
        }
        return false;
    }

    private static void waitForManualVerification(WebDriver driver) {
        if (!hasManualVerification(driver)) {
            return;
        }

        System.out.println(
                "CAPTCHA/xác minh đang chặn thao tác. Hãy hoàn tất thủ công trong cửa sổ Chrome hiện tại; "
                        + "Selenium sẽ chờ tối đa 120 giây.");
        try {
            new WebDriverWait(driver, Duration.ofSeconds(120))
                    .until(currentDriver ->
                            !hasManualVerification(currentDriver)
                                    && !isCaptchaOverlayBlockingForm(currentDriver));
        } catch (org.openqa.selenium.TimeoutException exception) {
            throw new IllegalStateException(
                    "Hết 120 giây nhưng CAPTCHA/xác minh vẫn còn. Test dừng, không báo PASS.",
                    exception);
        }
        System.out.println("CAPTCHA đã được xác minh hoặc không còn chặn form; tiếp tục.");
    }

    private static boolean isCaptchaOverlayBlockingForm(WebDriver driver) {
        List<WebElement> overlays = driver.findElements(
                By.cssSelector("[data-silent-challenge='captcha']"));
        if (overlays.isEmpty()) {
            return false;
        }

        List<WebElement> controls = driver.findElements(By.id("search_flights"));
        WebElement formControl = controls.isEmpty()
                ? driver.findElement(By.tagName("body"))
                : controls.get(0);
        JavascriptExecutor javascript = (JavascriptExecutor) driver;
        for (WebElement overlay : overlays) {
            if (!overlay.isDisplayed()) {
                continue;
            }
            Object isBlocking = javascript.executeScript(
                    "const overlay = arguments[0];"
                            + "const control = arguments[1];"
                            + "if (getComputedStyle(overlay).pointerEvents === 'none') return false;"
                            + "const rect = control.getBoundingClientRect();"
                            + "const top = document.elementFromPoint("
                            + "rect.left + rect.width / 2, rect.top + rect.height / 2);"
                            + "return top === overlay || overlay.contains(top);",
                    overlay,
                    formControl);
            if (Boolean.TRUE.equals(isBlocking)) {
                return true;
            }
        }
        return false;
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

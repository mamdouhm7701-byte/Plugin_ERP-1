/* شرح الملف: انتظار ظهور النتيجة المطلوبة قبل استكمال الخطوات.
 */
package Plugin_ERP.Bots;

import Plugin_ERP.Util.PropertyReader;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WaitActions extends BaseAction {

    public WaitActions(WebDriver driver) {
        this(driver, new WebDriverWait(driver, Duration.ofSeconds(10)), new WaitManagement(driver));
    }

    public WaitActions(WebDriver driver, WebDriverWait wait, WaitManagement waitManagement) {
        super(driver, wait, waitManagement);
    }

    public void waitForUrlContains(String text) {
        waitManagement.fluentWait().until(ExpectedConditions.urlContains(text));
    }

    public void waitForElementVisible(By locator) {
        waitManagement.fluentWait().until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    public void WaitForElementVisible(By locator) {
        new WebDriverWait(
                        driver,
                        Duration.ofSeconds(
                                Long.parseLong(PropertyReader.getProperty("defultwait"))))
                .until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    public void waitForReportReady(int timeoutSec) {
        Plugin_ERP.Util.RunPerformance.request(
                "ui-wait",
                "report-ready",
                () -> {
                    ReportReadiness.await(driver, Duration.ofSeconds(timeoutSec));
                    return null;
                });
    }

    public static String awaitSecondaryTab(WebDriver driver, String mainTab, Duration timeout) {
        return new WebDriverWait(driver, timeout)
                .until(
                        d -> {
                            var handles = d.getWindowHandles();
                            if (handles.size() <= 1) return null;
                            return handles.stream()
                                    .filter(h -> !h.equals(mainTab))
                                    .findFirst()
                                    .orElse(null);
                        });
    }

    public void switchToNewTab() {
        switchToNewTab(Set.of(driver.getWindowHandle()));
    }

    public void switchToNewTab(Set<String> originalTabs) {
        Set<String> baseline = Set.copyOf(originalTabs);

        // استنى لحد ما يظهر tab جديد — زودنا الوقت لـ 30 ثانية
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(30));
        String created =
                wait.until(
                        d -> {
                            var candidates =
                                    d.getWindowHandles().stream()
                                            .filter(h -> !baseline.contains(h))
                                            .toList();
                            if (candidates.size() > 1)
                                throw new IllegalStateException(
                                        "Ambiguous new report tabs: " + candidates);
                            return candidates.size() == 1 ? candidates.get(0) : null;
                        });

        // انتقل للـ tab الجديد
        driver.switchTo().window(created);

        // استنى الـ URL يحتوي على ReportViewer
        wait.until(ExpectedConditions.urlContains("ReportViewer"));
    }

    public void waitForOverlayToDisappear() {
        waitForOverlayToDisappear("overlay-ready");
    }

    public void waitForOverlayToDisappear(String timingTarget) {
        Plugin_ERP.Util.RunPerformance.request(
                "ui-wait",
                timingTarget,
                () -> {
                    awaitOverlay();
                    return null;
                });
    }

    private void awaitOverlay() {
        By overlay = By.cssSelector("div.b-overlay");
        final long[] hiddenSince = {-1};
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .pollingEvery(Duration.ofMillis(200))
                .until(
                        d -> {
                            try {
                                boolean visible =
                                        d.findElements(overlay).stream()
                                                .anyMatch(WebElement::isDisplayed);
                                if (visible) {
                                    hiddenSince[0] = -1;
                                    return false;
                                }
                                long now = System.nanoTime();
                                if (hiddenSince[0] < 0) hiddenSince[0] = now;
                                return now - hiddenSince[0] >= Duration.ofSeconds(1).toNanos();
                            } catch (StaleElementReferenceException stale) {
                                Plugin_ERP.Bots.LogUtils.debug(
                                        "WaitActions fallback: "
                                                + stale.getClass().getSimpleName());

                                hiddenSince[0] = -1;
                                return false;
                            }
                        });
        new WebDriverWait(driver, Duration.ofSeconds(20))
                .until(
                        d ->
                                "complete"
                                        .equals(
                                                ((JavascriptExecutor) d)
                                                        .executeScript(
                                                                "return document.readyState")));
    }

    public void waitForScreenReady(By locator) {
        waitForOverlayToDisappear("overlay-ready:screen-before-clickable");
        wait.until(ExpectedConditions.elementToBeClickable(locator));
        waitForOverlayToDisappear("overlay-ready:screen-after-clickable");
    }

    // الانتظار هنا للتعديل على الفواتير لانه بينتظر الحفظ والطباعه والصفوف ترجع
    public void waitForExchangeEditPageForEditBills(By locator1, By locator2) {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(20));
        wait.until(ExpectedConditions.visibilityOfElementLocated(locator1));
        wait.until(d -> !d.findElements(locator2).isEmpty());
        waitForOverlayToDisappear();
    }

    // الانتظار هنا عشان التعديل لكل البرنامج بيستنى الحفظ
    public void waitForExchangeEditPage(By locator1) {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(20));
        wait.until(ExpectedConditions.visibilityOfElementLocated(locator1));
        waitForOverlayToDisappear();
    }

    private final By EditableRows =
            By.xpath("//tbody//tr[@role='row' and .//input[not(@type='hidden')]]");

    private final By QuantityHeader =
            By.xpath("//th[@role='columnheader'][.//div[normalize-space()='الكمية']]");

    public WebElement waitForQuantityInputByRow(int rowNumber) {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(20));

        return wait.until(
                d -> {
                    String quantityColIndex =
                            d.findElement(QuantityHeader).getAttribute("aria-colindex");

                    List<WebElement> rows = d.findElements(EditableRows);
                    if (rows.size() < rowNumber) {
                        return null;
                    }

                    WebElement targetRow = rows.get(rowNumber - 1);

                    List<WebElement> quantityInputs =
                            targetRow.findElements(
                                    By.xpath(
                                            ".//td[@aria-colindex='"
                                                    + quantityColIndex
                                                    + "']//input[not(@type='hidden')]"));

                    if (quantityInputs.isEmpty()) {
                        quantityInputs =
                                targetRow.findElements(
                                        By.xpath(
                                                ".//input[@type='number' and"
                                                        + " not(@type='hidden')]"));
                    }

                    return quantityInputs.isEmpty() || !quantityInputs.get(0).isDisplayed()
                            ? null
                            : quantityInputs.get(0);
                });
    }

    public WebElement waitForInputByRow(String columnName, int rowNumber) {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(20));

        return wait.until(
                d -> {
                    String columnIndex =
                            d.findElement(
                                            By.xpath(
                                                    "//th[@role='columnheader'][.//div[normalize-space()='"
                                                            + columnName
                                                            + "']]"))
                                    .getAttribute("aria-colindex");

                    List<WebElement> rows = d.findElements(EditableRows);

                    if (rows.size() < rowNumber) {
                        return null;
                    }

                    WebElement targetRow = rows.get(rowNumber - 1);

                    List<WebElement> inputs =
                            targetRow.findElements(
                                    By.xpath(
                                            ".//td[@aria-colindex='"
                                                    + columnIndex
                                                    + "']//input[not(@type='hidden')]"));

                    return inputs.isEmpty() || !inputs.get(0).isDisplayed() ? null : inputs.get(0);
                });
    }
}

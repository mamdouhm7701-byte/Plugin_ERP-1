/* شرح الملف: ينتظر تقريرًا انتهى تحميله وظهر فيه نص، بمهلة واحدة تشمل كل علامات التحميل بدل انتظار مهلة كاملة لكل علامة. */
package Plugin_ERP.Bots;

import java.time.Duration;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;

final class ReportReadiness {
    private static final By LOADERS =
            By.cssSelector(
                    ".e-reportviewer-progressbar,.e-reportviewer-loadingindicator,[class*='loading'],[class*='spinner']");
    // Match the same rendered text boxes as PrintedInvoiceAssertions, including inherited styles.
    private static final By TEXT = By.cssSelector(".e-reportviewer-paragrap");

    private ReportReadiness() {}

    static void await(WebDriver driver, Duration timeout) {
        Plugin_ERP.Util.UiPolling.configure(new WebDriverWait(driver, timeout))
                .withMessage(
                        () ->
                                "التقرير لم يكتمل: ننتظر انتهاء التحميل وظهور نص التقرير "
                                        + state(driver))
                .until(ReportReadiness::ready);
    }

    // Print windows are closed in finally. Keep diagnostics free of URLs and document contents.
    private static String state(WebDriver driver) {
        try {
            return String.valueOf(
                    ((JavascriptExecutor) driver)
                            .executeScript(
                                    """
                                    const visible = selector => [...document.querySelectorAll(selector)]
                                      .filter(e => e.getClientRects().length && getComputedStyle(e).visibility !== 'hidden').length;
                                    return {state:document.readyState, viewer:location.href.includes('ReportViewer'),
                                      paragraphs:visible('.e-reportviewer-paragrap'),
                                      alerts:visible('.e-reportviewer-alert-table'),
                                      loaders:visible(".e-reportviewer-progressbar,.e-reportviewer-loadingindicator,[class*='loading'],[class*='spinner']"),
                                      errors:[...new Set(performance.getEntriesByType('resource')
                                        .map(r=>r.responseStatus).filter(status=>status>=400))]};
                                    """));
        } catch (WebDriverException unavailable) {
            LogUtils.debug("Report state unavailable: " + unavailable.getClass().getSimpleName());
            return "Report tab unavailable";
        }
    }

    static boolean ready(WebDriver driver) {
        try {
            if (!"complete"
                    .equals(
                            ((JavascriptExecutor) driver)
                                    .executeScript("return document.readyState"))) return false;
            if (driver.findElements(LOADERS).stream().anyMatch(WebElement::isDisplayed))
                return false;
            return driver.findElements(TEXT).stream()
                    .anyMatch(element -> element.isDisplayed() && !element.getText().isBlank());
        } catch (NoSuchElementException | StaleElementReferenceException replaced) {
            LogUtils.debug("Report content is being replaced; waiting for the next stable render");
            return false;
        }
    }
}

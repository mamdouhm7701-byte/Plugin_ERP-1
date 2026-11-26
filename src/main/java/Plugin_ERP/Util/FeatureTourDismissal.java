package Plugin_ERP.Util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;

/** Dismiss only ERP's optional feature tour through its own controls. */
public final class FeatureTourDismissal {
    private static final String WATCH_SCRIPT = loadWatchScript();
    private static final By TOUR = By.cssSelector(".introjs-tooltip.plugin-tour-tooltip");
    private static final By CLOSE = By.cssSelector(".introjs-skipbutton");
    private static final By NEXT =
            By.cssSelector(".introjs-nextbutton:not(.introjs-hidden):not(.introjs-disabled)");

    private FeatureTourDismissal() {}

    private static String loadWatchScript() {
        try (var script =
                FeatureTourDismissal.class.getResourceAsStream("/browser/feature-tour-watch.js")) {
            if (script == null) throw new IllegalStateException("Feature tour watcher is missing");
            return new String(script.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException failure) {
            throw new IllegalStateException("Could not load feature tour watcher", failure);
        }
    }

    /** Install once per document; its observer also runs when no WebDriver action is pending. */
    public static void installWatcher(WebDriver driver) {
        watch(driver);
    }

    static boolean recoverInterceptedClick(
            WebDriver driver, ElementClickInterceptedException failure) {
        String message = Objects.toString(failure.getMessage(), "");
        int interceptor = message.indexOf("Other element would receive the click:");
        if (interceptor < 0) return false;
        String receiver = message.substring(interceptor);
        if (!receiver.contains("introjs-") && !receiver.contains("plugin-tour-")) return false;
        dismissIfPresent(driver);
        return true;
    }

    private static Boolean watch(WebDriver driver) {
        return driver instanceof JavascriptExecutor scripts
                ? Boolean.TRUE.equals(scripts.executeScript(WATCH_SCRIPT))
                : null;
    }

    public static void dismissIfPresent(WebDriver driver) {
        dismissIfPresent(driver, Duration.ofSeconds(5));
    }

    static void dismissIfPresent(WebDriver driver, Duration timeout) {
        Boolean present = watch(driver);
        if (present != null) {
            if (present)
                new WebDriverWait(driver, timeout)
                        .pollingEvery(Duration.ofMillis(100))
                        .withMessage("ERP feature tour did not close through its own controls")
                        .until(d -> !Boolean.TRUE.equals(watch(d)));
            return;
        }
        // Native fallback for drivers without JavaScript support.
        // No optional-popup wait on the normal path; inspect again before each native action.
        if (driver.findElements(TOUR).isEmpty()) return;
        String[] advancedStep = {null};
        new WebDriverWait(driver, timeout)
                .pollingEvery(Duration.ofMillis(100))
                .ignoring(StaleElementReferenceException.class)
                .ignoring(ElementClickInterceptedException.class)
                .withMessage("ERP feature tour did not close through its native controls")
                .until(
                        d -> {
                            for (WebElement tour : d.findElements(TOUR)) {
                                if (!tour.isDisplayed()) continue;
                                for (WebElement close : tour.findElements(CLOSE)) {
                                    if (close.isDisplayed() && close.isEnabled()) {
                                        close.click();
                                        return false;
                                    }
                                }
                                // ERP hides Close until the last step. Advance once per step,
                                // allowing the transition to finish before another native click.
                                String step = tour.getText();
                                if (!Objects.equals(step, advancedStep[0])) {
                                    for (WebElement next : tour.findElements(NEXT)) {
                                        if (next.isDisplayed() && next.isEnabled()) {
                                            next.click();
                                            advancedStep[0] = step;
                                            break;
                                        }
                                    }
                                }
                                return false;
                            }
                            return true;
                        });
    }
}

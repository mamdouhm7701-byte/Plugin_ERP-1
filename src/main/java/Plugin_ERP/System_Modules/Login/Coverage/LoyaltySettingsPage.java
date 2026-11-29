package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.BranchProfiles.BranchProfileGuard;
import Plugin_ERP.Util.VueComponentAccess;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;

/** Reads loyalty conversion settings and exercises changes without saving them. */
public final class LoyaltySettingsPage {
    private final WebDriver driver;
    private final ScreenPage screen;
    private final BranchProfileGuard guard = BranchProfileGuard.capture();

    public LoyaltySettingsPage(WebDriver driver) {
        this.driver = driver;
        screen = new ScreenPage(driver);
    }

    public void open() {
        guard.verify(driver);
        screen.open("loyalty-points", "إعدادات نقاط ولاء");
    }

    public Map<?, ?> saved() {
        guard.verify(driver);
        Object result =
                VueComponentAccess.executeAsync(
                        driver,
                        """
                        const done=arguments[arguments.length-1];
                        erpVue.root().$store.dispatch('app/get',{url:'LoyaltyPoints/@current'})
                            .then(value=>done({ok:true,value}),()=>done({ok:false}));
                        """);
        if (!(result instanceof Map<?, ?> response) || !Boolean.TRUE.equals(response.get("ok")))
            throw new AssertionError("Saved loyalty settings are unavailable");
        // The current screen explicitly supports an unconfigured, null response.
        if (response.get("value") == null) return Map.of();
        if (response.get("value") instanceof Map<?, ?> value) return value;
        throw new AssertionError("Saved loyalty settings have an unexpected shape");
    }

    private WebElement field(String key) {
        String name =
                switch (key) {
                    case "collectAmount" -> "Net";
                    case "replaceAmount" -> "amount";
                    case "collectPoints", "replacePoints" -> "additionalNumber";
                    default ->
                            throw new IllegalArgumentException("Unknown loyalty setting: " + key);
                };
        var inputs =
                driver.findElements(By.cssSelector("input[name='" + name + "']")).stream()
                        .filter(WebElement::isDisplayed)
                        .toList();
        int expected = name.equals("additionalNumber") ? 2 : 1;
        if (inputs.size() != expected)
            throw new AssertionError("Unexpected loyalty input count for " + key);
        return inputs.get(key.equals("replacePoints") ? 1 : 0);
    }

    public void awaitValue(String key, Object value) {
        new WebDriverWait(driver, Duration.ofSeconds(20))
                .withMessage("Loyalty setting differs from its saved value: " + key)
                .until(
                        d -> {
                            guard.verify(d);
                            String actual = field(key).getDomProperty("value");
                            if (value == null) return Objects.equals(actual, "");
                            if (actual == null || actual.isBlank()) return false;
                            try {
                                return new java.math.BigDecimal(actual)
                                                .compareTo(
                                                        new java.math.BigDecimal(value.toString()))
                                        == 0;
                            } catch (NumberFormatException invalid) {
                                throw new AssertionError(
                                        "Loyalty field is not numeric: " + key, invalid);
                            }
                        });
    }

    public void changeWithoutSaving(String key, String value) {
        guard.verify(driver);
        var input = field(key);
        input.clear();
        input.sendKeys(value);
    }

    public void reloadWithoutSaving() {
        driver.navigate().refresh();
        open();
    }
}

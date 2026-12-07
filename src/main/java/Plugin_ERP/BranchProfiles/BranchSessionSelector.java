/* شرح الملف: اختيار الفرع المطلوب داخل البرنامج بعد الدخول.
 */
package Plugin_ERP.BranchProfiles;

import Plugin_ERP.Util.VueComponentAccess;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;

public final class BranchSessionSelector {
    private BranchSessionSelector() {}

    public static void select(WebDriver driver, BranchProfile target) {
        var initial = BranchProfileReader.capture(driver, Duration.ofSeconds(30));
        if (!initial.origin().equals(target.expected().origin()))
            throw new IllegalStateException("Selected branch belongs to another origin");
        if (initial.branchId().equals(target.expected().branchId())) {
            target.verify(initial);
            return;
        }
        Object response =
                VueComponentAccess.executeAsync(
                        driver,
                        """
                        const done=arguments[arguments.length-1];
                        erpVue.root().$store.dispatch('app/get',{url:'Branches',id:arguments[0]})
                          .then(value=>done({id:value?.id,name:value?.arabicName}),
                                error=>done({error:'Cannot resolve selected branch'}));
                        """,
                        target.expected().branchId());
        if (!(response instanceof Map<?, ?> branch)
                || !target.expected().branchId().equals(String.valueOf(branch.get("id")))
                || !(branch.get("name") instanceof String name)
                || name.isBlank())
            throw new IllegalStateException("Could not resolve selected branch identity");
        selectMenu(driver, name, Duration.ofSeconds(30));
        var ready = new WebDriverWait(driver, Duration.ofSeconds(30));
        ready.until(
                d ->
                        target.expected()
                                .branchId()
                                .equals(
                                        BranchProfileReader.capture(d, Duration.ofSeconds(5))
                                                .branchId()));
        driver.navigate().refresh();
        target.verify(BranchProfileReader.capture(driver, Duration.ofSeconds(30)));
    }

    static void selectMenu(WebDriver driver, String name, Duration timeout) {
        var ready = new WebDriverWait(driver, timeout);
        ready.ignoring(StaleElementReferenceException.class)
                .ignoring(ElementClickInterceptedException.class);
        String text = xpathLiteral(name);
        By group =
                By.xpath(
                        "//li[.//a[@role='menuitem'][normalize-space()="
                                + text
                                + "]]/a[@role='button'][@aria-haspopup='true']");
        By option =
                By.xpath(
                        "//li[./a[@role='button'][@aria-haspopup='true']]//a[@role='menuitem'][normalize-space()="
                                + text
                                + "]");
        ready.withMessage("Selected branch option did not become visible in its native menu")
                .until(
                        d -> {
                            var options =
                                    d.findElements(option).stream()
                                            .filter(WebElement::isDisplayed)
                                            .toList();
                            if (options.isEmpty()) {
                                var toggles =
                                        d.findElements(group).stream()
                                                .filter(WebElement::isDisplayed)
                                                .toList();
                                if (toggles.size() > 1)
                                    throw new IllegalStateException(
                                            "Selected branch menu is ambiguous");
                                // Reacquire the menu after dashboard hydration. Do not toggle an
                                // already expanded menu closed while its options are loading.
                                if (toggles.size() == 1
                                        && !"true"
                                                .equals(
                                                        toggles.getFirst()
                                                                .getAttribute("aria-expanded")))
                                    toggles.getFirst().click();
                                return false;
                            }
                            if (options.size() != 1)
                                throw new IllegalStateException(
                                        "Selected branch name is ambiguous");
                            // A long native branch menu can extend below the fixed header viewport.
                            // Activate the exact resolved link using its normal keyboard behavior.
                            options.getFirst().sendKeys(Keys.ENTER);
                            return true;
                        });
    }

    private static String xpathLiteral(String value) {
        if (!value.contains("'")) return "'" + value + "'";
        if (!value.contains("\"")) return "\"" + value + "\"";
        return "concat('" + value.replace("'", "',\"'\",'") + "')";
    }
}

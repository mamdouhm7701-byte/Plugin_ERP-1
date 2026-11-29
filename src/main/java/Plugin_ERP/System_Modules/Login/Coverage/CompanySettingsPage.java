/* شرح الملف: يفتح إعدادات الشركة ويقرأ حقولها المحفوظة ويتيح تغييرًا غير محفوظ للتحقق من استعادة البيانات. */
package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.BranchProfiles.BranchProfileGuard;
import Plugin_ERP.Util.VueComponentAccess;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;

public final class CompanySettingsPage {
    private final WebDriver driver;
    private final ScreenPage screen;
    private final BranchProfileGuard guard;

    public CompanySettingsPage(WebDriver driver) {
        this.driver = driver;
        screen = new ScreenPage(driver);
        guard = BranchProfileGuard.capture();
    }

    public void open() {
        guard.verify(driver);
        screen.open("company", "اعدادات الشركة");
    }

    public Map<?, ?> saved() {
        guard.verify(driver);
        Object result =
                VueComponentAccess.executeAsync(
                        driver,
                        """
                        const done=arguments[arguments.length-1];
                        erpVue.root().$store.dispatch('app/get',{url:'Companies/@current'})
                            .then(value=>done({ok:true,value}),()=>done({ok:false}));
                        """);
        if (!(result instanceof Map<?, ?> response)
                || !Boolean.TRUE.equals(response.get("ok"))
                || !(response.get("value") instanceof Map<?, ?> record))
            throw new AssertionError("Company settings could not be read");
        return record;
    }

    public void awaitDisplayedField(String field, Object savedValue) {
        String expected = Objects.toString(savedValue, "");
        new WebDriverWait(driver, Duration.ofSeconds(20))
                .withMessage("Company field does not match its saved value: " + field)
                .until(
                        d -> {
                            guard.verify(d);
                            return d.findElements(By.id(field)).stream()
                                    .filter(element -> element.isDisplayed())
                                    .anyMatch(
                                            element ->
                                                    expected.equals(
                                                            element.getDomProperty("value")));
                        });
    }

    public void editEnglishNameWithoutSaving(String value) {
        screen.type(By.id("englishName"), value);
    }

    public void reloadWithoutSaving() {
        driver.navigate().refresh();
        guard.verify(driver);
    }
}

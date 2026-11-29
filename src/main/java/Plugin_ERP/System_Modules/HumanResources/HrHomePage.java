package Plugin_ERP.System_Modules.HumanResources;

import Plugin_ERP.Util.DisplayedTableRow;
import Plugin_ERP.Util.VueComponentAccess;

import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.Locale;
import java.util.Set;

/** Uses the observed HR sidebar links without creating or editing employee records. */
public final class HrHomePage {
    private final WebDriver driver;

    public HrHomePage(WebDriver driver) {
        this.driver = driver;
    }

    public void open() {
        new HrWorkspace(driver).open("");
        await("/");
    }

    public void employeesThroughMenu() {
        HrWorkspace.requireOrigin(driver);
        var employeeLinks = driver.findElements(By.cssSelector("a[href='#/employees/']"));
        if (employeeLinks.stream().noneMatch(e -> e.isDisplayed())) {
            click(
                    By.xpath(
                            "//li[contains(concat(' ',normalize-space(@class),' '),' has-sub ')]"
                                    + "[ul//a[@href='#/employees/']]/a"));
        }
        click(By.cssSelector("a[href='#/employees/']"));
        await("/employees");
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(
                        d -> {
                            var headings =
                                    d.findElements(By.cssSelector("thead th")).stream()
                                            .filter(e -> e.isDisplayed())
                                            .map(
                                                    e ->
                                                            DisplayedTableRow.title(
                                                                    e.getText()
                                                                            .toUpperCase(
                                                                                    Locale.ROOT)))
                                            .collect(java.util.stream.Collectors.toSet());
                            return headings.containsAll(
                                    Set.of("الكود", "الاسم", "الإدارة", "القسم", "الوظيفة"));
                        });
    }

    public void homeThroughMenu() {
        click(By.xpath("//a[@href='#/'][normalize-space(.)='الصفحة الرئيسية']"));
        await("/");
    }

    private void click(By locator) {
        HrWorkspace.requireOrigin(driver);
        new WebDriverWait(driver, Duration.ofSeconds(20))
                .ignoring(StaleElementReferenceException.class)
                .until(
                        d -> {
                            var links =
                                    d.findElements(locator).stream()
                                            .filter(e -> e.isDisplayed())
                                            .toList();
                            if (links.size() != 1) return false;
                            links.getFirst().click();
                            return true;
                        });
    }

    private void await(String path) {
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .withMessage(
                        "HR navigation did not preserve its authenticated destination: " + path)
                .until(
                        d -> {
                            HrWorkspace.requireOrigin(d);
                            return Boolean.TRUE.equals(
                                    VueComponentAccess.execute(
                                            d,
                                            """
                                            const root=erpVue.root(),r=root?.$router?.currentRoute,v=r?.matched?.at(-1)?.instances?.default;
                                            return !!root?.$store?.state?.auth?.token&&(r?.path.replace(/\\/+$/g,'')||'/')===arguments[0]
                                              &&!!v?._isMounted&&!!v?.$el?.isConnected;
                                            """,
                                            path));
                        });
    }
}

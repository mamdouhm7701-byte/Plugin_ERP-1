/* شرح الملف: يفتح إحصائيات المستخدمين والمناديب ويقرأ بطاقات العدد والقيمة والمتوسط من الشاشة بعد اكتمال الاستجابة. */
package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.BranchProfiles.BranchProfileGuard;
import Plugin_ERP.Util.DecimalAmountComparison;
import Plugin_ERP.Util.VueComponentAccess;
import java.time.Duration;
import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Source: users dashboard cards bind TotalSales invoiceQuantity, invoiceValue and invoiceAverage.
 */
public final class UsersAndAgentsDashboardPage {
    private final WebDriver driver;
    private final ScreenPage screen;
    private final BranchProfileGuard guard = BranchProfileGuard.capture();

    public UsersAndAgentsDashboardPage(WebDriver driver) {
        this.driver = driver;
        screen = new ScreenPage(driver);
    }

    public void open() {
        guard.verify(driver);
        screen.open("usersAndAgents-dashboard", "إحصائيات المستخدمين");
        awaitLookups();
    }

    public void selectType(String typeId) {
        guard.verify(driver);
        screen.choose(translated("searchOption"), optionName("dashboardTypes", typeId));
        awaitLookups();
    }

    public void selectRange(String rangeId) {
        guard.verify(driver);
        screen.choose(translated("dateFilter"), optionName("optionsType", rangeId));
        awaitLookups();
    }

    public String card(String titleKey) {
        guard.verify(driver);
        return screen.visibleElement(cardLocator(titleKey)).getText().trim();
    }

    public void awaitCard(String titleKey, String expected) {
        By locator = cardLocator(titleKey);
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .ignoring(StaleElementReferenceException.class)
                .withMessage("Users dashboard card differs from independent amount: " + titleKey)
                .until(
                        d -> {
                            guard.verify(d);
                            var cards =
                                    d.findElements(locator).stream()
                                            .filter(e -> e.isDisplayed())
                                            .toList();
                            if (cards.size() != 1 || cards.getFirst().getText().isBlank())
                                return false;
                            try {
                                return DecimalAmountComparison.matches(
                                        cards.getFirst().getText().trim(), expected);
                            } catch (NumberFormatException invalid) {
                                Plugin_ERP.Bots.LogUtils.debug(
                                        "Waiting for numeric users dashboard card: " + titleKey);
                                return false;
                            }
                        });
    }

    public boolean cardVisible(String titleKey) {
        return screen.visible(cardLocator(titleKey));
    }

    private void awaitLookups() {
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .withMessage("Users dashboard response has not populated TotalSales")
                .until(
                        d ->
                                Boolean.TRUE.equals(
                                        VueComponentAccess.execute(
                                                d,
                                                """
                                                const vm=erpVue.root().$router.currentRoute.matched.at(-1)?.instances?.default;
                                                return !!vm?.lookups?.TotalSales
                                                  && Object.hasOwn(vm.lookups.TotalSales,'invoiceQuantity')
                                                  && Object.hasOwn(vm.lookups.TotalSales,'invoiceValue');
                                                """)));
        screen.settled();
    }

    private By cardLocator(String titleKey) {
        return By.xpath(
                "//section[@id='mainTable']//h2[following-sibling::span[normalize-space(.)="
                        + ScreenPage.literal(translated(titleKey))
                        + "]]");
    }

    private String optionName(String collection, String id) {
        Object name =
                VueComponentAccess.execute(
                        driver,
                        """
                        const vm=erpVue.root().$router.currentRoute.matched.at(-1)?.instances?.default;
                        const rows=vm?.[arguments[0]]||[];
                        const match=rows.filter(row=>
                          String(row.id)===String(arguments[1])
                          || String(row.englishName||'')===String(arguments[1])
                          || String(row.arabicName||'')===String(arguments[1]));
                        if(match.length!==1)return null;
                        return match[0].arabicName||match[0].englishName||null;
                        """,
                        collection,
                        id);
        if (!(name instanceof String label) || label.isBlank())
            throw new IllegalStateException("Missing dashboard option: " + collection + "/" + id);
        return label;
    }

    private String translated(String key) {
        Object value =
                VueComponentAccess.execute(driver, "return erpVue.root().$t(arguments[0]);", key);
        if (!(value instanceof String label) || label.isBlank())
            throw new IllegalStateException("Missing dashboard label: " + key);
        return label;
    }
}

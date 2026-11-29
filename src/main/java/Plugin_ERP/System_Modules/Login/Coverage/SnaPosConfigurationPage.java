package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.BranchProfiles.BranchProfileGuard;
import Plugin_ERP.Util.VueComponentAccess;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Observes configured local mappings; does not sync or save integration settings. */
public final class SnaPosConfigurationPage {
    private final WebDriver driver;
    private final ScreenPage screen;
    private final BranchProfileGuard guard = BranchProfileGuard.capture();

    public SnaPosConfigurationPage(WebDriver driver) {
        this.driver = driver;
        screen = new ScreenPage(driver);
    }

    public String label(String key) {
        return String.valueOf(
                VueComponentAccess.execute(driver, "return erpVue.root().$t(arguments[0]);", key));
    }

    public void open() {
        guard.verify(driver);
        screen.open("snaPos-payment-methods", label("snaPosPaymentMethods"));
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(
                        d ->
                                Boolean.TRUE.equals(
                                        VueComponentAccess.execute(
                                                d,
                                                """
                                                const entries=performance.getEntriesByType('resource').map(e=>new URL(e.name,location.origin).pathname.toLowerCase());
                                                const r=erpVue.root().$router.currentRoute,vm=r.matched.at(-1)?.instances?.default;
                                                return entries.some(p=>p.endsWith('/api/integrations/snapos'))&&
                                                  entries.some(p=>p.endsWith('/aggregates/voucherviewmodel'))&&
                                                  (!vm.selectedIntegrationId||entries.some(p=>p.endsWith('/api/integrations/snapos/'+vm.selectedIntegrationId+'/payment-methods')));
                                                """)));
        screen.settled();
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> snapshot() {
        guard.verify(driver);
        return (Map<String, Object>)
                VueComponentAccess.execute(
                        driver,
                        """
                        const r=erpVue.root().$router.currentRoute,vm=r.matched.at(-1)?.instances?.default;
                        if(r.path!=='/snaPos-payment-methods')throw Error('Unexpected SnaPos route');
                        return {selectedId:vm.selectedIntegrationId,
                          integrations:vm.integrations.map(i=>({id:i.id,name:i.name})),
                          mappings:vm.mappings.map(m=>({name:m.displayName,type:m.paymentMethodType,active:m.isActive,
                            account:(vm.accounts.find(a=>a.id===m.accountId)||{})[vm.isRight?'arabicName':'englishName']??null}))};
                        """);
    }

    public boolean enabled(String key) {
        return screen.visibleElement(screen.button(label(key))).isEnabled();
    }

    public List<String> headers() {
        return driver.findElements(By.cssSelector("thead th")).stream()
                .filter(WebElement::isDisplayed)
                .map(WebElement::getText)
                .toList();
    }

    public List<WebElement> rows() {
        return driver.findElements(By.cssSelector("tbody tr")).stream()
                .filter(WebElement::isDisplayed)
                .toList();
    }

    public String emptyText() {
        return label("noData");
    }
}

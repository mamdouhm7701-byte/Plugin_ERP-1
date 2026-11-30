package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.BranchProfiles.BranchProfileGuard;
import Plugin_ERP.Util.AppDatePicker;
import Plugin_ERP.Util.VueComponentAccess;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.Map;
import java.util.Set;

/** Calculates the native read-only aggregate; exposes no posting operation. */
public final class BulkInvoicePreviewPage {
    private final WebDriver driver;
    private final ScreenPage screen;
    private final BranchProfileGuard guard = BranchProfileGuard.capture();

    public BulkInvoicePreviewPage(WebDriver driver) {
        this.driver = driver;
        screen = new ScreenPage(driver);
    }

    private String label(String key) {
        return String.valueOf(
                VueComponentAccess.execute(driver, "return erpVue.root().$t(arguments[0]);", key));
    }

    public void open() {
        guard.verify(driver);
        screen.open("bulk-invoices", label("bulkInvoices"));
    }

    public void range(String date, String fromCode, String toCode) {
        guard.verify(driver);
        new AppDatePicker(driver).selectRange(date, date);
        screen.field("fromCode", fromCode);
        screen.field("toCode", toCode);
    }

    private long responses() {
        return ((Number)
                        VueComponentAccess.execute(
                                driver,
                                """
                                return performance.getEntriesByType('resource').filter(e=>{
                                  const u=new URL(e.name,location.origin);
                                  return u.pathname.toLowerCase().endsWith('/bulktransactions')&&u.search;
                                }).length;
                                """))
                .longValue();
    }

    public void calculate() {
        guard.verify(driver);
        long before = responses();
        screen.click(label("bulk"));
        new WebDriverWait(driver, Duration.ofSeconds(30)).until(d -> responses() > before);
        screen.settled();
    }

    public String amount(String key) {
        if (!Set.of("transactionsCount", "totalSales", "totalDiscount", "totalTax").contains(key))
            throw new IllegalArgumentException("Unknown bulk summary field");
        var field =
                By.xpath(
                        "//*[self::label or self::legend][normalize-space(.)="
                                + ScreenPage.literal(label(key))
                                + "]/following::input[1]");
        var input = screen.visibleElement(field);
        if (input.getDomAttribute("readonly") == null)
            throw new IllegalStateException("Bulk summary must be read-only");
        return input.getDomProperty("value");
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> snapshot() {
        guard.verify(driver);
        return (Map<String, Object>)
                VueComponentAccess.execute(
                        driver,
                        """
                        const r=erpVue.root().$router.currentRoute,vm=r.matched.at(-1)?.instances?.default;
                        if(r.path!=='/bulk-invoices')throw Error('Unexpected bulk route');
                        return {filter:{...vm.filter},payments:vm.selectedItem.paymentsTotals};
                        """);
    }

    public String visiblePayments() {
        // The table remains visible when its empty tbody has no rendered height.
        return screen.visibleElement(By.cssSelector("table")).getText();
    }

    public void acknowledgeNoInvoices() {
        guard.verify(driver);
        var message = screen.visibleElement(By.cssSelector(".swal2-popup"));
        if (!message.getText().contains(label("thereIsNoInvoicesToCalc")))
            throw new IllegalStateException("Unexpected bulk preview warning");
        screen.confirm(true);
    }
}

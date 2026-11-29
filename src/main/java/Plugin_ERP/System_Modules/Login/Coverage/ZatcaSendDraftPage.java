package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.BranchProfiles.BranchProfileGuard;
import Plugin_ERP.Util.AppDatePicker;
import Plugin_ERP.Util.VueComponentAccess;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.util.Map;
import java.util.Set;

/** Exercises only the unsent draft; exposes no submit operation. */
public final class ZatcaSendDraftPage {
    private final BranchProfileGuard guard = BranchProfileGuard.capture();
    private final WebDriver driver;
    private final ScreenPage screen;
    private final org.openqa.selenium.support.ui.WebDriverWait ready;

    public ZatcaSendDraftPage(WebDriver driver) {
        this.driver = driver;
        screen = new ScreenPage(driver);
        ready =
                new org.openqa.selenium.support.ui.WebDriverWait(
                        driver, java.time.Duration.ofSeconds(30));
    }

    private String label(String key) {
        return String.valueOf(
                VueComponentAccess.execute(driver, "return erpVue.root().$t(arguments[0]);", key));
    }

    public void open() {
        guard.verify(driver);
        screen.open("sendInvoiceToZatca", label("sendInvoiceToZatca"));
        draft();
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> draft() {
        guard.verify(driver);
        return (Map<String, Object>)
                ready.until(
                        d ->
                                VueComponentAccess.execute(
                                        d,
                                        """
                                        const route=erpVue.root()?.$router?.currentRoute,vm=route?.matched?.at(-1)?.instances?.default;
                                        if(route?.path!=='/sendInvoiceToZatca'||!vm?._isMounted||!vm?.selectedItem?.fromDate||!vm.selectedItem.toDate)return null;
                                        return Object.fromEntries(['fromDate','toDate','fromCode','toCode','includeSales','includeReturnSales']
                                          .map(k=>[k,vm.selectedItem[k]]));
                                        """));
    }

    public void kind(String field, boolean selected) {
        if (!Set.of("includeSales", "includeReturnSales").contains(field))
            throw new IllegalArgumentException("Unknown ZATCA draft document kind");
        screen.check(label(field.equals("includeSales") ? "includeSales" : "DebitNote"), selected);
        ready.until(d -> Boolean.valueOf(selected).equals(draft().get(field)));
    }

    private By codeField(String key) {
        return By.xpath(
                "//*[self::label or self::legend][normalize-space(.)="
                        + ScreenPage.literal(label(key))
                        + "]/following::input[not(@type='hidden')][1]");
    }

    public void codeRange(String from, String to) {
        screen.type(codeField("fromCode"), from);
        screen.type(codeField("toCode"), to);
        ready.until(
                d ->
                        from.equals(screen.value(codeField("fromCode")))
                                && to.equals(screen.value(codeField("toCode"))));
    }

    public void period(String from, String to) {
        new AppDatePicker(driver).selectRange(from, to);
    }

    public String modelDate(String field) {
        if (!Set.of("fromDate", "toDate").contains(field))
            throw new IllegalArgumentException("Unknown ZATCA draft date");
        return ReportDateControls.calendarDate(field, draft().get(field).toString());
    }

    public String displayedDate(String field) {
        return new AppDatePicker(driver)
                .boundary(field.equals("fromDate") ? "من تاريخ" : "الي تاريخ");
    }

    public long sendRequests() {
        guard.verify(driver);
        return ((Number)
                        VueComponentAccess.execute(
                                driver,
                                """
                                return performance.getEntriesByType('resource')
                                  .filter(e=>new URL(e.name,location.origin).pathname.toLowerCase().endsWith('/zatcas/send')).length;
                                """))
                .longValue();
    }
}

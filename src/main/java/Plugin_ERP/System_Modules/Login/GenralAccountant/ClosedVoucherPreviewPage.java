package Plugin_ERP.System_Modules.Login.GenralAccountant;

import Plugin_ERP.BranchProfiles.BranchProfileGuard;
import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.Util.VueComponentAccess;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Reads the closing draft without saving a year-end voucher. */
public final class ClosedVoucherPreviewPage {
    private final WebDriver driver;
    private final ScreenPage screen;
    private final BranchProfileGuard guard = BranchProfileGuard.capture();
    private final VouchersPage voucher;
    private static final By LINES =
            By.xpath(
                    "//form//table[.//th[normalize-space()='مدين']]//tbody/tr[normalize-space(td[1])!='']");

    public ClosedVoucherPreviewPage(WebDriver driver) {
        this.driver = driver;
        screen = new ScreenPage(driver);
        voucher = new VouchersPage(driver);
    }

    public void open(String expectedAccountCode) {
        guard.verify(driver);
        screen.open("vouchers/closedVoucher", "قيد اغلاق السنة المالية");
        voucher.waitForFormReady();
        lineIndex(expectedAccountCode);
    }

    public int lineIndex(String code) {
        return new org.openqa.selenium.support.ui.WebDriverWait(
                        driver, java.time.Duration.ofSeconds(30))
                .withMessage("Owned income account was not loaded in closing preview: " + code)
                .until(
                        d -> {
                            guard.verify(d);
                            var rows = d.findElements(LINES);
                            Integer found = null;
                            for (int index = 0; index < rows.size(); index++) {
                                var cells = rows.get(index).findElements(By.tagName("td"));
                                if (rows.get(index).isDisplayed()
                                        && !cells.isEmpty()
                                        && cells.getFirst().getText().trim().equals(code)) {
                                    if (found != null)
                                        throw new IllegalStateException(
                                                "Duplicate closing account code");
                                    found = index + 1;
                                }
                            }
                            return found;
                        });
    }

    public boolean containsAccount(String code) {
        return driver.findElements(LINES).stream()
                .filter(e -> e.isDisplayed())
                .anyMatch(
                        e ->
                                e.findElements(By.tagName("td"))
                                        .getFirst()
                                        .getText()
                                        .trim()
                                        .equals(code));
    }

    public VouchersPage voucher() {
        return voucher;
    }

    public int fiscalYear() {
        guard.verify(driver);
        return Integer.parseInt(
                String.valueOf(
                        VueComponentAccess.execute(
                                driver,
                                "return"
                                        + " erpVue.root().$router.currentRoute.matched.at(-1).instances.default.currentYear.year;")));
    }

    public Object incomeBalance(Object accountId) {
        guard.verify(driver);
        Object raw =
                VueComponentAccess.executeAsync(
                        driver,
                        """
                        const [id,done]=arguments;
                        erpVue.root().$store.dispatch('app/get',{url:'Accounts/final-account-type/1'})
                          .then(rows=>done({matches:Array.isArray(rows)?rows.filter(r=>String(r.id)===String(id)).map(r=>r.balance):null}),
                            e=>done({error:true}));
                        """,
                        accountId);
        if (!(raw instanceof java.util.Map<?, ?> result)
                || !(result.get("matches") instanceof List<?> matches)
                || matches.size() != 1
                || matches.getFirst() == null)
            throw new IllegalStateException("Cannot verify owned income account balance");
        return matches.getFirst();
    }
}

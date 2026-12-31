package GenralAccountantTest;

import Plugin_ERP.System_Modules.Login.GenralAccountant.*;
import TestSupport.ClosedPeriod;
import org.testng.annotations.*;

public final class VoucherClosedPeriodTest extends VouchersCaseSupport {
    private final ClosedPeriod period =
            new ClosedPeriod("viewAccounts", "viewVouchers", "addVouchers");

    @Test(
            description = "ERP-8653-04 | Azure 8653",
            dataProvider = "closedPeriod",
            dataProviderClass = ClosedPeriod.class)
    public void saveRespectsClosedPeriod(ClosedPeriod.Case scenario) throws Exception {
        period.run(
                driver,
                scenario,
                () -> {},
                actor -> {
                    var debit = accountCode("period-debit");
                    var credit = accountCode("period-credit");
                    var marker = caseData().reserveName("Vouchers", "closed-period");
                    var list = new VoucherListValuesPage(actor);
                    list.openList();
                    list.click("جديد");
                    var page = new VouchersPage(actor);
                    page.waitForFormReady();
                    page.selectAccountByCode(debit);
                    page.selectAccountByCode(credit);
                    page.setDebit(1, "100");
                    page.setCredit(2, "100");
                    page.setNotes(marker);
                    page.assertTotals("100", "100");
                    period.basicSave(actor, caseData(), "Vouchers", marker, page::ClickSaveButton);
                });
    }

    @Override
    @AfterClass(alwaysRun = true)
    public void cleanBasicDataFixtures() {
        super.cleanBasicDataFixtures();
        period.close();
    }
}

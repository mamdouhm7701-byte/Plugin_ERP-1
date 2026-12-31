/* شرح الملف: البلاغ 8503 — كشف حساب العميل من تطبيق العملاء مقابل فاتورة وسند قبض مملوكين (CAL-13).
 */
package FinancialMovementsTest;

import DealerModelTest.CustomerAppApi;
import Plugin_ERP.Enums.Pages;
import Plugin_ERP.System_Modules.Login.DealerModel.CustomerAppLinkTab;
import Plugin_ERP.System_Modules.Login.DealerModel.Customers;
import Plugin_ERP.System_Modules.Login.FinancialMovements.*;
import io.qameta.allure.*;
import java.time.LocalDate;
import java.util.UUID;
import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.Test;

@Epic("Web Cloud")
@Feature("ربط العميل بتطبيق العملاء")
@Owner("MAMDOUH")
public class CustomerAppStatementTest extends FinancialScenarioTest {
    private static final String NEW_PASSWORD = "Qa@Customer2026";

    @Override
    protected FinancialMovementKind kind() {
        return FinancialMovementKind.RECEIPT;
    }

    @Override
    protected FinancialMovementPage movementPage() {
        return new CustomerReceiptPage(driver);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @Story("CAL-13 كشف الحساب من التطبيق يطابق حركات العميل")
    public void CAL_13_statementShowsOwnInvoiceAndReceipt() {
        // فاتورة آجلة بـ 200 تضاف لها ضريبة الفرع 15%، وسند قبض بـ 100 موزع عليها.
        create(false, true, false, false, "100");

        driver.get(driver.getCurrentUrl().replaceAll("#.*$", "") + "#/");
        driver.navigate().refresh();
        Customers customers = new Customers(driver);
        customers.NavigationHelper(Pages.CUSTOMERS);
        customers.openDealerForEditByName(party.name());
        CustomerAppLinkTab tab = new CustomerAppLinkTab(driver);
        tab.open();
        String userName = "qa." + UUID.randomUUID().toString().substring(0, 10);
        tab.allowLogin(true);
        tab.userName(userName);
        tab.save();
        tab.dismissPopups();
        String temporary = tab.generatePassword();

        CustomerAppApi app = CustomerAppApi.usedBy(driver);
        CustomerAppApi.Reply first = app.login(tab.companyCode(), userName, temporary);
        Assert.assertEquals(first.status(), 200, first.body());
        CustomerAppApi.Reply changed =
                app.changePassword(first.json().getString("token"), temporary, NEW_PASSWORD);
        Assert.assertEquals(changed.status(), 200, changed.body());
        CustomerAppApi.Reply login = app.login(tab.companyCode(), userName, NEW_PASSWORD);
        Assert.assertEquals(login.status(), 200, login.body());

        LocalDate today = LocalDate.now();
        CustomerAppApi.Reply reply =
                app.accountStatement(
                        login.json().getString("token"),
                        today.minusDays(1).toString(),
                        today.plusDays(1).toString(),
                        login.json().getInt("fiscalYear"));
        Assert.assertEquals(reply.status(), 200, reply.body());
        JSONObject statement = reply.json();
        Assert.assertEquals(
                statement.getJSONObject("customer").getString("arabicName"),
                party.name(),
                reply.body());
        Assert.assertEquals(statement.getDouble("totalInvoices"), 230d, reply.body());
        Assert.assertEquals(statement.getDouble("totalPayments"), 100d, reply.body());
        Assert.assertEquals(statement.getDouble("balance"), 130d, reply.body());
    }
}

package Invoice;

import Plugin_ERP.Drivers.Chrome;
import Plugin_ERP.System_Modules.Login.Invoice.SalesModulePage;
import Plugin_ERP.System_Modules.Login.Login.LoginPage;
import Plugin_ERP.Util.LoginUsernames;
import Plugin_ERP.Util.PropertyReader;
import TestSupport.BasicDataFixtures;
import TestSupport.FixtureSession;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;

/** Separate bounded operator session; fixtures and their durable journals keep the admin owner. */
final class SalesCreateUserSession implements AutoCloseable {
    private final SalesScenarioTest owner;
    private final SalesModulePage originalPage;
    private final String originalWindow;
    private WebDriver operator;

    SalesCreateUserSession(
            SalesScenarioTest owner,
            BasicDataFixtures users,
            boolean admin,
            Set<String> extraPermissions) {
        this.owner = owner;
        originalPage = owner.page;
        originalWindow = owner.mainWindow;
        if (admin) return;
        // Login caches branch membership: provision through the original fixture owner first.
        owner.data.store(1);
        owner.data.store(2);
        users.beginScenario();
        var permissions =
                new ArrayList<>(
                        List.of(
                                "viewTransactions",
                                "viewSalesTransactions",
                                "addSalesTransactions",
                                "editPriceInSalesTransactions",
                                "allowCreditSales",
                                "saveInvoiceWithRemainder",
                                "viewItems",
                                "viewStores",
                                "viewCustomers",
                                "viewAgents",
                                "viewUnits",
                                "viewPriceLists",
                                "viewPaymentMethods"));
        permissions.addAll(extraPermissions);
        String username = "qa_sales_" + UUID.randomUUID().toString().replace("-", "");
        String password = UUID.randomUUID() + "Aa1!";
        var branch = new FixtureSession(owner.caseDriver());
        var user =
                users.fixture(
                        "sheet-operator",
                        "users",
                        BasicDataFixtures.fields(
                                "userName",
                                username,
                                "passwordHash",
                                password,
                                "isAdmin",
                                false,
                                "isActive",
                                true,
                                "maxAllowedDiscount",
                                100,
                                "permissions",
                                permissions.stream()
                                        .map(id -> BasicDataFixtures.fields("permissionId", id))
                                        .toList(),
                                "branches",
                                List.of(BasicDataFixtures.fields("branchId", branch.branchId)),
                                "defaultOtherPaymentMethods",
                                List.of(),
                                "imageUrl",
                                "",
                                "phone",
                                "",
                                "email",
                                "",
                                "base64Image",
                                "",
                                "imageExtension",
                                ""));
        var stored = users.read(user);
        Assert.assertEquals(stored.get("isAdmin"), false);
        var savedPermissions =
                ((List<?>) stored.get("permissions"))
                        .stream()
                                .map(value -> ((java.util.Map<?, ?>) value).get("permissionId"))
                                .collect(java.util.stream.Collectors.toSet());
        Assert.assertEquals(
                savedPermissions,
                Set.copyOf(permissions),
                "The persisted operator must have exactly the requested bounded permissions");
        operator = Plugin_ERP.Util.BrowserSessionHealth.decorate(new Chrome().createDriver());
        try {
            operator.get(PropertyReader.getApplicationUrl() + "/#/login");
            var login = new LoginPage(operator);
            login.Login(
                    LoginUsernames.withinSameCompany(PropertyReader.getValidUsername(), username),
                    password);
            login.assertAuthenticatedBranch(branch.branchId, user.id());
            owner.page = new SalesModulePage(operator);
            owner.mainWindow = operator.getWindowHandle();
        } catch (RuntimeException | AssertionError failure) {
            try {
                operator.quit();
            } catch (RuntimeException cleanup) {
                failure.addSuppressed(cleanup);
            }
            operator = null;
            throw failure;
        }
    }

    @Override
    public void close() {
        if (operator == null) return;
        try {
            owner.page.slSettled();
            owner.capture();
        } finally {
            try {
                operator.quit();
            } finally {
                operator = null;
                owner.page = originalPage;
                owner.mainWindow = originalWindow;
            }
        }
    }
}

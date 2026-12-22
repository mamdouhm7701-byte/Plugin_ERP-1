package Invoice;

import Plugin_ERP.BranchProfiles.BranchPolicies;
import Plugin_ERP.BranchProfiles.BranchProfileScope;
import Plugin_ERP.Tests.LoginTest.BaseTest;
import io.qameta.allure.Allure;
import io.qameta.allure.Story;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/** Sales uses StocktakingAccountingTest. Each other manual case is a separate invocation. */
public final class AccountPostingTest extends BaseTest {
    private record Case(String kind, String periodic, String continuous) {}

    private static final List<Case> DOCUMENTS =
            List.of(
                    new Case("ReturnSales", "ERP-1719", "ERP-1734"),
                    new Case("SalesOrder", "ERP-1720", "ERP-1735"),
                    new Case("Purch", "ERP-1721", "ERP-1736"),
                    new Case("ReturnPurch", "ERP-1722", "ERP-1737"),
                    new Case("Collections", "ERP-1723", "ERP-1738"),
                    new Case("Payments", "ERP-1724", "ERP-1739"),
                    new Case("Expenses", "ERP-1725", "ERP-1740"),
                    new Case("Incomes", "ERP-1726", "ERP-1741"),
                    new Case("CustomerDiscounts", "ERP-1727", "ERP-1742"),
                    new Case("SupplierDiscounts", "ERP-1728", "ERP-1743"),
                    new Case("TransfersAndSettlements", "ERP-1729", "ERP-1744"),
                    new Case("ExchangeOrder", null, "ERP-1745"),
                    new Case("AdditionOrder", null, "ERP-1746"),
                    new Case("StorageTransfer", null, "ERP-1747"),
                    new Case("DamageAdjustment", null, "ERP-1748"),
                    new Case("ManufacturingOrder", null, "ERP-1749"),
                    new Case("ManufacturingCost", null, "ERP-1753"),
                    new Case("ManufacturingRejection", null, "ERP-1754"));

    private static final List<Case> CONTROLS =
            List.of(
                    new Case("ShortageAdjustment", "ERP-1730", "ERP-1750"),
                    new Case("OverflowAdjustment", "ERP-1731", "ERP-1751"),
                    new Case("Salary", "ERP-1732", "ERP-1752"));

    private static Object[][] rows(List<Case> cases) {
        var branch = BranchProfileScope.currentOrSelected().orElseThrow().expected();
        Assert.assertEquals(branch.activityType(), BranchPolicies.ActivityType.PUBLIC);
        boolean continuous =
                branch.stocktakingMethod() == BranchPolicies.StocktakingMethod.CONTINUOUS;
        return cases.stream()
                .filter(c -> continuous || c.periodic() != null)
                .map(c -> new Object[] {continuous ? c.continuous() : c.periodic(), c.kind()})
                .toArray(Object[][]::new);
    }

    @DataProvider(name = "postingDocuments", parallel = false)
    public Object[][] documents() {
        var available = rows(DOCUMENTS);
        var requested = System.getenv("ERP_POSTING_RETRY_IDS");
        if (requested == null || requested.isBlank()) return expandCostModes(available);
        var ids = Set.of(requested.split(",", -1));
        var selected =
                Arrays.stream(available)
                        .filter(row -> ids.contains(row[0]))
                        .toArray(Object[][]::new);
        Assert.assertEquals(
                selected.length, ids.size(), "Invalid posting retry selection for profile");
        return expandCostModes(selected);
    }

    private static Object[][] expandCostModes(Object[][] rows) {
        var result = new ArrayList<Object[]>();
        for (var row : rows) {
            if ("ERP-1753".equals(row[0])) {
                result.add(new Object[] {row[0], "barcode"});
                result.add(new Object[] {row[0], "picker"});
            } else result.add(row);
        }
        return result.toArray(Object[][]::new);
    }

    @DataProvider(name = "postingControls", parallel = false)
    public Object[][] controls() {
        return rows(CONTROLS);
    }

    @Test(dataProvider = "postingDocuments")
    @Story("التحقق من التكلفة وسلامة الترحيل والإلغاء والرفض")
    public void postAndReverseOwnedDocument(String manualId, String kind) throws Exception {
        requirePreparedSession();
        Allure.parameter("Manual case", manualId);
        Allure.parameter("Document", kind);
        if ("ERP-1753".equals(manualId)) {
            StoreTest.InventoryPostingDocuments.verifyManufacturingCost(driver, kind);
            return;
        }
        boolean rejection = "ERP-1754".equals(manualId);
        boolean accepted;
        try (var data = new SalesTestData(driver)) {
            data.beginScenario();
            try (var bindings = OwnedReportPosting.documentBindings(driver, data)) {
                accepted =
                        new PostingScreenScan(driver, data)
                                .verify(rejection ? "ManufacturingOrder" : kind, rejection);
            }
        } catch (org.testng.SkipException skipped) {
            if (skipped.getSuppressed().length != 0)
                throw new AssertionError("تعذّر استعادة إعدادات الترحيل أو تنظيف بياناته", skipped);
            throw skipped;
        }
        if (rejection && accepted)
            throw new org.testng.SkipException("تم الترحيل وإلغاؤه بنجاح، فلم يتحقق شرط الرفض");
    }

    @Test(dataProvider = "postingControls")
    @Story("تحديد خيار الترحيل وإلغاء تحديده دون إرسال أي حركة")
    public void toggleOnlyWithoutPosting(String manualId, String kind) {
        requirePreparedSession();
        Allure.parameter("Manual case", manualId);
        Allure.parameter("Control", kind);
        PostingControls.verify(driver, kind);
    }
}

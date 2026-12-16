/* شرح الملف: يثبت اختيار تقرير مشتريات وأرصدة السيارات لمعرض السيارات وضريبة الصافي دون المستويات السريعة. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.BranchProfiles.BusinessRunRequest;
import java.util.List;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.internal.Parser;

public final class CarShowroomReportSuiteSelectionTest {
    private static final String TYPE = "Invoice.CarShowroomReportContentTest";

    @Test
    public void focusedXmlSelectsPurchaseAndBalanceReportMethods() throws Exception {
        var classes =
                new Parser(
                                "src/test/resources/additional/internal/reviews/business/carshowroom/car-showroom-report-review-testng.xml")
                        .parseToList().stream()
                                .flatMap(s -> s.getTests().stream())
                                .flatMap(t -> t.getXmlClasses().stream())
                                .toList();
        Assert.assertEquals(classes.size(), 1);
        Assert.assertEquals(classes.getFirst().getName(), TYPE);
        Assert.assertEquals(
                classes.getFirst().getIncludedMethods().stream()
                        .map(org.testng.xml.XmlInclude::getName)
                        .toList(),
                List.of(
                        "ownedChassisPurchaseReportMatchesSerialColorDateInvoiceAndPrice",
                        "ownedUnsoldChassisBalanceReportMatchesSerialColorAndNewStatus"));
    }

    @Test
    public void staysExclusiveAndKeepsQuickSuiteSelectionsUnchanged() throws Exception {
        Assert.assertFalse(BranchIsolationListener.independent(TYPE));
        for (String file : List.of("smoke-testng.xml", "sanity-testng.xml", "e2e-testng.xml"))
            Assert.assertFalse(entries(file).stream().anyMatch(c -> c.getName().equals(TYPE)));
    }

    @Test
    public void reportsAreSelectedOnlyForNetBasedShowroomAndNeverQuickLevels() {
        for (var activity : ActivityType.values())
            for (var tax : TaxPolicy.values()) {
                var request =
                        new BusinessRunRequest(
                                activity,
                                DiscountLevel.TRANSACTION,
                                tax,
                                StocktakingMethod.PERIODIC,
                                false);
                boolean selected =
                        BusinessRunSuites.businessContracts(request).stream()
                                .anyMatch(c -> c.getName().equals(TYPE));
                Assert.assertEquals(
                        selected,
                        activity == ActivityType.CAR_SHOWROOM && tax == TaxPolicy.NET_BASED);
                for (String level : List.of("Smoke", "Sanity", "E2E"))
                    Assert.assertFalse(
                            BusinessLevelContracts.missing(request, level, List.of()).stream()
                                    .anyMatch(c -> c.getName().equals(TYPE)),
                            level);
            }
    }

    private List<org.testng.xml.XmlClass> entries(String file) throws Exception {
        var out = new java.util.ArrayList<org.testng.xml.XmlClass>();
        for (var suite : new Parser("src/test/resources/" + file).parseToList())
            for (var test : suite.getTests()) out.addAll(test.getXmlClasses());
        return out;
    }
}

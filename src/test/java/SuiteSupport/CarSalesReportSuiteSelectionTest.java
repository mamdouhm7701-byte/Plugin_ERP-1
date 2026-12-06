/* شرح الملف: يثبت اختيار حالة أرقام تقرير السيارات وحدها في ملف المراجعة، وقصر إضافتها على المعرض وضريبة الصافي دون إضافتها للمستويات السريعة. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.BranchProfiles.BusinessRunRequest;
import java.util.List;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.internal.Parser;

public final class CarSalesReportSuiteSelectionTest {
    private static final String TYPE = "Invoice.CarShowroomSalesTest";
    private static final String METHOD =
            "ownedChassisSalesReportMatchesSerialColorDateInvoicePriceAndTotals";

    @Test
    public void focusedXmlSelectsOnlyOneChassisReportMethod() throws Exception {
        var classes =
                new Parser(
                                "src/test/resources/additional/internal/reviews/business/carshowroom/car-sales-report-review-testng.xml")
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
                List.of(METHOD));
    }

    @Test
    public void reportIsSelectedOnlyForNetBasedShowroomAndNeverQuickLevels() {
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
                                .filter(c -> c.getName().equals(TYPE))
                                .anyMatch(c -> BusinessLevelContracts.methods(c).contains(METHOD));
                Assert.assertEquals(
                        selected,
                        activity == ActivityType.CAR_SHOWROOM && tax == TaxPolicy.NET_BASED);
                for (String level : List.of("Smoke", "Sanity", "E2E"))
                    Assert.assertFalse(
                            BusinessLevelContracts.missing(request, level, List.of()).stream()
                                    .filter(c -> c.getName().equals(TYPE))
                                    .anyMatch(
                                            c ->
                                                    BusinessLevelContracts.methods(c)
                                                            .contains(METHOD)),
                            level);
            }
    }
}

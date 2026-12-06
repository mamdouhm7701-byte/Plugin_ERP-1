/* شرح الملف: يثبت اختيار حالات تقرير خصومات المطاعم الأربع فقط لنشاط المطاعم وضريبة الصافي دون إضافية، وبقاء الحزم السريعة ثابتة. */
package SuiteSupport;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.XmlClass;
import org.testng.xml.internal.Parser;

public final class RestaurantDiscountReportSuiteSelectionTest {
    private static final String TYPE = "SpecialSalesTest.RestaurantDiscountReportContentTest";

    @Test
    public void selectsFourIndependentRestaurantReportMethodsOnce() throws Exception {
        for (String file :
                List.of(
                        "additional/internal/reviews/business/restaurant/restaurant-discount-report-review-testng.xml")) {
            var matches = entries(file).stream().filter(c -> c.getName().equals(TYPE)).toList();
            Assert.assertEquals(matches.size(), 1);
            Assert.assertEquals(
                    matches.getFirst().getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList(),
                    List.of(
                            "selectedCustomerShowsClosedDiscountInvoiceAmountsAndTotals",
                            "selectedDiscountTypeShowsItsClosedInvoice",
                            "conflictingCustomerRemovesPreviouslyVisibleDiscountInvoice",
                            "earlierEndDateRemovesPreviouslyVisibleDiscountInvoice"));
        }
    }

    @Test
    public void staysExclusiveAndKeepsQuickSuiteSelectionsUnchanged() throws Exception {
        Assert.assertFalse(BranchIsolationListener.independent(TYPE));
        for (String file : List.of("smoke-testng.xml", "sanity-testng.xml", "e2e-testng.xml"))
            Assert.assertFalse(entries(file).stream().anyMatch(c -> c.getName().equals(TYPE)));
    }

    @Test
    public void
            businessSelectionRequiresRestaurantNetWithoutAdditionalAndKeepsQuickLevelsUnchanged() {
        for (var activity : Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType.values())
            for (var tax : Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy.values())
                for (boolean additional :
                        activity == Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType.RESTAURANT
                                ? List.of(false, true)
                                : List.of(false)) {
                    var request =
                            new Plugin_ERP.BranchProfiles.BusinessRunRequest(
                                    activity,
                                    Plugin_ERP.BranchProfiles.BranchPolicies.DiscountLevel
                                            .TRANSACTION,
                                    tax,
                                    Plugin_ERP.BranchProfiles.BranchPolicies.StocktakingMethod
                                            .PERIODIC,
                                    additional);
                    boolean applicable =
                            activity
                                            == Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType
                                                    .RESTAURANT
                                    && tax
                                            == Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy
                                                    .NET_BASED
                                    && !additional;
                    Assert.assertEquals(
                            BusinessRunSuites.businessContracts(request).stream()
                                    .anyMatch(c -> c.getName().equals(TYPE)),
                            applicable);
                    for (String level : List.of("Smoke", "Sanity", "E2E"))
                        Assert.assertFalse(
                                BusinessLevelContracts.missing(request, level, List.of()).stream()
                                        .anyMatch(c -> c.getName().equals(TYPE)),
                                level);
                }
    }

    private List<XmlClass> entries(String file) throws Exception {
        var out = new ArrayList<XmlClass>();
        for (var suite : new Parser("src/test/resources/" + file).parseToList())
            for (var test : suite.getTests()) out.addAll(test.getXmlClasses());
        return out;
    }
}

/* شرح الملف: يثبت اختيار حالتي تقرير ضريبة التبغ للمطاعم مع الإضافية، وبقاء الحزم السريعة ثابتة. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.BranchProfiles.BusinessRunRequest;
import java.util.List;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.internal.Parser;

public final class RestaurantAdditionalTaxReportSuiteSelectionTest {
    private static final String TYPE = "SpecialSalesTest.RestaurantAdditionalTaxReportContentTest";

    @Test
    public void focusedXmlSelectsDetailAndTotalAdditionalTaxReportMethods() throws Exception {
        var classes =
                new Parser(
                                "src/test/resources/additional/internal/reviews/business/restaurant/restaurant-additional-tax-report-review-testng.xml")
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
                List.of("ownedClosedInvoiceMatchesIndependentAdditionalTaxAmounts"));
    }

    @Test
    public void staysExclusiveAndKeepsQuickSuiteSelectionsUnchanged() throws Exception {
        Assert.assertFalse(BranchIsolationListener.independent(TYPE));
        for (String file : List.of("smoke-testng.xml", "sanity-testng.xml", "e2e-testng.xml"))
            Assert.assertFalse(entries(file).stream().anyMatch(c -> c.getName().equals(TYPE)));
    }

    @Test
    public void businessSelectionRequiresRestaurantAdditionalTaxAndKeepsQuickLevelsUnchanged() {
        for (var activity : ActivityType.values())
            for (var tax : TaxPolicy.values())
                for (boolean additional :
                        activity == ActivityType.RESTAURANT
                                ? List.of(false, true)
                                : List.of(false)) {
                    var request =
                            new BusinessRunRequest(
                                    activity,
                                    DiscountLevel.TRANSACTION,
                                    tax,
                                    StocktakingMethod.PERIODIC,
                                    additional);
                    boolean applicable =
                            activity == ActivityType.RESTAURANT
                                    && additional
                                    && (tax == TaxPolicy.NET_BASED
                                            || tax == TaxPolicy.PRICE_INCLUDED);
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

    private List<org.testng.xml.XmlClass> entries(String file) throws Exception {
        var out = new java.util.ArrayList<org.testng.xml.XmlClass>();
        for (var suite : new Parser("src/test/resources/" + file).parseToList())
            for (var test : suite.getTests()) out.addAll(test.getXmlClasses());
        return out;
    }
}

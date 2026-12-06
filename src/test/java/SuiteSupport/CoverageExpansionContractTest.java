/* شرح الملف: مراجعة وجود الحالات الجديدة في حزم التشغيل.
 */
package SuiteSupport;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.internal.Parser;

public final class CoverageExpansionContractTest {
    @Test
    public void expansionSelectsEveryRequestedScreenAndOnlyThoseScreens() throws Exception {
        Set<String> actual = new HashSet<>();
        for (var suite :
                new Parser(
                                "src/test/resources/additional/internal/reviews/modules/settings/coverage-expansion-testng.xml")
                        .parseToList())
            for (var test : suite.getTests())
                for (var entry : test.getXmlClasses())
                    Assert.assertTrue(
                            actual.add(entry.getName()),
                            "Duplicate screen class: " + entry.getName());
        Assert.assertEquals(
                actual,
                Set.of(
                        "CoverageTest.TablesCoverageTest",
                        "CoverageTest.AccountGroupsCoverageTest",
                        "CoverageTest.AccountGroupListValuesTest",
                        "CoverageTest.CostCentersCoverageTest",
                        "CoverageTest.ChartOfAccountsCoverageTest",
                        "StoreTest.StocktakingCoverageTest",
                        "StoreTest.StocktakingDraftListValuesTest",
                        "StoreTest.ShortageAdjustmentCoverageTest",
                        "StoreTest.OverflowAdjustmentCoverageTest",
                        "Invoice.UnderReviewCoverageTest",
                        "SpecialSalesTest.KitchenOrdersCoverageTest",
                        "Invoice.PostingCoverageTest",
                        "Invoice.ActionsCoverageTest",
                        "Invoice.ActionsSearchCoverageTest",
                        "CoverageTest.UsersCoverageTest",
                        "CoverageTest.UsersListValuesTest",
                        "CoverageTest.PermissionsCoverageTest",
                        "CoverageTest.ZatcaConfigurationCoverageTest"));
        Assert.assertTrue(
                ParallelSuitePlanner.selected(
                                java.nio.file.Path.of("src/test/resources/regression-testng.xml"))
                        .keySet()
                        .containsAll(actual),
                "Regression must retain every expansion screen, regardless of XML file layout");
        boolean existingPriceLists = false;
        for (var suite :
                new Parser(
                                "src/test/resources/additional/internal/reviews/modules/products/products-testng.xml")
                        .parseToList())
            for (var test : suite.getTests())
                for (var entry : test.getXmlClasses())
                    if (entry.getName().equals("ProductsTest.ProductListTest"))
                        existingPriceLists = true;
        Assert.assertTrue(
                existingPriceLists, "Existing price-list coverage must remain in regression");
    }

    static void verifySameScreenDepthReviews(
            Set<String> expansionClasses, Set<String> sanityClasses) {
        // Detailed checks of an already represented screen belong to regression.
        var sameScreenReviews =
                Map.of(
                        "Invoice.ActionsSearchCoverageTest", "Invoice.ActionsCoverageTest",
                        "StoreTest.StocktakingDraftListValuesTest",
                                "StoreTest.StocktakingCoverageTest",
                        "CoverageTest.UsersListValuesTest", "CoverageTest.UsersCoverageTest");
        for (var review : sameScreenReviews.entrySet()) {
            Assert.assertTrue(expansionClasses.remove(review.getKey()));
            Assert.assertFalse(sanityClasses.contains(review.getKey()));
            Assert.assertTrue(sanityClasses.contains(review.getValue()));
        }
    }
}

/* شرح الملف: يراجع أن جميع التركيبات موجودة وأن اختيار الحالات لا يعيد أي حالة مستبعدة أو مكررة. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.*;

public final class BusinessRegressionMatrixTest {
    @Test
    public void fullPlanPreservesFirstRegressionAndSharesGeneralMethodsOnlyOnce() throws Exception {
        var first =
                new BusinessRunRequest(
                        ActivityType.PUBLIC,
                        DiscountLevel.TRANSACTION,
                        TaxPolicy.NET_BASED,
                        StocktakingMethod.PERIODIC,
                        false);
        var root = java.nio.file.Path.of("").toAbsolutePath();
        var output = java.nio.file.Files.createTempDirectory("erp-matrix-plan-");
        var rounds = BusinessRegressionMatrix.plan(root, first, output);
        Assert.assertEquals(
                rounds.stream().map(BusinessRegressionMatrix.Round::business).distinct().count(),
                72L);
        var firstMethods = new HashSet<String>();
        rounds.stream()
                .filter(round -> round.business().equals(first))
                .forEach(round -> firstMethods.addAll(round.methods()));
        Assert.assertEquals(
                firstMethods,
                BusinessRegressionMatrix.methods(
                        BusinessRunSuites.plan(
                                root, first, "Regression", 1, output.resolve("baseline"))));
        var once = new HashSet<String>();
        for (var round : rounds) {
            Assert.assertFalse(round.methods().isEmpty());
            for (String method : round.methods()) {
                Assert.assertEquals(
                        AuditBranchRetention.requiresRetention(method), round.retainedAudit());
                Assert.assertTrue(once.add(round.business() + "@" + method));
            }
        }
        String general = "DealerModelTest.CustomersTest#CU_001_CustomerListStructure";
        Assert.assertEquals(
                rounds.stream().filter(round -> round.methods().contains(general)).count(), 1L);
        // The explicit profile contract must cover every combination.
        Assert.assertEquals(
                rounds.stream()
                        .filter(
                                round ->
                                        round.methods()
                                                .contains(
                                                        "SuiteSupport.BusinessProfileVerificationTest#selectedBranchRetainsRequestedPolicies"))
                        .count(),
                72L);
    }

    @Test
    public void allSeventyTwoCombinationsStartWithTheUserChoice() {
        var first =
                new BusinessRunRequest(
                        ActivityType.RESTAURANT,
                        DiscountLevel.ITEMS,
                        TaxPolicy.PRICE_INCLUDED,
                        StocktakingMethod.CONTINUOUS,
                        true);
        var choices = BusinessRegressionMatrix.combinations(first);
        Assert.assertEquals(choices.size(), 72);
        Assert.assertEquals(new HashSet<>(choices).size(), 72);
        Assert.assertEquals(choices.getFirst(), first);
        Assert.assertEquals(
                choices.stream().filter(c -> c.activity() == ActivityType.RESTAURANT).count(), 24L);
        Assert.assertTrue(
                choices.stream()
                        .noneMatch(
                                c -> c.additionalTax() && c.activity() != ActivityType.RESTAURANT));
    }

    @Test
    public void restrictionKeepsOnlySelectedMethodsAndCannotEnableAnEmptyClass() {
        var suite = new XmlSuite();
        suite.setParameters(new HashMap<>(Map.of("business.level", "Regression")));
        var test = new XmlTest(suite);
        test.setXmlClasses(
                new ArrayList<>(
                        List.of(
                                new XmlClass("Invoice.PlanningProgressReportContentTest"),
                                new XmlClass("Invoice.AdvanceConsumptionReportContentTest"))));
        var suites = new ArrayList<>(List.of(suite));
        var selected =
                Set.of(
                        "Invoice.PlanningProgressReportContentTest#quotationFromDateExcludesEarlierSource");
        BusinessRegressionMatrix.restrict(suites, selected);
        Assert.assertEquals(BusinessRegressionMatrix.methods(suites), selected);
        Assert.assertNull(suite.getParameter("business.level"));
        Assert.assertEquals(test.getXmlClasses().size(), 1);
        BusinessRegressionMatrix.restrict(suites, Set.of());
        Assert.assertTrue(suites.isEmpty());
    }
}

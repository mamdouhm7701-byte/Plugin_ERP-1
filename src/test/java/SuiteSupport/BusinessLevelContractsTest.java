/* شرح الملف: اختبارات إضافة حالات البيزنس المناسبة إلى مستوى الاختبار دون تكرار.
 */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import java.nio.file.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.testng.xml.*;
import org.testng.xml.internal.Parser;

public final class BusinessLevelContractsTest {
    @Test
    public void smokeKeepsRestaurantWorkInBusinessForEveryActivityAndBrowserCount()
            throws Exception {
        for (var activity : ActivityType.values()) {
            var request =
                    new BusinessRunRequest(
                            activity,
                            DiscountLevel.TRANSACTION,
                            TaxPolicy.NET_BASED,
                            StocktakingMethod.PERIODIC,
                            activity == ActivityType.RESTAURANT);
            for (int workers : List.of(1, 3)) {
                var plan =
                        BusinessRunSuites.plan(
                                Path.of(""),
                                request,
                                "Smoke",
                                workers,
                                Files.createTempDirectory("smoke-activity-isolation-"));
                var actual = selected(plan);
                Assert.assertFalse(
                        actual.stream()
                                .anyMatch(
                                        c ->
                                                c.startsWith("SpecialSalesTest.Restaurant")
                                                        || c.startsWith(
                                                                "SpecialSalesTest.SelectedRestaurantPolicyTest#")
                                                        || c.startsWith(
                                                                "SpecialSalesTest.KitchenOrdersCoverageTest#")
                                                        || c.startsWith(
                                                                "SpecialSalesTest.KitchenOrdersBoardTest#")
                                                        || c.startsWith(
                                                                "SpecialSalesTest.KitchenOrdersBoardIdentityTest#")
                                                        || c.startsWith(
                                                                "CoverageTest.TablesCoverageTest#")),
                        "Restaurant work leaked into smoke: " + activity + "/" + workers);
            }
        }
    }

    @Test
    public void smokeDoesNotExpandIntoReturnAndSettlementJourneysWhenActivityClassGrows() {
        var request =
                new BusinessRunRequest(
                        ActivityType.CAR_SHOWROOM,
                        DiscountLevel.TRANSACTION,
                        TaxPolicy.NET_BASED,
                        StocktakingMethod.PERIODIC,
                        false);
        var smoke = cases(BusinessLevelContracts.missing(request, "Smoke", List.of()));
        Assert.assertTrue(
                smoke.contains(
                        "Invoice.CarShowroomSalesTest#sellsOwnedChassisAndPreservesItsColorAndStockIdentity"));
        Assert.assertFalse(
                smoke.contains(
                        "Invoice.CarShowroomSalesTest#chassisSaleCollectionEditDeleteAndFinalPaymentPreserveCarStock"));
        Assert.assertFalse(
                smoke.contains(
                        "Invoice.CarShowroomSalesTest#linkedReturnRestoresExactSoldChassisColorAndStock"));
        var regression = cases(BusinessLevelContracts.missing(request, "Regression", List.of()));
        Assert.assertTrue(
                regression.contains(
                        "Invoice.CarShowroomSalesTest#chassisSaleCollectionEditDeleteAndFinalPaymentPreserveCarStock"));
    }

    @Test
    public void explicitShowroomXmlUsesChassisContractsWithoutGenericInvoiceJourneys()
            throws Exception {
        var suites = new ArrayList<>(new Parser("src/test/resources/e2e-testng.xml").parseToList());
        var policy =
                new BusinessLevelSuitePolicy() {
                    @Override
                    Optional<BusinessRunRequest> selectedBusiness() {
                        return Optional.of(
                                new BusinessRunRequest(
                                        ActivityType.CAR_SHOWROOM,
                                        DiscountLevel.TRANSACTION,
                                        TaxPolicy.NET_BASED,
                                        StocktakingMethod.PERIODIC,
                                        false));
                    }
                };
        policy.alter(suites);
        var once = selected(suites);
        Assert.assertTrue(
                once.stream().anyMatch(name -> name.startsWith("Invoice.CarShowroomSalesTest#")));
        Assert.assertFalse(
                once.stream().anyMatch(name -> name.startsWith("Invoice.SalesEndToEndTest#")));
        Assert.assertFalse(
                once.stream()
                        .anyMatch(name -> name.startsWith("Purches.SupplyChainEndToEndTest#")));
        policy.alter(suites);
        Assert.assertEquals(selected(suites), once);
    }

    @Test
    public void unqualifiedHistoryAccessProbeDoesNotBecomeAMandatoryBusinessCase() {
        for (var activity : ActivityType.values())
            for (String level : List.of("Smoke", "Sanity", "E2E", "Regression", "Qualification")) {
                var request =
                        new BusinessRunRequest(
                                activity,
                                DiscountLevel.TRANSACTION,
                                TaxPolicy.NET_BASED,
                                StocktakingMethod.PERIODIC,
                                false);
                Assert.assertFalse(
                        cases(BusinessLevelContracts.missing(request, level, List.of())).stream()
                                .anyMatch(c -> c.startsWith("CoverageTest.AuditLogCoverageTest#")));
            }
    }

    @Test
    public void renderedOperationalReportsFollowTheQualifiedConcretePolicy() {
        for (var activity : ActivityType.values())
            for (var tax : TaxPolicy.values())
                for (String level :
                        List.of("Smoke", "Sanity", "E2E", "Regression", "Qualification")) {
                    var request =
                            new BusinessRunRequest(
                                    activity,
                                    DiscountLevel.TRANSACTION,
                                    tax,
                                    StocktakingMethod.PERIODIC,
                                    false);
                    var selected = cases(BusinessLevelContracts.missing(request, level, List.of()));
                    Assert.assertEquals(
                            selected.stream()
                                    .anyMatch(
                                            c ->
                                                    c.startsWith(
                                                            "Invoice.ConcreteOperationalReportTest#")),
                            activity == ActivityType.CONCRETE
                                    && tax == TaxPolicy.NET_BASED
                                    && !level.equals("Smoke"));
                }
    }

    @Test
    public void salesPrecisionAndAccountingContractsFollowTheirActivityAndLevel() {
        for (var activity : ActivityType.values())
            for (String level : List.of("Smoke", "Sanity", "E2E", "Regression", "Qualification")) {
                var request =
                        new BusinessRunRequest(
                                activity,
                                DiscountLevel.TRANSACTION,
                                TaxPolicy.NET_BASED,
                                StocktakingMethod.PERIODIC,
                                false);
                var selected = cases(BusinessLevelContracts.missing(request, level, List.of()));
                Assert.assertEquals(
                        selected.stream()
                                .anyMatch(c -> c.startsWith("Invoice.SalesFinalRoundingTest#")),
                        !level.equals("Smoke")
                                && Set.of(ActivityType.PUBLIC, ActivityType.CONSTRUCTION)
                                        .contains(activity));
                Assert.assertEquals(
                        selected.stream()
                                .anyMatch(c -> c.startsWith("Invoice.StocktakingAccountingTest#")),
                        !level.equals("Smoke") && activity == ActivityType.PUBLIC);
            }
    }

    @Test
    public void extendedTaxJourneysReachBroadLevelsOnlyWhenAdditionalTaxIsEnabled() {
        for (String level : List.of("Smoke", "Sanity", "E2E", "Regression", "Qualification"))
            for (var tax : TaxPolicy.values())
                for (boolean enabled : List.of(false, true)) {
                    var request =
                            new BusinessRunRequest(
                                    ActivityType.RESTAURANT,
                                    DiscountLevel.TRANSACTION,
                                    tax,
                                    StocktakingMethod.PERIODIC,
                                    enabled);
                    var selected = cases(BusinessLevelContracts.missing(request, level, List.of()));
                    for (String name :
                            List.of(
                                    "RestaurantAdditionalTaxBoundaryTest",
                                    "RestaurantAdditionalTaxOrderTest",
                                    "RestaurantAdditionalTaxReturnTest"))
                        Assert.assertEquals(
                                selected.stream()
                                        .anyMatch(
                                                c ->
                                                        c.startsWith(
                                                                "SpecialSalesTest." + name + "#")),
                                enabled && !level.equals("Smoke"),
                                level + " / " + name);
                }
    }

    @DataProvider
    public Object[][] restaurantLevels() {
        var rows = new ArrayList<Object[]>();
        for (String level : List.of("Smoke", "Sanity", "E2E", "Regression", "Qualification"))
            for (var tax : TaxPolicy.values())
                for (var discount : DiscountLevel.values())
                    for (boolean additional : List.of(false, true))
                        rows.add(new Object[] {level, tax, discount, additional});
        return rows.toArray(Object[][]::new);
    }

    @Test(dataProvider = "restaurantLevels")
    public void eachLevelSelectsApplicableTaxContractsAndE2eOmitsDraftChecks(
            String level, TaxPolicy tax, DiscountLevel discount, boolean additional) {
        var request =
                new BusinessRunRequest(
                        ActivityType.RESTAURANT,
                        discount,
                        tax,
                        StocktakingMethod.PERIODIC,
                        additional);
        var cases = cases(BusinessLevelContracts.missing(request, level, List.of()));
        boolean restaurantLevel = !level.equals("Smoke");
        Assert.assertEquals(
                cases.contains(
                        "SpecialSalesTest.RestaurantMinimumAdditionalTaxTest#savesMinimumAdditionalTaxPerUnitBeforeQuantity"),
                additional && restaurantLevel);
        Assert.assertEquals(
                cases.contains(
                        "SpecialSalesTest.RestaurantItemBasedAdditionalTaxTest#exemptItemsRemainVatExemptWithAdditionalTax"),
                additional && restaurantLevel && tax == TaxPolicy.ITEM_BASED);
        Assert.assertEquals(
                cases.contains(
                        "SpecialSalesTest.RestaurantAdditionalTaxSmokeTest#subjectItemAdditionalTaxMatchesIndependentOracle"),
                additional && restaurantLevel && tax != TaxPolicy.ITEM_BASED);
        Assert.assertEquals(
                cases.contains(
                        "SpecialSalesTest.RestaurantAdditionalTaxSmokeTest#mixedItemsExcludeNonSubjectItemFromAdditionalTax"),
                additional
                        && restaurantLevel
                        && tax != TaxPolicy.ITEM_BASED
                        && !level.equals("E2E"));
        Assert.assertEquals(
                cases.contains(
                        "SpecialSalesTest.RestaurantAdditionalTaxSmokeTest#discountPrecedesAdditionalTax"),
                additional
                        && restaurantLevel
                        && tax != TaxPolicy.ITEM_BASED
                        && discount == DiscountLevel.TRANSACTION
                        && !level.equals("E2E"));
    }

    @Test
    public void originalXmlSelectionsArePreservedAndBusinessAdditionsAreNotDuplicated()
            throws Exception {
        for (String level : List.of("Smoke", "Sanity", "E2E", "Regression")) {
            var originals =
                    new Parser(
                                    "src/test/resources/"
                                            + level.toLowerCase(Locale.ROOT)
                                            + "-testng.xml")
                            .parseToList();
            var before = selected(originals);
            var request =
                    new BusinessRunRequest(
                            ActivityType.RESTAURANT,
                            DiscountLevel.TRANSACTION,
                            TaxPolicy.NET_BASED,
                            StocktakingMethod.PERIODIC,
                            true);
            var additions = BusinessLevelContracts.missing(request, level, originals);
            Assert.assertEquals(selected(originals), before, "Original level changed: " + level);
            Assert.assertTrue(
                    Collections.disjoint(before, cases(additions)),
                    "Repeated business contract: " + level);
            var suite = new XmlSuite();
            new XmlTest(suite).setXmlClasses(additions);
            var combined = new ArrayList<>(originals);
            combined.add(suite);
            Assert.assertTrue(BusinessLevelContracts.missing(request, level, combined).isEmpty());
        }
    }

    @Test
    public void directXmlPolicyLeavesRunsWithoutAnExplicitBusinessProfileUnchanged()
            throws Exception {
        var suites =
                new ArrayList<>(new Parser("src/test/resources/smoke-testng.xml").parseToList());
        var before = selected(suites);
        new BusinessLevelSuitePolicy() {
            @Override
            Optional<BusinessRunRequest> selectedBusiness() {
                return Optional.empty();
            }
        }.alter(suites);
        Assert.assertEquals(selected(suites), before);
        Assert.assertEquals(suites.size(), 1);
    }

    @Test
    public void directXmlPolicyAddsSelectedContractsOnce() throws Exception {
        for (String level : List.of("smoke", "sanity", "e2e", "regression")) {
            var suites =
                    new ArrayList<>(
                            new Parser("src/test/resources/" + level + "-testng.xml")
                                    .parseToList());
            var policy =
                    new BusinessLevelSuitePolicy() {
                        @Override
                        Optional<BusinessRunRequest> selectedBusiness() {
                            return Optional.of(
                                    new BusinessRunRequest(
                                            ActivityType.RESTAURANT,
                                            DiscountLevel.TRANSACTION,
                                            TaxPolicy.NET_BASED,
                                            StocktakingMethod.PERIODIC,
                                            true));
                        }
                    };
            policy.alter(suites);
            var once = selected(suites);
            int count = suites.size();
            policy.alter(suites);
            Assert.assertEquals(suites.size(), count);
            Assert.assertEquals(selected(suites), once);
            Assert.assertEquals(
                    once.contains(
                            "SpecialSalesTest.RestaurantMinimumAdditionalTaxTest#savesMinimumAdditionalTaxPerUnitBeforeQuantity"),
                    !level.equals("smoke"));
        }
    }

    @Test
    public void concreteRenderedValuesAreSelectedOnlyWithQualifiedTaxPolicy() {
        for (var tax : TaxPolicy.values()) {
            var request =
                    new BusinessRunRequest(
                            ActivityType.CONCRETE,
                            DiscountLevel.TRANSACTION,
                            tax,
                            StocktakingMethod.PERIODIC,
                            false);
            var cases = cases(BusinessLevelContracts.missing(request, "Regression", List.of()));
            Assert.assertEquals(
                    cases.stream()
                            .anyMatch(c -> c.startsWith("Invoice.ConcreteReservationReportTest#")),
                    tax == TaxPolicy.NET_BASED);
            Assert.assertTrue(cases.stream().noneMatch(c -> c.contains("AdditionalTax")));
        }
    }

    private static Set<String> selected(List<XmlSuite> suites) {
        var result = new TreeSet<String>();
        for (var suite : suites) {
            for (var test : suite.getTests()) result.addAll(cases(test.getXmlClasses()));
            result.addAll(selected(suite.getChildSuites()));
        }
        return result;
    }

    private static Set<String> cases(List<XmlClass> classes) {
        var result = new TreeSet<String>();
        for (var type : classes)
            for (String method : BusinessLevelContracts.methods(type))
                Assert.assertTrue(
                        result.add(type.getName() + "#" + method), "Repeated added contract");
        return result;
    }
}

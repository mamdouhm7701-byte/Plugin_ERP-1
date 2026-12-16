/* شرح الملف: مراجعة اختيار شاشات وحالات كل نشاط وإضافة اختبارات الإضافية عند تفعيلها فقط.
 */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import java.nio.file.*;
import java.util.*;
import org.testng.*;
import org.testng.annotations.Test;
import org.testng.xml.*;

public final class BusinessActivityPlanTest {
    @Test
    public void ownedBranchEnablesPriceListsWithoutChangingNativeDefaultsOrRequestedPolicies() {
        var defaults = new HashMap<String, Object>();
        defaults.put("id", "native-id");
        defaults.put("enablePriceLists", false);
        defaults.put("enableAdditionalTax", false);
        defaults.put("accounts", Map.of("salesAccountId", "owned-account"));
        var request =
                new BusinessRunRequest(
                        ActivityType.RESTAURANT,
                        DiscountLevel.TRANSACTION,
                        TaxPolicy.NET_BASED,
                        StocktakingMethod.PERIODIC,
                        true);
        var payload =
                BusinessBranchPreparation.ownedBranchPayload(defaults, "QA-BUS-owned", request);
        Assert.assertEquals(payload.get("enablePriceLists"), true);
        Assert.assertEquals(payload.get("enableAdditionalTax"), true);
        Assert.assertEquals(payload.get("taxPolicy"), "NetBased");
        Assert.assertEquals(payload.get("accounts"), defaults.get("accounts"));
        Assert.assertFalse(payload.containsKey("id"));
        Assert.assertEquals(defaults.get("enablePriceLists"), false);
        Assert.assertEquals(defaults.get("id"), "native-id");
    }

    @Test
    public void xmlSelectionAlsoWritesShowroomApplicabilityBeforeExecution() throws Exception {
        var request =
                new BusinessRunRequest(
                        ActivityType.CAR_SHOWROOM,
                        DiscountLevel.TRANSACTION,
                        TaxPolicy.NET_BASED,
                        StocktakingMethod.PERIODIC,
                        false);
        Path output = Files.createTempDirectory("showroom-selected-xml-");
        var suites = BusinessRunSuites.plan(Path.of(""), request, "XML:e2e-testng.xml", output);
        var names = new HashSet<String>();
        collectNames(suites, names);
        Assert.assertFalse(names.contains("Purches.SupplyChainEndToEndTest"));
        Assert.assertTrue(names.contains("Invoice.CarShowroomSalesTest"));
        Assert.assertTrue(Files.exists(output.resolve("activity-applicability.json")));
        Assert.assertTrue(
                Files.readString(output.resolve("activity-applicability.json"))
                        .contains("Purches.SupplyChainEndToEndTest"));
        Assert.assertTrue(Files.exists(output.resolve("xml-selection.json")));
    }

    @Test
    public void showroomE2eUsesChassisJourneysAndExplainsIncompatibleGenericJourneys()
            throws Exception {
        var request =
                new BusinessRunRequest(
                        ActivityType.CAR_SHOWROOM,
                        DiscountLevel.TRANSACTION,
                        TaxPolicy.NET_BASED,
                        StocktakingMethod.PERIODIC,
                        false);
        Path output = Files.createTempDirectory("showroom-e2e-scope-");
        var suites = BusinessRunSuites.plan(Path.of(""), request, "E2E", output);
        var names = new HashSet<String>();
        collectNames(suites, names);
        Assert.assertTrue(names.contains("Invoice.CarShowroomSalesTest"));
        Assert.assertFalse(names.contains("Purches.SupplyChainEndToEndTest"));
        Assert.assertFalse(names.contains("Invoice.SalesEndToEndTest"));
        Assert.assertFalse(names.contains("StoreTest.ManufacturingSalesEndToEndTest"));
        Assert.assertTrue(names.contains("StoreTest.WarehouseEndToEndTest"));
        Assert.assertTrue(
                Files.readString(output.resolve("activity-applicability.json"))
                        .contains("Purches.SupplyChainEndToEndTest"));
    }

    private static void collectNames(List<XmlSuite> suites, Set<String> names) {
        for (var suite : suites) {
            for (var test : suite.getTests())
                for (var type : test.getXmlClasses()) names.add(type.getName());
            collectNames(suite.getChildSuites(), names);
        }
    }

    @Test
    public void restaurantSmokeExcludesRestaurantCasesAndBusinessRetainsThem() throws Exception {
        for (var tax : TaxPolicy.values()) {
            for (boolean enabled : List.of(false, true)) {
                var request =
                        new BusinessRunRequest(
                                ActivityType.RESTAURANT,
                                DiscountLevel.TRANSACTION,
                                tax,
                                StocktakingMethod.PERIODIC,
                                enabled);
                var suites =
                        BusinessRunSuites.plan(
                                Path.of(""),
                                request,
                                "Smoke",
                                Files.createTempDirectory("business-smoke-additional-"));
                var names =
                        suites.stream()
                                .flatMap(suite -> suite.getTests().stream())
                                .flatMap(test -> test.getXmlClasses().stream())
                                .map(XmlClass::getName)
                                .toList();
                Assert.assertFalse(names.contains("CoverageTest.TablesCoverageTest"));
                Assert.assertFalse(
                        names.stream()
                                .anyMatch(
                                        n ->
                                                n.startsWith("SpecialSalesTest.Restaurant")
                                                        || n.equals(
                                                                "SpecialSalesTest.SelectedRestaurantPolicyTest")
                                                        || n.equals(
                                                                "SpecialSalesTest.KitchenOrdersCoverageTest")));
                var business =
                        BusinessRunSuites.businessContracts(request).stream()
                                .map(XmlClass::getName)
                                .toList();
                Assert.assertTrue(business.contains("SpecialSalesTest.RestaurantInvoiceTest"));
                Assert.assertTrue(business.contains("CoverageTest.TablesCoverageTest"));
                Assert.assertEquals(
                        business.contains("SpecialSalesTest.RestaurantMinimumAdditionalTaxTest"),
                        enabled);
            }
        }
    }

    @Test
    public void activitySelectionUsesNativeOptionIdentityInsteadOfGuessedTranslation() {
        var rows =
                List.of(
                        Map.of("id", "Public", "arabicName", "عام"),
                        Map.of("id", "CarShowroom", "arabicName", "معرض السيارات"));
        Assert.assertEquals(
                BusinessBranchPreparation.activityLabel(rows, "CarShowroom"), "معرض السيارات");
        Assert.expectThrows(
                IllegalStateException.class,
                () -> BusinessBranchPreparation.activityLabel(rows, "Missing"));
        Assert.expectThrows(
                IllegalStateException.class,
                () ->
                        BusinessBranchPreparation.activityLabel(
                                List.of(rows.getLast(), rows.getLast()), "CarShowroom"));
    }

    @Test
    public void concreteBusinessPlanIncludesQualifiedStockAndBillingJourney() throws Exception {
        var request =
                new BusinessRunRequest(
                        ActivityType.CONCRETE,
                        DiscountLevel.TRANSACTION,
                        TaxPolicy.NET_BASED,
                        StocktakingMethod.PERIODIC,
                        false);
        var suites =
                BusinessRunSuites.plan(
                        Path.of(""),
                        request,
                        "Business checks",
                        Files.createTempDirectory("concrete-business-plan-"));
        var names =
                suites.stream()
                        .flatMap(s -> s.getTests().stream())
                        .flatMap(t -> t.getXmlClasses().stream())
                        .map(XmlClass::getName)
                        .toList();
        Assert.assertTrue(names.contains("Invoice.ConcreteStockJourneyTest"));
        Assert.assertTrue(names.contains("Invoice.ConcreteDashboardContentTest"));
        Assert.assertTrue(names.contains("Invoice.ConcreteDashboardQuantityTest"));
        Assert.assertTrue(names.contains("Invoice.ConcreteBlockSystemTest"));
        Assert.assertTrue(names.contains("CoverageTest.ConcreteReportRequestTest"));
        Assert.assertTrue(names.contains("Invoice.ConcreteReservationReportTest"));
    }

    @Test
    public void constructionSelectionIncludesItsOwnContractJourney() throws Exception {
        for (var activity : List.of(ActivityType.CONSTRUCTION, ActivityType.CAR_SHOWROOM)) {
            var request =
                    new BusinessRunRequest(
                            activity,
                            DiscountLevel.TRANSACTION,
                            TaxPolicy.NET_BASED,
                            StocktakingMethod.PERIODIC,
                            false);
            var suites =
                    BusinessRunSuites.plan(
                            Path.of(""),
                            request,
                            "Business checks",
                            Files.createTempDirectory("contract-routing-"));
            var names =
                    suites.stream()
                            .flatMap(s -> s.getTests().stream())
                            .flatMap(t -> t.getXmlClasses().stream())
                            .map(XmlClass::getName)
                            .toList();
            Assert.assertEquals(
                    names.contains("Invoice.ConstructionContractTest"),
                    activity == ActivityType.CONSTRUCTION);
            Assert.assertEquals(
                    names.contains("Invoice.ConstructionContractContentTest"),
                    activity == ActivityType.CONSTRUCTION);
            Assert.assertEquals(
                    names.contains("Invoice.ConstructionContractGuaranteeDiscountTest"),
                    activity == ActivityType.CONSTRUCTION);
        }
    }

    @Test
    public void activitySpecificPlansDoNotClaimUnimplementedJourneys() throws Exception {
        for (var activity : ActivityType.values()) {
            var request =
                    new BusinessRunRequest(
                            activity,
                            DiscountLevel.TRANSACTION,
                            TaxPolicy.NET_BASED,
                            StocktakingMethod.PERIODIC,
                            activity == ActivityType.RESTAURANT);
            Path output = Files.createTempDirectory("business-scope-");
            var suites = BusinessRunSuites.plan(Path.of(""), request, "Business checks", output);
            var classes =
                    suites.stream()
                            .flatMap(s -> s.getTests().stream())
                            .flatMap(t -> t.getXmlClasses().stream())
                            .map(XmlClass::getName)
                            .toList();
            Assert.assertTrue(classes.contains("SuiteSupport.BusinessProfileVerificationTest"));
            Assert.assertEquals(
                    classes.contains("Invoice.SelectedBranchSalesPolicyTest"),
                    activity == ActivityType.PUBLIC || activity == ActivityType.CONSTRUCTION);
            Assert.assertEquals(
                    classes.contains("Invoice.CarShowroomSalesTest"),
                    activity == ActivityType.CAR_SHOWROOM);
            Assert.assertEquals(
                    classes.contains("CoverageTest.CarShowroomDocumentColumnsTest"),
                    activity == ActivityType.CAR_SHOWROOM);
            Assert.assertEquals(
                    classes.contains("CoverageTest.CarShowroomCatalogueTest"),
                    activity == ActivityType.CAR_SHOWROOM);
            Assert.assertEquals(
                    classes.contains("Invoice.CarShowroomReportContentTest"),
                    activity == ActivityType.CAR_SHOWROOM);
            Assert.assertEquals(
                    classes.contains("SpecialSalesTest.RestaurantAdditionalTaxReportContentTest"),
                    activity == ActivityType.RESTAURANT);
            var scope =
                    new org.json.JSONObject(
                            Files.readString(output.resolve("coverage-scope.json")));
            Assert.assertEquals(
                    classes.contains("CoverageTest.ActivityMasterLifecycleTest"),
                    activity == ActivityType.CONCRETE || activity == ActivityType.CAR_SHOWROOM);
            Assert.assertEquals(
                    classes.contains("Invoice.ConstructionContractConversionTest"),
                    activity == ActivityType.CONSTRUCTION);
            Assert.assertEquals(
                    classes.contains("Invoice.ConstructionContractContentTest"),
                    activity == ActivityType.CONSTRUCTION);
            Assert.assertEquals(
                    classes.contains("Invoice.ConstructionContractGuaranteeDiscountTest"),
                    activity == ActivityType.CONSTRUCTION && request.tax() == TaxPolicy.NET_BASED);
            Assert.assertEquals(
                    classes.contains("SpecialSalesTest.RestaurantMinimumAdditionalTaxTest"),
                    activity == ActivityType.RESTAURANT);
            Assert.assertEquals(
                    classes.contains("SpecialSalesTest.KitchenOrdersCoverageTest"),
                    activity == ActivityType.RESTAURANT);
            Assert.assertEquals(
                    classes.contains("SpecialSalesTest.KitchenOrdersBoardTest"),
                    activity == ActivityType.RESTAURANT);
            Assert.assertEquals(
                    classes.contains("SpecialSalesTest.KitchenOrdersBoardIdentityTest"),
                    activity == ActivityType.RESTAURANT);
            Assert.assertEquals(
                    classes.contains("Invoice.ConcreteDashboardQuantityTest"),
                    activity == ActivityType.CONCRETE);
            Assert.assertEquals(
                    classes.contains("Invoice.ConcreteBlockSystemTest"),
                    activity == ActivityType.CONCRETE);
            Assert.assertEquals(
                    classes.contains("CoverageTest.TablesCoverageTest"),
                    activity == ActivityType.RESTAURANT);
            if (activity == ActivityType.RESTAURANT) {
                var tableClass =
                        suites.getFirst().getTests().getFirst().getXmlClasses().stream()
                                .filter(c -> c.getName().equals("CoverageTest.TablesCoverageTest"))
                                .findFirst()
                                .orElseThrow();
                Assert.assertTrue(
                        BusinessLevelContracts.methods(tableClass)
                                .containsAll(
                                        Set.of(
                                                "createsAndReadsBackExactOwnedRecord",
                                                "editsOwnedRecordWithoutCreatingAnother",
                                                "cancelDeletionKeepsOwnedRecord",
                                                "confirmDeletionRemovesOwnedRecord")));
                Assert.assertEquals(BusinessLevelContracts.methods(tableClass).size(), 7);
            }
            Assert.assertEquals(
                    classes.contains("Invoice.UnderReviewCoverageTest"),
                    activity == ActivityType.PUBLIC || activity == ActivityType.CONCRETE);
            Assert.assertFalse(scope.getBoolean("completeActivityCoverage"));
        }
    }
}

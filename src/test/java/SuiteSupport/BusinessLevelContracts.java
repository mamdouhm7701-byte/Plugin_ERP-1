/* شرح الملف: إضافة حالات البيزنس المناسبة إلى مستوى الاختبار دون تكرار.
 */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.BusinessRunRequest;
import java.util.*;
import org.testng.annotations.Test;
import org.testng.xml.*;

final class BusinessLevelContracts {
    private BusinessLevelContracts() {}

    private static final Set<String> SMOKE_CLASSES =
            Set.of(
                    "SuiteSupport.BusinessProfileVerificationTest",
                    "Invoice.SelectedBranchSalesPolicyTest",
                    "Invoice.ConstructionContractTest",
                    "Invoice.CarShowroomSalesTest");

    private static final Set<String> E2E_CLASSES =
            Set.of(
                    "Invoice.StocktakingAccountingTest",
                    "Invoice.SalesFinalRoundingTest",
                    "SpecialSalesTest.RestaurantAdditionalTaxBoundaryTest",
                    "SpecialSalesTest.RestaurantAdditionalTaxOrderTest",
                    "SpecialSalesTest.RestaurantAdditionalTaxReturnTest",
                    "SuiteSupport.BusinessProfileVerificationTest",
                    "Invoice.SelectedBranchSalesPolicyTest",
                    "SpecialSalesTest.SelectedRestaurantPolicyTest",
                    "Invoice.ConstructionContractConversionTest",
                    "Invoice.ConstructionContractLifecycleTest",
                    "Invoice.CarShowroomSalesTest",
                    "Invoice.ConcreteStockJourneyTest",
                    "Invoice.ConcreteReservationReportTest",
                    "Invoice.ConcreteOperationalReportTest",
                    "SpecialSalesTest.KitchenOrdersCoverageTest",
                    "SpecialSalesTest.RestaurantMinimumAdditionalTaxTest",
                    "SpecialSalesTest.RestaurantAdditionalTaxSmokeTest",
                    "SpecialSalesTest.RestaurantItemBasedAdditionalTaxTest");

    static List<XmlClass> missing(
            BusinessRunRequest request, String level, List<XmlSuite> originals) {
        var selected = new HashMap<String, Set<String>>();
        for (var suite : originals) collect(suite, selected);
        var additions = new ArrayList<XmlClass>();
        var candidates = new ArrayList<>(BusinessRunSuites.businessContracts(request));
        for (var contract : candidates) {
            if (level.equals("Sanity")
                    && Set.of(
                                    "CoverageTest.ConcreteCarsCoverageTest",
                                    "CoverageTest.ConcreteCarDetailsTest",
                                    "CoverageTest.ConcreteCarMaintenanceTest",
                                    "CoverageTest.ConcreteDriverEditDetailsTest",
                                    "CoverageTest.ConcreteDriversCoverageTest",
                                    "CoverageTest.ConcreteDriverNatureTest",
                                    "CoverageTest.ConcreteProjectsCoverageTest",
                                    "CoverageTest.MaxTemperaturesCoverageTest",
                                    "CoverageTest.ConcreteCarsListValuesTest",
                                    "CoverageTest.ConcreteDriversListValuesTest",
                                    "CoverageTest.ConcreteProjectsListValuesTest",
                                    "CoverageTest.MaxTemperaturesListValuesTest",
                                    "CoverageTest.CarColorsCoverageTest",
                                    "CoverageTest.CarColorsListValuesTest",
                                    "CoverageTest.CastingTypesCoverageTest",
                                    "CoverageTest.CastingTypesListValuesTest",
                                    "CoverageTest.CementTypesListValuesTest",
                                    "CoverageTest.CementTypesCoverageTest",
                                    "Invoice.ReservationProgressReportContentTest",
                                    "Invoice.ConcreteReservationDeliveryTest",
                                    "SpecialSalesTest.RestaurantDiscountReferenceTest",
                                    "SpecialSalesTest.RestaurantDiscountReportContentTest",
                                    "SpecialSalesTest.TableQrReportContentTest",
                                    "Invoice.ItemStagnationReportContentTest",
                                    "Invoice.CostCenterReportContentTest",
                                    "Invoice.AdvanceConsumptionReportContentTest",
                                    "SpecialSalesTest.KitchenOrdersBoardTest",
                                    "SpecialSalesTest.KitchenOrdersBoardIdentityTest",
                                    "Invoice.ConcreteDashboardContentTest",
                                    "Invoice.ConcreteDashboardQuantityTest",
                                    "Invoice.ConcreteBlockSystemTest",
                                    "CoverageTest.CarShowroomDocumentColumnsTest",
                                    "CoverageTest.CarShowroomCatalogueTest",
                                    "Invoice.CarShowroomReportContentTest",
                                    "SpecialSalesTest.RestaurantAdditionalTaxReportContentTest",
                                    "Invoice.ConstructionContractContentTest",
                                    "Invoice.ConstructionContractGuaranteeDiscountTest")
                            .contains(contract.getName())) continue;
            var desired = new LinkedHashSet<>(methods(contract));
            if (level.equals("Smoke")) {
                if (contract.getName().equals("Invoice.CarShowroomSalesTest"))
                    desired.retainAll(
                            Set.of("sellsOwnedChassisAndPreservesItsColorAndStockIdentity"));
                else if (contract.getName().equals("Invoice.ConcreteStockJourneyTest"))
                    desired.retainAll(
                            Set.of(
                                    "directConcreteInvoiceDoesNotConsumeStock",
                                    "reservationLeavesStockUnchangedAndAppearsInDeliveryPicker"));
                else if (!SMOKE_CLASSES.contains(contract.getName())) continue;
            } else if (level.equals("E2E")) {
                if (!E2E_CLASSES.contains(contract.getName())) continue;
                if (contract.getName().equals("SpecialSalesTest.RestaurantAdditionalTaxSmokeTest"))
                    desired.retainAll(Set.of("subjectItemAdditionalTaxMatchesIndependentOracle"));
            } else if (!Set.of("Sanity", "Regression", "Qualification").contains(level)) {
                throw new IllegalArgumentException("Unsupported business level: " + level);
            }
            if (Set.of("Sanity", "E2E").contains(level)
                    && contract.getName().equals("Invoice.CarShowroomSalesTest"))
                desired.remove(
                        "ownedChassisSalesReportMatchesSerialColorDateInvoicePriceAndTotals");
            desired.removeAll(selected.getOrDefault(contract.getName(), Set.of()));
            if (desired.isEmpty()) continue;
            var addition = new XmlClass(contract.getName());
            addition.setIncludedMethods(
                    new ArrayList<>(desired.stream().sorted().map(XmlInclude::new).toList()));
            additions.add(addition);
            selected.computeIfAbsent(contract.getName(), key -> new HashSet<>()).addAll(desired);
        }
        return additions;
    }

    private static void collect(XmlSuite suite, Map<String, Set<String>> selected) {
        for (var test : suite.getTests())
            for (var type : test.getXmlClasses())
                selected.computeIfAbsent(type.getName(), key -> new HashSet<>())
                        .addAll(methods(type));
        for (var child : suite.getChildSuites()) collect(child, selected);
    }

    static Set<String> methods(XmlClass type) {
        try {
            var result = new TreeSet<String>();
            for (var method : Class.forName(type.getName()).getMethods()) {
                var annotation = method.getAnnotation(Test.class);
                if (annotation == null || !annotation.enabled()) continue;
                String name = method.getName();
                boolean included =
                        type.getIncludedMethods().isEmpty()
                                || type.getIncludedMethods().stream()
                                        .anyMatch(i -> name.matches(i.getName()));
                boolean excluded = type.getExcludedMethods().stream().anyMatch(name::matches);
                if (included && !excluded) result.add(name);
            }
            return result;
        } catch (ClassNotFoundException failure) {
            throw new IllegalStateException(
                    "Unknown business contract class: " + type.getName(), failure);
        }
    }
}

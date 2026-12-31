/* شرح الملف: اختيار الحالات المناسبة للنشاط والإعدادات المطلوبة.
 */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import java.nio.file.*;
import java.util.*;
import org.testng.xml.*;

final class BusinessRunSuites {
    private BusinessRunSuites() {}

    static List<XmlSuite> plan(Path project, BusinessRunRequest request, String level, Path output)
            throws Exception {
        return plan(project, request, level, 1, output);
    }

    static List<XmlSuite> plan(
            Path project, BusinessRunRequest request, String level, int workers, Path output)
            throws Exception {
        return plan(
                project, request, level, workers, output, Plugin_ERP.Util.HesbaProduct.active());
    }

    static List<XmlSuite> plan(
            Path project,
            BusinessRunRequest request,
            String level,
            int workers,
            Path output,
            boolean hesba)
            throws Exception {
        if (level.equals("XML:" + XmlSuiteCatalog.SALES_POLICY_REVIEW))
            throw new IllegalArgumentException(
                    "شغّل مراجعة الفواتير من ERP - XML review أو ملف مصفوفة الفواتير حتى تتنفذ التركيبات الست.");
        if (workers < 1 || workers > 6) throw new IllegalArgumentException("Choose 1–6 browsers");
        List<XmlSuite> result;
        var initialApplicability = new ArrayList<Map<String, Object>>();
        if (level.startsWith("XML:")) {
            result =
                    new ArrayList<>(
                            XmlSuiteCatalog.plan(project, level.substring(4), workers, output));
            initialApplicability.addAll(
                    BusinessActivityApplicability.apply(request.activity(), result, hesba));
            var policy =
                    new BusinessLevelSuitePolicy() {
                        @Override
                        Optional<BusinessRunRequest> selectedBusiness() {
                            return Optional.of(request);
                        }
                    };
            policy.alter(result, hesba);
            initialApplicability.addAll(policy.omissions());
        } else if (!level.equals("Business checks")) {
            result =
                    new ArrayList<>(
                            NativeInteractiveSuiteListener.buildSuites(
                                    project, level, workers, output));
            var additions = BusinessLevelContracts.missing(request, level, result);
            if (!additions.isEmpty()) {
                var business = new XmlSuite();
                business.setName("Selected " + request.activity().code() + " business / " + level);
                business.setParallel(XmlSuite.ParallelMode.NONE);
                var contracts = new XmlTest(business);
                contracts.setName("Selected activity, policies and additional tax");
                contracts.setXmlClasses(additions);
                result.addAll(BusinessSuiteScheduling.partition(List.of(business), workers));
            }
        } else {
            var suite = new XmlSuite();
            suite.setName("Selected business contracts");
            suite.setParallel(XmlSuite.ParallelMode.NONE);
            var test = new XmlTest(suite);
            test.setName("Selected activity and policies");
            var classes = SuiteOrganization.business(request, businessContracts(request));
            test.setXmlClasses(classes);
            result = new ArrayList<>(BusinessSuiteScheduling.partition(List.of(suite), workers));
        }
        if (level.equals("Sanity"))
            SanityScope.filter(result, System.getProperty("sanity.scope", "All"));
        var applicability = BusinessActivityApplicability.apply(request.activity(), result, hesba);
        applicability.addAll(SuiteOrganization.apply(request, result));
        if (RunCodeFingerprint.isCostV2Level(level))
            applicability.addAll(CostRunApplicability.apply(request, result));
        if (!SuiteOrganization.hasCases(result))
            throw new IllegalArgumentException(
                    "لا توجد حالات مناسبة للنشاط والضريبة والإضافية المختارة؛ راجع وصف ملف الشاشة"
                            + " وإعدادات التشغيل.");
        applicability.addAll(initialApplicability);
        Files.createDirectories(output);
        Files.writeString(
                output.resolve("activity-applicability.json"),
                new org.json.JSONObject(
                                Map.of(
                                        "activity",
                                        request.activity().code(),
                                        "notApplicable",
                                        applicability,
                                        "completeActivityCoverage",
                                        false,
                                        "note",
                                        "هذه حالات خارج نطاق النشاط وليست نجاحًا؛ رحلة الشاسيه لا"
                                                + " تغطي تلقائيًا كل التحصيلات أو تحويلات الشراء"
                                                + " العامة."))
                        .toString(2));
        Files.writeString(
                output.resolve("coverage-scope.json"),
                new org.json.JSONObject(
                                Map.of(
                                        "business",
                                        request.fields(),
                                        "level",
                                        level,
                                        "completeActivityCoverage",
                                        false,
                                        "limits",
                                        List.of(
                                                "Selected workflows include owned chassis sales,"
                                                        + " concrete stock, restaurant tables/kitchen"
                                                        + " and contract billing; accepted evidence"
                                                        + " distinguishes passing cases from confirmed"
                                                        + " product failures",
                                                "Periodic/continuous accounting entries are not"
                                                        + " inferred from stock quantity checks",
                                                "Mixed-item movement discount allocation remains"
                                                        + " outside the confirmed contracts; final-only"
                                                        + " rounding checks retain observed product"
                                                        + " failures",
                                                "Contract remaining quantities currently fail the"
                                                        + " confirmed business rule; those checks"
                                                        + " remain red",
                                                "Concrete under-review save passes; native edit"
                                                        + " displays empty UI despite loaded data and"
                                                        + " remains a failing contract",
                                                "Rendered reservation values and"
                                                        + " cars/drivers/customer-project delivery"
                                                        + " quantities and counts are verified for"
                                                        + " NetBased tax; other policies retain"
                                                        + " report-request checks"),
                                        "classes",
                                        result.stream()
                                                .flatMap(s -> s.getTests().stream())
                                                .flatMap(t -> t.getXmlClasses().stream())
                                                .map(XmlClass::getName)
                                                .distinct()
                                                .toList()))
                        .toString(2),
                StandardOpenOption.CREATE_NEW);
        return result;
    }

    static List<XmlClass> businessContracts(BusinessRunRequest request) {
        var classes = new ArrayList<XmlClass>();
        classes.add(new XmlClass("SuiteSupport.BusinessProfileVerificationTest"));
        switch (request.activity()) {
            case RESTAURANT -> {
                var invoice = new XmlClass("SpecialSalesTest.RestaurantInvoiceTest");
                invoice.setIncludedMethods(
                        new ArrayList<>(List.of(new XmlInclude("savesPaidExternalOrder"))));
                classes.add(invoice);
                classes.add(new XmlClass("SpecialSalesTest.RestaurantScreenAccessTest"));
                classes.add(new XmlClass("SpecialSalesTest.SelectedRestaurantPolicyTest"));
                if (request.tax() == TaxPolicy.NET_BASED && !request.additionalTax()) {
                    classes.add(new XmlClass("SpecialSalesTest.RestaurantDiscountReferenceTest"));
                    classes.add(
                            new XmlClass("SpecialSalesTest.RestaurantDiscountReportContentTest"));
                    classes.add(new XmlClass("SpecialSalesTest.TableQrReportContentTest"));
                }
                var tables = new XmlClass("CoverageTest.TablesCoverageTest");
                tables.setIncludedMethods(
                        new ArrayList<>(
                                List.of(
                                        new XmlInclude("createsAndReadsBackExactOwnedRecord"),
                                        new XmlInclude("editsOwnedRecordWithoutCreatingAnother"),
                                        new XmlInclude("cancelDeletionKeepsOwnedRecord"),
                                        new XmlInclude("confirmDeletionRemovesOwnedRecord"))));
                classes.add(tables);
                classes.add(new XmlClass("SpecialSalesTest.KitchenOrdersCoverageTest"));
                classes.add(new XmlClass("SpecialSalesTest.KitchenOrdersBoardTest"));
                classes.add(new XmlClass("SpecialSalesTest.KitchenOrdersBoardIdentityTest"));
                if (request.additionalTax()) classes.addAll(additionalTaxContracts(request));
            }
            case PUBLIC -> {
                classes.add(new XmlClass("Invoice.StocktakingAccountingTest"));
                classes.add(new XmlClass("Invoice.SalesFinalRoundingTest"));
                classes.add(new XmlClass("Invoice.SelectedBranchSalesPolicyTest"));
                classes.add(underReviewContracts());
                if (request.tax() == TaxPolicy.NET_BASED) {
                    classes.add(new XmlClass("Invoice.ItemStagnationReportContentTest"));
                    classes.add(new XmlClass("Invoice.CostCenterReportContentTest"));
                    classes.add(new XmlClass("Invoice.AdvanceConsumptionReportContentTest"));
                }
            }
            case CONSTRUCTION -> {
                classes.add(new XmlClass("Invoice.SalesFinalRoundingTest"));
                classes.add(new XmlClass("CoverageTest.ActivitySpecificScreenAccessTest"));
                classes.add(new XmlClass("Invoice.SelectedBranchSalesPolicyTest"));
                classes.add(new XmlClass("Invoice.ConstructionContractTest"));
                classes.add(new XmlClass("Invoice.ConstructionContractConversionTest"));
                classes.add(new XmlClass("Invoice.ConstructionContractLifecycleTest"));
                classes.add(new XmlClass("Invoice.ConstructionContractContentTest"));
                classes.add(new XmlClass("Invoice.ConstructionContractGuaranteeDiscountTest"));
            }
            case CAR_SHOWROOM -> {
                classes.add(new XmlClass("CoverageTest.CarColorsCoverageTest"));
                classes.add(new XmlClass("CoverageTest.CarColorsListValuesTest"));
                classes.add(new XmlClass("CoverageTest.ActivitySpecificScreenAccessTest"));
                classes.add(new XmlClass("CoverageTest.ActivityMasterLifecycleTest"));
                classes.add(new XmlClass("CoverageTest.CarShowroomDocumentColumnsTest"));
                classes.add(new XmlClass("CoverageTest.CarShowroomCatalogueTest"));
                if (request.tax() == TaxPolicy.NET_BASED)
                    classes.add(new XmlClass("Invoice.CarShowroomReportContentTest"));
                var showroom = new XmlClass("Invoice.CarShowroomSalesTest");
                if (request.tax() != TaxPolicy.NET_BASED)
                    showroom.setIncludedMethods(
                            BusinessLevelContracts.methods(showroom).stream()
                                    .filter(
                                            name ->
                                                    !name.equals(
                                                            "ownedChassisSalesReportMatchesSerialColorDateInvoicePriceAndTotals"))
                                    .map(XmlInclude::new)
                                    .toList());
                classes.add(showroom);
            }
            case CONCRETE -> {
                classes.add(new XmlClass("CoverageTest.ConcreteCarsCoverageTest"));
                classes.add(new XmlClass("CoverageTest.ConcreteCarDetailsTest"));
                classes.add(new XmlClass("CoverageTest.ConcreteCarMaintenanceTest"));
                classes.add(new XmlClass("CoverageTest.ConcreteDriverEditDetailsTest"));
                classes.add(new XmlClass("CoverageTest.ConcreteDriversCoverageTest"));
                classes.add(new XmlClass("CoverageTest.ConcreteDriverNatureTest"));
                classes.add(new XmlClass("CoverageTest.ConcreteProjectsCoverageTest"));
                classes.add(new XmlClass("CoverageTest.MaxTemperaturesCoverageTest"));
                classes.add(new XmlClass("CoverageTest.ConcreteCarsListValuesTest"));
                classes.add(new XmlClass("CoverageTest.ConcreteDriversListValuesTest"));
                classes.add(new XmlClass("CoverageTest.ConcreteProjectsListValuesTest"));
                classes.add(new XmlClass("CoverageTest.MaxTemperaturesListValuesTest"));
                classes.add(new XmlClass("CoverageTest.CastingTypesCoverageTest"));
                classes.add(new XmlClass("CoverageTest.CastingTypesListValuesTest"));
                classes.add(new XmlClass("CoverageTest.CementTypesCoverageTest"));
                classes.add(new XmlClass("CoverageTest.CementTypesListValuesTest"));
                classes.add(new XmlClass("CoverageTest.ActivitySpecificScreenAccessTest"));
                classes.add(new XmlClass("CoverageTest.ActivityMasterLifecycleTest"));
                classes.add(new XmlClass("Invoice.ConcreteStockJourneyTest"));
                classes.add(new XmlClass("Invoice.ConcreteDashboardContentTest"));
                classes.add(new XmlClass("Invoice.ConcreteDashboardQuantityTest"));
                classes.add(new XmlClass("Invoice.ConcreteBlockSystemTest"));
                classes.add(new XmlClass("CoverageTest.ConcreteReportRequestTest"));
                if (request.tax() == TaxPolicy.NET_BASED) {
                    classes.add(new XmlClass("Invoice.ConcreteReservationDeliveryTest"));
                    classes.add(new XmlClass("Invoice.ConcreteReservationReportTest"));
                    classes.add(new XmlClass("Invoice.ConcreteOperationalReportTest"));
                    classes.add(new XmlClass("Invoice.ReservationProgressReportContentTest"));
                }
                classes.add(underReviewContracts());
            }
        }
        return classes;
    }

    static List<XmlClass> additionalTaxContracts(BusinessRunRequest request) {
        var classes = new ArrayList<XmlClass>();

        classes.add(new XmlClass("SpecialSalesTest.RestaurantMinimumAdditionalTaxTest"));
        classes.add(new XmlClass("SpecialSalesTest.RestaurantAdditionalTaxBoundaryTest"));
        classes.add(new XmlClass("SpecialSalesTest.RestaurantAdditionalTaxOrderTest"));
        classes.add(new XmlClass("SpecialSalesTest.RestaurantAdditionalTaxReturnTest"));
        if (request.tax() == TaxPolicy.ITEM_BASED)
            classes.add(new XmlClass("SpecialSalesTest.RestaurantItemBasedAdditionalTaxTest"));
        else {
            var additional = new XmlClass("SpecialSalesTest.RestaurantAdditionalTaxSmokeTest");
            additional.setIncludedMethods(
                    new ArrayList<>(
                            List.of(
                                    new XmlInclude(
                                            "subjectItemAdditionalTaxMatchesIndependentOracle"),
                                    new XmlInclude(
                                            "mixedItemsExcludeNonSubjectItemFromAdditionalTax"))));
            if (request.discount() == DiscountLevel.TRANSACTION)
                additional
                        .getIncludedMethods()
                        .add(new XmlInclude("discountPrecedesAdditionalTax"));
            classes.add(additional);
            if (request.tax() == TaxPolicy.NET_BASED || request.tax() == TaxPolicy.PRICE_INCLUDED)
                classes.add(
                        new XmlClass("SpecialSalesTest.RestaurantAdditionalTaxReportContentTest"));
        }

        return classes;
    }

    private static XmlClass underReviewContracts() {
        var underReview = new XmlClass("Invoice.UnderReviewCoverageTest");
        underReview.setIncludedMethods(
                new ArrayList<>(
                        List.of(
                                new XmlInclude("savesUnderReviewWithoutPostingInventory"),
                                new XmlInclude("reopensSavedDocumentByCapturedId"))));
        return underReview;
    }
}

/* شرح الملف: يمنع نسبة أخطاء تجهيز تقارير خصم المطاعم أو فلاترها إلى عيب التطبيق المعروف، إلا بعد تطابق اسم الحالة ورسالة غياب الفاتورة المحفوظة. الحالات الأربع مرتبطة بمجموعة سبب واحدة. */
package Plugin_ERP.Util.Allur;

import org.testng.Assert;
import org.testng.annotations.Test;

public final class ReportSourceIssueClassificationTest {
    @Test
    public void advanceReportIssuesRequireExactCaseAndVerifiedMissingOrderSignature() {
        String[] methods = {
            "cashOrderShowsPaidAdvanceAndFullUnconsumedBalance",
            "conflictingCustomerExcludesPreviouslyVisibleCashOrder",
            "earlierEndDateExcludesPreviouslyVisibleCashOrder",
            "laterStartDateExcludesPreviouslyVisibleCashOrder"
        };
        for (int index = 0; index < methods.length; index++) {
            String method = "Invoice.AdvanceConsumptionReportContentTest." + methods[index];
            var issue =
                    ReportResultMetadata.knownIssue(
                            method,
                            "ADVANCE_CONSUMPTION_CASH_ORDER_MISSING: paid and customer verified");
            Assert.assertNotNull(issue);
            Assert.assertEquals(issue.getString("id"), "SALES-ADV-REPORT-00" + (index + 1));
            Assert.assertEquals(issue.getString("causeGroup"), "CASH_ORDER_ADVANCE_REPORT_MISSING");
            Assert.assertNull(
                    ReportResultMetadata.knownIssue(method, "معرف العميل المرسل غير صحيح"));
        }
        Assert.assertNull(
                ReportResultMetadata.knownIssue(
                        "other.method", "ADVANCE_CONSUMPTION_CASH_ORDER_MISSING:"));
    }

    @Test
    public void restaurantReportIssuesRequireExactMethodAndGuardedMissingInvoiceSignature() {
        String[] methods = {
            "selectedCustomerShowsClosedDiscountInvoiceAmountsAndTotals",
            "selectedDiscountTypeShowsItsClosedInvoice",
            "conflictingCustomerRemovesPreviouslyVisibleDiscountInvoice",
            "earlierEndDateRemovesPreviouslyVisibleDiscountInvoice"
        };
        for (int index = 0; index < methods.length; index++) {
            String method =
                    "SpecialSalesTest.RestaurantDiscountReportContentTest." + methods[index];
            var issue =
                    ReportResultMetadata.knownIssue(
                            method,
                            "RESTAURANT_DISCOUNT_REPORT_SAVED_INVOICE_MISSING: source and own"
                                    + " dealer verified");
            Assert.assertNotNull(issue);
            Assert.assertEquals(issue.getString("id"), "REST-REPORT-00" + (index + 1));
            Assert.assertEquals(
                    issue.getString("causeGroup"), "RESTAURANT_DISCOUNT_REPORT_SOURCE_MISSING");
            Assert.assertNull(
                    ReportResultMetadata.knownIssue(
                            method, "معرف عميل التجربة المرسل للتقرير مختلف"));
        }
        Assert.assertNull(
                ReportResultMetadata.knownIssue(
                        "other.method", "RESTAURANT_DISCOUNT_REPORT_SAVED_INVOICE_MISSING:"));
    }

    @Test
    public void carsSearchClassificationRequiresExactMethodAndGuardedIdleFilterEvidence() {
        String[] methods = {
            "exactNameSearchShowsOnlySelectedRecord",
            "missingNameSearchReturnsNoRecords",
            "clearingSearchRestoresBothRecordsWithCorrectCodes"
        };
        for (int index = 0; index < methods.length; index++) {
            String method = "CoverageTest.ConcreteCarsListValuesTest." + methods[index];
            var issue =
                    ReportResultMetadata.knownIssue(
                            method, "ACTIVITY_MASTER_SEARCH_FILTER_IGNORED: verified");
            Assert.assertNotNull(issue);
            Assert.assertEquals(issue.getString("id"), "CONCRETE-CAR-SEARCH-00" + (index + 1));
            Assert.assertEquals(
                    issue.getString("causeGroup"), "CONCRETE_CAR_NATIVE_SEARCH_IGNORED");
            Assert.assertNull(
                    ReportResultMetadata.knownIssue(method, "Search input was not available"));
            Assert.assertNull(
                    ReportResultMetadata.knownIssue(
                            method.replace("ConcreteCars", "CarColors"),
                            "ACTIVITY_MASTER_SEARCH_FILTER_IGNORED: verified"));
        }
    }

    @Test
    public void inheritedSearchUsesVerifiedConcreteClassWithoutChangingOriginalIdentity() {
        String method = "exactNameSearchShowsOnlySelectedRecord";
        var test =
                new io.qameta.allure.model.TestResult()
                        .setFullName("CoverageTest.ActivityNamedMasterListScenario." + method)
                        .setHistoryId("original-history")
                        .setLabels(
                                java.util.List.of(
                                        new io.qameta.allure.model.Label()
                                                .setName("testClass")
                                                .setValue(
                                                        "CoverageTest.ConcreteCarsListValuesTest")));
        Assert.assertEquals(
                ReportResultMetadata.issueMethod(test),
                "CoverageTest.ConcreteCarsListValuesTest." + method);
        Assert.assertEquals(
                test.getFullName(), "CoverageTest.ActivityNamedMasterListScenario." + method);
        Assert.assertEquals(test.getHistoryId(), "original-history");
        test.setLabels(
                java.util.List.of(
                        new io.qameta.allure.model.Label()
                                .setName("testClass")
                                .setValue("CoverageTest.ConcreteDriversListValuesTest")));
        Assert.assertEquals(
                ReportResultMetadata.knownIssue(
                                ReportResultMetadata.issueMethod(test),
                                "ACTIVITY_MASTER_SEARCH_FILTER_IGNORED:")
                        .getString("id"),
                "CONCRETE-DRIVER-SEARCH-001");
        test.setFullName("unrelated.Parent." + method);
        Assert.assertEquals(ReportResultMetadata.issueMethod(test), "unrelated.Parent." + method);
    }

    @Test
    public void driverAndProjectIssuesRequireTheirOwnCaseAndExactGuard() {
        var prefixes =
                java.util.Map.of(
                        "ConcreteDriversListValuesTest",
                        "CONCRETE-DRIVER-SEARCH-00",
                        "ConcreteProjectsListValuesTest",
                        "CONCRETE-PROJECT-SEARCH-00");
        String[] methods = {
            "exactNameSearchShowsOnlySelectedRecord",
            "missingNameSearchReturnsNoRecords",
            "clearingSearchRestoresBothRecordsWithCorrectCodes"
        };
        for (var entry : prefixes.entrySet())
            for (int index = 0; index < methods.length; index++) {
                String method = "CoverageTest." + entry.getKey() + "." + methods[index];
                var issue =
                        ReportResultMetadata.knownIssue(
                                method, "ACTIVITY_MASTER_SEARCH_FILTER_IGNORED:");
                Assert.assertNotNull(issue);
                Assert.assertEquals(issue.getString("id"), entry.getValue() + (index + 1));
                Assert.assertNull(ReportResultMetadata.knownIssue(method, "Input unavailable"));
            }
    }

    @Test
    public void sortIssueRequiresExactScreenCaseAndCompleteCodeSetGuard() {
        var prefixes =
                java.util.Map.of(
                        "ConcreteCarsListValuesTest",
                        "CONCRETE-CAR-SORT-00",
                        "ConcreteDriversListValuesTest",
                        "CONCRETE-DRIVER-SORT-00");
        String[] methods = {
            "ascendingCodeSortKeepsBothRecordsAndTheirCorrectColumns",
            "descendingCodeSortKeepsBothRecordsAndTheirCorrectColumns"
        };
        for (var entry : prefixes.entrySet())
            for (int index = 0; index < methods.length; index++) {
                String method = "CoverageTest." + entry.getKey() + "." + methods[index];
                var issue =
                        ReportResultMetadata.knownIssue(
                                method, "ACTIVITY_MASTER_SORT_ORDER_IGNORED:");
                Assert.assertNotNull(issue);
                Assert.assertEquals(issue.getString("id"), entry.getValue() + (index + 1));
                Assert.assertNull(ReportResultMetadata.knownIssue(method, "Missing owned records"));
                Assert.assertNull(
                        ReportResultMetadata.knownIssue(
                                method.replace(entry.getKey(), "CarColorsListValuesTest"),
                                "ACTIVITY_MASTER_SORT_ORDER_IGNORED:"));
            }
    }
}

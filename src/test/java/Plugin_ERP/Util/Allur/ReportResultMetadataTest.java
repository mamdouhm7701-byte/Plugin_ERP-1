/* شرح الملف: يثبت أن سياسات الضريبة تظهر منفصلة، وأن التقرير لا يحوّل الانتظار أو اختلاف القيم إلى عيب تطبيق بلا دليل. */
package Plugin_ERP.Util.Allur;

import io.qameta.allure.model.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public class ReportResultMetadataTest {
    @Test
    public void costCenterIssuesRequireExactViewAndVerifiedMissingAllocationSignature() {
        String[] methods = {
            "detailedAccountGroupingIncludesSavedAllocation",
            "totalAccountGroupingIncludesSavedAllocation",
            "detailedCenterGroupingIncludesSavedAllocation",
            "totalCenterGroupingIncludesSavedAllocation"
        };
        for (int index = 0; index < methods.length; index++) {
            String method = "Invoice.CostCenterReportContentTest." + methods[index];
            var issue =
                    ReportResultMetadata.knownIssue(
                            method,
                            "COST_CENTER_REPORT_SAVED_ALLOCATION_MISSING: source and filters"
                                    + " verified");
            Assert.assertNotNull(issue);
            Assert.assertEquals(issue.getString("id"), "ACC-COST-00" + (index + 1));
            Assert.assertEquals(
                    issue.getString("causeGroup"), "COST_CENTER_SAVED_ALLOCATION_MISSING");
            Assert.assertNull(ReportResultMetadata.knownIssue(method, "حساب التقرير المرسل مختلف"));
        }
        Assert.assertNull(
                ReportResultMetadata.knownIssue(
                        "other.method", "COST_CENTER_REPORT_SAVED_ALLOCATION_MISSING:"));
    }

    @Test
    public void tableQrIssueRequiresExactMethodAndRenderingErrorSignature() {
        String method =
                "SpecialSalesTest.TableQrReportContentTest.selectedTableNumberMatchesAndQrElementHasNoRenderingError";
        var issue =
                ReportResultMetadata.knownIssue(
                        method, "TABLE_QR_RENDERING_ERROR: selected table matched [#Error]");
        Assert.assertNotNull(issue);
        Assert.assertEquals(issue.getString("id"), "REST-QR-001");
        Assert.assertNull(ReportResultMetadata.knownIssue(method, "Owned table notes mismatch"));
        Assert.assertNull(
                ReportResultMetadata.knownIssue("other.method", "TABLE_QR_RENDERING_ERROR:"));
    }

    @Test
    public void restaurantDiscountIssueRequiresExactMethodAndPersistedReferenceSignature() {
        String method =
                "SpecialSalesTest.RestaurantDiscountReferenceTest.closedPaidRestaurantInvoicePreservesSelectedDiscountType";
        var issue =
                ReportResultMetadata.knownIssue(
                        method,
                        "RESTAURANT_CLOSED_DISCOUNT_REFERENCE_LOST: expected owned type found"
                                + " null");
        Assert.assertNotNull(issue);
        Assert.assertEquals(issue.getString("id"), "REST-DISCOUNT-001");
        Assert.assertNull(
                ReportResultMetadata.knownIssue(
                        method, "Selected discount type identity before closing"));
        Assert.assertNull(
                ReportResultMetadata.knownIssue(
                        "other.method", "RESTAURANT_CLOSED_DISCOUNT_REFERENCE_LOST:"));
    }

    @Test
    public void receiptSummaryIssueDoesNotClassifyGenericMissingReportCells() {
        String method =
                "StoreTest.WarehouseReportContentTest.receiptTotalCodeFilterMatchesItemUnitQuantityAndCostValue";
        var issue =
                ReportResultMetadata.knownIssue(
                        method,
                        "RECEIPT_TOTAL_SUPPLIER_CODES_BLANK: own receipt both columns blank");
        Assert.assertNotNull(issue);
        Assert.assertEquals(issue.getString("id"), "STORE-REPORT-001");
        Assert.assertNull(ReportResultMetadata.knownIssue(method, "يجب وجود خلية واحدة واضحة"));
        Assert.assertNull(
                ReportResultMetadata.knownIssue(
                        "other.method", "RECEIPT_TOTAL_SUPPLIER_CODES_BLANK:"));
    }

    @Test
    public void mainLedgerIssuesRequireGuardedChildMissingSignatureAndExactView() {
        var views =
                Map.of(
                        "detailedMainLedgerShowsPostedChildAndIndependentBalance",
                        "ACC-LEDGER-001",
                        "totalMainLedgerShowsPostedChildAndIndependentBalance",
                        "ACC-LEDGER-002");
        for (var view : views.entrySet()) {
            String method = "Invoice.MainLedgerReportContentTest." + view.getKey();
            var issue =
                    ReportResultMetadata.knownIssue(
                            method,
                            "MAIN_LEDGER_POSTED_CHILD_MISSING: standard ledger345 main missing");
            Assert.assertNotNull(issue);
            Assert.assertEquals(issue.getString("id"), view.getValue());
            Assert.assertNull(
                    ReportResultMetadata.knownIssue(method, "يجب أن يظهر صف بيانات واحد"));
        }
        Assert.assertNull(
                ReportResultMetadata.knownIssue(
                        "other.method", "MAIN_LEDGER_POSTED_CHILD_MISSING:"));
    }

    @Test
    public void zeroedExemptTaxReportRequiresExactGuardedSignature() {
        String method =
                "Invoice.SalesTaxReportContentTest.invoiceCodeFilterMatchesIndependentTaxMagnitudesAndTotals";
        var issue =
                ReportResultMetadata.knownIssue(
                        method, "TAX_REPORT_EXEMPT_AMOUNTS_ZERO: amount300 shown0");
        Assert.assertNotNull(issue);
        Assert.assertEquals(issue.getString("id"), "ACC-TAX-001");
        Assert.assertNull(
                ReportResultMetadata.knownIssue(method, "المبلغ غير مطابق: المتوقع300 الفعلي0"));
        Assert.assertNull(
                ReportResultMetadata.knownIssue("other.method", "TAX_REPORT_EXEMPT_AMOUNTS_ZERO:"));
    }

    @Test
    public void userSearchIssuesRequireTheCorrectFieldAndMethod() {
        var cases =
                Map.of(
                        "fullNameSearchShowsExactOwnedUserIdentityRoleAndStatus",
                        List.of("fullName", "USERS-SEARCH-001"),
                        "loginNameSearchExcludesTheOtherOwnedUser",
                        List.of("userName", "USERS-SEARCH-002"));
        for (var entry : cases.entrySet()) {
            String method = "CoverageTest.UsersListValuesTest." + entry.getKey();
            String signature =
                    "USERS_SEARCH_FIELD_IGNORED: المستخدم موجود في بيانات القائمة لكن البحث بقيمة"
                            + " حقل "
                            + entry.getValue().get(0)
                            + " الصحيحة لا يعرضه";
            var issue = ReportResultMetadata.knownIssue(method, signature);
            Assert.assertNotNull(issue);
            Assert.assertEquals(issue.getString("id"), entry.getValue().get(1));
            Assert.assertNull(
                    ReportResultMetadata.knownIssue(method, "لم يظهر المستخدم المطلوب وحده"));
            Assert.assertNull(ReportResultMetadata.knownIssue("other.method", signature));
        }
    }

    @Test
    public void posCreditIssueRequiresTheGuardedMethodAndSignature() {
        String method = "SpecialSalesTest.PointOfSaleTest.savesCreditAndDeductsStock";
        var issue =
                ReportResultMetadata.knownIssue(
                        method, "POS_CREDIT_BALANCE_UNCHANGED: expected115 actual0");
        Assert.assertNotNull(issue);
        Assert.assertEquals(issue.getString("id"), "POS-CREDIT-001");
        Assert.assertNull(
                ReportResultMetadata.knownIssue(method, "Owned customer balance did not reach115"));
        Assert.assertNull(
                ReportResultMetadata.knownIssue("other.method", "POS_CREDIT_BALANCE_UNCHANGED:"));
    }

    @Test
    public void purchaseReportIssueCannotClassifyAnUnrelatedAmountMismatch() {
        String method =
                "Purches.PurchaseReportContentTest.filteredReportMatchesSavedUntaxablePurchaseAndExcludesOtherSupplier";
        var issue =
                ReportResultMetadata.knownIssue(
                        method,
                        "تقرير مشتريات الأصناف أعاد ضريبة أو صافيًا يخالف فاتورة محفوظة بضريبة صفر"
                                + " لمورد وصنف غير ضريبيين؛ الكود 7");
        Assert.assertNotNull(issue);
        Assert.assertEquals(issue.getString("id"), "PURCH-REPORT-001");
        Assert.assertNull(
                ReportResultMetadata.knownIssue(
                        method, "المبلغ غير مطابق: المتوقع 300، الفعلي 345"));
        Assert.assertNull(
                ReportResultMetadata.knownIssue(
                        "other.method",
                        "تقرير مشتريات الأصناف أعاد ضريبة أو صافيًا يخالف فاتورة محفوظة بضريبة صفر"
                                + " لمورد وصنف غير ضريبيين"));
    }

    @Test
    public void damageListIssueRequiresItsSpecificPersistedButEmptyNotesEvidence() {
        var issue =
                ReportResultMetadata.knownIssue(
                        "StoreTest.StoreScenarioTest.SM_ListStructure",
                        "استعراض تسوية التالف يعرض ملاحظات فارغة رغم حفظها وقراءتها صحيحة لنفس كود"
                                + " السند");
        Assert.assertNotNull(issue);
        Assert.assertEquals(issue.getString("id"), "STORE-LIST-001");
        Assert.assertNull(
                ReportResultMetadata.knownIssue(
                        "StoreTest.StoreScenarioTest.SM_ListStructure",
                        "يجب ظهور عمود واحد واضح باسم الملاحظات"));
        Assert.assertNull(
                ReportResultMetadata.knownIssue(
                        "other.method",
                        "استعراض تسوية التالف يعرض ملاحظات فارغة رغم حفظها وقراءتها صحيحة لنفس كود"
                                + " السند"));
    }

    @Test
    public void receiptFilterIssueRequiresDiagnosedNullFilterAndExcludedCustomer() {
        String method =
                "FinancialMovementsTest.FinancialReportContentTest.filteredFinancialReportMatchesSavedMovementAndExcludesControl";
        String signature =
                "تقرير سند القبض تجاهل العميل الظاهر في الفلتر وأرسل dealerId=null ثم عرض عميل"
                        + " المقارنة";
        var issue = ReportResultMetadata.knownIssue(method, signature);
        Assert.assertNotNull(issue);
        Assert.assertEquals(issue.getString("id"), "FIN-REPORT-001");
        Assert.assertNull(ReportResultMetadata.knownIssue(method, "المبلغ غير مطابق"));
        Assert.assertNull(ReportResultMetadata.knownIssue("other.method", signature));
    }

    @Test
    public void costCenterNotesIssueRequiresItsExactDiagnosedReopenSignature() {
        String method = "CoverageTest.MasterCoverageScenario.savedNotesSurviveReopening";
        String signature =
                "ملاحظات مركز التكلفة فارغة بعد إعادة فتح نفس الكود رغم إرسالها في طلب الحفظ";
        var issue = ReportResultMetadata.knownIssue(method, signature);
        Assert.assertNotNull(issue);
        Assert.assertEquals(issue.getString("id"), "ACC-MASTER-001");
        Assert.assertNull(
                ReportResultMetadata.knownIssue(method, "ملاحظات السجل لم تظهر بعد إعادة فتحه"));
        Assert.assertNull(ReportResultMetadata.knownIssue("other.method", signature));
    }

    @Test
    public void accountNotesIssueDoesNotHideGenericLoadTimeoutsOrCostCenterIssues() {
        String method = "CoverageTest.MasterCoverageScenario.savedNotesSurviveReopening";
        var issue =
                ReportResultMetadata.knownIssue(
                        method,
                        "ملاحظات الحساب فارغة بعد إعادة فتح نفس الكود رغم إرسالها في طلب الحفظ");
        Assert.assertNotNull(issue);
        Assert.assertEquals(issue.getString("id"), "ACC-MASTER-002");
        Assert.assertNull(
                ReportResultMetadata.knownIssue(
                        method, "Authenticated branch profile is not ready"));
        Assert.assertEquals(
                ReportResultMetadata.knownIssue(
                                method,
                                "ملاحظات مركز التكلفة فارغة بعد إعادة فتح نفس الكود رغم إرسالها في"
                                        + " طلب الحفظ")
                        .getString("id"),
                "ACC-MASTER-001");
    }

    private TestResult result(String policy) {
        return new TestResult()
                .setHistoryId("same-method-and-arguments")
                .setFullName("SpecialSalesTest.SpecialInvoiceTaxReview.reviewSpecialInvoice")
                .setStatus(Status.PASSED)
                .setLabels(
                        new ArrayList<>(
                                List.of(
                                        new Label()
                                                .setName("review.scope")
                                                .setValue(
                                                        "taxPolicy=" + policy + ";additional=true"),
                                        new Label()
                                                .setName("testClass")
                                                .setValue(
                                                        "SpecialSalesTest.RestaurantInvoiceTaxReviewTest"))))
                .setParameters(
                        new ArrayList<>(
                                List.of(
                                        new Parameter().setName("arg0").setValue("تعديل"),
                                        new Parameter().setName("arg1").setValue("false"),
                                        new Parameter().setName("arg2").setValue("true"))));
    }

    @Test
    public void listenerIsAutomaticallyRegistered() {
        Assert.assertTrue(
                java.util.ServiceLoader.load(io.qameta.allure.listener.TestLifecycleListener.class)
                        .stream()
                        .anyMatch(p -> p.type() == ReportResultMetadata.class));
    }

    @Test
    public void separatesPoliciesButKeepsRealRetriesTogether() {
        var listener = new ReportResultMetadata();
        var net = result("NetBased");
        var item = result("ItemBased");
        var included = result("PriceIncluded");
        for (var r : List.of(net, item, included)) listener.beforeTestWrite(r);
        Assert.assertEquals(
                Set.of(net.getHistoryId(), item.getHistoryId(), included.getHistoryId()).size(), 3);
        var retry = result("NetBased");
        listener.beforeTestWrite(retry);
        Assert.assertEquals(net.getHistoryId(), retry.getHistoryId());
        listener.beforeTestWrite(net);
        Assert.assertEquals(net.getHistoryId(), retry.getHistoryId());
        Assert.assertTrue(net.getName().contains("ضريبة على الصافي"));
        Assert.assertTrue(net.getName().contains("سعر منخفض"));
        Assert.assertTrue(net.getDescription().contains("40.25"));
    }

    @Test
    public void knownTestExpectationDefectRequiresBothMethodAndSignature() {
        var test =
                result("ItemBased")
                        .setStatus(Status.FAILED)
                        .setStatusDetails(
                                new StatusDetails()
                                        .setMessage(
                                                "صافي الفاتورة غير مطابق: المتوقع 230.00، الفعلي"
                                                        + " 200"));
        new ReportResultMetadata().beforeTestWrite(test);
        Assert.assertTrue(
                test.getStatusDetails()
                        .getMessage()
                        .startsWith("KNOWN_BUG:REST-ADDITIONAL-EXEMPT-003"));
        Assert.assertTrue(
                test.getLabels().stream().anyMatch(l -> l.getValue().equals("عيب اختبار")));
        Assert.assertEquals(test.getStatus(), Status.FAILED);
        Assert.assertNull(
                ReportResultMetadata.knownIssue(
                        "other.method", "صافي الفاتورة غير مطابق: المتوقع 230.00، الفعلي 200"));
    }

    @Test
    public void timeoutStaysUnresolvedAndKeepsItsOriginalEvidence() {
        var test =
                result("PriceIncluded")
                        .setStatus(Status.BROKEN)
                        .setStatusDetails(
                                new StatusDetails()
                                        .setMessage("Expected condition failed: timeout")
                                        .setTrace("original trace"));
        new ReportResultMetadata().beforeTestWrite(test);
        Assert.assertTrue(
                test.getLabels().stream().anyMatch(l -> l.getValue().equals("يحتاج مراجعة")));
        Assert.assertEquals(test.getStatusDetails().getTrace(), "original trace");
        Assert.assertFalse(test.getStatusDetails().getMessage().contains("KNOWN_BUG"));
    }

    @Test
    public void incomeParentIssueRequiresVerifiedAggregationSignatureAndItsOwnMethod() {
        String method =
                "Invoice.FinancialStatementReportContentTest.incomeStatementRevenueParentEqualsOnlyItsOwnPostedChild";
        String message =
                "إجمالي حساب إيراد المبيعات الرئيسي في قائمة الدخل لا يساوي إيراد ابنه المرحل قبل"
                        + " الضريبة؛ المتوقع -300، الفعلي -60";
        Assert.assertEquals(
                ReportResultMetadata.knownIssue(method, message).getString("id"), "ACC-REPORT-001");
        Assert.assertNull(
                ReportResultMetadata.knownIssue(
                        method, "يجب أن تظهر خلية واحدة للقيمة لكن الصف لم يظهر"));
        Assert.assertNull(ReportResultMetadata.knownIssue("other.method", message));
        var test =
                result("NetBased")
                        .setFullName(method)
                        .setStatus(Status.FAILED)
                        .setStatusDetails(new StatusDetails().setMessage(message));
        new ReportResultMetadata().beforeTestWrite(test);
        Assert.assertTrue(
                test.getStatusDetails().getMessage().contains("KNOWN_BUG:ACC-REPORT-001"));
        Assert.assertTrue(
                test.getStatusDetails().getMessage().contains("OUTCOME:APPLICATION_DEFECT"));
        Assert.assertEquals(test.getStatus(), Status.FAILED);
    }

    @Test
    public void absentIncomeParentRequiresItsOwnVerifiedSignatureAndKeepsFailure() {
        String method =
                "Invoice.FinancialStatementReportContentTest.incomeStatementRevenueParentEqualsOnlyItsOwnPostedChild";
        String message =
                "قائمة الدخل لا تعرض حساب الإيراد الرئيسي المحفوظ رغم ظهور ابنه المرحل وإظهار"
                        + " الأرصدة الصفرية؛ الكود 71785357";
        Assert.assertEquals(
                ReportResultMetadata.knownIssue(method, message).getString("id"), "ACC-REPORT-002");
        Assert.assertNull(ReportResultMetadata.knownIssue("other.method", message));
        Assert.assertNull(ReportResultMetadata.knownIssue(method, "لم يظهر صف الحساب"));
        var test =
                result("NetBased")
                        .setFullName(method)
                        .setStatus(Status.FAILED)
                        .setStatusDetails(new StatusDetails().setMessage(message));
        new ReportResultMetadata().beforeTestWrite(test);
        Assert.assertTrue(
                test.getStatusDetails().getMessage().contains("KNOWN_BUG:ACC-REPORT-002"));
        Assert.assertTrue(
                test.getStatusDetails().getMessage().contains("OUTCOME:APPLICATION_DEFECT"));
        Assert.assertEquals(test.getStatus(), Status.FAILED);
    }
}

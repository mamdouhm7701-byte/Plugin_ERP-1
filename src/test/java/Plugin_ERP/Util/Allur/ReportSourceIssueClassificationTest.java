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
}

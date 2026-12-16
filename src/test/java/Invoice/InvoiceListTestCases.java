/* شرح الملف: اختبار قائمة فواتير المبيعات والتأكد من حفظ البيانات وظهور النتيجة المطلوبة.
 */
package Invoice;

import Plugin_ERP.System_Modules.Login.Invoice.InvoicListPage;
import io.qameta.allure.Story;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public class InvoiceListTestCases extends SalesListActions {
    InvoicListPage list() {
        return new InvoicListPage(driver);
    }

    Set<Object> first, remaining, all;

    void scoped(SalesTestData.Record... records) {
        page.slListScope(data.customer().name());
        Set<Object> expected = new HashSet<>();
        for (var r : records) expected.add(r.id());
        page.slWaitListIds(expected);
    }

    private Set<Object> paginationIds;
    private SalesTestData.Record paginationCustomer;

    @Override
    protected Set<Object> openPaginationDataset() {
        if (!SalesTestData.usesClassPaginationDataset()) return super.openPaginationDataset();

        if (paginationIds == null) {
            data.paginationFixtures(
                    () -> {
                        var ids = new HashSet<Object>();
                        for (int i = 0; i < 26; i++) ids.add(seed(i).id());
                        paginationCustomer = data.customer();
                        paginationIds = Set.copyOf(ids);
                        return null;
                    });
        }
        try {
            Assert.assertEquals(paginationIds.size(), 26);
            data.verifyDatasetInvoices(paginationCustomer, paginationIds);
        } catch (RuntimeException | AssertionError failure) {
            throw new AssertionError("dataset تلوّث", failure);
        }
        page.slListScope(paginationCustomer.name());
        return paginationIds;
    }

    void paged() {
        all = openPaginationDataset();
        list().setInvoicePageSize(25);
        new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(35))
                .until(
                        d ->
                                page.slListRows().size() == 25
                                        && page.slListRows().stream()
                                                .allMatch(r -> all.contains(r.get("id"))));
        first = ids();
        remaining = new HashSet<>(all);
        remaining.removeAll(first);
        Assert.assertEquals(remaining.size(), 1);
    }

    @Test
    @Story("فتح القائمة المفلترة بمستندات عميل الاختبار")
    public void BrowseInvoiceListShowsDefaultRows() {
        withReadOnlyInvoicePair(this::ownCustomerFilterReturnsOnlyOwnDocuments);
    }

    @Test
    @Story("التحقق من أعمدة جدول الفواتير وتطابق عدد خلايا الصفوف معها")
    public void InvoiceListTableShowsColumnsAndAlignedRows() {
        var a = seed(1);
        scoped(a);
        var rows = list().getVisibleInvoiceRows();
        Assert.assertFalse(rows.isEmpty());
        Assert.assertFalse(list().getInvoiceTableHeaders().isEmpty());
        Assert.assertTrue(
                rows.stream().allMatch(r -> r.size() == list().getInvoiceTableHeaders().size()));
    }

    @DataProvider
    public Object[][] notFoundInvoiceTextFilters() {
        return new Object[][] {
            {"رقم الجوال", "TC-FLT-003"},
            {"الملاحظات", "TC-FLT-010"},
            {"الكود", "TC-FLT-012"},
            {"رقم الطلب", "TC-FLT-014"}
        };
    }

    @Test(dataProvider = "notFoundInvoiceTextFilters")
    @Story("فلاتر النص غير المطابقة تعرض قائمة فارغة لكل حقل")
    public void NotFoundInvoiceTextFiltersShowEmptyState(String filter, String testCaseId) {
        var a = seed(1);
        scoped(a);
        String field =
                switch (filter) {
                    case "رقم الجوال" -> "phone";
                    case "الملاحظات" -> "notes";
                    case "رقم الطلب" -> "orderNumber";
                    default -> "filteredCode";
                };
        page.slListText(field, "QA-SL-NO-MATCH-" + UUID.randomUUID());
        page.slWaitListIds(Set.of());
        Assert.assertTrue(page.slListRows().isEmpty(), testCaseId);
    }

    @DataProvider
    public Object[][] existingInvoiceTextFilters() {
        return new Object[][] {{"الكود", new String[] {"الكود", "كود"}, "TC-FLT-011"}};
    }

    @Test
    @Story("البحث بجزء من الكود يعرض السجلات المطابقة فقط")
    public void PartialCodeFilterReturnsOnlyMatchingRows() {
        var a = seed(1);
        var b = seed(2);
        scoped(a, b);
        String code = data.read(a).get("code").toString();
        String otherCode = data.read(b).get("code").toString();
        String part = code.length() > 1 ? code.substring(0, code.length() - 1) : code;
        Set<Object> expected = new HashSet<>();
        if (code.contains(part)) expected.add(a.id());
        if (otherCode.contains(part)) expected.add(b.id());
        Assert.assertFalse(expected.isEmpty());
        page.slListText("filteredCode", part);
        verifySubmittedCodeFilter(part);
        var evidence =
                new org.json.JSONObject()
                        .put("filter", part)
                        .put(
                                "invoiceCodesById",
                                Map.of(a.id().toString(), code, b.id().toString(), otherCode))
                        .put("expectedIds", expected);
        try {
            page.slWaitListIds(expected);
            evidence.put("actualIds", ids());
        } catch (org.openqa.selenium.TimeoutException timeout) {
            try {
                evidence.put("actualIds", ids());
            } catch (RuntimeException diagnosticFailure) {
                timeout.addSuppressed(diagnosticFailure);
            }
            throw timeout;
        } finally {
            io.qameta.allure.Allure.addAttachment(
                    "Partial invoice code filter result",
                    "application/json",
                    evidence.toString(2),
                    ".json");
        }
    }

    @Test
    @Story("مسح الفلاتر يعيد مستندات عميل الاختبار")
    public void ResetInvoiceFiltersReturnsToDefaultResults() {
        withReadOnlyInvoicePair(this::clearingCodeRestoresOwnCustomerScope);
    }

    @Test
    @Story("تغيير فلتر مطبق يحدث نتائج القائمة")
    public void ChangingAppliedFilterRefreshesResults() {
        withReadOnlyInvoicePair(
                () -> {
                    var a = seed(1);
                    var b = seed(2);
                    scoped(a, b);
                    page.slListText("filteredCode", data.read(a).get("code").toString());
                    page.slWaitListIds(Set.of(a.id()));
                    page.slListText("filteredCode", data.read(b).get("code").toString());
                    page.slWaitListIds(Set.of(b.id()));
                });
    }

    @DataProvider
    public Object[][] invoicePageSizes() {
        return pageSizes();
    }

    @Test
    @Story("تعطيل زر السابق في أول صفحة")
    public void PreviousIsDisabledOnFirstInvoicePage() {
        if (!Boolean.getBoolean("tests.pagination.enabled"))
            throw new org.testng.SkipException(
                    "NOT_EXECUTED: مستبعد بقرار صاحب المشروع لتكلفة فحوص التنقل بين الصفحات؛"
                            + " لإعادته استخدم -Dtests.pagination.enabled=true");
        new InvoicePaginationChecks(this).PreviousIsDisabledOnFirstInvoicePage();
    }

    String codeFor(Object id) {
        return data.read(
                        new SalesTestData.Record(
                                "ItemTransactions-Sales", id, "QA-SL-reference", Map.of()))
                .get("code")
                .toString();
    }

    @Test
    @Story("مسح فلاتر النص وإعادة فتح القائمة يحافظان على النتائج")
    public void EmptyFiltersAndRefreshKeepInvoiceListHealthy() {
        withReadOnlyInvoicePair(
                () -> {
                    var a = seed(1);
                    var b = seed(2);
                    scoped(a, b);
                    page.slListText("notes", "");
                    page.slListText("filteredCode", "");
                    page.slWaitListIds(Set.of(a.id(), b.id()));
                    scoped(a, b);
                });
    }

    @Test
    @Story("إعادة تطبيق الفلتر بعد فتح القائمة تعطي نفس النتائج")
    public void RefreshAfterApplyingFilterKeepsAConsistentState() {
        withReadOnlyInvoicePair(
                () -> {
                    var a = seed(1);
                    var b = seed(2);
                    scoped(a, b);
                    String code = data.read(a).get("code").toString();
                    page.slListText("filteredCode", code);
                    page.slWaitListIds(Set.of(a.id()));
                    scoped(a, b);
                    page.slListText("filteredCode", code);
                    page.slWaitListIds(Set.of(a.id()));
                });
    }

    @Test
    @Story("ترتيب كود الفاتورة تصاعدياً وتنازلياً")
    public void SortingInvoiceCodeAscendingAndDescending() {
        new InvoiceSortingChecks(this).SortingInvoiceCodeAscendingAndDescending();
    }

    @Test
    @Story("ترتيب تاريخ الفاتورة تصاعدياً وتنازلياً")
    public void SortingByDateColumn() {
        new InvoiceSortingChecks(this).SortingByDateColumn();
    }

    @DataProvider
    public Object[][] invoiceDropdownFilters() {
        return new Object[][] {
            {"مندوب", "مندوب", new String[] {"مندوب", "اسم المندوب"}, "TC-FLT-007"},
            {"العميل", "العميل", new String[] {"المتعامل", "العميل", "اسم العميل"}, "TC-FLT-008"}
        };
    }

    @Test(dataProvider = "invoiceDropdownFilters")
    @Story("اختيار عميل أو مندوب الاختبار من فلاتر القائمة")
    public void InvoiceDropdownFilterCanSelectAnExistingOption(
            String filterLabel, String column, String[] headerAliases, String testCaseId) {
        var a = seed(1);
        scoped(a);
        page.slChoose(
                filterLabel,
                filterLabel.equals("مندوب") ? data.agent().name() : data.customer().name());
        page.slWaitListIds(Set.of(a.id()));
        Assert.assertEquals(page.slListRows().size(), 1, testCaseId);
    }

    @DataProvider
    public Object[][] invoicePaymentStatuses() {
        return new Object[][] {
            {"مدفوع", "TC-FLT-019"}, {"غير مدفوع", "TC-FLT-020"}, {"مدفوع جزئي", "TC-FLT-021"}
        };
    }

    @Test(dataProvider = "invoicePaymentStatuses")
    @Story("فلتر حالة الدفع يعرض المستند المطابق للمبلغ المدفوع")
    public void PaymentStatusFilterShowsOnlySelectedStatus(String status, String testCaseId) {
        var unpaid = seed(1);
        var paid =
                new SalesSeedInvoices(data)
                        .forList(
                                2, "Sales", seedDate, "1", data.read(unpaid).get("net").toString());
        var partial = new SalesSeedInvoices(data).forList(3, "Sales", seedDate, "1", "40");
        scoped(unpaid, paid, partial);
        String value = status.equals("مدفوع") ? "2" : status.equals("غير مدفوع") ? "0" : "1";
        page.slListRadio("status", value);
        page.slWaitListIds(
                Set.of(
                        value.equals("2")
                                ? paid.id()
                                : value.equals("0") ? unpaid.id() : partial.id()));
        Assert.assertEquals(page.slListRows().size(), 1, testCaseId);
    }

    @Test
    @Story("إعادة حالة الدفع إلى الكل تسترجع جميع الحالات")
    public void PaymentStatusAllRestoresUnrestrictedResults() {
        paymentStatusesMatchOwnedAmounts();
    }

    @Test
    @Story("فلترة نوع الحركة ثم استعادة جميع الأنواع")
    public void InvoiceMovementTypeCanBeFilteredAndResetToAll() {
        documentTypeFilterSeparatesOwnedSalesDocuments();
    }

    @Test
    @Story("قبول نطاق تاريخ صحيح يشمل يوماً واحداً")
    public void ValidAndSingleDayInvoiceDateRangesAreAccepted() {
        singleDayDateRangeKeepsOwnDocuments();
    }

    @Test
    @Story("نطاق تاريخ السنة يعرض فاتورة الاختبار")
    public void BroadValidInvoiceDateRangeKeepsTheInvoiceListAvailable() {
        var a = seed(1);
        scoped(a);
        list().setInvoiceTextFilter("من تاريخ", seedDate.substring(0, 4) + "-01-01");
        list().setInvoiceTextFilter("الي تاريخ", seedDate.substring(0, 4) + "-12-31");
        page.slWaitListIds(Set.of(a.id()));
    }

    @Test
    @Story("نطاق تاريخ معكوس يعرض تحققاً أو قائمة فارغة دون نتائج مضللة")
    public void InvalidInvoiceDateRangeDoesNotReturnMisleadingRows() {
        new InvoiceSortingChecks(this).InvalidInvoiceDateRangeDoesNotReturnMisleadingRows();
    }

    @Test
    @Story("نطاق تاريخ بلا سجلات يمسح الصفوف القديمة")
    public void DateRangeWithoutRecordsShowsNoStaleRows() {
        dateRangeWithoutOwnRecordsClearsStaleRows();
    }

    @Test
    @Story("دمج فلتر الملاحظات والترتيب يحافظ على شرط الفلترة")
    public void CombinedInvoiceFiltersAndSortingKeepBothConditions() {
        withReadOnlyInvoicePair(
                () -> {
                    var a = seed(1);
                    var b = seed(2);
                    scoped(a, b);
                    page.slListText("notes", a.name());
                    page.slWaitListIds(Set.of(a.id()));
                    list().sortInvoiceColumn("الكود", false);
                    page.slWaitListIds(Set.of(a.id()));
                });
    }

    @Test
    @Story("دمج الكود والتاريخ يعرض الفاتورة المطابقة فقط")
    public void CombinedCodeAndDateFilterReturnsOnlyMatchingCode() {
        withReadOnlyInvoicePair(
                () -> {
                    var a = seed(1);
                    var b = seed(2);
                    scoped(a, b);
                    list().setInvoiceTextFilter("من تاريخ", seedDate);
                    list().setInvoiceTextFilter("الي تاريخ", seedDate);
                    page.slListText("filteredCode", data.read(a).get("code").toString());
                    page.slWaitListIds(Set.of(a.id()));
                });
    }

    @Test
    @Story("فلاتر متعارضة تعرض قائمة فارغة")
    public void ConflictingInvoiceFiltersShowNoResults() {
        withReadOnlyInvoicePair(
                () -> {
                    var a = seed(1);
                    var b = seed(2);
                    scoped(a, b);
                    page.slListText("filteredCode", data.read(a).get("code").toString());
                    page.slListText("notes", b.name());
                    page.slWaitListIds(Set.of());
                });
    }

    @Test
    @Story("تصدير فواتير الاختبار إلى ملف PDF فعلي")
    public void ExportInvoiceListToPdf() {
        export("pdf");
    }

    @Test
    @Story("تصدير فواتير الاختبار إلى ملف Excel فعلي")
    public void ExportInvoiceListToExcel() {
        export("excel");
    }
}

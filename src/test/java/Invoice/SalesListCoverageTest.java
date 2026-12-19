/* شرح الملف: اختبارات استعراض المبيعات: البحث بالكود الكامل يعرض مستند الاختبار المطابق؛ تصدير
 * النتائج المفلترة إلى ملف Excel فعلي؛ مسح فلتر الكود يعيد جميع مستندات عميل الاختبار؛ نطاق تاريخ
 * بلا مستندات يمسح النتائج السابقة؛ فلتر نوع المستند يفصل أنواع مستندات المبيعات.
 */
package Invoice;

import io.qameta.allure.Description;
import io.qameta.allure.Story;
import java.util.Set;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

public final class SalesListCoverageTest extends SalesListActions {
    @Test
    @Story("معاينة الفاتورة من صف الاستعراض تفتح الفاتورة المطلوبة")
    public void previewOpensTheSelectedOwnedInvoice() {
        var invoice = seed(1);
        selectOwnedRow(invoice);
        clickRowAction(invoice, "button[data-action-type='preview']");
        await().until(ExpectedConditions.urlContains("/edit/" + invoice.id()));
        await().until(
                        d -> {
                            var document = page.slDocument();
                            return document != null && invoice.name().equals(document.get("notes"));
                        });
        Assert.assertEquals(page.slDocument().get("dealerId"), data.customer().id());
        Assert.assertFalse(page.slHasDocumentSaveAction(), "الفاتورة المحفوظة للعرض فقط");
    }

    @Test
    @Story("زر المرتجع في الصف يربط المسودة بالفاتورة المختارة")
    public void returnActionKeepsTheSelectedInvoiceAsSource() {
        var invoice = seed(1);
        seed(2);
        selectOwnedRow(invoice);
        clickRowAction(invoice, "button[data-action-type='edit']:has(svg.feather-refresh-cw)");
        await().until(ExpectedConditions.urlContains("return-sales/new"));
        await().until(
                        d -> {
                            var document = page.slDocument();
                            return document != null
                                    && invoice.id().equals(document.get("sourceTransactionId"))
                                    && document.get("lines") instanceof java.util.List<?> lines
                                    && !lines.isEmpty();
                        });
        Assert.assertEquals(page.slDocument().get("dealerId"), data.customer().id());
    }

    @Test
    @Story("إلغاء حذف أمر البيع من الاستعراض يبقي الصف والمستند")
    public void cancellingOrderDeletionFromListKeepsTheOrder() {
        var invoice = seed(1);
        var order = new SalesSeedInvoices(data).forList(2, "SalesOrder", seedDate, "1", "0");
        selectOwnedRow(order);
        clickRowAction(order, "button[data-action-type='delete']");
        await().until(ExpectedConditions.elementToBeClickable(By.cssSelector(".swal2-cancel")))
                .click();
        await().until(
                        ExpectedConditions.invisibilityOfElementLocated(
                                By.cssSelector(".swal2-popup")));
        page.slWaitListIds(Set.of(order.id()));
        Assert.assertEquals(data.read(order).get("notes"), order.name());
        Assert.assertEquals(data.read(invoice).get("notes"), invoice.name());
    }

    @Test
    @Story("فتح أمر البيع من صفه يعرض نفس الأمر القابل للتعديل")
    public void editActionOpensTheSelectedOwnedOrder() {
        seed(1);
        var order = new SalesSeedInvoices(data).forList(2, "SalesOrder", seedDate, "1", "0");
        selectOwnedRow(order);
        clickRowAction(order, "button[data-action-type='edit']:has(svg.feather-edit)");
        await().until(ExpectedConditions.urlContains("/edit/" + order.id()));
        await().until(
                        d -> {
                            var document = page.slDocument();
                            return document != null && order.name().equals(document.get("notes"));
                        });
        Assert.assertEquals(page.slDocument().get("dealerId"), data.customer().id());
        await().withMessage("Owned order did not expose its save action")
                .until(d -> page.slHasDocumentSaveAction());
    }

    @Test
    @Story("تأكيد حذف أمر البيع يزيل الأمر المحدد فقط من الاستعراض")
    public void confirmingOrderDeletionFromListRemovesOnlyTheOrder() {
        var invoice = seed(1);
        var order = new SalesSeedInvoices(data).forList(2, "SalesOrder", seedDate, "1", "0");
        selectOwnedRow(order);
        clickRowAction(order, "button[data-action-type='delete']");
        await().until(ExpectedConditions.elementToBeClickable(By.cssSelector(".swal2-confirm")))
                .click();
        await().until(d -> data.read(order) == null);
        page.slDismiss();
        page.slWaitListIds(Set.of());
        Assert.assertEquals(data.read(invoice).get("notes"), invoice.name());
    }

    private void selectOwnedRow(SalesTestData.Record record) {
        page.slListScope(data.customer().name());
        page.slListRadio("type", record.endpoint().endsWith("SalesOrder") ? "salesOrder" : "sales");
        page.slListText("filteredCode", data.read(record).get("code").toString());
        page.slWaitListIds(Set.of(record.id()));
    }

    @Test
    @Story("صف فاتورة من غير مرفق يعرض علامة المجلد الفارغ")
    @Description(
            "جهّز فاتورة من غير ملف مرفق. افتح الاستعراض وحددها بالكود، ثم تأكد من ظهور علامة عدم"
                    + " وجود مرفق في صفها.")
    public void invoiceWithoutAttachmentShowsEmptyFolder() {
        var invoice = seed(1);
        Assert.assertNull(data.read(invoice).get("attachmentUrl"), "الفاتورة التجريبية بلا مرفق");
        selectOwnedRow(invoice);
        await().until(
                        ExpectedConditions.visibilityOfElementLocated(
                                rowAction(
                                        invoice,
                                        "button[data-action-type='download'] svg.feather-folder")));
    }

    @Test
    @Story("طباعة الفاتورة من الاستعراض تعرض مستند التجربة")
    public void printActionShowsTheSelectedOwnedInvoice() {
        var invoice = seed(1);
        selectOwnedRow(invoice);
        String main = page.slWindowHandle();
        String customerName = data.customer().name();
        clickRowAction(invoice, "button:has(svg.feather-printer)");
        page.slVerifyPrintedReport(
                main,
                data.itemInPrimaryStore().name(),
                () -> page.AssertTextInReport(customerName));
        page.slWaitListIds(Set.of(invoice.id()));
    }

    private void clickRowAction(SalesTestData.Record record, String action) {
        await().until(ExpectedConditions.elementToBeClickable(rowAction(record, action))).click();
    }

    private By rowAction(SalesTestData.Record record, String action) {
        String id = record.id().toString();
        Assert.assertTrue(id.matches("[A-Za-z0-9-]+"), "معرف مستند غير صالح");
        return By.cssSelector("tr[id='mainTable__row_" + id + "'] " + action);
    }

    private WebDriverWait await() {
        return new WebDriverWait(driver, java.time.Duration.ofSeconds(25));
    }

    @Test
    @Story("مسح فلتر الملاحظات يعيد فواتير العميل بعد نتيجة خالية")
    @Description(
            "جهّز فاتورتين لنفس العميل. ابحث بملاحظات الأولى ثم بملاحظات غير موجودة. امسح البحث"
                    + " وراجع القيم في الصفين بعد رجوعهما.")
    public void clearingNotesRestoresBothOwnedInvoices() {
        withReadOnlyInvoicePair(
                () -> {
                    var first = seed(1);
                    var second = seed(2);
                    page.slListScope(data.customer().name());
                    page.slListText("notes", first.name());
                    page.slWaitListIds(Set.of(first.id()));
                    verifyDisplayed(first, "0");
                    page.slListText("notes", first.name() + "-missing");
                    page.slWaitListIds(Set.of());
                    page.slListText("notes", "");
                    page.slWaitListIds(Set.of(first.id(), second.id()));
                    verifyDisplayed(first, "0");
                    verifyDisplayed(second, "0");
                });
    }

    @Test
    @Story("الجمع بين الكود والملاحظات يستبعد المستندات المتعارضة")
    @Description(
            "جهّز فاتورتين لنفس العميل. اختر كود الأولى وملاحظات الثانية وتأكد من خلو النتائج، ثم"
                    + " استبدل الملاحظات بملاحظات الأولى وطابق بياناتها.")
    public void conflictingCodeAndNotesRecoverWhenBothMatch() {
        withReadOnlyInvoicePair(
                () -> {
                    var first = seed(1);
                    var second = seed(2);
                    page.slListScope(data.customer().name());
                    page.slListText("filteredCode", data.read(first).get("code").toString());
                    page.slWaitListIds(Set.of(first.id()));
                    page.slListText("notes", second.name());
                    page.slWaitListIds(Set.of());
                    page.slListText("notes", first.name());
                    page.slWaitListIds(Set.of(first.id()));
                    verifyDisplayed(first, "0");
                });
    }

    @DataProvider
    @Override
    public Object[][] pageSizes() {
        return super.pageSizes();
    }

    @Test
    @Story("فلتر العميل يعرض مستندات عميل الاختبار فقط")
    @Override
    public void ownCustomerFilterReturnsOnlyOwnDocuments() {
        withReadOnlyInvoicePair(super::ownCustomerFilterReturnsOnlyOwnDocuments);
    }

    @Test
    @Story("البحث بالكود الكامل يعرض مستند الاختبار المطابق")
    @Override
    public void exactCodeFilterFindsOwnedDocument() {
        withReadOnlyInvoicePair(super::exactCodeFilterFindsOwnedDocument);
    }

    @Test
    @Story("البحث بالملاحظات يعرض مستند الاختبار المطابق")
    @Override
    public void notesFilterFindsOwnedDocument() {
        withReadOnlyInvoicePair(super::notesFilterFindsOwnedDocument);
    }

    @Test
    @Story("البحث بكود غير موجود يعرض قائمة فارغة")
    @Override
    public void unmatchedCodeShowsNoOwnDocuments() {
        super.unmatchedCodeShowsNoOwnDocuments();
    }

    @Test
    @Story("ترتيب الكود يحافظ على مستندات الاختبار")
    @Override
    public void sortingCodeKeepsOwnedRecords() {
        withReadOnlyInvoicePair(super::sortingCodeKeepsOwnedRecords);
    }

    @Test
    @Story("مسح فلتر الكود يعيد جميع مستندات عميل الاختبار")
    @Override
    public void clearingCodeRestoresOwnCustomerScope() {
        withReadOnlyInvoicePair(super::clearingCodeRestoresOwnCustomerScope);
    }

    @Test
    @Story("تصدير النتائج المفلترة إلى ملف Excel فعلي")
    @Override
    public void exportsOwnFilteredListToExcel() {
        super.exportsOwnFilteredListToExcel();
    }

    @Test
    @Story("تصدير النتائج المفلترة إلى ملف PDF فعلي")
    @Override
    public void exportsOwnFilteredListToPdf() {
        super.exportsOwnFilteredListToPdf();
    }

    @Test
    @Story("فلتر المندوب يعرض مستندات مندوب الاختبار فقط")
    @Override
    public void ownedAgentFilterKeepsOnlyOwnDocuments() {
        super.ownedAgentFilterKeepsOnlyOwnDocuments();
    }

    @Test
    @Story("فلاتر حالة الدفع تطابق المستندات المدفوعة والجزئية وغير المدفوعة")
    @Override
    public void paymentStatusesMatchOwnedAmounts() {
        super.paymentStatusesMatchOwnedAmounts();
    }

    @Test
    @Story("فلتر نوع المستند يفصل أنواع مستندات المبيعات")
    @Override
    public void documentTypeFilterSeparatesOwnedSalesDocuments() {
        super.documentTypeFilterSeparatesOwnedSalesDocuments();
    }

    @Test
    @Story("فلتر تاريخ يوم واحد يعرض مستندات الاختبار في هذا اليوم")
    @Override
    public void singleDayDateRangeKeepsOwnDocuments() {
        super.singleDayDateRangeKeepsOwnDocuments();
    }

    @Test
    @Story("نطاق تاريخ بلا مستندات يمسح النتائج السابقة")
    @Override
    public void dateRangeWithoutOwnRecordsClearsStaleRows() {
        super.dateRangeWithoutOwnRecordsClearsStaleRows();
    }

    private void combineIdentity(String filter, String storedKey, String first, String second) {
        String day = page.slListFixtureDate();
        var seeds = new SalesSeedInvoices(data);
        var a = seeds.filtered(1, day, storedKey, first);
        var b = seeds.filtered(2, day, storedKey, second);
        var saved = data.read(a);
        org.testng.Assert.assertEquals(String.valueOf(saved.get(storedKey)), first);
        org.testng.Assert.assertEquals(String.valueOf(data.read(b).get(storedKey)), second);
        page.slListScope(data.customer().name());
        page.slWaitListIds(java.util.Set.of(a.id(), b.id()));
        page.slListText("filteredCode", saved.get("code").toString());
        page.slWaitListIds(java.util.Set.of(a.id()));
        page.slListText(filter, second);
        page.slWaitListIds(java.util.Set.of());
        page.slListText(filter, first);
        Assert.assertEquals(
                new Plugin_ERP.System_Modules.Login.Coverage.ScreenPage(driver)
                        .value(By.cssSelector("input[name=" + filter + "]")),
                first);
        try {
            page.slWaitListIds(java.util.Set.of(a.id()));
        } catch (org.openqa.selenium.TimeoutException ex) {
            throw new AssertionError(
                    "Stored "
                            + storedKey
                            + " and UI "
                            + filter
                            + " match; rows="
                            + page.slListRows().size()
                            + ", code retained="
                            + saved.get("code")
                                    .toString()
                                    .equals(
                                            driver.findElement(
                                                            By.cssSelector(
                                                                    "input[name=filteredCode]"))
                                                    .getDomProperty("value")),
                    ex);
        }
        page.slListText(filter, "");
        page.slWaitListIds(java.util.Set.of(a.id()));
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("الجمع بين كود الفاتورة ورقم الطلب")
    @io.qameta.allure.Description(
            "SL-GAP-07 | تخلو القائمة عند التعارض، ثم تظهر الفاتورة الأولى وحدها عند التطابق وتظل"
                    + " وحدها بعد مسح الحقل لأن الكود ما زال مطبقًا.")
    public void orderNumberAndCodeRecoverAfterConflict() {
        combineIdentity("orderNumber", "orderNumber", "73101", "73102");
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("الجمع بين كود الفاتورة ورقم الجوال")
    @io.qameta.allure.Description(
            "SL-GAP-08 | تخلو القائمة عند التعارض، ثم تظهر الفاتورة الأولى وحدها عند التطابق وتظل"
                    + " وحدها بعد مسح الحقل لأن الكود ما زال مطبقًا.")
    public void phoneAndCodeRecoverAfterConflict() {
        combineIdentity("phone", "dealerPhone", "0507100001", "0507100002");
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("تغيير الفترة المختصرة من ٣٠ يومًا إلى ٧ أيام ثم استعادتها")
    @io.qameta.allure.Description(
            "SL-GAP-27 | تظهر الفاتورتان أولًا، ثم تظهر الأحدث فقط، ثم تعود الفاتورتان دون تكرار.")
    public void periodShortcutsRestoreListInvoices() {

        var today = java.time.LocalDate.now();
        var seeds = new SalesSeedInvoices(data);
        var recent = seeds.forList(1, "Sales", today.minusDays(2).toString(), "1", "0");
        var older = seeds.forList(2, "Sales", today.minusDays(15).toString(), "2", "0");
        page.slListScope(data.customer().name());
        for (int days : new int[] {30, 7, 30}) {
            Plugin_ERP.System_Modules.Login.Coverage.SalesPeriodShortcut.choose(driver, days);
            page.slApplyListFilters();
            page.slWaitListIds(
                    days == 7
                            ? java.util.Set.of(recent.id())
                            : java.util.Set.of(recent.id(), older.id()));
        }
    }
}

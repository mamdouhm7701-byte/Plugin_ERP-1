/* شرح الملف: اختبارات استعراض المشتريات: البحث بالكود الكامل يعرض الفاتورة المطابقة فقط؛ تصدير
 * فواتير مورد الاختبار إلى ملف Excel فعلي؛ مسح فلتر الكود يعيد جميع مستندات مورد الاختبار؛ دمج
 * فلاتر الكود والمرجع المتعارضة يعرض قائمة فارغة؛ نطاق تاريخ يوم واحد يعرض فاتورة الاختبار ثم نطاق
 * خال يمسحها.
 */
package Purches;

import Plugin_ERP.Util.DisplayedTableRow;

import io.qameta.allure.*;

import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.*;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;

@Epic("Web Cloud")
@Feature("قائمة المشتريات")
public final class PurchaseListCoverageTest extends PurchaseScenarioTest {
    protected PurchaseDocumentKind kind() {
        return PurchaseDocumentKind.INVOICE;
    }

    private String date;
    private String browsePairDate;

    @BeforeMethod(alwaysRun = true)
    public void resetPurchaseListDate() {
        date = null;
    }

    private PurchaseTestData.Record seed(int index) {
        if (date == null) date = page.puListFixtureDate();
        return data.seedPurchase(index, "Purchases", date, "1", "0");
    }

    private void scope(PurchaseTestData.Record... docs) {
        page.puListScope(data.supplier().name());
        page.puWaitListIds(
                new HashSet<>(Arrays.stream(docs).map(PurchaseTestData.Record::id).toList()));
    }

    private void withBrowsePair(
            java.util.function.BiConsumer<PurchaseTestData.Record, PurchaseTestData.Record>
                    checks) {
        if (PurchaseTestData.usesClassBrowsePair()) {
            if (browsePairDate == null) browsePairDate = page.puListFixtureDate();
            date = browsePairDate;
        }
        data.withBrowsePairFixtures(
                () -> {
                    var a = seed(1);
                    var b = seed(2);
                    data.verifyBrowsePair(a, b);
                    scope(a, b);
                    checks.accept(a, b);
                    data.verifyBrowsePair(a, b);
                });
    }

    @Test
    @Story("فلتر المورد يعرض مستندات مورد الاختبار فقط")
    public void supplierFilterIsOwned() {
        withBrowsePair(
                (a, b) -> {
                    Assert.assertEquals(page.puListRows().size(), 2);
                    verifyDisplayed(a);
                    verifyDisplayed(b);
                });
    }

    @Test
    @Story("البحث بالكود الكامل يعرض الفاتورة المطابقة فقط")
    public void exactCodeFilter() {
        withBrowsePair(
                (a, b) -> {
                    page.puListText("filteredCode", data.read(a).get("code").toString());
                    page.puWaitListIds(Set.of(a.id()));
                    verifyDisplayed(a);
                });
    }

    @Test
    @Story("البحث بالمرجع يعرض فاتورة الاختبار المطابقة فقط")
    public void referenceFilter() {
        withBrowsePair(
                (a, b) -> {
                    page.puListText("reference", a.values().get("referenceNumber").toString());
                    page.puWaitListIds(Set.of(a.id()));
                    verifyDisplayed(a);
                });
    }

    @Test
    @Story("البحث بكود غير موجود يمسح النتائج السابقة")
    public void unmatchedCodeClearsRows() {
        var a = seed(1);
        scope(a);
        page.puListText("filteredCode", "QA-PU-NONE-" + UUID.randomUUID());
        page.puWaitListIds(Set.of());
    }

    @Test
    @Story("مسح فلتر الكود يعيد جميع مستندات مورد الاختبار")
    public void clearCodeRestoresSupplierScope() {
        withBrowsePair(
                (a, b) -> {
                    page.puListText("filteredCode", data.read(a).get("code").toString());
                    page.puWaitListIds(Set.of(a.id()));
                    verifyDisplayed(a);
                    page.puListText("filteredCode", "");
                    page.puWaitListIds(Set.of(a.id(), b.id()));
                    verifyDisplayed(a);
                    verifyDisplayed(b);
                });
    }

    @DataProvider
    public Object[][] sizes() {
        return new Object[][] {{25}, {50}, {100}, {500}};
    }

    @Test
    @Story("الترتيب تصاعدياً وتنازلياً يحافظ على مستندات مورد الاختبار")
    @Description(
            "اعرض فاتورتين لمورد الاختبار. رتب حسب الكود وتأكد أن الأصغر يظهر أولًا، ثم اعكس"
                    + " الترتيب وتأكد أن الأكبر يظهر أولًا دون تغيير بيانات أي صف.")
    public void sortKeepsOwnedDocuments() {
        withBrowsePair(
                (a, b) -> {
                    var codes =
                            java.util.stream.Stream.of(a, b)
                                    .map(record -> data.read(record).get("code").toString())
                                    .sorted(Comparator.comparing(BigDecimal::new))
                                    .toList();
                    Assert.assertNotEquals(
                            codes.getFirst(), codes.getLast(), "أكواد فواتير الاختبار مختلفة");
                    page.puSort("الكود", true);
                    verifyDisplayedCodeOrder(codes);
                    page.puSort("الكود", false);
                    verifyDisplayedCodeOrder(codes.reversed());
                    page.puWaitListIds(Set.of(a.id(), b.id()));
                    verifyDisplayed(a);
                    verifyDisplayed(b);
                });
    }

    private void verifyDisplayedCodeOrder(List<String> expected) {
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .withMessage("ترتيب الأكواد المعروض لا يطابق المطلوب: " + expected)
                .until(
                        d -> {
                            var rows = DisplayedTableRow.visibleRows(d, "الكود");
                            return rows != null
                                    && rows.stream()
                                            .map(row -> row.get("الكود"))
                                            .toList()
                                            .equals(expected);
                        });
    }

    @Test
    @Story("تعارض الكود والمرجع يخفي الفواتير ومسح التعارض يعيد النتائج الصحيحة")
    public void conflictingFiltersAreEmpty() {
        withBrowsePair(
                (a, b) -> {
                    page.puListText("filteredCode", data.read(a).get("code").toString());
                    page.puListText("reference", b.values().get("referenceNumber").toString());
                    page.puWaitListIds(Set.of());
                    page.puListText("reference", "");
                    page.puWaitListIds(Set.of(a.id()));
                    verifyDisplayed(a);
                    page.puListText("filteredCode", "");
                    page.puWaitListIds(Set.of(a.id(), b.id()));
                    verifyDisplayed(a);
                    verifyDisplayed(b);
                });
    }

    @Test
    @Story("تغيير فترة المشتريات يخفي الفاتورة ثم يعيدها عند استعادة يومها")
    public void dateRangeDoesNotLeaveStaleRows() {
        var a = seed(1);
        scope(a);
        page.puListText("fromDate", date);
        page.puListText("toDate", date);
        page.puWaitListIds(Set.of(a.id()));
        verifyDisplayed(a);
        String before = java.time.LocalDate.parse(date).minusDays(1).toString();
        page.puListText("fromDate", before);
        page.puListText("toDate", before);
        page.puWaitListIds(Set.of());
        page.puListText("toDate", date);
        page.puListText("fromDate", date);
        page.puWaitListIds(Set.of(a.id()));
        verifyDisplayed(a);
    }

    @Test
    @Story("تصدير فواتير مورد الاختبار إلى ملف PDF فعلي")
    public void exportsPdf() {
        export("pdf");
    }

    @Test
    @Story("تصدير فواتير مورد الاختبار إلى ملف Excel فعلي")
    public void exportsExcel() {
        export("excel");
    }

    private void verifyDisplayed(PurchaseTestData.Record record) {
        var displayed =
                Plugin_ERP.Util.DisplayedTableRow.findByCode(
                        driver, data.read(record).get("code").toString());
        TestSupport.DisplayedRowAssertions.text(displayed, data.supplier().name(), "المتعامل");
        TestSupport.DisplayedRowAssertions.text(displayed, date, "تاريخ الحركة");
        TestSupport.DisplayedRowAssertions.amount(
                displayed, record.values().get("net").toString(), "الصافي", "الصافى");
        TestSupport.DisplayedRowAssertions.amount(displayed, "0", "المدفوع");
        TestSupport.DisplayedRowAssertions.amount(
                displayed, record.values().get("net").toString(), "الباقي", "المتبقي");
    }

    private void export(String format) {
        var a = seed(1);
        scope(a);
        PurchaseExportAssertions.assertExportDownloaded(
                driver, () -> page.puExport(format), format);
    }
}

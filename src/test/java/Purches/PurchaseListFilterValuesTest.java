/* شرح الملف: يراجع استعراض المشتريات بحالات السداد وأنواع الحركات، ويطابق الكود والمورد والتاريخ
 * والصافي والمدفوع والمتبقي. ويجرّب صفحتين ليتأكد أن أياً من الفواتير لا يضيع أو يتكرر.
 */
package Purches;

import Plugin_ERP.Util.DocumentDates;
import TestSupport.DecimalAmountAssertions;
import TestSupport.DisplayedRowAssertions;
import io.qameta.allure.Allure;
import io.qameta.allure.Description;
import io.qameta.allure.Story;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

public final class PurchaseListFilterValuesTest extends PurchaseScenarioTest {
    private static final int PAGE_SIZE = 15;
    private PurchaseFilterFixtures filterFixtures;

    private PurchaseFilterFixtures filters() {
        if (filterFixtures == null) filterFixtures = new PurchaseFilterFixtures(data);
        return filterFixtures;
    }

    @Override
    protected PurchaseDocumentKind kind() {
        return PurchaseDocumentKind.INVOICE;
    }

    private enum PaymentFilter {
        UNPAID("0", "غير مدفوع", "0"),
        PARTIAL("1", "مدفوع جزء", "40"),
        PAID("2", "مدفوع", "100"),
        ALL("", "الكل", "");
        private final String value, title, paid;

        PaymentFilter(String value, String title, String paid) {
            this.value = value;
            this.title = title;
            this.paid = paid;
        }
    }

    private enum TypeFilter {
        INVOICE(PurchaseDocumentKind.INVOICE, "purch", "فاتورة مشتريات"),
        ORDER(PurchaseDocumentKind.ORDER, "purchOrder", "أمر شراء"),
        RETURN(PurchaseDocumentKind.RETURN, "returnPurch", "مرتجع مشتريات"),
        ALL(null, "", "الكل");

        private final PurchaseDocumentKind kind;
        private final String value, title;

        TypeFilter(PurchaseDocumentKind kind, String value, String title) {
            this.kind = kind;
            this.value = value;
            this.title = title;
        }
    }

    private record ExpectedRow(Object id, String code, TypeFilter type, String paid) {}

    @DataProvider
    public Object[][] paymentFilters() {
        return Arrays.stream(PaymentFilter.values())
                .map(value -> new Object[] {value})
                .toArray(Object[][]::new);
    }

    @Test(dataProvider = "paymentFilters")
    @Story("فلتر السداد يعرض فواتير المشتريات المطابقة ومبالغها")
    @Description(
            "جهّز ثلاث فواتير لمورد واحد، صافي كل فاتورة 100. اجعل المدفوع 0 و40 و100، ثم اختر حالة"
                    + " السداد المطلوبة. راجع الفاتورة المطابقة والمتبقي، وعند اختيار الكل راجع رجوع"
                    + " الفواتير الثلاث دون تكرار.")
    public void paymentStatusShowsOnlyMatchingOwnedRows(PaymentFilter filter) {
        filters()
                .run(
                        "payment-status",
                        () -> {
                            String date = filters().date(page::puListFixtureDate);
                            var unpaid =
                                    seed(1, TypeFilter.INVOICE, date, PaymentFilter.UNPAID.paid);
                            var partial =
                                    seed(2, TypeFilter.INVOICE, date, PaymentFilter.PARTIAL.paid);
                            var paid = seed(3, TypeFilter.INVOICE, date, PaymentFilter.PAID.paid);
                            var all = List.of(unpaid, partial, paid);
                            filters().verify();
                            page.puListScope(data.supplier().name());
                            verifyRows(all, date);
                            if (filter == PaymentFilter.ALL) {
                                select(
                                        "status",
                                        PaymentFilter.PARTIAL.value,
                                        PaymentFilter.PARTIAL.title);
                                verifyRows(List.of(partial), date);
                            }
                            select("status", filter.value, filter.title);
                            verifyRows(
                                    switch (filter) {
                                        case UNPAID -> List.of(unpaid);
                                        case PARTIAL -> List.of(partial);
                                        case PAID -> List.of(paid);
                                        case ALL -> all;
                                    },
                                    date);
                        });
    }

    @DataProvider
    public Object[][] typeFilters() {
        Object[][] all =
                Arrays.stream(TypeFilter.values())
                        .map(value -> new Object[] {value})
                        .toArray(Object[][]::new);
        if (!Plugin_ERP.Util.HesbaProduct.active()) return all;
        return java.util.Arrays.stream(all)
                .filter(row -> row[0] != TypeFilter.ORDER)
                .toArray(Object[][]::new);
    }

    @Test(dataProvider = "typeFilters")
    @Story("فلتر نوع حركة المشتريات يفرق بين الفاتورة والأمر والمرتجع")
    @Description(
            "جهّز فاتورة وأمر شراء ومرتجعًا لمورد الاختبار. اختر نوعًا واحدًا وتأكد من ظهور مستنده"
                    + " فقط بالقيم الصحيحة. عند اختيار الكل بعد التصفية تأكد من عودة الأنواع الثلاثة.")
    public void documentTypeShowsOnlyMatchingOwnedRows(TypeFilter filter) {
        filters()
                .run(
                        "document-type",
                        () -> {
                            String date = filters().date(page::puListFixtureDate);
                            var invoice = seed(1, TypeFilter.INVOICE, date, "0");
                            var order = seed(2, TypeFilter.ORDER, date, "0");
                            var returned = seed(3, TypeFilter.RETURN, date, "0");
                            var all = List.of(invoice, order, returned);
                            filters().verify();
                            page.puListScope(data.supplier().name());
                            verifyRows(all, date);
                            if (filter == TypeFilter.ALL) {
                                select("type", TypeFilter.ORDER.value, TypeFilter.ORDER.title);
                                verifyRows(List.of(order), date);
                            }
                            select("type", filter.value, filter.title);
                            verifyRows(
                                    switch (filter) {
                                        case INVOICE -> List.of(invoice);
                                        case ORDER -> List.of(order);
                                        case RETURN -> List.of(returned);
                                        case ALL -> all;
                                    },
                                    date);
                        });
    }

    private ExpectedRow seed(int index, TypeFilter type, String date, String paid) {
        var record = data.seedPurchase(index, type.kind.endpoint, date, "1", paid);
        filters().remember(record);
        var saved = data.read(record);
        Assert.assertEquals(saved.get("dealerId"), data.supplier().id(), "مورد الفاتورة المحفوظة");
        Assert.assertTrue(
                type.kind.type.equalsIgnoreCase(Objects.toString(saved.get("transactionType"))),
                "نوع الحركة المحفوظ، المتوقع "
                        + type.kind.type
                        + " والفعلي "
                        + saved.get("transactionType"));
        DecimalAmountAssertions.amount(saved.get("net"), "100");
        Object supplierId = data.supplier().id();
        String dealer =
                java.net.URLEncoder.encode(
                        supplierId.toString(), java.nio.charset.StandardCharsets.UTF_8);
        Object list =
                data.call(
                                "get",
                                "PurchaseLists?pageNumber=1&pageSize=50&dealerId="
                                        + dealer
                                        + "&transactionType="
                                        + type.kind.type,
                                Map.of())
                        .get("entity");
        DecimalAmountAssertions.amount(listPaid(list, record.id(), data.supplier().name()), paid);
        String code = Objects.toString(saved.get("code"), "");
        Assert.assertFalse(code.isBlank(), "المستند المحفوظ له كود واضح");
        return new ExpectedRow(record.id(), code, type, paid);
    }

    static Number listPaid(Object entity, Object invoiceId, String supplierName) {
        if (!(entity instanceof Map<?, ?> page) || !(page.get("pageData") instanceof List<?> rows))
            throw new AssertionError("Purchase list response has no rows");
        var matches =
                rows.stream()
                        .filter(
                                row ->
                                        row instanceof Map<?, ?> values
                                                && invoiceId.equals(values.get("id")))
                        .map(row -> (Map<?, ?>) row)
                        .toList();
        if (matches.size() != 1 || !supplierName.equals(matches.getFirst().get("dealerArabicName")))
            throw new AssertionError(
                    "Expected exactly one purchase list row for the owned invoice and supplier");
        if (!(matches.getFirst().get("paid") instanceof Number paid))
            throw new AssertionError("Owned purchase list row has no numeric paid amount");
        return paid;
    }

    private void select(String group, String value, String title) {
        Allure.step("اختيار الفلتر: " + title, () -> page.puListRadio(group, value));
    }

    private List<Map<String, String>> renderedRows(List<ExpectedRow> expected) {
        Set<Object> ids = expected.stream().map(ExpectedRow::id).collect(Collectors.toSet());
        var rows = page.puAwaitRenderedRows(ids);
        Assert.assertEquals(rows.size(), expected.size(), "عدد الصفوف المعروضة");
        return rows;
    }

    private void verifyRows(List<ExpectedRow> expected, String date) {
        var rows = renderedRows(expected);
        Allure.step(
                "مطابقة المورد والتاريخ ونوع الحركة والصافي والمدفوع والمتبقي",
                () -> {
                    for (var entry : expected) {
                        var matches =
                                rows.stream()
                                        .filter(row -> entry.code.equals(row.get("الكود")))
                                        .filter(
                                                row ->
                                                        normalizeType(row.get("نوع الحركة"))
                                                                .equals(
                                                                        normalizeType(
                                                                                entry.type.title)))
                                        .toList();
                        Assert.assertEquals(
                                matches.size(),
                                1,
                                "صف الحركة " + entry.type.title + " بكود " + entry.code);
                        var row = matches.getFirst();
                        DisplayedRowAssertions.text(row, data.supplier().name(), "المتعامل");
                        Assert.assertEquals(
                                DocumentDates.parse(
                                        DisplayedRowAssertions.column(row, "تاريخ الحركة")),
                                LocalDate.parse(date));
                        DisplayedRowAssertions.amount(row, "100", "الصافي", "الصافى");
                        DisplayedRowAssertions.amount(row, entry.paid, "المدفوع");
                        DisplayedRowAssertions.amount(
                                row,
                                new BigDecimal("100")
                                        .subtract(new BigDecimal(entry.paid))
                                        .toPlainString(),
                                "الباقي",
                                "المتبقي");
                    }
                });
    }

    private void verifyPage(List<ExpectedRow> expected) {
        var rows = renderedRows(expected);
        Assert.assertEquals(
                rows.stream().map(row -> row.get("الكود")).toList(),
                expected.stream().map(ExpectedRow::code).toList(),
                "ترتيب الأكواد الظاهرة في الصفحة");
    }

    private static String normalizeType(String value) {
        return Objects.toString(value, "").replace('أ', 'ا').trim();
    }
}

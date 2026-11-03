/* شرح الملف: أربع حالات مستقلة لتقارير عرض السعر وأمر البيع قبل التحويل. تراجع الكمية الأصلية ٣ وقيمتها ٣٠٠، والمباع صفر، والمتبقي والإجماليات، وتستبعد مستند المقارنة. وتختبر استبعاد المستند بتاريخ البداية أو النهاية بعد تأكيد ظهوره أولًا. التحويل الجزئي والكلي خارج هذه الحالات. */
package Invoice;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.Invoice.*;

import TestSupport.ReportTableAssertions;

import org.testng.annotations.Test;

import java.util.*;

public final class PlanningProgressReportContentTest extends SalesScenarioTest {
    private SalesDocumentKind selected = SalesDocumentKind.ORDER;

    protected SalesDocumentKind kind() {
        return selected;
    }

    private record Source(
            String code, String customer, String item, String itemCode, String date) {}

    private Source createSource(SalesDocumentKind kind) {
        selected = kind;
        page =
                kind == SalesDocumentKind.QUOTATION
                        ? new QuotationPage(driver)
                        : new SalesOrderPage(driver);
        marker = "QA-SL-" + UUID.randomUUID().toString().substring(0, 12);
        var record = create("picker", "Credit", false);
        return new Source(
                data.read(record).get("code").toString(),
                customer.name(),
                item.name(),
                data.read(item).get("code").toString(),
                java.time.LocalDate.parse(
                                data.read(record)
                                        .get("transactionDate")
                                        .toString()
                                        .substring(0, 10))
                        .toString());
    }

    @Test
    public void unconvertedQuotationShowsOriginalAndRemainingWithZeroSold() {
        review(SalesDocumentKind.QUOTATION);
    }

    @Test
    public void unexecutedSalesOrderShowsOriginalAndRemainingWithZeroSold() {
        review(SalesDocumentKind.ORDER);
    }

    @Test
    public void quotationFromDateExcludesEarlierSource() {
        reviewExcludedDate(SalesDocumentKind.QUOTATION, true);
    }

    @Test
    public void salesOrderToDateExcludesLaterSource() {
        reviewExcludedDate(SalesDocumentKind.ORDER, false);
    }

    private void reviewExcludedDate(SalesDocumentKind kind, boolean fromDate) {
        var source = createSource(kind);
        boolean quote = kind == SalesDocumentKind.QUOTATION;
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "sales-reports",
                    "تقارير المبيعات",
                    quote
                            ? "تقرير عروض الاسعار المحولة لفاتورة"
                            : "تقرير لاوامر البيع والمنفذ منها",
                    quote ? "quotesConvertedToInvoiceReport" : "salesOrdersAndTheExecutionReport");
            if (quote) report.choose("العميل", source.customer());
            else report.code(source.code());
            report.show("استعراض");
            ReportTableAssertions.row(report.cells(), source.item(), "الصنف");
            report.close();
            var sourceDate = java.time.LocalDate.parse(source.date());
            report.text(
                    fromDate ? "من تاريخ" : "الي تاريخ",
                    (fromDate ? sourceDate.plusDays(1) : sourceDate.minusDays(1)).toString()
                            + (fromDate ? " 00:00" : " 23:59"));
            report.show("استعراض");
            var cells = report.cells();
            ReportTableAssertions.excludes(cells, source.item());
        }
    }

    private void review(SalesDocumentKind kind) {
        var source = createSource(kind);
        data.beginScenario();
        var control = createSource(kind);
        try (var report = new ReportCataloguePage(driver)) {
            boolean quote = kind == SalesDocumentKind.QUOTATION;
            report.open(
                    "sales-reports",
                    "تقارير المبيعات",
                    quote
                            ? "تقرير عروض الاسعار المحولة لفاتورة"
                            : "تقرير لاوامر البيع والمنفذ منها",
                    quote ? "quotesConvertedToInvoiceReport" : "salesOrdersAndTheExecutionReport");
            if (quote) report.choose("العميل", source.customer());
            else report.code(source.code());
            report.show("استعراض");
            var cells = report.cells();
            ReportTableAssertions.excludes(cells, control.customer());
            ReportTableAssertions.excludes(cells, control.item());
            ReportTableAssertions.labeledText(
                    cells, quote ? "عرض السعر" : "أمر البيع", source.code());
            if (quote) ReportTableAssertions.labeledText(cells, "العميل", source.customer());
            var row = ReportTableAssertions.row(cells, source.item(), "الصنف");
            ReportTableAssertions.text(cells, row, "كود الصنف", source.itemCode());
            for (var anchor :
                    List.of(
                            row,
                            ReportTableAssertions.row(cells, "الاجمالي", "الصنف"),
                            ReportTableAssertions.row(cells, "الاجمالي العام", "الصنف"))) {
                for (String group : List.of("اصل الامر", "المتبقي")) {
                    ReportTableAssertions.groupedAmount(cells, anchor, group, "كمية", "3");
                    ReportTableAssertions.groupedAmount(cells, anchor, group, "قيمة", "300");
                }
                ReportTableAssertions.groupedAmount(cells, anchor, "المباع", "كمية", "0");
                ReportTableAssertions.groupedAmount(cells, anchor, "المباع", "قيمة", "0");
            }
        }
    }
}

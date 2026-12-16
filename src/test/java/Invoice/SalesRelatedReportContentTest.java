/* شرح الملف: تسع حالات مستقلة لتقارير العميل والصنف والدفع والديون والمندوبين والركود وحالة فاتورة الهيئة. يطابق الهوية والمبالغ والإجماليات من فاتورتين معلومتين دون إرسال خارجي. يستخدم بيانات قراءة مشتركة وينظفها بعد المجموعة. عدد أيام التأخير ومدة الركود ورصيد تقرير الركود خارج هذا النطاق. */
package Invoice;

import Plugin_ERP.BranchProfiles.BranchProfileReader;
import Plugin_ERP.Business.Calculator.*;
import Plugin_ERP.Models.DiscountType;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;
import TestSupport.ReportTableAssertions;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class SalesRelatedReportContentTest extends SalesScenarioTest {
    private String date,
            code,
            notes,
            dealerName,
            dealerCode,
            itemName,
            barcode,
            unitName,
            agentName;
    private String otherDealer, otherItem, otherNotes, otherAgent, otherNet, net, tax, beforeTax;
    private boolean prepared;

    private void prepareReports() {
        if (prepared) return;
        date = page.slListFixtureDate();
        var invoice = new SalesSeedInvoices(data).forList(1, "Sales", date, "3", "0");
        code = data.read(invoice).get("code").toString();
        notes = invoice.name();
        dealerName = data.customer().name();
        dealerCode = data.read(data.customer()).get("code").toString();
        itemName = data.itemInPrimaryStore().name();
        barcode = data.itemInPrimaryStore().values().get("mainUnitBarcode").toString();
        unitName = data.unit(1).name();
        agentName = data.agent().name();
        var expected =
                BranchInvoiceCalculator.calculate(
                        List.of(
                                new PolicyInvoiceLine(
                                        "sales-related-owned",
                                        new BigDecimal("3"),
                                        new BigDecimal("100"),
                                        BigDecimal.ZERO,
                                        DiscountType.VALUE,
                                        !Boolean.TRUE.equals(
                                                data.itemInPrimaryStore()
                                                        .values()
                                                        .get("isTaxable")))),
                        BranchProfileReader.capture(driver, Duration.ofSeconds(30)).taxPolicy(),
                        2,
                        BranchInvoiceCalculator.TaxRounding.INVOICE);
        net = expected.getNet().toPlainString();
        tax = expected.getTax().toPlainString();
        beforeTax = expected.getBeforeTax().toPlainString();
        data.beginScenario();
        otherNotes = new SalesSeedInvoices(data).forList(2, "Sales", date, "2", "0").name();
        otherDealer = data.customer().name();
        otherItem = data.itemInPrimaryStore().name();
        otherAgent = data.agent().name();
        otherNet =
                new BigDecimal(net)
                        .multiply(new BigDecimal("2"))
                        .divide(new BigDecimal("3"), 2, java.math.RoundingMode.HALF_UP)
                        .toPlainString();
        prepared = true;
    }

    private ReportCataloguePage open(
            String title, String key, String button, boolean customerReport) {
        prepareReports();
        var report = new ReportCataloguePage(driver);
        report.open(
                customerReport ? "customers-and-suppliers" : "sales-reports",
                customerReport ? "تقارير العملاء والموردين" : "تقارير المبيعات",
                title,
                key);
        report.choose("العميل", dealerName);
        report.show(button);
        return report;
    }

    private List<Cell> content(ReportCataloguePage report) {
        var cells = report.cells();
        ReportTableAssertions.excludes(cells, otherDealer);
        ReportTableAssertions.excludes(cells, otherItem);
        ReportTableAssertions.excludes(cells, otherNotes);
        return cells;
    }

    @Test
    public void customerItemStatementMatchesInvoiceLineAndFinancialTotals() {
        try (var report =
                open(
                        "تقرير كشف حساب العملاء تفصيلي بالاصناف",
                        "dealerAccountStatementWithItemsReport",
                        "تفصيلي",
                        true)) {
            var cells = content(report);
            ReportTableAssertions.labeledText(cells, "العميل", dealerCode + " - " + dealerName);
            ReportTableAssertions.labeledText(cells, "الرصيد السابق", "0.00");
            var movement = ReportTableAssertions.row(cells, code, "الكود", "الملاحظات", notes);
            ReportTableAssertions.text(cells, movement, "التاريخ", date);
            ReportTableAssertions.text(cells, movement, "نوع الحركة", "فاتورة مبيعات");
            ReportTableAssertions.blank(cells, movement, "رقم المرجع");
            for (var column : Map.of("مدين", net, "دائن", "0", "الرصيد", net).entrySet()) {
                ReportTableAssertions.amount(cells, movement, column.getKey(), column.getValue());
                ReportTableAssertions.total(cells, "الإجمالى", column.getKey(), column.getValue());
                ReportTableAssertions.total(
                        cells, "إجمالي الفترة", column.getKey(), column.getValue());
            }
            var row = ReportTableAssertions.row(cells, itemName, "الصنف");
            ReportTableAssertions.text(cells, row, "الباركود", barcode);
            ReportTableAssertions.text(cells, row, "الوحدة", unitName);
            for (var column : Map.of("الكمية", "3", "السعر", "100", "Total", "300").entrySet())
                ReportTableAssertions.amount(cells, row, column.getKey(), column.getValue());
        }
    }

    @Test
    public void itemSalesReportMatchesInvoiceIdentityQuantityTaxAndNet() {
        try (var report =
                open("تقرير مبيعات الأصناف", "salesItemByCustomerReport", "استعراض", false)) {
            var cells = content(report);
            ReportTableAssertions.labeledText(cells, "الصنف", itemName);
            var row = ReportTableAssertions.row(cells, code, "الكود", "العميل", dealerName);
            ReportTableAssertions.text(cells, row, "تاريخ الحركة", date);
            ReportTableAssertions.text(cells, row, "نوع الحركة", "فاتورة مبيعات");
            for (var column :
                    Map.of("الكمية", "3", "السعر", "100", "خصم", "0", "الضريبة", tax, "صافي", net)
                            .entrySet()) {
                ReportTableAssertions.amount(cells, row, column.getKey(), column.getValue());
                ReportTableAssertions.total(cells, "الاجمالي", column.getKey(), column.getValue());
                ReportTableAssertions.total(
                        cells, "الإجمالى العام", column.getKey(), column.getValue());
            }
        }
    }

    @Test
    public void creditPaymentDetailMatchesInvoiceAndUnpaidBalance() {
        try (var report =
                open(
                        "تقرير المبيعات بنوع الدفع",
                        "salesWithPaymentTypesReport",
                        "استعراض",
                        false)) {
            var cells = content(report);
            var row = ReportTableAssertions.row(cells, code, "الكود", "الملاحظات", notes);
            ReportTableAssertions.text(cells, row, "التاريخ", date);
            Assert.assertEquals(
                    ReportTableAssertions.column(cells, row, "نوع الدفع", "الملاحظات"),
                    "اجل",
                    "نوع الدفع من عمود صف الفاتورة، وليس عنوان مجموعة الدفع");
            ReportTableAssertions.amount(cells, row, "القيمة", net);
            ReportTableAssertions.amount(cells, row, "المتبقي", net);
            ReportTableAssertions.blank(cells, row, "المحصل");
            for (String total : List.of("اجمالي نوع الدفع", "الاجمالي العام"))
                for (var column : Map.of("القيمة", net, "المحصل", "0", "المتبقي", net).entrySet())
                    ReportTableAssertions.total(cells, total, column.getKey(), column.getValue());
        }
    }

    @Test
    public void creditPaymentTotalMatchesCreditGroupWithoutCashCollections() {
        try (var report =
                open(
                        "تقرير المبيعات بنوع الدفع",
                        "salesWithPaymentTypesReport",
                        "استعراض اجمالي",
                        false)) {
            var cells = content(report);
            var row = ReportTableAssertions.row(cells, "اجل", "نوع الدفع", "الاجمالي", net);
            ReportTableAssertions.amount(cells, row, "الاجمالي", net);
            for (String total : List.of("اجمالي الاجل", "اجمالي انواع الدفع"))
                ReportTableAssertions.total(cells, total, "الاجمالي", net);
            ReportTableAssertions.total(cells, "اجمالي طرق الدفع", "الاجمالي", "0");
        }
    }

    @Test
    public void invoiceDebtReportMatchesCustomerAgentDatesAndUnpaidAmounts() {
        try (var report =
                open("تقرير أعمار ديون الفواتير", "invoiceDebtAgingReport", "استعراض", false)) {
            var cells = content(report);
            var row = ReportTableAssertions.row(cells, code, "رقم الفاتورة", "العميل", dealerName);
            ReportTableAssertions.text(cells, row, "تاريخ الفاتورة", date);
            ReportTableAssertions.text(cells, row, "تاريخ الاستحقاق", date);
            ReportTableAssertions.text(cells, row, "المندوب", agentName);
            ReportTableAssertions.blank(cells, row, "المنطقة");
            for (var column : Map.of("القيمة", net, "المسدد", "0", "المتبقى", net).entrySet()) {
                ReportTableAssertions.amount(cells, row, column.getKey(), column.getValue());
                ReportTableAssertions.total(cells, "الإجمالي", column.getKey(), column.getValue());
            }
        }
    }

    @Test
    public void agentReportKeepsBothAgentsIndependentCreditSalesAndZeroReturns() {
        prepareReports();
        try (var report = new ReportCataloguePage(driver)) {
            report.open("sales-reports", "تقارير المبيعات", "تقرير المندوبين", "agentsReport");
            report.show("استعراض");
            var cells = report.cells();
            for (var agent : Map.of(agentName, net, otherAgent, otherNet).entrySet()) {
                var row = ReportTableAssertions.row(cells, agent.getKey(), "المندوب");
                for (String column : List.of("المبيعات الاجل", "اجمالي المبيعات", "صافي المبيعات"))
                    ReportTableAssertions.amount(cells, row, column, agent.getValue());
                for (String column :
                        List.of("مرتجعات المبيعات", "المبيعات النقدي", "الشيكة", "النقدي"))
                    ReportTableAssertions.amount(cells, row, column, "0");
            }
        }
    }

    @Test
    public void agentCollectionSummaryMatchesQuantityBaseSalesAndZeroCollection() {
        try (var report =
                open(
                        "تقرير مبيعات وتحصيل المندوبين",
                        "salesAndAgentCollectionReport",
                        "اجماليات المندوبين",
                        false)) {
            var cells = content(report);
            ReportTableAssertions.excludes(cells, otherAgent);
            var row = ReportTableAssertions.row(cells, agentName, "المندوب");
            var total = cells.stream().filter(c -> c.text().equals("الاجمالي العام")).toList();
            Assert.assertEquals(total.size(), 1);
            for (var anchor : List.of(row, total.getFirst())) {
                ReportTableAssertions.groupedAmount(cells, anchor, "المبيعات", "قيمة", beforeTax);
                ReportTableAssertions.groupedAmount(cells, anchor, "المبيعات", "كمية", "3");
                ReportTableAssertions.groupedAmount(cells, anchor, "مرتجع المبيعات", "قيمة", "0");
                ReportTableAssertions.groupedAmount(cells, anchor, "مرتجع المبيعات", "كمية", "0");
                ReportTableAssertions.groupedAmount(
                        cells, anchor, "صافي المبيعات", "قيمة", beforeTax);
                ReportTableAssertions.groupedAmount(cells, anchor, "صافي المبيعات", "كمية", "3");
                ReportTableAssertions.groupedAmount(cells, anchor, "المتحصلات", "قيمة", "0");
            }
        }
    }

    @Test
    public void customerStagnationMatchesLatestInvoiceIdentityDateAndBaseValue() {
        prepareReports();
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "customers-and-suppliers",
                    "تقارير العملاء والموردين",
                    "تقرير ركود العملاء",
                    "customerStagnationReport");
            report.choose("العميل", dealerName);
            report.checkbox("اظهار جميع العملاء", true);
            report.show("استعراض");
            var cells = content(report);
            var row = ReportTableAssertions.row(cells, dealerName, "العميل");
            ReportTableAssertions.text(cells, row, "رقم الفاتورة", code);
            ReportTableAssertions.text(cells, row, "تاريخ اخر فاتورة", date);
            ReportTableAssertions.amount(cells, row, "القيمة", beforeTax);
            var agent = ReportTableAssertions.row(cells, "المندوب", "العميل");
            ReportTableAssertions.text(cells, agent, "الرصيد الحالي", agentName);
        }
    }

    @Test
    public void authorityStatusReportReadsUnsentInvoiceValueWithoutSubmittingIt() {
        try (var report =
                open(
                        "تقرير للفواتير المرحلة والفواتير الغير مرحلة للهيئة",
                        "postedAndUnpostedTransactionsReport",
                        "استعراض",
                        false)) {
            var cells = content(report);
            var row = ReportTableAssertions.row(cells, code, "الكود", "اسم العميل", dealerName);
            ReportTableAssertions.text(cells, row, "التاريخ", date);
            ReportTableAssertions.text(cells, row, "نوع الحركة", "مبيعات");
            ReportTableAssertions.text(cells, row, "الحالة", "غير مرحل");
            ReportTableAssertions.amount(cells, row, "القيمة", net);
        }
    }
}

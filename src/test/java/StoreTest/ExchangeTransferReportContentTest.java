/* شرح الملف: ثلاث حالات مستقلة لتقرير جهة الصرف تفصيلي وإجمالي وتقرير التحويل المخزني. يطابق المستند والصنف والباركود والوحدة والتاريخ والكمية3 والتكلفة80 والقيمة240. فلاتر المخازن وعناوين المصدر والوجهة ليست ضمن تأهيل هذه المجموعة. */
package StoreTest;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.StoreModel.*;

import TestSupport.DecimalAmountAssertions;
import TestSupport.ReportTableAssertions;

import org.testng.annotations.Test;

import java.util.*;

public final class ExchangeTransferReportContentTest extends StoreScenarioTest {
    private StoreMovementKind selected = StoreMovementKind.EXCHANGE;
    private Source exchange, transfer;

    protected StoreMovementKind kind() {
        return selected;
    }

    protected StoreModulePage movementPage() {
        return new StoreModulePage(driver);
    }

    private record Source(
            String code,
            String date,
            String notes,
            String item,
            String barcode,
            String unit,
            String destination) {}

    private Source createSource(StoreMovementKind kind) {
        selected = kind;
        data.beginScenario();
        marker = "QA-ST-" + UUID.randomUUID().toString().substring(0, 12);
        var saved =
                create(
                        baselineMode(),
                        false,
                        kind == StoreMovementKind.EXCHANGE
                                ? "ExchangeDestinations"
                                : defaultParty());
        var stored = data.read(saved);
        return new Source(
                stored.get("code").toString(),
                stored.get("transactionDate").toString().substring(0, 10),
                saved.name(),
                item.name(),
                item.values().get("mainUnitBarcode").toString(),
                data.unit(1).name(),
                selectedParty == null ? "" : selectedParty.name());
    }

    private ReportCataloguePage exchangeReport(boolean total) {
        if (exchange == null) exchange = createSource(StoreMovementKind.EXCHANGE);
        selected = StoreMovementKind.EXCHANGE;
        var report = new ReportCataloguePage(driver);
        report.open(
                "items-reports",
                "تقارير الأصناف",
                "تقرير جهات الصرف",
                "exchangeDestinationsReport");
        report.show(total ? "استعراض اجمالي" : "استعراض تفصيلي");
        return report;
    }

    @Test
    public void exchangeDetailMatchesDestinationCodeNotesAndIndependentCostTotals() {
        try (var report = exchangeReport(false)) {
            var cells = report.cells();
            ReportTableAssertions.labeledText(cells, "جهة الصرف:", exchange.destination());
            ReportTableAssertions.labeledText(cells, "كود الحركة:", exchange.code());
            ReportTableAssertions.labeledText(cells, "الملاحظات:", exchange.notes());
            var row = ReportTableAssertions.row(cells, exchange.item(), "الصنف");
            ReportTableAssertions.text(cells, row, "باركود الصنف", exchange.barcode());
            ReportTableAssertions.text(cells, row, "الوحدة", exchange.unit());
            ReportTableAssertions.text(cells, row, "التاريخ", exchange.date());
            for (var column : Map.of("الكمية", "3", "السعر", "80", "الاجمالي", "240").entrySet()) {
                DecimalAmountAssertions.amount(
                        ReportTableAssertions.column(cells, row, column.getKey(), "باركود الصنف"),
                        column.getValue());
                for (String total : List.of("اجمالي الحركة:", "الاجمالي العام:")) {
                    var totalRow = ReportTableAssertions.row(cells, total, "الوحدة");
                    DecimalAmountAssertions.amount(
                            ReportTableAssertions.column(
                                    cells, totalRow, column.getKey(), "باركود الصنف"),
                            column.getValue());
                }
            }
        }
    }

    @Test
    public void exchangeTotalMatchesItemBarcodeUnitAndThreeUnitCost() {
        try (var report = exchangeReport(true)) {
            var cells = report.cells();
            var row = ReportTableAssertions.row(cells, exchange.item(), "الصنف");
            ReportTableAssertions.text(cells, row, "الباركود", exchange.barcode());
            ReportTableAssertions.text(cells, row, "الوحدة", exchange.unit());
            for (var column : Map.of("الكمية", "3", "السعر", "80", "الاجمالي", "240").entrySet())
                ReportTableAssertions.amount(cells, row, column.getKey(), column.getValue());
        }
    }

    @Test
    public void transferReportMatchesDocumentNotesDateItemUnitAndIndependentCost() {
        if (transfer == null) transfer = createSource(StoreMovementKind.TRANSFER);
        selected = StoreMovementKind.TRANSFER;
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "items-reports",
                    "تقارير الأصناف",
                    "تقرير التحويلات المخزنية",
                    "storeTransfersReport");
            report.show("استعراض");
            var cells = report.cells();
            ReportTableAssertions.labeledText(cells, "رقم التحويل", transfer.code());
            ReportTableAssertions.labeledText(cells, "البيان", transfer.notes());
            var row = ReportTableAssertions.row(cells, transfer.item(), "اسم الصف");
            ReportTableAssertions.text(cells, row, "باركود الصنف", transfer.barcode());
            ReportTableAssertions.text(cells, row, "الوحدة", transfer.unit());
            ReportTableAssertions.text(cells, row, "تاريخ الحركة", transfer.date());
            for (var column :
                    Map.of("الكمية", "3", "سعر التكلفة", "80", "الاجمالي", "240").entrySet())
                ReportTableAssertions.amount(cells, row, column.getKey(), column.getValue());
        }
    }
}

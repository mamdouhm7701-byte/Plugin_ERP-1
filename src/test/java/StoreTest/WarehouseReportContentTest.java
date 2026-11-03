/* شرح الملف: أربع حالات مستقلة لأذون الاستلام والتالف، تفصيلي وإجمالي. يطابق الصنف والباركود والوحدة والكمية3 والتكلفة80 والإجمالي240 وهوية المستند حيث تظهر، ويستبعد إذن المقارنة أو أصناف نوع الحركة الآخر. بيانات قراءة مشتركة وتنظيف بعد المجموعة. */
package StoreTest;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.StoreModel.*;
import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;
import TestSupport.ReportTableAssertions;
import io.qameta.allure.Allure;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class WarehouseReportContentTest extends StoreScenarioTest {
    private StoreMovementKind selected = StoreMovementKind.ADDITION;
    private Source receipt, receiptControl, damage;

    protected StoreMovementKind kind() {
        return selected;
    }

    protected StoreModulePage movementPage() {
        return new StoreModulePage(driver);
    }

    private record Source(
            String code, String date, String item, String barcode, String unit, String party) {}

    private Source createSource(StoreMovementKind kind) {
        selected = kind;
        data.beginScenario();
        marker = "QA-ST-" + UUID.randomUUID().toString().substring(0, 12);
        var record = create(baselineMode(), false, defaultParty());
        var saved = data.read(record);
        return new Source(
                saved.get("code").toString(),
                saved.get("transactionDate").toString().substring(0, 10),
                item.name(),
                item.values().get("mainUnitBarcode").toString(),
                data.unit(1).name(),
                selectedParty == null ? "" : selectedParty.name());
    }

    private void prepareReports() {
        if (receipt == null) receipt = createSource(StoreMovementKind.ADDITION);
        if (receiptControl == null) receiptControl = createSource(StoreMovementKind.ADDITION);
        if (damage == null) damage = createSource(StoreMovementKind.DAMAGE);
    }

    private ReportCataloguePage open(boolean damaged, boolean total) {
        prepareReports();
        selected = damaged ? StoreMovementKind.DAMAGE : StoreMovementKind.ADDITION;
        var report = new ReportCataloguePage(driver);
        report.open(
                "items-reports",
                "تقارير الأصناف",
                damaged ? "تقرير تسوية التوالف" : "تقرير اذن الاستلام",
                damaged ? "damageAdjustmentReport" : "additionOrderReport");
        if (damaged) report.choose("المخزن", data.store(1).name());
        else report.code(receipt.code());
        report.show(total ? "استعراض اجمالي" : "استعراض تفصيلي");
        return report;
    }

    private Cell row(List<Cell> cells, Source source, String heading) {
        var row = ReportTableAssertions.row(cells, source.item(), heading);
        ReportTableAssertions.text(cells, row, "الباركود", source.barcode());
        amount(cells, row, "الكمية", "3");
        amount(cells, row, "الاجمالي", "240");
        return row;
    }

    private void excludeReceiptControl(List<Cell> cells) {
        ReportTableAssertions.excludes(cells, receiptControl.item());
        ReportTableAssertions.excludes(cells, receiptControl.party());
    }

    @Test
    public void receiptDetailCodeFilterMatchesSupplierLineAndCostTotals() {
        try (var report = open(false, false)) {
            var cells = report.cells();
            excludeReceiptControl(cells);
            ReportTableAssertions.excludes(cells, damage.item());
            ReportTableAssertions.labeledText(cells, "المورد", receipt.party());
            var row = row(cells, receipt, "الصف");
            ReportTableAssertions.text(cells, row, "رقم الاذن", receipt.code());
            ReportTableAssertions.text(cells, row, "التاريخ", receipt.date());
            ReportTableAssertions.text(cells, row, "الوحدة", receipt.unit());
            amount(cells, row, "السعر", "80");
            for (String total : List.of("الاجمالي", "الاجمالي العام")) {
                var totalRow = ReportTableAssertions.row(cells, total, "الوحدة");
                amount(cells, totalRow, "الكمية", "3");
                amount(cells, totalRow, "السعر", "80");
                amount(cells, totalRow, "الاجمالي", "240");
            }
        }
    }

    @Test
    public void receiptTotalCodeFilterMatchesItemUnitQuantityAndCostValue() {
        try (var report = open(false, true)) {
            var cells = report.cells();
            excludeReceiptControl(cells);
            ReportTableAssertions.excludes(cells, damage.item());
            var row = row(cells, receipt, "الصف");
            ReportTableAssertions.text(cells, row, "الوحدة", receipt.unit());
            amount(cells, row, "فترة التوريد(ايام)", "0");
            var filters = (Map<?, ?>) report.requestedFilters().get("filters");
            Assert.assertEquals(
                    Objects.toString(filters.get("code")),
                    receipt.code(),
                    "طلب التقرير يخص كود إذن الاستلام المطلوب");
            Allure.addAttachment(
                    "خلايا إجمالي إذن الاستلام",
                    "application/json",
                    org.json.simple.JSONValue.toJSONString(
                            cells.stream()
                                    .map(
                                            c ->
                                                    Map.of(
                                                            "text",
                                                            c.text(),
                                                            "x",
                                                            c.x(),
                                                            "y",
                                                            c.y(),
                                                            "width",
                                                            c.width(),
                                                            "height",
                                                            c.height(),
                                                            "page",
                                                            c.page()))
                                    .toList()),
                    ".json");
            if (blank(cells, row, "المورد") && blank(cells, row, "ارقام الاذون"))
                throw new AssertionError(
                        "RECEIPT_TOTAL_SUPPLIER_CODES_BLANK: إجمالي إذن الاستلام يعرض الصنف"
                                + " والكمية3 والقيمة240 لكنه يترك المورد وأرقام الأذون فارغين رغم"
                                + " مطابقة كود الإذن واستبعاد إذن المقارنة");
            ReportTableAssertions.text(cells, row, "المورد", receipt.party());
            ReportTableAssertions.text(cells, row, "ارقام الاذون", receipt.code());
        }
    }

    @Test
    public void damageDetailMatchesCodeDateStoreCostAndTotals() {
        try (var report = open(true, false)) {
            var cells = report.cells();
            excludeReceiptControl(cells);
            ReportTableAssertions.excludes(cells, receipt.item());
            ReportTableAssertions.labeledText(cells, "اسم المخزن :", data.store(1).name());
            ReportTableAssertions.labeledText(cells, "كود الحركة", damage.code());
            ReportTableAssertions.labeledText(cells, "التاريخ", damage.date());
            var row = row(cells, damage, "الصنف");
            ReportTableAssertions.text(cells, row, "المخزن", data.store(1).name());
            costTotals(cells, row, "المخزن");
        }
    }

    @Test
    public void damageTotalMatchesSelectedStoreItemQuantityAndCostTotals() {
        try (var report = open(true, true)) {
            var cells = report.cells();
            excludeReceiptControl(cells);
            ReportTableAssertions.excludes(cells, receipt.item());
            ReportTableAssertions.labeledText(cells, "اسم المخزن :", data.store(1).name());
            var storeRow = ReportTableAssertions.row(cells, "المخزن", "الباركود");
            ReportTableAssertions.text(cells, storeRow, "اسم الصنف", data.store(1).name());
            costTotals(cells, row(cells, damage, "اسم الصنف"), "اسم الصنف");
        }
    }

    private void amount(List<Cell> cells, Cell row, String heading, String expected) {
        TestSupport.DecimalAmountAssertions.amount(
                ReportTableAssertions.column(cells, row, heading, "الباركود"), expected);
    }

    private boolean blank(List<Cell> cells, Cell row, String column) {
        try {
            ReportTableAssertions.blank(cells, row, column);
            return true;
        } catch (AssertionError populated) {
            Plugin_ERP.Bots.LogUtils.debug("Report column is populated: " + populated.getMessage());
            return false;
        }
    }

    private void costTotals(List<Cell> cells, Cell row, String totalLabelColumn) {
        amount(cells, row, "سعر التكلفة", "80");
        for (String total : List.of("الاجمالي", "الاجمالي العام")) {
            var totalRow = ReportTableAssertions.row(cells, total, totalLabelColumn);
            amount(cells, totalRow, "الكمية", "3");
            amount(cells, totalRow, "سعر التكلفة", "80");
            amount(cells, totalRow, "الاجمالي", "240");
        }
    }
}

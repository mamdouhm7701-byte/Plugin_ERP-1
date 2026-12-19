package Purches;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.purches.PurchaseReviewControls;
import TestSupport.ReportTableAssertions;
import io.qameta.allure.Allure;
import io.qameta.allure.Story;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/** Report filters use only named purchase-report controls recorded by the UI scan. */
public final class PurchaseReportCoverageTest extends PurchaseFormActions {
    protected PurchaseDocumentKind kind() {
        return PurchaseDocumentKind.INVOICE;
    }

    private PurchaseReviewControls ui;

    @BeforeMethod(alwaysRun = true)
    public void bindControls() {
        ui = new PurchaseReviewControls(driver, page);
    }

    @Test
    @Story("ERP-1709 — عزل نتائج التقرير بالمخزن والمندوب والتصنيف والوحدة")
    public void reportLineFiltersIsolateFirstInvoice() {
        var agentA = purchaseAgent("report-agent-a");
        var agentB = purchaseAgent("report-agent-b");
        var categoryB =
                data.fixture(
                        "category-b",
                        "ItemCategories",
                        PurchaseTestData.fields(
                                "isMain", false, "parentCategoryId", data.mainCategory().id()));
        var itemB = unitCategoryItem(categoryB);
        prepare("Credit");
        allowedItems.add(item.id());
        allowedItems.add(itemB.id());
        page.puChoose("مندوب", agentA.name());
        fill("picker");
        page.puSetLine(item.name(), "سعر الشراء", "40");
        page.puWaitNet("120");
        var first = saveChosen(agentA, data.store(1));
        String date = data.read(first).get("transactionDate").toString().substring(0, 10);
        String firstCode = data.read(first).get("code").toString();
        String firstItem = item.name();
        prepare("Credit");
        item = itemB;
        page.puChoose("المخزن", data.store(2).name());
        page.puChoose("مندوب", agentB.name());
        page.puAddPicker(itemB.name());
        page.puQuantity(itemB.name(), "2");
        page.puSetLine(itemB.name(), "سعر الشراء", "40");
        page.puWaitNet("80");
        var second = saveChosen(agentB, data.store(2));
        String secondCode = data.read(second).get("code").toString();
        try (var report = openReport()) {
            report.choose("المورد", supplier.name());
            report.period(date, date);
            chooseFilter("defaultStoreId", data.store(1).name());
            report.show("استعراض");
            assertFirstInvoiceLines(report, firstItem, itemB.name(), firstCode, secondCode);
        }
        try (var report = openReport()) {
            report.choose("المورد", supplier.name());
            report.period(date, date);
            chooseFilter("agent", agentA.name());
            report.show("استعراض");
            assertFirstInvoiceLines(report, firstItem, itemB.name(), firstCode, secondCode);
        }
        try (var report = openReport()) {
            report.choose("المورد", supplier.name());
            report.period(date, date);
            chooseFilter("categories", data.category().name());
            report.show("استعراض");
            assertFirstInvoiceLines(report, firstItem, itemB.name(), firstCode, secondCode);
        }
        try (var report = openReport()) {
            report.choose("المورد", supplier.name());
            report.period(date, date);
            chooseFilter("units", data.unit(1).name());
            report.show("استعراض");
            assertFirstInvoiceLines(report, firstItem, itemB.name(), firstCode, secondCode);
        }
        try (var report = openReport()) {
            report.choose("المورد", supplier.name());
            report.period(date, date);
            chooseFilter("defaultStoreId", data.store(1).name());
            chooseFilter("agent", agentA.name());
            chooseFilter("categories", data.category().name());
            chooseFilter("units", data.unit(1).name());
            report.show("استعراض");
            assertFirstInvoiceLines(report, firstItem, itemB.name(), firstCode, secondCode);
            ReportTableAssertions.total(report.cells(), "الاجمالي العام:", "الصافي", "120");
        }
        Allure.addAttachment(
                "ERP-1709 item filter",
                "تقرير المشتريات المسجّل لا يعرض مرشح صنف مستقل؛ عُزلت المخزن والمندوب والتصنيف"
                        + " والوحدة فقط.");
    }

    @Test
    @Story("ERP-1710 — فصل فواتير المشتريات عن مرتجع المشتريات في التقرير")
    public void reportMovementTypesStaySeparate() {
        String date = page.puListFixtureDate();
        var invoice = data.seedPurchase(1, "Purchases", date, "2", "0");
        var returned = data.seedPurchase(2, "ReturnPurchases", date, "1", "0");
        String invoiceCode = data.read(invoice).get("code").toString();
        String returnCode = data.read(returned).get("code").toString();
        try (var report = openReport()) {
            report.choose("المورد", data.supplier().name());
            report.period(date, date);
            var field = "div[name=transactionType] input[type=search]";
            var choices = ui.options(field);
            Allure.addAttachment("Report movement types", choices.toString());
            String purchaseType =
                    choices.stream()
                            .filter(t -> t.contains("مشتريات") && !t.contains("مرتجع"))
                            .findFirst()
                            .orElseThrow();
            report.choose("نوع الحركة", purchaseType);
            report.show("استعراض اجمالي");
            Allure.addAttachment("Purchase movement rows", report.cells().toString());
            assertOwnedMovement(report, invoiceCode, returnCode, false);
        }
        try (var report = openReport()) {
            report.choose("المورد", data.supplier().name());
            report.period(date, date);
            var field = "div[name=transactionType] input[type=search]";
            var choices = ui.options(field);
            String returnType =
                    choices.stream().filter(t -> t.contains("مرتجع")).findFirst().orElseThrow();
            report.choose("نوع الحركة", returnType);
            report.show("استعراض اجمالي");
            Allure.addAttachment("Return movement rows", report.cells().toString());
            assertOwnedMovement(report, returnCode, invoiceCode, true);
        }
    }

    private void assertOwnedMovement(
            ReportCataloguePage report, String keptCode, String otherCode, boolean returned) {
        var cells = report.cells();
        var kept =
                ReportTableAssertions.row(
                        cells, keptCode, "رقم الحركة", "المورد", data.supplier().name());
        String movement = ReportTableAssertions.column(cells, kept, "نوع الحركة");
        if (returned)
            Assert.assertTrue(
                    movement.contains("مرتجع"), "نوع حركة المرتجع الظاهر غير متوقع: " + movement);
        else
            Assert.assertTrue(
                    movement.contains("مشتريات") && !movement.contains("مرتجع"),
                    "نوع حركة الشراء الظاهر غير متوقع: " + movement);
        if (!keptCode.equals(otherCode))
            ReportTableAssertions.excludesRow(
                    cells, otherCode, "رقم الحركة", "المورد", data.supplier().name());
        Assert.assertFalse(
                cells.stream()
                        .map(cell -> cell.text().strip())
                        .anyMatch(
                                text ->
                                        returned
                                                ? text.contains("مشتريات")
                                                        && !text.contains("مرتجع")
                                                : text.contains("مرتجع")),
                "ظهرت حركة من النوع الآخر في تقرير النوع المختار");
    }

    private void chooseFilter(String field, String value) {
        ui.choose("div[name=" + field + "] input[type=search]", value);
    }

    private PurchaseTestData.Record saveChosen(
            PurchaseTestData.Record chosenAgent, PurchaseTestData.Record chosenStore) {
        int count = page.puSaves().size();
        page.puSave(false);
        new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(45))
                .until(
                        d -> {
                            data.rememberAttempts(page.puAttempts(), page.puSaves(), marker);
                            return page.puSaves().size() > count;
                        });
        page.puSettled();
        var records = capture();
        Assert.assertFalse(records.isEmpty());
        var saved = records.getLast();
        var stored = data.read(saved);
        Assert.assertEquals(stored.get("agentId"), chosenAgent.id(), "مطابقة المندوب");
        Assert.assertEquals(stored.get("storeId"), chosenStore.id(), "مطابقة المخزن");
        page.puDismiss();
        return saved;
    }

    private void assertFirstInvoiceLines(
            ReportCataloguePage report,
            String firstItem,
            String secondItem,
            String firstCode,
            String secondCode) {
        var cells = report.cells();
        Allure.addAttachment("Filtered purchase lines", cells.toString());
        ReportTableAssertions.row(cells, firstItem, "اسم الصنف");
        ReportTableAssertions.excludes(cells, secondItem);
        ReportTableAssertions.labeledText(cells, "رقم الحركة:", firstCode);
        Assert.assertFalse(
                cells.stream().anyMatch(cell -> secondCode.equals(cell.text().strip())),
                "كود الفاتورة الثانية ظاهر كنص مستقل في التقرير: " + secondCode);
    }

    private ReportCataloguePage openReport() {
        var report = new ReportCataloguePage(driver);
        report.open("purchase-reports", "تقارير المشتريات", "تقرير المشتريات", "purchaseReport");
        return report;
    }

    private PurchaseTestData.Record purchaseAgent(String key) {
        return data.fixture(
                key,
                "Agents",
                PurchaseTestData.fields(
                        "nature",
                        "Purch",
                        "isActive",
                        true,
                        "commissionSlices",
                        List.of(),
                        "itemCommissions",
                        List.of()));
    }

    private PurchaseTestData.Record unitCategoryItem(PurchaseTestData.Record category) {
        var values = data.itemValues();
        values.put("categoryId", category.id());
        values.put("mainUnitId", data.unit(2).id());
        values.put(
                "stores",
                List.of(
                        PurchaseTestData.fields(
                                "storeId",
                                data.store(1).id(),
                                "itemPlace",
                                "QA",
                                "openingBalance",
                                0,
                                "currentBalance",
                                0,
                                "minimumLimit",
                                0,
                                "reorderLimit",
                                0,
                                "costPrice",
                                80,
                                "isActive",
                                true),
                        PurchaseTestData.fields(
                                "storeId",
                                data.store(2).id(),
                                "itemPlace",
                                "QA",
                                "openingBalance",
                                1000,
                                "currentBalance",
                                1000,
                                "minimumLimit",
                                0,
                                "reorderLimit",
                                0,
                                "costPrice",
                                80,
                                "isActive",
                                true)));
        var record = data.fixture("item-report-b", "Items", values);
        Assert.assertEquals(data.read(record).get("mainUnitId"), data.unit(2).id());
        return record;
    }
}

package StoreTest;

import Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType;
import Plugin_ERP.BranchProfiles.BranchProfiles;
import Plugin_ERP.System_Modules.Login.Coverage.ConcreteBlockSystemPage;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;
import TestSupport.OwnedBranchOptions;
import TestSupport.ReportTableAssertions;
import io.qameta.allure.Allure;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;

final class VehicleOrderChecks {
    private VehicleOrderChecks() {}

    static void verify(StoreScenarioTest owner, boolean block, boolean report) throws Exception {
        if (block)
            Assert.assertEquals(
                    BranchProfiles.selected().orElseThrow().expected().activityType(),
                    ActivityType.CONCRETE);
        try (var options =
                block
                        ? new OwnedBranchOptions(
                                owner.caseDriver(), Map.of("enableBlockSystem", true))
                        : null) {
            if (block)
                Assert.assertTrue(new ConcreteBlockSystemPage(owner.caseDriver()).storedFlag());
            owner.prepare(null, "Cars");
            assertSelection(owner);
            owner.fill(owner.baselineMode());
            var document = owner.save(false);
            var stored = owner.data.read(document);
            assertVehicle(stored, owner.selectedParty.id());
            owner.assertEffect("3");
            if (report) {
                checkReport(owner, stored.get("code").toString());
            } else {
                owner.page.smEdit(
                        owner.kind().route, document.id(), document.name(), owner.item.name());
                assertSelection(owner);
                Assert.assertEquals(owner.page.smLineCount(owner.item.name()), 1);
                owner.sameNumber(owner.page.smLineValues(owner.item.name()).get("الكمية"), "3");
            }
        }
    }

    private static void assertSelection(StoreScenarioTest owner) {
        String field = owner.page.smCarField();
        new WebDriverWait(owner.caseDriver(), Duration.ofSeconds(15))
                .withMessage("نوع البند أو السيارة لا يطابق الإذن")
                .until(
                        d ->
                                owner.page.smChoiceSelected("نوع البند", "السيارات")
                                        && owner.page.smChoiceSelected(
                                                field, owner.selectedParty.name()));
    }

    static void assertVehicle(Map<String, Object> stored, Object car) {
        Assert.assertNotNull(car);
        Assert.assertEquals(stored.get("selectedDestinationId"), car, "Wrong vehicle");
        Assert.assertEquals(
                stored.get("exchangeDestinationType"), "Cars", "Wrong destination type");
        // Exchange orders can include a null carId even with a valid vehicle destination.
        if (stored.get("carId") != null)
            Assert.assertEquals(stored.get("carId"), car, "Wrong car link");
    }

    private static void checkReport(StoreScenarioTest owner, String code) {
        try (var report = new ReportCataloguePage(owner.caseDriver())) {
            report.open(
                    "items-reports",
                    "تقارير الأصناف",
                    "تقرير جهات الصرف",
                    "exchangeDestinationsReport");
            // Retained documents can split another order's heading and lines across pages.
            var store = owner.data.store(1);
            report.choose("المخزن", store.name());
            report.show("استعراض تفصيلي");
            var filters = (Map<?, ?>) report.requestedFilters().get("filters");
            Assert.assertNotNull(filters);
            Assert.assertEquals(filters.get("storeId"), store.id(), "Wrong report store");
            var cells = report.cells();
            Allure.addAttachment(
                    "Vehicle report cells",
                    String.join("\n", cells.stream().map(Cell::toString).toList()));
            assertDetail(
                    cells,
                    owner.item.name(),
                    owner.item.values().get("mainUnitBarcode").toString(),
                    code,
                    owner.selectedParty.name());
        }
    }

    static void assertDetail(
            List<Cell> cells, String item, String barcode, String code, String car) {
        Cell row = ReportTableAssertions.row(cells, item, "الصنف");
        ReportTableAssertions.text(cells, row, "باركود الصنف", barcode);
        ReportTableAssertions.amount(cells, row, "الكمية", "3");
        var above =
                cells.stream().filter(c -> row.page().equals(c.page()) && c.y() < row.y()).toList();
        for (String label : List.of("كود الحركة:", "جهة الصرف:")) {
            var anchor =
                    above.stream()
                            .filter(c -> c.text().strip().equals(label))
                            .max(Comparator.comparingDouble(Cell::y))
                            .orElseThrow(() -> new AssertionError("Missing " + label));
            var line =
                    above.stream()
                            .filter(c -> Math.abs(c.y() - anchor.y()) < anchor.height() / 2)
                            .toList();
            ReportTableAssertions.labeledText(
                    line, label, label.equals("كود الحركة:") ? code : car);
        }
    }
}

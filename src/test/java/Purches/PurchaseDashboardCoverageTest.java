package Purches;

import Plugin_ERP.System_Modules.Login.Coverage.TransactionDashboardPage;
import Plugin_ERP.System_Modules.Login.purches.PurchaseReviewControls;
import TestSupport.DisplayedRowAssertions;
import io.qameta.allure.Allure;
import io.qameta.allure.Story;
import java.util.*;
import org.openqa.selenium.support.ui.Select;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/** Dashboard region and page-size checks keep owned suppliers, areas and purchases isolated. */
public final class PurchaseDashboardCoverageTest extends PurchaseScenarioTest {
    protected PurchaseDocumentKind kind() {
        return PurchaseDocumentKind.INVOICE;
    }

    private PurchaseReviewControls ui;

    @BeforeMethod(alwaysRun = true)
    public void bindControls() {
        ui = new PurchaseReviewControls(driver, page);
    }

    @Test
    @Story("ERP-1716 — مطابقة المشتريات حسب المنطقة بعد عزل المندوب")
    public void dashboardRegionAttribution() {
        String day = page.puListFixtureDate();
        var areaA = data.fixture("area-a", "Areas", PurchaseTestData.fields());
        var supplierA = supplierInArea(areaA);
        var agentA = purchaseAgent("region-agent-a");
        data.seedPurchase(1, "Purchases", day, "1", "0", agentA);
        Assert.assertEquals(data.read(supplierA).get("areaId"), areaA.id());
        data.beginScenario();
        var areaB = data.fixture("area-b", "Areas", PurchaseTestData.fields());
        var supplierB = supplierInArea(areaB);
        var agentB = purchaseAgent("region-agent-b");
        data.seedPurchase(2, "Purchases", day, "1.7", "0", agentB);
        Assert.assertEquals(data.read(supplierB).get("areaId"), areaB.id());
        dashboard();
        DisplayedRowAssertions.amount(
                ui.dashboardRow("اسم المنطقة", areaA.name()), "100", "المشتريات");
        DisplayedRowAssertions.amount(
                ui.dashboardRow("اسم المنطقة", areaB.name()), "170", "المشتريات");
        DisplayedRowAssertions.amount(
                ui.dashboardRow("المندوب", agentA.name()), "100", "المشتريات");
        DisplayedRowAssertions.amount(
                ui.dashboardRow("المندوب", agentB.name()), "170", "المشتريات");
    }

    @Test
    @Story("ERP-1717 — ثبات صفوف جدول الموردين عند تغيير حجم الصفحة")
    public void dashboardSupplierPageSizeKeepsRows() {
        String date = page.puListFixtureDate();
        var owned = new LinkedHashMap<String, String>();
        data.seedPurchase(1, "Purchases", date, "1", "0");
        owned.put(data.supplier().name(), "100");
        dashboard();
        var select = new Select(ui.dashboardTableSelect("المرتجعات"));
        var sizes =
                select.getOptions().stream()
                        .map(e -> e.getDomProperty("value"))
                        .filter(v -> v.matches("\\d+"))
                        .map(Integer::parseInt)
                        .sorted()
                        .toList();
        Allure.addAttachment("Dashboard supplier page sizes", sizes.toString());
        Assert.assertFalse(sizes.isEmpty());
        int smallest = sizes.getFirst();
        for (int i = 2; i <= smallest + 1; i++) {
            data.beginScenario();
            data.seedPurchase(i, "Purchases", date, String.valueOf(i), "0");
            owned.put(data.supplier().name(), String.valueOf(i * 100));
        }
        dashboard();
        select = new Select(ui.dashboardTableSelect("المرتجعات"));
        if (sizes.size() > 1) select.selectByValue(String.valueOf(sizes.getLast()));
        for (var entry : owned.entrySet())
            DisplayedRowAssertions.amount(
                    findSupplierRow(entry.getKey()), entry.getValue(), "الصافي");
        select.selectByValue(String.valueOf(smallest));
        Assert.assertEquals(collectSupplierRows(owned.keySet()), owned);
        if (sizes.size() > 1) {
            select.selectByValue(String.valueOf(sizes.getLast()));
            Assert.assertEquals(collectSupplierRows(owned.keySet()), owned);
        }
    }

    private Map<String, String> collectSupplierRows(Set<String> names) {
        var found = new LinkedHashMap<String, String>();
        for (int pageNo = 1; pageNo <= names.size() + 1; pageNo++) {
            for (String name : names) {
                var row = visibleSupplierRow(name);
                if (row != null) found.put(name, row.get("الصافي"));
            }
            if (!openSupplierPage(pageNo + 1)) break;
        }
        return found;
    }

    private Map<String, String> findSupplierRow(String name) {
        for (int pageNo = 1; pageNo <= 20; pageNo++) {
            var row = visibleSupplierRow(name);
            if (row != null) return row;
            if (!openSupplierPage(pageNo + 1)) break;
        }
        throw new AssertionError("Owned supplier row was not found: " + name);
    }

    private Map<String, String> visibleSupplierRow(String name) {
        for (var table :
                driver.findElements(
                        org.openqa.selenium.By.xpath(
                                "//table[.//thead//th[contains(normalize-space(.),'المرتجعات')]]"))) {
            if (!table.isDisplayed()) continue;
            var headers =
                    table.findElements(org.openqa.selenium.By.cssSelector("thead th")).stream()
                            .map(x -> x.getText().split("\\n")[0].trim())
                            .toList();
            for (var tr : table.findElements(org.openqa.selenium.By.cssSelector("tbody tr"))) {
                var cells = tr.findElements(org.openqa.selenium.By.tagName("td"));
                if (cells.size() != headers.size()
                        || cells.stream().noneMatch(c -> c.getText().contains(name))) continue;
                Map<String, String> result = new LinkedHashMap<>();
                for (int i = 0; i < cells.size(); i++)
                    result.put(headers.get(i), cells.get(i).getText().trim());
                return result;
            }
        }
        return null;
    }

    private boolean openSupplierPage(int pageNo) {
        var tables =
                driver
                        .findElements(
                                org.openqa.selenium.By.xpath(
                                        "//table[.//thead//th[contains(normalize-space(.),'المرتجعات')]]"))
                        .stream()
                        .filter(org.openqa.selenium.WebElement::isDisplayed)
                        .toList();
        if (tables.size() != 1) return false;
        var buttons =
                tables
                        .getFirst()
                        .findElement(org.openqa.selenium.By.xpath("ancestor::*[.//select][1]"))
                        .findElements(
                                org.openqa.selenium.By.cssSelector(
                                        "button[aria-label='Go to page " + pageNo + "']"))
                        .stream()
                        .filter(org.openqa.selenium.WebElement::isDisplayed)
                        .toList();
        if (buttons.size() != 1) return false;
        buttons.getFirst().click();
        return true;
    }

    private void dashboard() {
        new TransactionDashboardPage(driver).open(TransactionDashboardPage.Dashboard.PURCHASES);
        Allure.addAttachment(
                "Dashboard tables",
                driver.findElements(org.openqa.selenium.By.tagName("table")).stream()
                        .filter(org.openqa.selenium.WebElement::isDisplayed)
                        .map(org.openqa.selenium.WebElement::getText)
                        .toList()
                        .toString());
    }

    private PurchaseTestData.Record supplierInArea(PurchaseTestData.Record area) {
        var account = data.account("supplier");
        return data.fixture(
                "supplier",
                "Suppliers",
                PurchaseTestData.fields(
                        "isActive",
                        true,
                        "cashPurchase",
                        true,
                        "creditPurchase",
                        true,
                        "debitNote",
                        true,
                        "purchaseDiscount",
                        true,
                        "isTaxable",
                        false,
                        "isClosed",
                        false,
                        "purchaseReturn",
                        true,
                        "purchaseOrder",
                        true,
                        "dealerType",
                        "Supplier",
                        "isSameBranch",
                        true,
                        "allowanceDays",
                        0,
                        "accountId",
                        account.id(),
                        "areaId",
                        area.id()));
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
}

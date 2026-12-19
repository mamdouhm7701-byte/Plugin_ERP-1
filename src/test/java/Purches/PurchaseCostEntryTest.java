package Purches;

import Plugin_ERP.System_Modules.Login.purches.PurchaseReviewControls;
import TestSupport.BasicDataFixtures;
import io.qameta.allure.Allure;
import io.qameta.allure.Story;
import java.util.*;
import org.openqa.selenium.By;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Cost entry stays in the owned draft until allocation and reversal rules are settled. */
public final class PurchaseCostEntryTest extends PurchaseScenarioTest {
    protected PurchaseDocumentKind kind() {
        return PurchaseDocumentKind.INVOICE;
    }

    private static final String OPEN = "توزيع تكاليف المشتريات";

    @Test
    @Story("ERP-1705 — إغلاق قيمة غير مضافة لا يغيّر المصروفات")
    public void discardUnaddedCost() {
        prepare("Credit");
        fill("picker");
        var ui = new PurchaseReviewControls(driver, page);
        var before = String.valueOf(page.puDocument().get("expenses"));
        ui.dialog(OPEN);
        page.puType(By.cssSelector(".modal.show input[name=value]"), "45");
        ui.close("إغلاق");
        ui.dialog(OPEN);
        Assert.assertEquals(String.valueOf(page.puDocument().get("expenses")), before);
        Assert.assertTrue(page.puPickerRows().stream().noneMatch(row -> row.contains("45")));
        ui.close("إغلاق");
        page.puWaitNet("300");
        assertStock("0");
    }

    @Test
    @Story("ERP-1702 — إضافة مصروف نقل بقيمة 30 إلى قائمة التكاليف")
    public void addSingleFreightExpense() {
        try (var owner = new BasicDataFixtures(driver)) {
            owner.beginScenario();
            var freight = expense(owner, "freight");
            var ui = openCostDraft();
            ui.cost(freight.name(), paymentChoice(ui), "30");
            ui.modalButton("إضافة");
            ui.awaitCost(freight.name());
            assertExpense(freight.name(), "30");
            ui.close("إغلاق");
            Assert.assertTrue(page.puSaves().isEmpty());
            assertStock("0");
        }
    }

    @Test
    @Story("ERP-1703 — مجموع مصروفين مختلفين يساوي 50 دون استبدال")
    public void sumDistinctExpenseEntries() {
        try (var owner = new BasicDataFixtures(driver)) {
            owner.beginScenario();
            var freight = expense(owner, "freight");
            var cover = expense(owner, "insurance");
            var ui = openCostDraft();
            String methodName = paymentChoice(ui);
            ui.cost(freight.name(), methodName, "30");
            ui.modalButton("إضافة");
            ui.awaitCost(freight.name());
            ui.cost(cover.name(), methodName, "20");
            ui.modalButton("إضافة");
            ui.awaitCost(cover.name());
            assertExpense(freight.name(), "30");
            assertExpense(cover.name(), "20");
            var expenses = (List<?>) page.puDocument().get("expenses");
            Assert.assertEquals(expenses.size(), 2);
            ui.close("إغلاق");
            Assert.assertTrue(page.puSaves().isEmpty());
            assertStock("0");
        }
    }

    @Test
    @Story("ERP-1704 — استقلال وسم الضريبة بين مصروفين")
    public void independentExpenseTaxFlags() {
        try (var owner = new BasicDataFixtures(driver)) {
            owner.beginScenario();
            var taxed = expense(owner, "taxed");
            var plain = expense(owner, "plain");
            var ui = openCostDraft();
            String methodName = paymentChoice(ui);
            ui.cost(taxed.name(), methodName, "100");
            ui.label("خاضع للضريبة");
            ui.modalButton("إضافة");
            ui.awaitCost(taxed.name());
            ui.cost(plain.name(), methodName, "100");
            ui.modalButton("إضافة");
            ui.awaitCost(plain.name());
            assertExpense(taxed.name(), "100");
            assertExpense(plain.name(), "100");
            var expenses = (List<Map<String, Object>>) page.puDocument().get("expenses");
            Allure.addAttachment("Cost tax draft", String.valueOf(expenses));
            Assert.assertEquals(taxFlag(expenses, taxed), Boolean.TRUE);
            Assert.assertEquals(taxFlag(expenses, plain), Boolean.FALSE);
            ui.close("إغلاق");
            Assert.assertTrue(page.puSaves().isEmpty());
            assertStock("0");
        }
    }

    @Test
    @Story("V05 إلى V07 — رصد حدود المصروف والتكرار دون اعتماد سياسة")
    public void observePendingCostLimits() {
        try (var owner = new BasicDataFixtures(driver)) {
            owner.beginScenario();
            var freight = expense(owner, "freight");
            var ui = openCostDraft();
            String methodName = paymentChoice(ui);
            ui.cost(freight.name(), methodName, "30");
            ui.modalButton("إضافة");
            ui.awaitCost(freight.name());
            for (String value : List.of("0", "-1", "10")) {
                ui.cost(freight.name(), methodName, value);
                var add = ui.field(".modal.show button[type=submit]");
                if (add.isEnabled()) ui.modalButton("إضافة");
                Allure.addAttachment("Cost duplicate " + value, ui.modalText());
            }
            ui.close("إغلاق");
            Assert.assertTrue(page.puSaves().isEmpty());
            assertStock("0");
        }
    }

    private PurchaseReviewControls openCostDraft() {
        prepare("Credit");
        fill("picker");
        var ui = new PurchaseReviewControls(driver, page);
        Allure.addAttachment(
                "Invoice buttons",
                driver.findElements(By.tagName("button")).stream()
                        .map(org.openqa.selenium.WebElement::getText)
                        .filter(text -> !text.isBlank())
                        .toList()
                        .toString());
        ui.dialog(OPEN);
        Allure.addAttachment("Cost controls", ui.modalText());
        return ui;
    }

    private String paymentChoice(PurchaseReviewControls ui) {
        var method = data.payment();
        String methodField = ".modal.show div[name=paymentMethod] input[type=search]";
        var choices = ui.options(methodField);
        Allure.addAttachment("Cost payment options", choices.toString());
        return choices.stream()
                .filter(s -> s.contains(method.name()))
                .findFirst()
                .orElseGet(
                        () ->
                                choices.stream()
                                        .filter(x -> x.contains("آجل") || x.contains("اجل"))
                                        .findFirst()
                                        .orElseThrow());
    }

    private Boolean taxFlag(
            List<Map<String, Object>> expenses, BasicDataFixtures.Record expense) {
        return expenses.stream()
                .filter(
                        row ->
                                expense.id().equals(row.get("expenseId"))
                                        || String.valueOf(row).contains(expense.name()))
                .map(
                        row ->
                                row.get("isTaxApplied") instanceof Boolean flag
                                        ? flag
                                        : row.get("taxable") instanceof Boolean flag
                                                ? flag
                                                : null)
                .findFirst()
                .orElseThrow();
    }

    private BasicDataFixtures.Record expense(BasicDataFixtures owner, String key) {
        return owner.fixture(
                key,
                "Expenses",
                BasicDataFixtures.fields("accountId", owner.incomeStatementAccount(key).id()));
    }

    private void assertExpense(String name, String value) {
        var rows = page.puPickerRows().stream().filter(t -> t.contains(name)).toList();
        Assert.assertEquals(rows.size(), 1);
        Assert.assertTrue(
                Arrays.stream(rows.getFirst().replace(name, "").split("\\s+"))
                        .anyMatch(x -> Plugin_ERP.Util.DecimalAmountComparison.matches(x, value)),
                rows.toString());
    }
}

/* شرح الملف: يمنع تكرار باركود صنف تجهيز الفاتورة بين الحالات، مع ثبات بيانات نفس الحالة وتنظيف الأصناف قبل مراجعها. */
package FinancialMovementsTest;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.math.BigDecimal;
import java.util.Map;

public final class FinancialInvoiceIdentityTest {
    @Test
    public void namedInvoicesShareOnlyTheirCaseReferencesAndKeepDifferentAmounts() {
        var api = new FinancialFixtureApiStub();
        try (var data = new FinancialTestData(api.driver())) {
            data.beginScenario();
            var definitions = new FinancialFixtureDefinitions(data);
            String date = java.time.LocalDate.now().toString();
            var first =
                    definitions.invoice(false, new BigDecimal("50"), "pair", date, "debt-first");
            var second =
                    definitions.invoice(false, new BigDecimal("100"), "pair", date, "debt-second");
            Assert.assertNotEquals(first.id(), second.id());
            Assert.assertEquals(first.values().get("dealerId"), second.values().get("dealerId"));
            Assert.assertEquals(data.read(first).get("net"), new BigDecimal("100"));
            Assert.assertEquals(data.read(second).get("net"), new BigDecimal("200"));
            Assert.assertEquals(
                    api.records.values().stream()
                            .filter(r -> r.containsKey("mainUnitBarcode"))
                            .count(),
                    1L);
            Assert.assertEquals(
                    definitions
                            .invoice(false, new BigDecimal("50"), "pair", date, "debt-first")
                            .id(),
                    first.id());
            int before = api.records.size();
            Assert.expectThrows(
                    IllegalArgumentException.class,
                    () -> definitions.invoice(false, new BigDecimal("50"), "pair", date, "../bad"));
            Assert.assertEquals(api.records.size(), before);
        }
    }

    @Test
    public void explicitHistoricalDateIsScopedToRequestedInvoiceAndInvalidDateCreatesNothing() {
        var api = new FinancialFixtureApiStub();
        try (var data = new FinancialTestData(api.driver())) {
            data.beginScenario();
            var definitions = new FinancialFixtureDefinitions(data);
            Assert.expectThrows(
                    java.time.format.DateTimeParseException.class,
                    () -> definitions.invoice(false, new BigDecimal("50"), "dated", "2026-02-30"));
            Assert.assertTrue(api.records.isEmpty());
            var dated = definitions.invoice(false, new BigDecimal("50"), "dated", "2026-01-10");
            Assert.assertEquals(data.read(dated).get("transactionDate"), "2026-01-10");
            Assert.assertEquals(data.read(dated).get("dueDate"), "2026-01-10");
            data.beginScenario();
            var current = data.invoice(true, new BigDecimal("50"));
            Assert.assertEquals(
                    data.read(current).get("transactionDate"),
                    java.time.LocalDate.now().toString());
        }
    }

    @Test
    public void eachInvoiceScenarioHasItsOwnBarcodeWhileRepeatedCallsReuseItsFixture() {
        var api = new FinancialFixtureApiStub();
        try (var data = new FinancialTestData(api.driver())) {
            data.beginScenario();
            var first = data.invoice(false, new BigDecimal("50"));
            var firstItem =
                    api.records.values().stream()
                            .filter(r -> r.containsKey("mainUnitBarcode"))
                            .findFirst()
                            .orElseThrow();
            Assert.assertEquals(data.invoice(false, new BigDecimal("50")).id(), first.id());
            data.beginScenario();
            var second = data.invoice(true, new BigDecimal("50"));
            Assert.assertNotEquals(first.id(), second.id());
            var items =
                    api.records.values().stream()
                            .filter(r -> r.containsKey("mainUnitBarcode"))
                            .toList();
            Assert.assertEquals(items.size(), 2);
            Assert.assertNotEquals(
                    items.get(0).get("mainUnitBarcode"), items.get(1).get("mainUnitBarcode"));
            String barcode = firstItem.get("mainUnitBarcode").toString();
            Assert.assertTrue(barcode.startsWith("FM"));
            Assert.assertTrue(barcode.length() < 50);
            for (Map<String, Object> item : items) Assert.assertNotNull(item.get("mainUnitId"));
        }
    }
}

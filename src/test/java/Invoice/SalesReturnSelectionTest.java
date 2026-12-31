/* شرح الملف: اختبارات تحديد أصناف مرتجع المبيعات (8625): تحديد الكل وإلغاء الكل، واختيار صنف أو
 * استبعاده، والتأكد أن الإجمالي والمخزون ورصيد العميل يتأثرون بالأصناف المحددة فقط.
 */
package Invoice;

import Plugin_ERP.System_Modules.Login.Invoice.SalesReturnPage;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.Test;

public class SalesReturnSelectionTest extends SalesScenarioTest {
    // Every subset of 100, 200 and 400 has its own total, so a wrong line changes the net.
    private static final List<String> QUANTITIES = List.of("1", "2", "4");

    private List<SalesTestData.Record> items;
    private List<BigDecimal> stockBefore;
    private SalesTestData.Record source;

    @Override
    protected SalesDocumentKind kind() {
        return SalesDocumentKind.RETURN;
    }

    @Test(priority = 1)
    @Severity(SeverityLevel.CRITICAL)
    @Story("RS-01 ظهور مربعات التحديد عند فتح المرتجع")
    public void linesOpenSelectedWithSelectionBoxes() {
        openReturnOfThreeItems("0");
        assertSelected(true, true, true);
        page.slWaitNet(salesNet("700"));
    }

    @Test(priority = 2)
    @Severity(SeverityLevel.CRITICAL)
    @Story("RS-02 إلغاء الكل ثم تحديد الكل")
    public void clearAllKeepsLinesAndSelectAllRestores() {
        openReturnOfThreeItems("0");
        returns().slClearAllLines();
        assertSelected(false, false, false);
        page.slWaitNet("0");
        Assert.assertTrue(page.slSaveDisabled(), "لا يُحفظ مرتجع من غير أصناف محددة");

        returns().slSelectAllLines();
        assertSelected(true, true, true);
        page.slWaitNet(salesNet("700"));
        Assert.assertFalse(page.slSaveDisabled(), "الحفظ متاح بعد تحديد الكل");
    }

    @Test(priority = 3)
    @Severity(SeverityLevel.BLOCKER)
    @Story("RS-03 تحديد الكل ثم استبعاد صنف وحفظ المرتجع")
    public void excludingOneLineReturnsTheRest() {
        openReturnOfThreeItems("0");
        var customerBefore = data.read(customer);
        returns().slSelectLine(items.get(1).name(), false);
        assertSelected(true, false, true);
        page.slWaitNet(salesNet("500"));

        var stored = data.read(save(false));
        assertReturned(stored, "1", "0", "4");
        TestSupport.DecimalAmountAssertions.amount(stored.get("net"), salesNet("500"));
        assertCustomerDelta(customerBefore, "-500");
    }

    @Test(priority = 4)
    @Severity(SeverityLevel.BLOCKER)
    @Story("RS-04 إلغاء الكل ثم اختيار صنف واحد وحفظ المرتجع")
    public void clearAllThenPickOneReturnsOnlyIt() {
        openReturnOfThreeItems("0");
        returns().slClearAllLines();
        returns().slSelectLine(items.get(2).name(), true);
        assertSelected(false, false, true);
        page.slWaitNet(salesNet("400"));
        assertReturned(data.read(save(false)), "0", "0", "4");

        openLinkedReturn(marker + "-second");
        page.slWaitNet(salesNet("300"));
        for (int i = 0; i < 2; i++)
            sameNumber(page.slLineValues(items.get(i).name()).get("الكمية"), QUANTITIES.get(i));
        Assert.assertEquals(
                page.slLineCount(items.get(2).name()), 0, "الصنف المرتجع بالكامل لا يظهر ثانية");
    }

    @Test(priority = 5)
    @Severity(SeverityLevel.CRITICAL)
    @Story("RS-05 خصم الفاتورة على الأصناف المحددة فقط")
    public void discountFollowsSelectedLines() {
        openReturnOfThreeItems("10");
        page.slWaitNet(salesNet("630"));
        returns().slSelectLine(items.get(2).name(), false);
        assertSelected(true, true, false);
        page.slWaitNet(salesNet("270"));

        var stored = data.read(save(false));
        assertReturned(stored, "1", "2", "0");
        TestSupport.DecimalAmountAssertions.amount(stored.get("net"), salesNet("270"));
    }

    @Test(priority = 6)
    @Severity(SeverityLevel.NORMAL)
    @Story("RS-06 إلغاء الكل في فاتورة عليها خصم")
    public void clearAllWithDiscountLeavesZeroNet() {
        openReturnOfThreeItems("10");
        page.slWaitNet(salesNet("630"));
        returns().slClearAllLines();
        assertSelected(false, false, false);
        page.slWaitNet("0");
        for (String total : List.of("خصم", "الضريبة")) sameNumber(page.slTotals().get(total), "0");
    }

    @Test(priority = 7)
    @Severity(SeverityLevel.NORMAL)
    @Story("RS-07 المرتجع الحر من غير فاتورة")
    public void freeReturnKeepsRemoveButton() {
        prepare("Credit");
        fill("picker");
        Assert.assertFalse(
                returns().slOffersLineSelection(), "مربعات التحديد للمرتجع من فاتورة فقط");
        page.slRemoveLine(item.name());
    }

    private SalesReturnPage returns() {
        return (SalesReturnPage) page;
    }

    private void openReturnOfThreeItems(String discountPercentage) {
        if (!discountPercentage.equals("0")) data.customer(Integer.parseInt(discountPercentage));
        // The return customer picker lists only customers with source invoices.
        prepare("Credit", false, false, false);
        items = List.of(item, ownItem(2), ownItem(3));
        var beforeSale = items.stream().map(record -> number(data.balance(record, 1))).toList();
        source =
                new SalesSeedInvoices(data)
                        .withItems(
                                101, page.slDocumentDate(), items, QUANTITIES, discountPercentage);
        stockBefore = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            var afterSale = beforeSale.get(i).subtract(new BigDecimal(QUANTITIES.get(i)));
            awaitStock(items.get(i), afterSale);
            stockBefore.add(afterSale);
        }
        openLinkedReturn(marker);
        for (var record : items)
            Assert.assertEquals(page.slLineCount(record.name()), 1, record.name());
    }

    private void openLinkedReturn(String notes) {
        // Start from the invoice list, as a user does. Opening from the new-return form reloads the
        // page, and branch settings that arrive after the invoice then leave tax at zero (RS-12).
        page.slOpen("invoice-list");
        page.slLinkedReturn(source.id(), items.getFirst().name());
        page.slCapture(marker, data.store(1).id(), item.id(), kind().endpoint);
        page.slNotes(notes);
        Assert.assertEquals(page.slDocument().get("sourceTransactionId"), source.id());
    }

    private void assertSelected(boolean... expected) {
        int selected = 0;
        for (int i = 0; i < expected.length; i++) {
            String name = items.get(i).name();
            Assert.assertEquals(page.slLineCount(name), 1, "الصنف يبقى في القائمة: " + name);
            Assert.assertEquals(returns().slLineSelected(name), expected[i], "علامة " + name);
            if (expected[i]) selected++;
        }
        Assert.assertEquals(
                returns().slAllLinesSelected(), selected == expected.length, "علامة تحديد الكل");
        Assert.assertEquals(
                returns().slSomeLinesSelected(),
                selected > 0 && selected < expected.length,
                "علامة التحديد الجزئي");
    }

    /** Quantity 0 means the line was left out: not stored, and its stock did not move. */
    @SuppressWarnings("unchecked")
    private void assertReturned(Map<String, Object> stored, String... quantities) {
        Map<Object, BigDecimal> expected = new HashMap<>(), actual = new HashMap<>();
        for (int i = 0; i < quantities.length; i++)
            if (!quantities[i].equals("0"))
                expected.put(items.get(i).id(), new BigDecimal(quantities[i]));
        for (var line : (List<Map<String, Object>>) stored.get("lines"))
            Assert.assertNull(
                    actual.put(
                            line.get("itemId"), number(line.get("quantity")).stripTrailingZeros()),
                    "صنف مكرر في المرتجع");
        Assert.assertEquals(actual, expected, "الأصناف والكميات المرتجعة");
        Assert.assertEquals(stored.get("sourceTransactionId"), source.id(), "الفاتورة الأصلية");
        // Returned items first, so the untouched ones are read after the save took effect.
        for (boolean returned : new boolean[] {true, false})
            for (int i = 0; i < quantities.length; i++)
                if (returned != quantities[i].equals("0"))
                    awaitStock(items.get(i), stockBefore.get(i).add(new BigDecimal(quantities[i])));
    }

    private void awaitStock(SalesTestData.Record record, BigDecimal expected) {
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .withMessage(() -> "مخزون " + record.name() + " المتوقع " + expected)
                .until(d -> number(data.balance(record, 1)).compareTo(expected) == 0);
    }
}

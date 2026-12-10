package Invoice;

import io.qameta.allure.Allure;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/** R-04: native source route and remaining-quantity model verified in Demo's published client. */
public final class SalesCreateSourceTest extends SalesScenarioTest {
    private SalesDocumentKind selected = SalesDocumentKind.INVOICE;

    @Override
    protected SalesDocumentKind kind() {
        return selected;
    }

    @DataProvider
    public Object[][] sources() {
        return new Object[][] {{SalesDocumentKind.ORDER}, {SalesDocumentKind.QUOTATION}};
    }

    @Test(dataProvider = "sources", groups = "sales-create-sheet")
    public void partialThenFullSourceConsumptionLeavesNoQuantityForAnotherInvoice(
            SalesDocumentKind sourceKind) {
        selected = sourceKind;
        prepare("Credit");
        var zeroDebt = data.read(customer);
        fill("picker");
        var source = save(false);
        sameNumber(firstLine(data.read(source)).get("quantity"), "3");
        selected = SalesDocumentKind.INVOICE;
        var first = convert(source, sourceKind, "1", "3");
        sameNumber(firstLine(data.read(source)).get("consumedQuantity"), "1");
        var second = convert(source, sourceKind, "2", "2");
        Assert.assertNotEquals(first.id(), second.id());
        sameNumber(firstLine(data.read(source)).get("consumedQuantity"), "3");
        assertStock("3");
        String debt = sourceKind == SalesDocumentKind.ORDER ? "300" : "0";
        assertCustomerDelta(zeroDebt, debt);
        for (int index : List.of(1, 2))
            initialBalances.put(index, number(data.balance(item, index)));
        openSource(source, sourceKind);
        Assert.assertTrue(
                ((List<?>) page.slDocument().get("lines")).isEmpty(),
                "Fully consumed source must not offer its original quantities again");
        rejectSave();
        sameNumber(firstLine(data.read(source)).get("consumedQuantity"), "3");
        assertCustomerDelta(zeroDebt, debt);
        Allure.label("sheetCase", "R-04");
    }

    private SalesTestData.Record convert(
            SalesTestData.Record source,
            SalesDocumentKind sourceKind,
            String quantity,
            String remaining) {
        paymentType = sourceKind == SalesDocumentKind.ORDER ? "Credit" : "Cash";
        if (paymentType.equals("Cash")) payment = data.payment();
        openSource(source, sourceKind);
        var draft = page.slDocument();
        Assert.assertEquals(firstLine(draft).get("itemId"), item.id());
        sameNumber(firstLine(draft).get("quantity"), remaining);
        Assert.assertEquals(
                draft.get("paymentType"),
                paymentType,
                "Retain the source conversion's native payment type rather than editing a locked field");
        page.slQuantity(item.name(), quantity);
        page.slWaitNet(salesNet(number(quantity).multiply(number("100")).toPlainString()));
        var saved = save(false);
        var stored = data.read(saved);
        Assert.assertEquals(stored.get("sourceTransactionId"), source.id());
        Assert.assertEquals(stored.get("sourceTransactionType"), sourceType(sourceKind));
        sameNumber(firstLine(stored).get("quantity"), quantity);
        return saved;
    }

    private void openSource(SalesTestData.Record source, SalesDocumentKind sourceKind) {
        capture();
        marker = "QA-SL-" + UUID.randomUUID().toString().substring(0, 12);
        page.slOpen(
                "invoice/new?sourceTransactionId="
                        + URLEncoder.encode(source.id().toString(), StandardCharsets.UTF_8)
                        + "&sourceTransactionType="
                        + sourceType(sourceKind));
        page.slFormReady();
        new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(35))
                .until(d -> source.id().equals(page.slDocument().get("sourceTransactionId")));
        Assert.assertEquals(page.slDocument().get("sourceTransactionId"), source.id());
        page.slCapture(marker, data.store(1).id(), item.id(), SalesDocumentKind.INVOICE.endpoint);
        page.slNotes(marker);
    }

    private static String sourceType(SalesDocumentKind kind) {
        return kind == SalesDocumentKind.QUOTATION ? "Quotation" : kind.type;
    }
}

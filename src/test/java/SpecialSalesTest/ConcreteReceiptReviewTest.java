package SpecialSalesTest;

import Plugin_ERP.Business.Calculator.*;
import Plugin_ERP.System_Modules.Login.Coverage.*;
import Plugin_ERP.System_Modules.Login.SpecialSales.*;
import java.time.*;
import java.util.*;
import org.testng.Assert;

public final class ConcreteReceiptReviewTest extends BulkInvoiceRangeTest {
    @org.testng.annotations.Test(description = "ERP-1759")
    public void selectingFirstReceiptDoesNotLoadLastSavedQuantity() {
        TestSupport.ConcreteReviewScope.require(driver);
        var first = source(1, LocalDate.now());
        var last = source(3, LocalDate.now());
        Assert.assertNotEquals(first.code(), last.code());
        restartPage();
        ((PointOfSalePage) page).invoices();
        page.invoiceAction(first.id(), first.code(), "edit");
        page.awaitInvoice(first.id());
        Assert.assertEquals(lines().size(), 1);
        var line = (Map<?, ?>) lines().getFirst();
        Assert.assertEquals(line.get("itemId"), item.id());
        number(line.get("quantity"), "1");
        number(page.document().get("net"), first.sales().toPlainString());
        Assert.assertNotEquals(first.sales(), last.sales());
        restartPage();
    }
}

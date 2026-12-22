package Purches;

import TestSupport.PostingDocument;
import org.openqa.selenium.WebDriver;

public final class PurchasePostingDocuments {
    private PurchasePostingDocuments() {}

    public static void withOwned(WebDriver driver, boolean returns, PostingDocument action) {
        try (var data = new PurchaseTestData(driver)) {
            data.beginScenario();
            var record =
                    data.seedPurchase(
                            1,
                            returns ? "ReturnPurchases" : "Purchases",
                            java.time.LocalDate.now().toString(),
                            "1",
                            "0");
            var supplier = data.supplier().values().get("accountId");
            action.inspect(
                    new PostingDocument.Source(
                            record.id(),
                            () -> data.read(record),
                            returns ? supplier : null,
                            returns ? null : supplier));
        }
    }
}

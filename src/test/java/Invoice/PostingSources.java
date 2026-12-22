package Invoice;

import TestSupport.PolicyItemRecipe;
import TestSupport.PostingDocument;
import org.openqa.selenium.WebDriver;

/** Delegate to the existing owner for the selected posting document. */
final class PostingSources {
    private PostingSources() {}

    static void create(WebDriver driver, String kind, PostingDocument action) {
        switch (kind) {
            case "ReturnSales", "SalesOrder" -> {
                try (var owner = new SalesTestData(driver)) {
                    owner.beginScenario();
                    var record =
                            kind.equals("SalesOrder")
                                    ? owner.seedInvoice(
                                            1,
                                            kind,
                                            java.time.LocalDate.now().toString(),
                                            "1",
                                            "100")
                                    : new SalesSeedInvoices(owner)
                                            .create(
                                                    1,
                                                    kind,
                                                    java.time.LocalDate.now().toString(),
                                                    "1",
                                                    "0",
                                                    owner.agent(),
                                                    owner.fixture(
                                                            "posting-return-item",
                                                            "Items",
                                                            PolicyItemRecipe.create(
                                                                    owner.itemValues(),
                                                                    "100",
                                                                    false)));
                    var customer = owner.customer().values().get("accountId");
                    var bank =
                            kind.equals("SalesOrder")
                                    ? owner.bank().values().get("accountId")
                                    : null;
                    action.inspect(
                            new PostingDocument.Source(
                                    record.id(), () -> owner.read(record), bank, customer));
                }
            }
            case "Purch", "ReturnPurch" ->
                    Purches.PurchasePostingDocuments.withOwned(
                            driver, kind.equals("ReturnPurch"), action);
            case "ExchangeOrder",
                    "AdditionOrder",
                    "StorageTransfer",
                    "DamageAdjustment",
                    "ManufacturingOrder" ->
                    StoreTest.InventoryPostingDocuments.withOwned(
                            driver,
                            switch (kind) {
                                case "ExchangeOrder" -> "EXCHANGE";
                                case "AdditionOrder" -> "ADDITION";
                                case "StorageTransfer" -> "TRANSFER";
                                case "DamageAdjustment" -> "DAMAGE";
                                default -> "MANUFACTURING";
                            },
                            action);
            default ->
                    FinancialMovementsTest.FinancialPostingDocuments.withOwned(
                            driver,
                            switch (kind) {
                                case "Collections" -> "RECEIPT";
                                case "Payments" -> "PAYMENT";
                                case "Expenses" -> "EXPENSE";
                                case "Incomes" -> "INCOME";
                                case "CustomerDiscounts" -> "CUSTOMER_DISCOUNT";
                                case "SupplierDiscounts" -> "SUPPLIER_DISCOUNT";
                                case "TransfersAndSettlements" -> "TRANSFER";
                                default -> throw new IllegalArgumentException(kind);
                            },
                            action);
        }
    }
}

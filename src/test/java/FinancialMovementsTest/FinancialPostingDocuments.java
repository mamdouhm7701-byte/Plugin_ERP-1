package FinancialMovementsTest;

import Plugin_ERP.System_Modules.Login.FinancialMovements.*;
import TestSupport.PostingDocument;
import org.openqa.selenium.WebDriver;

public final class FinancialPostingDocuments {
    private FinancialPostingDocuments() {}

    public static void withOwned(WebDriver browser, String kind, PostingDocument action) {
        var selected = FinancialMovementKind.valueOf(kind);
        class Owner extends FinancialScenarioTest {
            protected FinancialMovementKind kind() {
                return selected;
            }

            protected FinancialMovementPage movementPage() {
                return new FinancialMovementPage(driver);
            }

            void run() {
                driver = browser;
                newFinancialScenario();
                try (AutoCloseable cleanup = this::retryFinancialCleanup) {
                    prepare(false);
                    fill("125", false, false);
                    var record = persist(false, "125");
                    Object counterparty = party == null ? null : party.values().get("accountId");
                    Object bank =
                            selected.discount()
                                    ? null
                                    : data.bank(selected == FinancialMovementKind.TRANSFER ? 2 : 1)
                                            .values()
                                            .get("accountId");
                    Object debit =
                            switch (selected) {
                                case RECEIPT, INCOME, TRANSFER -> bank;
                                case PAYMENT, EXPENSE, SUPPLIER_DISCOUNT -> counterparty;
                                case CUSTOMER_DISCOUNT -> null;
                            };
                    Object credit =
                            switch (selected) {
                                case RECEIPT, INCOME, CUSTOMER_DISCOUNT -> counterparty;
                                case PAYMENT, EXPENSE -> bank;
                                case TRANSFER -> data.safe(1).values().get("accountId");
                                case SUPPLIER_DISCOUNT -> null;
                            };
                    action.inspect(
                            new PostingDocument.Source(
                                    record.id(),
                                    () -> data.read(record),
                                    debit,
                                    credit,
                                    () -> {
                                        if (selected == FinancialMovementKind.TRANSFER)
                                            data.removeReversedTransfer(record);
                                    }));
                } catch (RuntimeException e) {
                    throw e;
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        new Owner().run();
    }
}

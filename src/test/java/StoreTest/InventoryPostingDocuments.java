package StoreTest;

import Plugin_ERP.System_Modules.Login.StoreModel.StoreModulePage;
import TestSupport.PostingDocument;
import org.openqa.selenium.WebDriver;

public final class InventoryPostingDocuments {
    private InventoryPostingDocuments() {}

    public static void withOwned(WebDriver browser, String kind, PostingDocument action) {
        withOwned(browser, kind, action, null, false);
    }

    public static void verifyManufacturingCost(WebDriver browser, String mode) {
        if (!java.util.Set.of("barcode", "picker").contains(mode))
            throw new IllegalArgumentException(mode);
        withOwned(browser, "MANUFACTURING", source -> source.verifyStock().run(), mode, false);
    }

    public static void withValuedManufacturing(WebDriver browser, PostingDocument action) {
        withOwned(browser, "MANUFACTURING", action, "barcode", true);
    }

    private static void withOwned(
            WebDriver browser,
            String kind,
            PostingDocument action,
            String costMode,
            boolean postingPrerequisite) {
        var selected = StoreMovementKind.valueOf(kind);
        boolean scanCosts =
                selected == StoreMovementKind.MANUFACTURING
                        && System.getenv("ERP_UI_SCAN") != null
                        && "ManufacturingOrder".equals(System.getenv("ERP_POSTING_KINDS"));
        class Owner extends StoreScenarioTest {
            protected StoreMovementKind kind() {
                return selected;
            }

            protected StoreModulePage movementPage() {
                return new StoreModulePage(driver);
            }

            @Override
            protected StoreTestData.Record ownItem(int index) {
                if (selected != StoreMovementKind.MANUFACTURING) return super.ownItem(index);
                return new StoreFixtureDefinitions(data).manufactured(index, costMode == null);
            }

            private void logCosts(String phase) {
                var storeId = data.store(1).id();
                for (var owned : java.util.List.of(data.item(2), item)) {
                    var readback = data.read(owned);
                    if (owned == item && phase.equals("before")) {
                        System.out.printf(
                                "Manufacturing BOM storeMatch=%s%n",
                                storeId.equals(readback.get("componentsStoreId")));
                        if (readback.get("components") instanceof java.util.List<?> components)
                            for (Object value : components) {
                                var part = (java.util.Map<?, ?>) value;
                                System.out.printf(
                                        "Manufacturing BOM rawMatch=%s unitMatch=%s required=%s%n",
                                        data.item(2).id().equals(part.get("componentId")),
                                        data.unit(1).id().equals(part.get("unitId")),
                                        part.get("requiredQuantity"));
                            }
                    }
                    var stores = (java.util.List<?>) readback.get("stores");
                    var stockRow =
                            stores.stream()
                                    .map(v -> (java.util.Map<?, ?>) v)
                                    .filter(v -> storeId.equals(v.get("storeId")))
                                    .findFirst()
                                    .orElseThrow();
                    System.out.printf(
                            "Manufacturing %s %s balance=%s cost=%s%n",
                            owned == item ? "product" : "raw",
                            phase,
                            stockRow.get("currentBalance"),
                            stockRow.get("costPrice"));
                }
            }

            @Override
            protected void fill(String mode) {
                if (costMode != null) ManufacturingCostChecks.before(data, item);
                if (scanCosts) logCosts("before");
                super.fill(mode);
            }

            void run() {
                driver = browser;
                beginStoreScenario();
                try (AutoCloseable cleanup = this::retryStoreCleanup) {
                    var record =
                            create(
                                    costMode == null ? baselineMode() : costMode,
                                    false,
                                    defaultParty());
                    if (costMode != null)
                        ManufacturingCostChecks.after(data, item, record, postingPrerequisite);
                    if (scanCosts) logCosts("after");
                    Object stock = data.store(1).values().get("accountId");
                    Object other =
                            selected.party() ? selectedParty.values().get("accountId") : null;
                    Object debit =
                            switch (selected) {
                                case TRANSFER -> data.store(2).values().get("accountId");
                                case ADDITION, MANUFACTURING -> stock;
                                case EXCHANGE, DAMAGE -> other;
                            };
                    Object credit = selected == StoreMovementKind.ADDITION ? other : stock;
                    action.inspect(
                            new PostingDocument.Source(
                                    record.id(),
                                    () -> data.read(record),
                                    debit,
                                    credit,
                                    () -> {},
                                    () -> assertEffect("3")));
                } catch (org.testng.SkipException skipped) {
                    if (skipped.getSuppressed().length != 0)
                        throw new AssertionError("تعذّر تنظيف بيانات التصنيع", skipped);
                    throw skipped;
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

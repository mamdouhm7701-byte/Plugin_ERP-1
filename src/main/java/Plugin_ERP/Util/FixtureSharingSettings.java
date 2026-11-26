package Plugin_ERP.Util;

import java.util.*;

/**
 * Explicit sharing contracts and sanitized effective settings for native runs and Studio replay.
 */
public final class FixtureSharingSettings {
    public static final int VERSION = 4;
    public static final String MASTER_BROWSE = "fixture.master.browse.scope";
    public static final String PURCHASE_FILTERS = "fixture.purchase.filters.scope";
    public static final String MASTER_PARALLEL = "suite.activityMasters.parallel";
    public static final String SALES = "fixture.sales.browse.scope";
    public static final String MEASURED = "measured";
    public static final String MEASURED_CLASS = "Invoice.SalesListCoverageTest";
    public static final List<String> MEASURED_METHODS =
            List.of(
                    "ownCustomerFilterReturnsOnlyOwnDocuments",
                    "exactCodeFilterFindsOwnedDocument",
                    "notesFilterFindsOwnedDocument",
                    "sortingCodeKeepsOwnedRecords",
                    "clearingCodeRestoresOwnCustomerScope",
                    "clearingNotesRestoresBothOwnedInvoices",
                    "conflictingCodeAndNotesRecoverWhenBothMatch");

    private FixtureSharingSettings() {}

    public static boolean sharedMasterBrowse() {
        return scoped(System.getProperties(), MASTER_BROWSE, "class").get("scope").equals("class");
    }

    public static boolean sharedPurchaseFilters() {
        return scoped(System.getProperties(), PURCHASE_FILTERS, "case")
                .get("scope")
                .equals("class");
    }

    public static boolean parallelActivityMasters() {
        return Boolean.parseBoolean(System.getProperty(MASTER_PARALLEL, "false"));
    }

    private static Map<String, String> scoped(Properties properties, String key, String fallback) {
        String value = properties.getProperty(key, fallback);
        if (!Set.of("case", "class").contains(value))
            throw new IllegalArgumentException(key + " must be case or class");
        if ("case".equals(properties.getProperty("fixture.dataset.scope")))
            return setting("case", "fixture.dataset.scope");
        return setting(value, properties.containsKey(key) ? key : "default");
    }

    public static boolean sharedSalesBrowse() {
        return sales(System.getProperties()).get("scope").equals("class");
    }

    public static boolean sharedSalesBrowse(String testClass, String method) {
        var scope = sales(System.getProperties()).get("scope");
        return scope.equals("class")
                || (scope.equals(MEASURED)
                        && MEASURED_CLASS.equals(testClass)
                        && MEASURED_METHODS.contains(method));
    }

    public static Map<String, Object> snapshot() {
        return snapshot(System.getProperties());
    }

    public static Map<String, Object> studioSnapshot(boolean shared, String pagination) {
        return studioSnapshot(shared, pagination, "class", "case", false);
    }

    public static Map<String, Object> studioSnapshot(
            boolean shared,
            String pagination,
            String masters,
            String purchaseFilters,
            boolean parallelMasters) {
        var properties = new Properties();
        properties.setProperty(SALES, shared ? MEASURED : "case");
        properties.setProperty("fixture.pagination.scope", pagination);
        properties.setProperty(MASTER_BROWSE, masters);
        properties.setProperty(PURCHASE_FILTERS, purchaseFilters);
        properties.setProperty(MASTER_PARALLEL, Boolean.toString(parallelMasters));
        return snapshot(properties);
    }

    private static Map<String, Object> snapshot(Properties properties) {
        String general = properties.getProperty("fixture.dataset.scope");
        String purchase = properties.getProperty("fixture.purchase.browse.scope");
        String pagination = properties.getProperty("fixture.pagination.scope");
        // Mirrors the existing purchase resolver for evidence only. Never controls purchasing.
        var purchaseSetting =
                "case".equals(general)
                        ? setting("case", "fixture.dataset.scope")
                        : setting(
                                purchase == null ? general : purchase,
                                purchase == null
                                        ? source(general, "fixture.dataset.scope")
                                        : "fixture.purchase.browse.scope");
        return Map.of(
                "version",
                VERSION,
                "salesBrowse",
                sales(properties),
                "purchaseBrowse",
                purchaseSetting,
                "masterBrowse",
                scoped(properties, MASTER_BROWSE, "class"),
                "purchaseFilters",
                scoped(properties, PURCHASE_FILTERS, "case"),
                "activityMastersParallel",
                properties.getProperty(MASTER_PARALLEL, "false"),
                "pagination",
                setting(
                        pagination == null ? general : pagination,
                        pagination == null
                                ? source(general, "fixture.dataset.scope")
                                : "fixture.pagination.scope"));
    }

    private static Map<String, Object> sales(Properties properties) {
        String explicit = properties.getProperty(SALES);
        if (explicit != null && !Set.of("case", "class", MEASURED).contains(explicit))
            throw new IllegalArgumentException(SALES + " must be case, class or measured");
        String general = properties.getProperty("fixture.dataset.scope");
        String value = explicit == null ? general : explicit;
        String origin = explicit == null ? source(general, "fixture.dataset.scope") : SALES;
        if (value == null || MEASURED.equals(explicit))
            return Map.of(
                    "scope", MEASURED,
                    "source", origin,
                    "qualifiedClass", MEASURED_CLASS,
                    "qualifiedMethods", MEASURED_METHODS,
                    "qualifiedScope", "class",
                    "otherScope", "case");
        return new LinkedHashMap<>(setting(value, origin));
    }

    private static String source(String value, String key) {
        return value == null ? "default" : key;
    }

    private static Map<String, String> setting(String value, String source) {
        return Map.of("scope", "class".equals(value) ? "class" : "case", "source", source);
    }
}

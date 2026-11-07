/* شرح الملف: أرقام مستقلة وبسيطة لمراجعة الفواتير: الوحدة 100 قبل الضريبة أو115 شاملها، والإعفاء في سياسة الأصناف فقط. */
package TestSupport;

import Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy;
import java.math.BigDecimal;
import java.util.Map;

public final class InvoiceReviewRecipe {
    private InvoiceReviewRecipe() {}

    public static Map<String, Object> stockedItemForStores(
            Map<String, Object> defaults, Object secondStore, String price, boolean exempt) {
        if (!(defaults.get("stores") instanceof java.util.List<?> rows) || rows.isEmpty())
            throw new IllegalArgumentException("Owned stores are required");
        var stores = new java.util.ArrayList<Map<String, Object>>();
        for (Object row : rows)
            stores.add(new java.util.LinkedHashMap<>((Map<String, Object>) row));
        if (stores.stream().noneMatch(row -> secondStore.equals(row.get("storeId")))) {
            var second = new java.util.LinkedHashMap<>(stores.getFirst());
            second.put("storeId", secondStore);
            second.put("openingBalance", 0);
            second.put("currentBalance", 0);
            stores.add(second);
        }
        return stockedItem(defaults, Map.of("stores", stores), price, exempt);
    }

    public static Map<String, Object> stockedItem(
            Map<String, Object> defaults,
            Map<String, Object> stockReference,
            String price,
            boolean exempt) {
        Object stores = stockReference.get("stores");
        if (!(stores instanceof java.util.List<?> list) || list.size() < 2)
            throw new IllegalArgumentException(
                    "Invoice review needs both owned stores before creating the item");
        var values = new java.util.LinkedHashMap<>(defaults);
        values.put("stores", stores);
        return PolicyItemRecipe.create(values, price, exempt);
    }

    public static void explain(
            String screen, String action, TaxPolicy policy, boolean exempt, String item) {
        if (io.qameta.allure.Allure.getLifecycle().getCurrentTestCase().isEmpty()) return;
        String tax =
                switch (policy) {
                    case NET_BASED -> "ضريبة على الصافي";
                    case ITEM_BASED -> "ضريبة على الأصناف";
                    case PRICE_INCLUDED -> "السعر شامل الضريبة";
                };
        io.qameta.allure.Allure.getLifecycle()
                .updateTestCase(
                        test ->
                                test.setName(
                                        screen
                                                + " — "
                                                + action
                                                + " — "
                                                + tax
                                                + (exempt ? " — صنف معفى" : " — صنف خاضع")));
        io.qameta.allure.Allure.description(
                "هنراجع "
                        + action
                        + " في "
                        + screen
                        + ". الصنف المستخدم: "
                        + item
                        + ". بنراجع الأرقام على الشاشة وبعد الحفظ، وبنتأكد من نتيجة العملية المطلوبة.");
    }

    public static Object[][] actions(
            TaxPolicy policy, java.util.List<String> actions, boolean special) {
        var rows = new java.util.ArrayList<Object[]>();
        for (String action : actions)
            rows.add(special ? new Object[] {action, false, false} : new Object[] {action, false});
        if (policy == TaxPolicy.ITEM_BASED)
            for (String action : actions)
                rows.add(
                        special ? new Object[] {action, true, false} : new Object[] {action, true});
        if (special) for (String action : actions) rows.add(new Object[] {action, false, true});
        return rows.toArray(Object[][]::new);
    }

    public static String price(TaxPolicy policy) {
        return policy == TaxPolicy.PRICE_INCLUDED ? "115" : "100";
    }

    public static boolean exempt(TaxPolicy policy, boolean requested) {
        return policy == TaxPolicy.ITEM_BASED && requested;
    }

    public static BigDecimal vat(boolean exempt, int quantity) {
        return new BigDecimal(exempt ? "0" : "15").multiply(BigDecimal.valueOf(quantity));
    }

    public static BigDecimal net(boolean exempt, int quantity) {
        return new BigDecimal(exempt ? "100" : "115").multiply(BigDecimal.valueOf(quantity));
    }

    public static void verify(Map<String, Object> document, boolean exempt, int quantity) {
        verify("أرقام الفاتورة", document, exempt, quantity);
    }

    public static void verify(
            String stage, Map<String, Object> document, boolean exempt, int quantity) {
        verify(
                stage,
                document,
                new BigDecimal("100").multiply(BigDecimal.valueOf(quantity)),
                vat(exempt, quantity),
                net(exempt, quantity),
                null);
    }

    public static void verify(
            String stage,
            Map<String, Object> document,
            BigDecimal before,
            BigDecimal vat,
            BigDecimal net,
            BigDecimal additional) {
        compare(stage, amounts(document, before, vat, net, additional), null);
    }

    private static java.util.List<Amount> amounts(
            Map<String, Object> document,
            BigDecimal before,
            BigDecimal vat,
            BigDecimal net,
            BigDecimal additional) {
        var checks = new java.util.ArrayList<Amount>();
        checks.add(new Amount("المبلغ قبل الضريبة", document.get("netBeforeTaxes"), before));
        checks.add(new Amount("الضريبة", document.get("totalTaxes"), vat));
        checks.add(new Amount("الصافي", document.get("net"), net));
        if (additional != null)
            checks.add(
                    new Amount(
                            "الضريبة الإضافية", document.get("totalAdditionalTaxes"), additional));
        return checks;
    }

    public static void amount(Object actual, BigDecimal expected, String label) {
        compare(label, java.util.List.of(new Amount(label, actual, expected)), null);
    }

    private record Amount(String label, Object actual, BigDecimal expected) {
        String difference() {
            try {
                if (Plugin_ERP.Util.DecimalAmountComparison.matches(
                        actual, expected.toPlainString())) return "";
            } catch (NumberFormatException invalid) {
                // A non-numeric value is reported as returned by the application.
            }
            String value =
                    actual == null || actual.toString().isBlank()
                            ? "مفيش قيمة"
                            : actual.toString().replaceAll("[\\r\\n]+", " ");
            return label + " — المتوقع " + expected.toPlainString() + "، الفعلي " + value;
        }
    }

    public static void verifyAfterNetWait(
            String stage,
            Runnable waitForNet,
            java.util.function.Supplier<Map<String, Object>> document,
            boolean exempt,
            int quantity) {
        verifyAfterNetWait(
                stage,
                waitForNet,
                document,
                new BigDecimal("100").multiply(BigDecimal.valueOf(quantity)),
                vat(exempt, quantity),
                net(exempt, quantity),
                null);
    }

    public static void verifyAfterNetWait(
            String stage,
            Runnable waitForNet,
            java.util.function.Supplier<Map<String, Object>> document,
            BigDecimal before,
            BigDecimal vat,
            BigDecimal net,
            BigDecimal additional) {
        AssertionError waitFailure = null;
        try {
            waitForNet.run();
        } catch (AssertionError failure) {
            if (!(failure.getCause() instanceof org.openqa.selenium.TimeoutException))
                throw failure;
            waitFailure = failure;
        }
        java.util.List<Amount> checks;
        try {
            checks = amounts(document.get(), before, vat, net, additional);
        } catch (RuntimeException | AssertionError failure) {
            if (waitFailure == null) throw failure;
            waitFailure.addSuppressed(failure);
            throw waitFailure;
        }
        compare(stage, checks, waitFailure);
    }

    private static void compare(
            String stage, java.util.List<Amount> checks, AssertionError waitFailure) {
        var differences =
                checks.stream().map(Amount::difference).filter(s -> !s.isEmpty()).toList();
        Runnable report =
                () -> {
                    if (differences.isEmpty()) {
                        if (waitFailure != null) throw waitFailure;
                        return;
                    }
                    String summary = "الأرقام غير مطابقة في " + stage + "\n";
                    if (differences.size() < checks.size())
                        summary += "باقي الأرقام اللي اتراجعت مطابقة.\n";
                    throw new AssertionError(summary + String.join("\n", differences), waitFailure);
                };
        if (io.qameta.allure.Allure.getLifecycle().getCurrentTestCase().isPresent()) {
            io.qameta.allure.Allure.step(
                    (differences.isEmpty() && waitFailure == null ? "تمت مطابقة " : "تعذرت مطابقة ")
                            + stage,
                    report::run);
        } else report.run();
    }
}

package Invoice;

import TestSupport.OwnedPostingReconciliation;
import TestSupport.PostingDocument.Source;
import java.math.BigDecimal;
import java.util.*;
import org.testng.Assert;

/** Independent fixture amounts and owned account sides, never totals copied from the voucher. */
final class PostingLedger {
    private PostingLedger() {}

    // Three detail endpoints omit isPosted. Require the exact source's voucher state instead.
    static Source withPostingState(
            String kind,
            Source source,
            java.util.function.Function<Object, List<Map<String, Object>>> vouchers) {
        if (source == null
                || !Set.of("ExchangeOrder", "StorageTransfer", "DamageAdjustment").contains(kind))
            return source;
        return new Source(
                source.id(),
                () -> {
                    var detail = new LinkedHashMap<>(source.read().get());
                    Assert.assertEquals(detail.get("id"), source.id());
                    if (!detail.containsKey("isPosted")) {
                        var linked = vouchers.apply(source.id());
                        Assert.assertTrue(linked.size() <= 1);
                        boolean active = false;
                        if (!linked.isEmpty()) {
                            Object canceled = linked.getFirst().get("isCanceled");
                            Assert.assertTrue(canceled instanceof Boolean);
                            active = Boolean.FALSE.equals(canceled);
                        }
                        detail.put("isPosted", active);
                    }
                    return detail;
                },
                source.debit(),
                source.credit(),
                source.beforeVoucherRemoval(),
                source.verifyStock());
    }

    static String controlCode(Source control) {
        var saved = control.read().get();
        Assert.assertEquals(saved.get("id"), control.id());
        Assert.assertEquals(saved.get("isPosted"), false, "تغيرت حالة مستند المقارنة");
        return Objects.requireNonNull(saved.get("code")).toString();
    }

    static void verify(
            String kind, Source source, Map<String, Object> before, Map<String, Object> voucher) {
        Assert.assertEquals(voucher.get("sourceTransactionId"), source.id());
        Assert.assertFalse(Objects.toString(voucher.get("sourceTransactionType"), "").isBlank());
        var amount =
                BigDecimal.valueOf(
                        switch (kind) {
                            case "SalesOrder", "Purch", "ReturnPurch" -> 100;
                            case "ReturnSales" ->
                                    new BigDecimal(
                                                    new TestSupport.SalesTaxProfile(
                                                                    Plugin_ERP.BranchProfiles
                                                                            .BranchProfileScope
                                                                            .currentOrSelected()
                                                                            .orElseThrow()
                                                                            .expected()
                                                                            .taxPolicy()
                                                                            .code(),
                                                                    List.of(BigDecimal.valueOf(15)))
                                                            .net("100", false))
                                            .intValueExact();
                            case "ManufacturingOrder" -> 3 * 2 * 80;
                            case "ExchangeOrder",
                                    "AdditionOrder",
                                    "StorageTransfer",
                                    "DamageAdjustment" ->
                                    3 * 80;
                            case "Payments",
                                    "Collections",
                                    "Expenses",
                                    "Incomes",
                                    "CustomerDiscounts",
                                    "SupplierDiscounts",
                                    "TransfersAndSettlements" ->
                                    125;
                            default -> throw new IllegalArgumentException(kind);
                        });
        if (amount.intValueExact() <= 125) {
            String field =
                    kind.equals("SalesOrder")
                            ? "paid"
                            : amount.intValueExact() == 125 ? "value" : "net";
            TestSupport.DecimalAmountAssertions.amount(before.get(field), amount.toPlainString());
        }
        String id = source.id().toString();
        var lines =
                ((List<?>) Objects.requireNonNull(voucher.get("lines")))
                        .stream()
                                .map(v -> (Map<?, ?>) v)
                                .map(
                                        v ->
                                                new OwnedPostingReconciliation.Entry(
                                                        id,
                                                        Objects.requireNonNull(v.get("accountId"))
                                                                .toString(),
                                                        new BigDecimal(
                                                                Objects.toString(
                                                                        v.get("debit"), "0")),
                                                        new BigDecimal(
                                                                Objects.toString(
                                                                        v.get("credit"), "0"))))
                                .toList();
        Assert.assertFalse(lines.isEmpty());
        var debit =
                lines.stream()
                        .map(OwnedPostingReconciliation.Entry::debit)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
        var credit =
                lines.stream()
                        .map(OwnedPostingReconciliation.Entry::credit)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
        Assert.assertEquals(debit.compareTo(credit), 0, "القيد غير متوازن");
        if (source.debit() != null
                && source.credit() != null
                && !source.debit().equals(source.credit())) {
            OwnedPostingReconciliation.verify(
                    id,
                    Map.of(
                            source.debit().toString(),
                            amount,
                            source.credit().toString(),
                            amount.negate()),
                    lines);
        } else {
            if (source.debit() != null) side(lines, source.debit(), amount, true);
            if (source.credit() != null) side(lines, source.credit(), amount, false);
            if (!kind.equals("ReturnSales")) Assert.assertEquals(debit.compareTo(amount), 0);
        }
        io.qameta.allure.Allure.addAttachment(
                "Owned voucher " + kind,
                "application/json",
                new org.json.JSONObject(voucher).toString(2),
                ".json");
    }

    private static void side(
            List<OwnedPostingReconciliation.Entry> lines,
            Object account,
            BigDecimal amount,
            boolean debit) {
        var total =
                lines.stream()
                        .filter(e -> e.accountId().equals(account.toString()))
                        .map(e -> debit ? e.debit() : e.credit())
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
        Assert.assertEquals(total.compareTo(amount), 0, "مبلغ الحساب المملوك لا يطابق المستند");
    }
}

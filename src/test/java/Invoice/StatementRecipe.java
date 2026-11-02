/* شرح الملف: يحسب المتوقع للقوائم المالية من كمية 3 وسعر 100 وتكلفة 80 وضريبة الشركة 15% وسياسة الفرع، مع صنف معفى عند تطبيق الضريبة على الأصناف. الموجب مدين والسالب دائن؛ تكلفة المبيعات تُرحل في المستمر فقط، ولا تدخل الضريبة في الإيراد أو الربح. */
package Invoice;

import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.Business.Calculator.*;
import Plugin_ERP.Models.DiscountType;

import java.math.*;
import java.util.*;

record StatementRecipe(Map<String, BigDecimal> balances) {
    static StatementRecipe calculate(TaxPolicy policy, StocktakingMethod stocktaking) {
        var line =
                new PolicyInvoiceLine(
                        "fixture",
                        new BigDecimal("3"),
                        new BigDecimal("100"),
                        BigDecimal.ZERO,
                        DiscountType.VALUE,
                        true);
        var totals = BranchInvoiceCalculator.calculateFinalRounded(List.of(line), policy, 2);
        var sale =
                new InventoryPostingExpectation.Sale(
                        totals.getBeforeTax().setScale(2, RoundingMode.HALF_UP),
                        BigDecimal.ZERO,
                        totals.getTax().setScale(2, RoundingMode.HALF_UP),
                        new BigDecimal("3").multiply(new BigDecimal("80")),
                        false);
        return new StatementRecipe(
                InventoryPostingExpectation.signedBalances(
                        sale,
                        stocktaking,
                        new InventoryPostingExpectation.Accounts(
                                "customer", "revenue", "vat", "additional", "inventory", "cost")));
    }

    BigDecimal amount(String role) {
        return balances.getOrDefault(role, BigDecimal.ZERO);
    }

    BigDecimal profitSigned() {
        return amount("revenue").add(amount("cost"));
    }

    BigDecimal assets() {
        return amount("customer").add(amount("inventory"));
    }

    BigDecimal liabilities() {
        return amount("vat").add(profitSigned());
    }
}

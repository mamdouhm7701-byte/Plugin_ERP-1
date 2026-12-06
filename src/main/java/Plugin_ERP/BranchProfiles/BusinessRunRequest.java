/* شرح الملف: تجميع اختيارات النشاط المطلوبة قبل بدء التشغيل.
 */
package Plugin_ERP.BranchProfiles;

import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import java.util.*;

public record BusinessRunRequest(
        ActivityType activity,
        DiscountLevel discount,
        TaxPolicy tax,
        StocktakingMethod stocktaking,
        boolean additionalTax,
        boolean directSales,
        boolean directPurchases,
        String costPolicy) {
    public BusinessRunRequest(
            ActivityType activity,
            DiscountLevel discount,
            TaxPolicy tax,
            StocktakingMethod stocktaking,
            boolean additionalTax) {
        this(activity, discount, tax, stocktaking, additionalTax, true, true);
    }

    public BusinessRunRequest(
            ActivityType activity,
            DiscountLevel discount,
            TaxPolicy tax,
            StocktakingMethod stocktaking,
            boolean additionalTax,
            boolean directSales,
            boolean directPurchases) {
        this(
                activity,
                discount,
                tax,
                stocktaking,
                additionalTax,
                directSales,
                directPurchases,
                "PricesAverage");
    }

    public BusinessRunRequest {
        CostPolicySelection.requireValid(costPolicy);
        Objects.requireNonNull(activity);
        Objects.requireNonNull(discount);
        Objects.requireNonNull(tax);
        Objects.requireNonNull(stocktaking);
        if (additionalTax && activity != ActivityType.RESTAURANT)
            throw new IllegalArgumentException("Additional tax is only available for restaurants");
    }

    public Map<String, Object> fields() {
        return Map.of(
                "activityType",
                activity.code(),
                "discountLevel",
                discount.code(),
                "taxPolicy",
                tax.code(),
                "stocktakingMethod",
                stocktaking.code(),
                "enableAdditionalTax",
                additionalTax,
                "additionalTaxPercentage",
                additionalTax ? 100 : 0,
                "immediatelyUpdateItemBalanceOnSales",
                directSales,
                "immediatelyUpdateItemBalanceOnPurch",
                directPurchases,
                "costPricePolicy",
                costPolicy);
    }

    public boolean matches(BranchSnapshot snapshot) {
        return activity == snapshot.activityType()
                && discount == snapshot.discountLevel()
                && tax == snapshot.taxPolicy()
                && stocktaking == snapshot.stocktakingMethod();
    }

    public void verify(Map<String, ?> stored, String origin) {
        var values = new HashMap<String, Object>(stored);
        values.put("origin", origin);
        values.put("branchId", stored.get("id"));
        if (!matches(BranchSnapshot.from(values)))
            throw new IllegalStateException(
                    "Persisted branch policies do not match the requested business");
        if (!Boolean.valueOf(directSales).equals(stored.get("immediatelyUpdateItemBalanceOnSales"))
                || !Boolean.valueOf(directPurchases)
                        .equals(stored.get("immediatelyUpdateItemBalanceOnPurch")))
            throw new IllegalStateException(
                    "Persisted direct sales/purchases do not match the request");
        if (!costPolicy.equals(stored.get("costPricePolicy")))
            throw new IllegalStateException("Persisted cost policy does not match the request");
        boolean enabled = Boolean.TRUE.equals(stored.get("enableAdditionalTax"));
        if (enabled != additionalTax
                || (enabled
                        && new java.math.BigDecimal(
                                                Objects.toString(
                                                        stored.get("additionalTaxPercentage")))
                                        .compareTo(new java.math.BigDecimal("100"))
                                != 0))
            throw new IllegalStateException(
                    "Persisted additional-tax configuration does not match the request");
    }
}

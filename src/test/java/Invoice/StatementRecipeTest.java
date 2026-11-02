/* شرح الملف: يراجع الحسبة المستقلة للقوائم المالية: الإيراد يستبعد الضريبة، والتكلفة تُرحل في المستمر فقط، ويظل جانبا الميزانية متوازنين. */
package Invoice;

import Plugin_ERP.BranchProfiles.BranchPolicies.*;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.math.BigDecimal;

public final class StatementRecipeTest {
    @Test
    public void continuousNetBasedSeparatesRevenueCostVatAndProfit() {
        var value = StatementRecipe.calculate(TaxPolicy.NET_BASED, StocktakingMethod.CONTINUOUS);
        Assert.assertEquals(value.amount("customer").compareTo(new BigDecimal("345")), 0);
        Assert.assertEquals(value.amount("revenue").compareTo(new BigDecimal("-300")), 0);
        Assert.assertEquals(value.amount("cost").compareTo(new BigDecimal("240")), 0);
        Assert.assertEquals(value.profitSigned().compareTo(new BigDecimal("-60")), 0);
        Assert.assertEquals(value.assets().compareTo(new BigDecimal("105")), 0);
        Assert.assertEquals(value.assets().add(value.liabilities()).signum(), 0);
    }

    @Test
    public void periodicDoesNotInventCostEntryBeforeInventoryClosing() {
        var value = StatementRecipe.calculate(TaxPolicy.NET_BASED, StocktakingMethod.PERIODIC);
        Assert.assertEquals(value.amount("cost").signum(), 0);
        Assert.assertEquals(value.amount("inventory").signum(), 0);
        Assert.assertEquals(value.profitSigned().compareTo(new BigDecimal("-300")), 0);
        Assert.assertEquals(value.assets().add(value.liabilities()).signum(), 0);
    }

    @Test
    public void includedVatNeverBecomesIncomeOrProfit() {
        var value =
                StatementRecipe.calculate(TaxPolicy.PRICE_INCLUDED, StocktakingMethod.CONTINUOUS);
        Assert.assertEquals(value.amount("customer").compareTo(new BigDecimal("300")), 0);
        Assert.assertEquals(value.amount("revenue").compareTo(new BigDecimal("-260.87")), 0);
        Assert.assertEquals(value.amount("vat").compareTo(new BigDecimal("-39.13")), 0);
        Assert.assertEquals(value.profitSigned().compareTo(new BigDecimal("-20.87")), 0);
        Assert.assertEquals(value.assets().add(value.liabilities()).signum(), 0);
    }

    @Test
    public void itemBasedRecipeUsesTheExplicitlyExemptFixtureWithoutInventingVat() {
        var value = StatementRecipe.calculate(TaxPolicy.ITEM_BASED, StocktakingMethod.CONTINUOUS);
        Assert.assertEquals(value.amount("customer").compareTo(new BigDecimal("300")), 0);
        Assert.assertEquals(value.amount("vat").signum(), 0);
        Assert.assertEquals(value.amount("revenue").compareTo(new BigDecimal("-300")), 0);
        Assert.assertEquals(value.profitSigned().compareTo(new BigDecimal("-60")), 0);
        Assert.assertEquals(value.assets().add(value.liabilities()).signum(), 0);
    }
}

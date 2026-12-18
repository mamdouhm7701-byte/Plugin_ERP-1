/* شرح الملف: يثبت الحساب المستقل لخصم ضمان الأعمال على الضريبة على الصافي دون فتح البرنامج. */
package Invoice;

import Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy;
import Plugin_ERP.Business.Calculator.BranchInvoiceCalculator;
import Plugin_ERP.Business.Calculator.PolicyInvoiceLine;
import Plugin_ERP.Models.DiscountType;
import java.math.BigDecimal;
import java.util.List;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class ConstructionContractGuaranteeDiscountContractTest {
    @Test
    public void netBasedGuaranteeDiscountKeepsVatAndSubtractsFromNet() {
        var totals =
                BranchInvoiceCalculator.calculate(
                        List.of(
                                new PolicyInvoiceLine(
                                        "owned",
                                        BigDecimal.ONE,
                                        new BigDecimal("100"),
                                        BigDecimal.ZERO,
                                        DiscountType.VALUE,
                                        false)),
                        TaxPolicy.NET_BASED,
                        2,
                        BranchInvoiceCalculator.TaxRounding.INVOICE);
        Assert.assertEquals(totals.getBeforeTax().compareTo(new BigDecimal("100.00")), 0);
        Assert.assertEquals(totals.getTax().compareTo(new BigDecimal("15.00")), 0);
        Assert.assertEquals(totals.getNet().compareTo(new BigDecimal("115.00")), 0);
        Assert.assertEquals(
                totals.getNet().subtract(new BigDecimal("10")).compareTo(new BigDecimal("105.00")),
                0);
    }
}

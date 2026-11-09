/* شرح الملف: يغلق فاتورة مطعم عليها ضريبة إضافية، ثم يتأكد أن تقارير الربح تستبعدها وتحسب تكلفة الصنف. */
package SpecialSalesTest;

import Invoice.SalesProfitReport;
import Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType;
import Plugin_ERP.BranchProfiles.BranchProfileReader;
import Plugin_ERP.Business.Calculator.RestaurantAdditionalTaxCalculator;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.SpecialSales.RestaurantInvoicePage;
import Plugin_ERP.System_Modules.Login.SpecialSales.SpecialSalesPage;
import TestSupport.InvoiceReviewRecipe;
import TestSupport.PolicyItemRecipe;
import io.qameta.allure.Allure;
import io.qameta.allure.Description;
import io.qameta.allure.Story;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

public final class RestaurantProfitReportTest extends SpecialSalesScenario {
    @Override
    protected SpecialSalesPage createPage() {
        return new RestaurantInvoicePage(driver);
    }

    @Override
    protected boolean requiresRestaurantProfile() {
        return true;
    }

    @Override
    protected boolean useDefaultDraft() {
        return false;
    }

    @DataProvider
    public Object[][] profitReports() {
        return Arrays.stream(SalesProfitReport.values())
                .map(report -> new Object[] {report})
                .toArray(Object[][]::new);
    }

    @Test(dataProvider = "profitReports")
    @Story("الضريبة الإضافية المحصلة لا تزيد ربح المطعم")
    @Description(
            "نبيع وحدة قيمتها قبل الضريبة 100 وتكلفتها 80. نقفل الفاتورة بعد قبض 230 تشمل إضافية"
                    + " 100 وضريبة 30. نراجع أن التقرير يعرض تكلفة 80 وربح 20.")
    public void additionalTaxDoesNotIncreaseProfit(SalesProfitReport kind) {
        Allure.parameter("التقرير", kind.title());
        var branch = BranchProfileReader.captureState(driver, Duration.ofSeconds(30));
        Assert.assertEquals(branch.profile().activityType(), ActivityType.RESTAURANT);
        Assert.assertTrue(branch.additionalEnabled(), "الحالة تحتاج تفعيل الضريبة الإضافية");
        number(branch.additionalRate(), "100");
        String price = InvoiceReviewRecipe.price(branch.profile().taxPolicy());
        item =
                data.fixture(
                        "profit-additional-item",
                        "Items",
                        PolicyItemRecipe.create(data.itemValues(), price, false, true));
        var savedItem = data.read(item);
        Assert.assertEquals(savedItem.get("isAdditionalTaxable"), Boolean.TRUE);
        Assert.assertEquals(savedItem.get("isTaxable"), Boolean.TRUE);
        number(savedItem.get("itemTax"), "15");
        number(data.balance(item, 1), "1000");
        var expected =
                RestaurantAdditionalTaxCalculator.calculate(
                        List.of(
                                new RestaurantAdditionalTaxCalculator.Line(
                                        BigDecimal.ONE, new BigDecimal(price), true)),
                        branch.profile().taxPolicy(),
                        true,
                        new BigDecimal("100"),
                        2);
        var payment = data.payment();
        restartPage();
        var restaurant = (RestaurantInvoicePage) page;
        restaurant.type("خارجية");
        add();
        page.waitNet(expected.net().toPlainString());
        RestaurantTaxAssertions.amounts(page.document(), expected);
        restaurant.openPayment();
        page.addOtherPayment(payment.name(), expected.net().toPlainString());
        prepareSave();
        restaurant.payAndClose();
        var invoice = data.read(saved());
        Assert.assertEquals(invoice.get("isComplete"), Boolean.TRUE);
        Assert.assertEquals(invoice.get("dealerId"), customer.id());
        RestaurantTaxAssertions.amounts(invoice, expected);
        RestaurantTaxAssertions.payment(invoice, payment.id(), expected.net());
        number(invoice.get("paid"), expected.net().toPlainString());
        var lines = (List<?>) invoice.get("lines");
        Assert.assertEquals(lines.size(), 1);
        var line = (Map<?, ?>) lines.getFirst();
        Assert.assertEquals(line.get("itemId"), item.id());
        number(line.get("quantity"), "1");
        number(line.get("costPrice"), "80");
        number(data.balance(item, 1), "999");

        var sale =
                new SalesProfitReport.Sale(
                        invoice.get("code").toString(),
                        invoice.get("transactionDate").toString().substring(0, 10),
                        customer.name(),
                        item.name(),
                        item.values().get("mainUnitBarcode").toString());
        try (var report = new ReportCataloguePage(driver)) {
            report.open("sales-reports", "تقارير المبيعات", kind.title(), kind.key());
            report.choose("العميل", sale.customer());
            report.show("استعراض");
            Allure.step(
                    "مراجعة تكلفة 80 وربح 20 للصف المطابق وفي إجمالي التقرير",
                    () -> kind.verify(report.cells(), sale, "80", "20", Optional.empty()));
        }
    }
}

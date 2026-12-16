/* شرح الملف: يغلق فاتورة مطعم عليها ضريبة تبغ مستقلة، ثم يراجع تقرير الضريبة الإضافية بالكود في العرض التفصيلي والإجمالي. */
package SpecialSalesTest;

import Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType;
import Plugin_ERP.BranchProfiles.BranchProfileReader;
import Plugin_ERP.Business.Calculator.RestaurantAdditionalTaxCalculator;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.System_Modules.Login.SpecialSales.RestaurantInvoicePage;
import Plugin_ERP.System_Modules.Login.SpecialSales.SpecialSalesPage;
import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;
import TestSupport.InvoiceReviewRecipe;
import TestSupport.PolicyItemRecipe;
import TestSupport.ReportTableAssertions;
import io.qameta.allure.Allure;
import io.qameta.allure.Description;
import io.qameta.allure.Story;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.openqa.selenium.By;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

public final class RestaurantAdditionalTaxReportContentTest extends SpecialSalesScenario {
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
    public Object[][] previews() {
        return new Object[][] {{"استعراض تفصيلي"}, {"استعراض اجمالي"}};
    }

    @Test(dataProvider = "previews")
    @Story("تقرير ضريبة التبغ يطابق الفاتورة المقفولة ومبالغ الإضافية المستقلة")
    @Description(
            "نقفل فاتورة مطعم لصنف خاضع لإضافية 100٪ بسعر 100 قبل الضريبة أو 115 شاملها. نراجع"
                    + " المصدر المستقل، ثم نفتح تقرير ضريبة التبغ ونصفّي بكود الفاتورة.")
    public void ownedClosedInvoiceMatchesIndependentAdditionalTaxAmounts(String preview) {
        Allure.parameter("العرض", preview);
        var branch = BranchProfileReader.captureState(driver, Duration.ofSeconds(30));
        Assert.assertEquals(branch.profile().activityType(), ActivityType.RESTAURANT);
        Assert.assertTrue(branch.additionalEnabled(), "الحالة تحتاج تفعيل الضريبة الإضافية");
        number(branch.additionalRate(), "100");
        Assert.assertTrue(
                branch.profile().taxPolicy()
                                == Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy.NET_BASED
                        || branch.profile().taxPolicy()
                                == Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy
                                        .PRICE_INCLUDED,
                "سياسة الأصناف مع الإضافية غير مؤكدة لهذا التقرير");
        String price = InvoiceReviewRecipe.price(branch.profile().taxPolicy());
        item =
                data.fixture(
                        "additional-tax-report-item",
                        "Items",
                        PolicyItemRecipe.create(data.itemValues(), price, false, true));
        Assert.assertEquals(data.read(item).get("isAdditionalTaxable"), Boolean.TRUE);
        var expected =
                RestaurantAdditionalTaxCalculator.calculate(
                        List.of(
                                new RestaurantAdditionalTaxCalculator.Line(
                                        BigDecimal.ONE, new BigDecimal(price), true)),
                        branch.profile().taxPolicy(),
                        true,
                        new BigDecimal("100"),
                        2);
        var own = closePaidInvoice(expected);
        String ownCode = own.get("code").toString();
        item =
                data.fixture(
                        "additional-tax-report-control",
                        "Items",
                        PolicyItemRecipe.create(data.itemValues(), price, false, true));
        var control = closePaidInvoice(expected);
        String controlCode = control.get("code").toString();
        Assert.assertNotEquals(ownCode, controlCode, "فاتورة المقارنة لها كود مستقل");
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "sales-reports", "تقارير المبيعات", "تقرير ضريبة التبغ", "additionalTaxReport");
            var page = new ScreenPage(driver);
            Assert.assertTrue(page.visible(page.button("استعراض تفصيلي")));
            Assert.assertTrue(page.visible(page.button("استعراض اجمالي")));
            var labels =
                    driver
                            .findElements(
                                    By.cssSelector(".content-body label, .content-body legend"))
                            .stream()
                            .filter(label -> label.isDisplayed())
                            .map(label -> label.getText().trim())
                            .toList();
            Assert.assertTrue(labels.contains("الكود"), "Code filter missing: " + labels);
            Assert.assertTrue(labels.contains("الفترة"), "Period filter missing: " + labels);
            report.code(ownCode);
            report.show(preview);
            Assert.assertTrue(
                    report.renderingErrors().isEmpty(),
                    "Report rendering errors: " + report.renderingErrors());
            var cells = report.cells();
            attach(cells);
            ReportTableAssertions.excludes(cells, controlCode);
            requireIdentity(cells, ownCode);
            requireAmount(cells, expected.additionalTax());
            requireAmount(cells, expected.vat());
            requireAmount(cells, expected.net());
        }
    }

    private Map<String, Object> closePaidInvoice(
            RestaurantAdditionalTaxCalculator.Totals expected) {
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
        return invoice;
    }

    private static void attach(List<Cell> cells) {
        Allure.addAttachment(
                "خلايا تقرير ضريبة التبغ المعروضة",
                "application/json",
                org.json.simple.JSONValue.toJSONString(
                        cells.stream()
                                .map(
                                        c ->
                                                Map.of(
                                                        "text",
                                                        c.text(),
                                                        "x",
                                                        c.x(),
                                                        "y",
                                                        c.y(),
                                                        "width",
                                                        c.width(),
                                                        "height",
                                                        c.height(),
                                                        "page",
                                                        c.page()))
                                .toList()),
                ".json");
    }

    private static void requireIdentity(List<Cell> cells, String identity) {
        Assert.assertTrue(
                cells.stream().anyMatch(c -> c.text().replace("ـ", "").contains(identity)),
                "كود الفاتورة المملوكة غير ظاهر في التقرير: " + identity);
    }

    private static void requireAmount(List<Cell> cells, java.math.BigDecimal expected) {
        String plain = expected.stripTrailingZeros().toPlainString();
        Assert.assertTrue(
                cells.stream()
                        .anyMatch(
                                c -> {
                                    try {
                                        return new java.math.BigDecimal(
                                                                c.text()
                                                                        .replace(",", "")
                                                                        .replace("ـ", "")
                                                                        .trim())
                                                        .compareTo(expected)
                                                == 0;
                                    } catch (NumberFormatException ignored) {
                                        return c.text().contains(plain);
                                    }
                                }),
                "المبلغ المستقل غير ظاهر في التقرير: " + expected);
    }
}

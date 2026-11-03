/* شرح الملف: يعلق طلب مطعم داخلي ثم يسدده بخصم١٠٪، ويراجع بقاء نوع الخصم المختار محفوظًا بعد الإقفال، مع مطابقة الخصم والضريبة والصافي والمدفوع. لا يعتبر صحة المبلغ بديلًا عن حفظ نوع الخصم. */
package SpecialSalesTest;

import Plugin_ERP.System_Modules.Login.SpecialSales.*;
import Plugin_ERP.Util.VueComponentAccess;
import java.util.*;
import org.testng.annotations.Test;

public final class RestaurantDiscountReferenceTest extends SpecialSalesScenario {
    protected SpecialSalesPage createPage() {
        return new RestaurantInvoicePage(driver);
    }

    @Test
    public void closedPaidRestaurantInvoicePreservesSelectedDiscountType() {
        var branch =
                Plugin_ERP.BranchProfiles.BranchProfileReader.capture(
                        driver, java.time.Duration.ofSeconds(30));
        org.testng.Assert.assertEquals(
                branch.activityType(),
                Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType.RESTAURANT);
        org.testng.Assert.assertEquals(
                branch.taxPolicy(), Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy.NET_BASED);
        org.testng.Assert.assertFalse(
                Boolean.TRUE.equals(
                        VueComponentAccess.execute(
                                driver,
                                "return"
                                        + " erpVue.root().$store.getters['app/currentBranch'].enableAdditionalTax")),
                "Reference qualification requires no additional tax");
        Object userId =
                VueComponentAccess.execute(
                        driver, "return erpVue.root()?.$store?.state?.auth?.profile?.userId");
        var type =
                data.fixture(
                        "report-ten-percent",
                        "DiscountTypes",
                        SpecialSalesTestData.fields(
                                "percentage",
                                10,
                                "secretCode",
                                UUID.randomUUID().toString(),
                                "isActive",
                                true,
                                "users",
                                List.of(SpecialSalesTestData.fields("userId", userId))));
        var payment = data.payment();
        restartPage();
        var restaurant = (RestaurantInvoicePage) page;
        {
            var table = data.table();
            String tableCode = data.read(table).get("code").toString();
            restaurant.type("داخلية");
            restaurant.selectTable(tableCode);
            add();
            page.waitTotal("100");
            prepareSave();
            restaurant.hold();
            var held = saved();
            restaurant.type("داخلية");
            restaurant.selectTable(tableCode);
            restaurant.awaitInvoice(held.id());
            page.notes(page.captureMarker());
        }
        restaurant.openPayment();
        restaurant.chooseMovementDiscountType(type.name());
        page.waitNet("103.5");
        org.testng.Assert.assertEquals(
                page.document().get("discountTypeId"),
                type.id(),
                "Selected discount type identity before closing");
        page.addOtherPayment(payment.name(), "103.5");
        prepareSave();
        restaurant.payAndClose();
        var invoice = saved();
        var source = data.read(invoice);
        org.testng.Assert.assertEquals(
                source.get("isComplete"), true, "Paid held order must be closed");
        org.testng.Assert.assertEquals(
                source.get("isOnHold"), false, "Paid held order must no longer be held");
        number(source.get("total"), "100");
        number(source.get("discountValue"), "10");
        number(source.get("discountPercentage"), "10");
        number(source.get("netBeforeTaxes"), "90");
        number(source.get("totalTaxes"), "13.5");
        number(source.get("net"), "103.5");
        number(source.get("paid"), "103.5");
        io.qameta.allure.Allure.addAttachment(
                "Selected and persisted restaurant discount",
                "application/json",
                org.json.simple.JSONValue.toJSONString(
                        java.util.Map.of("expectedDiscountTypeId", type.id(), "stored", source)),
                ".json");
        org.testng.Assert.assertEquals(
                source.get("discountTypeId"),
                type.id(),
                "RESTAURANT_CLOSED_DISCOUNT_REFERENCE_LOST: Closed paid invoice must preserve"
                        + " selected discount type identity");
    }
}

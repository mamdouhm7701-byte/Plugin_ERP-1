package SpecialSalesTest;

import Plugin_ERP.System_Modules.Login.SpecialSales.RestaurantInvoicePage;
import Plugin_ERP.System_Modules.Login.SpecialSales.SpecialSalesPage;

import io.qameta.allure.Feature;

import org.testng.Assert;

/** Reuses the aggregate contract with native paid restaurant invoices; never posts a bulk. */
@Feature("تجميع فواتير المطعم — معاينة الحساب")
public final class RestaurantBulkInvoicePreviewContentTest extends BulkInvoicePreviewContentTest {
    @Override
    protected boolean requiresRestaurantProfile() {
        return true;
    }

    @Override
    protected SpecialSalesPage createPage() {
        return new RestaurantInvoicePage(driver);
    }

    @Override
    protected SpecialSalesTestData.Record prepareDefaultItem(java.lang.reflect.Method method) {
        var values = data.itemValues();
        values.put("isAdditionalTaxable", false);
        var owned = data.fixture("bulk-restaurant-item", "Items", values);
        Assert.assertEquals(data.read(owned).get("isAdditionalTaxable"), false);
        return owned;
    }

    @Override
    protected void openSourcePayment() {
        ((RestaurantInvoicePage) page).openPayment();
    }

    @Override
    protected void saveSourceInvoice() {
        ((RestaurantInvoicePage) page).payAndClose();
    }
}

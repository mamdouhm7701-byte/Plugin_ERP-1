package Purches;

import Plugin_ERP.System_Modules.Login.purches.PurchaseReviewControls;
import io.qameta.allure.Allure;
import io.qameta.allure.Story;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/** Saves only the final owned payment choice. Treasury save does not inject another method. */
public final class PurchasePaymentIsolationTest extends PurchaseFormActions {
    protected PurchaseDocumentKind kind() {
        return PurchaseDocumentKind.INVOICE;
    }

    private PurchaseReviewControls controls;

    @BeforeMethod(alwaysRun = true)
    public void bindControls() {
        controls = new PurchaseReviewControls(driver, page);
    }

    @DataProvider
    public Object[][] documents() {
        return new Object[][] {
            {PurchaseDocumentKind.INVOICE},
            {PurchaseDocumentKind.ORDER},
            {PurchaseDocumentKind.RETURN}
        };
    }

    @Test(dataProvider = "documents")
    @Story("ERP-1695 — العودة إلى الخزينة بعد اختيار وسيلة أخرى")
    public void returnToTreasuryExcludesOtherMethod(PurchaseDocumentKind type) {
        convertedKind = type;
        var other =
                data.fixture(
                        "excluded-payment",
                        "PaymentMethods",
                        PurchaseTestData.fields("bankId", data.bank().id()));
        prepare("Cash");
        fill("picker");
        controls.other(other.name());
        page.puAddOtherPayment(other.name(), "300");
        controls.treasury();
        Allure.addAttachment(
                "Draft payments after treasury", String.valueOf(page.puDocument().get("payments")));
        var saved = saveWithoutInjectedPayment();
        var stored = data.read(saved);
        Assert.assertEquals(stored.get("paymentType"), "Cash");
        var payments = (List<?>) stored.get("payments");
        Assert.assertTrue(
                payments.stream()
                        .noneMatch(
                                v ->
                                        other.id()
                                                .equals(
                                                        ((Map<?, ?>) v)
                                                                .get("otherPaymentMethodId"))));
        if (type != PurchaseDocumentKind.ORDER) assertStock("3");
        else assertStock("0");
    }

    @Test(dataProvider = "documents")
    @Story("ERP-1696 — تسجيل وسيلة السداد الأخيرة فقط")
    public void replacePaymentMethodBeforeSave(PurchaseDocumentKind type) {
        convertedKind = type;
        var first =
                data.fixture(
                        "first-payment",
                        "PaymentMethods",
                        PurchaseTestData.fields("bankId", data.bank().id()));
        var second =
                data.fixture(
                        "second-payment",
                        "PaymentMethods",
                        PurchaseTestData.fields("bankId", data.bank().id()));
        prepare("Cash");
        fill("picker");
        controls.other(first.name());
        page.puAddOtherPayment(second.name(), "300");
        var draft = (List<?>) page.puDocument().get("payments");
        Assert.assertEquals(draft.size(), 1);
        Assert.assertEquals(
                ((Map<?, ?>) draft.getFirst()).get("otherPaymentMethodId"), second.id());
        var saved = saveWithoutInjectedPayment();
        var payments = (List<?>) data.read(saved).get("payments");
        Assert.assertEquals(payments.size(), 1);
        Assert.assertEquals(
                ((Map<?, ?>) payments.getFirst()).get("otherPaymentMethodId"), second.id());
        if (type != PurchaseDocumentKind.ORDER) assertStock("3");
        else assertStock("0");
    }

    private PurchaseTestData.Record saveWithoutInjectedPayment() {
        int count = page.puSaves().size();
        page.puSave(false);
        new WebDriverWait(driver, Duration.ofSeconds(45))
                .until(
                        d -> {
                            data.rememberAttempts(page.puAttempts(), page.puSaves(), marker);
                            return page.puSaves().size() > count;
                        });
        page.puSettled();
        var records = capture();
        Assert.assertFalse(records.isEmpty());
        page.puDismiss();
        return records.getLast();
    }
}

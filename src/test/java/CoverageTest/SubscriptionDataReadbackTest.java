package CoverageTest;

import Plugin_ERP.System_Modules.Login.Coverage.SubscriptionDataPage;
import Plugin_ERP.Tests.LoginTest.BaseTest;
import Plugin_ERP.Util.DocumentDates;

import io.qameta.allure.Story;

import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;

public final class SubscriptionDataReadbackTest extends BaseTest {
    private SubscriptionDataPage open() {
        var page = new SubscriptionDataPage(driver);
        page.open();
        return page;
    }

    @Test
    @Story("بيانات الاشتراك تعرض هوية الشركة والباقة المطابقة للبيانات المحملة")
    public void companyAndPlanIdentityMatchLoadedSubscription() {
        var page = open();
        var source = page.source();
        for (String key :
                List.of("companyName", "planName", "commercialRegisterNumber", "taxNumber"))
            Assert.assertEquals(page.identity(key), String.valueOf(source.get(key)), key);
    }

    @Test
    @Story("تاريخا بداية الاشتراك ونهايته يطابقان الاشتراك الحالي دون تغيير")
    public void displayedSubscriptionDatesMatchCurrentProfile() {
        var page = open();
        var source = page.source();
        for (String key : List.of("startSubscraptionDate", "endSubscraptionDate"))
            Assert.assertEquals(
                    DocumentDates.parse(page.identity(key)).toString(),
                    source.get(key).toString().substring(0, 10),
                    key);
    }

    @DataProvider
    public Object[][] quotas() {
        return new Object[][] {{"Branches"}, {"Stores"}, {"Users"}};
    }

    @Test(dataProvider = "quotas")
    @Story("تقليب بطاقة حصة الاشتراك يعرض الحد والمستخدم والباقي المحسوب ثم يعيد الرسم")
    @SuppressWarnings("unchecked")
    public void nativeQuotaCardShowsIndependentRemainingCalculationAndRestoresChart(String kind) {
        var page = open();
        var before = page.source();
        var quota = (Map<String, Object>) ((Map<?, ?>) before.get("quotas")).get(kind);
        var plan = new BigDecimal(quota.get("plan").toString());
        var used = new BigDecimal(quota.get("used").toString());
        Assert.assertTrue(
                plan.signum() > 0, "Current Demo plan must expose the selected quota card");
        new WebDriverWait(driver, Duration.ofSeconds(30)).until(d -> page.chartVisible(kind));
        page.flip(kind);
        new WebDriverWait(driver, Duration.ofSeconds(30)).until(d -> !page.chartVisible(kind));
        Assert.assertEquals(new BigDecimal(page.quotaValue(kind, "actual")).compareTo(plan), 0);
        Assert.assertEquals(new BigDecimal(page.quotaValue(kind, "usage")).compareTo(used), 0);
        Assert.assertEquals(
                new BigDecimal(page.quotaValue(kind, "remaindered")).compareTo(plan.subtract(used)),
                0);
        page.flip(kind);
        new WebDriverWait(driver, Duration.ofSeconds(30)).until(d -> page.chartVisible(kind));
        Assert.assertEquals(
                page.source(), before, "Card flipping must not change subscription values");
    }
}

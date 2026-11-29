package CoverageTest;

import Plugin_ERP.System_Modules.Login.Coverage.SnaPosConfigurationPage;
import Plugin_ERP.Tests.LoginTest.BaseTest;

import io.qameta.allure.Story;

import org.openqa.selenium.By;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;

public final class SnaPosConfigurationReadbackTest extends BaseTest {
    private SnaPosConfigurationPage open() {
        var page = new SnaPosConfigurationPage(driver);
        page.open();
        return page;
    }

    @Test
    @Story("إعداد سناب بوز يربط إتاحة الجلب والحفظ بوجود تكامل محدد وطرق دفع")
    public void fetchAndSaveAvailabilityMatchesSelectedIntegrationAndMappings() {
        var page = open();
        var state = page.snapshot();
        boolean selected =
                state.get("selectedId") != null && !state.get("selectedId").toString().isBlank();
        var integrations = (List<?>) state.get("integrations");
        var mappings = (List<?>) state.get("mappings");
        Assert.assertEquals(selected, !integrations.isEmpty());
        Assert.assertEquals(page.enabled("fetchSnaPosPaymentMethods"), selected);
        Assert.assertEquals(page.enabled("save"), selected && !mappings.isEmpty());
    }

    @Test
    @Story("قائمة طرق دفع سناب بوز تطابق الأسماء والحسابات وعلامات التفعيل أو تعرض النتيجة الفارغة")
    @SuppressWarnings("unchecked")
    public void renderedMappingRowsMatchLoadedNamesAccountsAndActiveFlags() {
        var page = open();
        var state = page.snapshot();
        Assert.assertEquals(
                page.headers(),
                List.of(page.label("paymentWay"), page.label("accountName"), page.label("active")));
        var mappings = (List<Map<String, Object>>) state.get("mappings");
        var rows = page.rows();
        if (mappings.isEmpty()) {
            Assert.assertEquals(rows.size(), 1);
            Assert.assertEquals(rows.getFirst().getText().trim(), page.emptyText());
            Assert.assertTrue(
                    rows.getFirst()
                            .findElements(By.cssSelector("input[type='checkbox']"))
                            .isEmpty());
        } else {
            Assert.assertEquals(rows.size(), mappings.size());
            for (int i = 0; i < mappings.size(); i++) {
                var mapping = mappings.get(i);
                var row = rows.get(i);
                String text = row.getText();
                Assert.assertTrue(text.contains(String.valueOf(mapping.get("name"))));
                Assert.assertTrue(text.contains(String.valueOf(mapping.get("type"))));
                if (mapping.get("account") != null)
                    Assert.assertTrue(text.contains(mapping.get("account").toString()));
                Assert.assertEquals(
                        row.findElement(By.cssSelector("input[type='checkbox']")).isSelected(),
                        Boolean.TRUE.equals(mapping.get("active")));
            }
        }
    }

    @Test
    @Story("إعادة فتح إعداد سناب بوز تحافظ على الإعدادات المحملة دون جلب خارجي أو حفظ")
    public void reopeningPreservesLoadedIntegrationAndMappingState() {
        var page = open();
        var before = page.snapshot();
        page.open();
        Assert.assertEquals(page.snapshot(), before);
    }
}

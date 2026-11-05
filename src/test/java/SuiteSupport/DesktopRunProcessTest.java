/* شرح الملف: يتأكد من انتقال اختيارات التشغيل كما هي ومن عدم وضع كلمة السر في ملف الطلب أو أمر التشغيل، بدون الاتصال بالبرنامج. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import java.nio.file.Path;
import org.testng.Assert;
import org.testng.annotations.Test;

public class DesktopRunProcessTest {
    @Test
    public void preservesBusinessChoicesWithoutPersistingSecrets() {
        var target =
                new BusinessRunTarget(
                        "Cloud",
                        "Example",
                        "https://example.invalid",
                        "private-user",
                        "private-password".toCharArray());
        try {
            var choice =
                    new BusinessRunDialog.Selection(
                            new BusinessRunRequest(
                                    ActivityType.RESTAURANT,
                                    DiscountLevel.ITEMS,
                                    TaxPolicy.PRICE_INCLUDED,
                                    StocktakingMethod.CONTINUOUS,
                                    true),
                            "XML:suites/levels/smoke-testng.xml",
                            "LocalHeadless",
                            target,
                            6,
                            false);
            var request = DesktopRunProcess.request(choice);
            Assert.assertEquals(request.getString("activity"), "RESTAURANT");
            Assert.assertEquals(request.getString("discount"), "ITEMS");
            Assert.assertEquals(request.getString("tax"), "PRICE_INCLUDED");
            Assert.assertEquals(request.getString("stocktaking"), "CONTINUOUS");
            Assert.assertTrue(request.getBoolean("additionalTax"));
            Assert.assertEquals(request.getInt("workers"), 6);
            Assert.assertFalse(request.getBoolean("resourceProtection"));
            Assert.assertEquals(request.getString("level"), choice.level());
            Assert.assertEquals(request.getString("execution"), choice.execution());
            Assert.assertFalse(request.toString().contains("private-"));
            var command =
                    DesktopRunProcess.command(
                            Path.of("target", "desktop-test"), "classes with spaces");
            Assert.assertTrue(command.contains("classes with spaces"));
            Assert.assertTrue(command.contains(BusinessStabilityChild.class.getName()));
            Assert.assertFalse(command.toString().contains("private-"));
        } finally {
            target.clearSecrets();
        }
    }

    @Test
    public void searchesArabicLabelsAndEnglishPaths() {
        var entry =
                new XmlSuiteCatalog.Entry(
                        "suites/levels/smoke-testng.xml", "أهم حالات البيع", "اسموك", "المبيعات");
        Assert.assertTrue(ErpDesktopLauncher.matches(entry, "المبيعات"));
        Assert.assertTrue(ErpDesktopLauncher.matches(entry, " SMOKE "));
        Assert.assertTrue(ErpDesktopLauncher.matches(entry, "حالات البيع"));
        Assert.assertFalse(ErpDesktopLauncher.matches(entry, "المشتريات"));
    }
}

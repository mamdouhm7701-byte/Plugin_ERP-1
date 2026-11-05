/* شرح الملف: يراجع أن المعاينة تتجاوز شاشة الدخول والحقول السرية، وأن الصورة المحفوظة مصغرة ولها وقت التقاط معروف. */
package Plugin_ERP.Util;

import java.awt.image.BufferedImage;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.util.List;
import javax.imageio.ImageIO;
import org.openqa.selenium.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public class LiveBrowserPreviewTest {
    private WebDriver page(String url, boolean password) {
        WebElement field =
                (WebElement)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class<?>[] {WebElement.class},
                                (p, method, args) -> {
                                    Assert.assertEquals(method.getName(), "isDisplayed");
                                    return password;
                                });
        return (WebDriver)
                Proxy.newProxyInstance(
                        getClass().getClassLoader(),
                        new Class<?>[] {WebDriver.class},
                        (p, method, args) ->
                                switch (method.getName()) {
                                    case "getCurrentUrl" -> url;
                                    case "findElements" -> List.of(field);
                                    default -> throw new AssertionError(method.getName());
                                });
    }

    @Test
    public void permitsOnlyApplicationPagesWithoutVisiblePasswordFields() {
        Assert.assertFalse(
                LiveBrowserPreview.permitsFrame(page("https://example.invalid/#/login", false)));
        Assert.assertFalse(LiveBrowserPreview.permitsFrame(page("about:blank", false)));
        Assert.assertFalse(
                LiveBrowserPreview.permitsFrame(page("https://example.invalid/#/users", true)));
        Assert.assertTrue(
                LiveBrowserPreview.permitsFrame(page("https://example.invalid/#/invoice", false)));
    }

    @Test
    public void resizesTheImageAndRecordsItsActualCaptureTime() throws Exception {
        var folder = Files.createTempDirectory("live-browser-preview-");
        LiveBrowserPreview.write(
                folder, "17", new BufferedImage(2000, 1000, BufferedImage.TYPE_INT_RGB));
        var image = ImageIO.read(folder.resolve("browser-17.jpg").toFile());
        Assert.assertEquals(image.getWidth(), 1000);
        Assert.assertEquals(image.getHeight(), 500);
        var time =
                new org.json.JSONObject(Files.readString(folder.resolve("browser-17.json")))
                        .getString("capturedAt");
        Assert.assertTrue(
                java.time.Instant.parse(time).isBefore(java.time.Instant.now().plusSeconds(1)));
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> LiveBrowserPreview.write(folder, "../outside", image));
    }
}

/* شرح الملف: يحدد إذا كان التشغيل على حسبة من رابط البرنامج المختار. */
package Plugin_ERP.Util;

import java.util.regex.Pattern;
import org.openqa.selenium.By;
import org.openqa.selenium.SearchContext;

public final class HesbaProduct {
    private HesbaProduct() {}

    private static final Pattern HESBA_HOST =
            Pattern.compile(
                    "https?://([^/:@?#]+\\.)?hesbaksa\\.com([:/?#].*)?", Pattern.CASE_INSENSITIVE);

    public static boolean isHesbaUrl(String url) {
        return url != null && HESBA_HOST.matcher(url.trim()).matches();
    }

    public static boolean active() {
        return PropertyReader.getProperty("Environment") != null
                && isHesbaUrl(PropertyReader.getApplicationUrl());
    }

    /** Hesba renders no page title, so there the router readiness alone identifies a screen. */
    public static boolean showsTitle(SearchContext page, String title) {
        return active()
                || page.findElements(By.cssSelector("h4.content-header-title")).stream()
                        .anyMatch(e -> e.isDisplayed() && e.getText().trim().equals(title));
    }
}

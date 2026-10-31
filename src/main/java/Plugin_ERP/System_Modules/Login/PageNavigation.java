/* شرح الملف: مساعدة لفتح أقسام النظام وشاشاته. فائدتها الوصول إلى العمل المطلوب من القوائم.
 */
package Plugin_ERP.System_Modules.Login;

import Plugin_ERP.Bots.*;
import Plugin_ERP.Enums.Pages;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

final class PageNavigation {
    private final Abstract owner;
    private final WebDriver driver;
    private final Plugin_ERP.Bots.ElementActions utilites;
    private final Plugin_ERP.Bots.BrowserAction browserAction;

    PageNavigation(Abstract owner, WebDriver driver) {
        this.owner = owner;
        this.driver = driver;
        this.utilites = owner.context().elements();
        this.browserAction = owner.context().browser();
    }

    void NavigateTo(String url) {
        browserAction.navigateWithRetry(url);
        LogUtils.info("تم الانتقال الى: " + url);
    }

    void NavigationHelper(Pages route) {
        Plugin_ERP.Util.Allur.ScreenNames.opening(route.getRoute());
        String previous = driver.getCurrentUrl();
        browserAction.OpenNavigationHelper(Pages.valueOf(route.name()));
        if (Plugin_ERP.Util.NavigationRefresh.required(
                previous,
                driver.getCurrentUrl(),
                Plugin_ERP.Util.PropertyReader.getProperty("navigation.refresh"))) {
            driver.navigate().refresh();
        }
        if (route.getRoute().contains("#")) {
            String path =
                    route.getRoute().split("#", 2)[1].split("\\?", 2)[0].replaceAll("/+$", "");
            new WebDriverWait(driver, java.time.Duration.ofSeconds(30))
                    .withMessage("لم يكتمل فتح الشاشة المطلوبة: " + path)
                    .until(
                            d ->
                                    Boolean.TRUE.equals(
                                            Plugin_ERP.Util.VueComponentAccess.execute(
                                                    d,
                                                    """
                        const route=erpVue.root()?.$router?.currentRoute;
                        if(!route || route.path.replace(/\\/+$/g,'')!==arguments[0])return false;
                        const view=route.matched[route.matched.length-1]?.instances?.default;
                        return !!(view?._isMounted&&!view._isDestroyed&&view.$el?.isConnected&&view.$el.getClientRects?.().length);
                        """,
                                                    path)));
        }
        utilites.waits().waitForOverlayToDisappear();
    }
}

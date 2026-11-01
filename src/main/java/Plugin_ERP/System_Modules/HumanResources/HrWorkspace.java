/* شرح الملف: يدخل شئون الموظفين من الرابط الموجود بجانب المستخدم، ويتأكد أن التطبيق الصحيح فتح قبل التعامل مع أي بيانات. */
package Plugin_ERP.System_Modules.HumanResources;

import Plugin_ERP.Util.PropertyReader;
import java.time.Duration;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

public final class HrWorkspace {
    private final WebDriver driver;

    public HrWorkspace(WebDriver driver) {
        this.driver = driver;
    }

    public void enter() {
        String original = driver.getWindowHandle();
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .ignoring(ElementClickInterceptedException.class)
                .until(
                        d -> {
                            var link =
                                    d.findElements(By.cssSelector("a")).stream()
                                            .filter(WebElement::isDisplayed)
                                            .filter(e -> e.getText().trim().equals("شئون الموظفين"))
                                            .findFirst()
                                            .orElse(null);
                            if (link == null) return false;
                            link.click();
                            return true;
                        });
        String expected = PropertyReader.getProperty("hr.application.url");
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(
                        d ->
                                d.getWindowHandles().size() > 1
                                        || sameOrigin(d.getCurrentUrl(), expected));
        if (driver.getWindowHandles().size() > 1)
            driver.switchTo()
                    .window(
                            driver.getWindowHandles().stream()
                                    .filter(h -> !h.equals(original))
                                    .findFirst()
                                    .orElseThrow());
        try {
            new WebDriverWait(driver, Duration.ofSeconds(30))
                    .withMessage("لم يفتح تطبيق شئون الموظفين على البيئة المطلوبة")
                    .until(
                            d ->
                                    sameOrigin(d.getCurrentUrl(), expected)
                                            && Boolean.TRUE.equals(
                                                    Plugin_ERP.Util.VueComponentAccess.execute(
                                                            d,
                                                            "return !!erpVue.root()?.$store?.state?.auth?.token && !!erpVue.root()?.$router?.options?.routes?.some(r=>r.path==='/employees')")));
        } catch (TimeoutException failure) {
            Object state =
                    Plugin_ERP.Util.VueComponentAccess.execute(
                            driver,
                            """
               const root=erpVue.root();return {origin:location.origin,path:location.hash.split('?')[0],
               authenticated:!!root?.$store?.state?.auth?.token,
               employeeRouteRegistered:!!root?.$router?.options?.routes?.some(r=>r.path==='/employees'),
               alerts:[...document.querySelectorAll('.swal2-html-container,.invalid-feedback')].filter(e=>e.getClientRects().length).map(e=>e.textContent.trim())};
               """);
            io.qameta.allure.Allure.addAttachment(
                    "HR entry readiness",
                    "application/json",
                    org.json.simple.JSONValue.toJSONString(state),
                    ".json");
            throw failure;
        }
    }

    public static boolean sameOrigin(String first, String second) {
        var a = java.net.URI.create(first);
        var b = java.net.URI.create(second);
        return java.util.Objects.equals(a.getScheme(), b.getScheme())
                && java.util.Objects.equals(a.getHost(), b.getHost())
                && a.getPort() == b.getPort();
    }

    public void open(String route) {
        open(route, java.util.Map.of());
    }

    public void open(String route, java.util.Map<String, String> query) {
        String url = PropertyReader.getProperty("hr.application.url");
        if (!sameOrigin(driver.getCurrentUrl(), url))
            throw new IllegalStateException("لن نتعامل مع بيانات HR على بيئة مختلفة");
        Plugin_ERP.Util.VueComponentAccess.execute(
                driver,
                """
            const s=erpVue.root()?.$store;
            if(!s?.state?.auth?.token)throw Error('HR session is not authenticated');
            const search=new URLSearchParams(location.search);
            if(search.has('tempToken')||search.has('TempToken'))
                history.replaceState(history.state,'',location.pathname+location.hash);
            """);
        Object navigation =
                Plugin_ERP.Util.VueComponentAccess.executeAsync(
                        driver,
                        """
                const route='/'+arguments[0],query=arguments[1],done=arguments[arguments.length-1],root=erpVue.root(),router=root.$router;
                const current=router.currentRoute.path.replace(/\\/+$/g,'');
                const move=async()=>{
                  if(current===route.replace(/\\/+$/g,'')){
                    await router.push(route==='/employees-dashboard'?'/employees':'/employees-dashboard');
                    await root.$nextTick();
                  }
                  await router.push({path:route,query});done({ok:true});
                };
                move().catch(e=>done({ok:e?.name==='NavigationDuplicated',error:e?.name||'NavigationError'}));
                """,
                        route,
                        query);
        if (!(navigation instanceof java.util.Map<?, ?> result)
                || !Boolean.TRUE.equals(result.get("ok")))
            throw new IllegalStateException("تعذر فتح شاشة HR المطلوبة: " + route);
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .withMessage("شاشة HR المطلوبة لم تكتمل: " + route)
                .until(
                        d ->
                                Boolean.TRUE.equals(
                                        Plugin_ERP.Util.VueComponentAccess.execute(
                                                d,
                                                """
   const r=erpVue.root()?.$router?.currentRoute,v=r?.matched?.at(-1)?.instances?.default;
   return r?.path.replace(/\\/+$/g,'')==='/'+arguments[0].replace(/\\/+$/g,'')&&v?._isMounted&&v.$el?.isConnected;
   """,
                                                route)));
    }

    public void awaitRecord(Object id) {
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .withMessage("لم تكتمل بيانات سجل HR المطلوب: " + id)
                .until(
                        d ->
                                Boolean.TRUE.equals(
                                        Plugin_ERP.Util.VueComponentAccess.execute(
                                                d,
                                                """
                   const view=erpVue.root()?.$router?.currentRoute?.matched?.at(-1)?.instances?.default;
                   return view?._isMounted&&String(view.selectedItem?.id)===String(arguments[0]);
                   """,
                                                id)));
    }
}

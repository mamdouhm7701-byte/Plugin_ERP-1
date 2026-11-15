/* شرح الملف: يدخل شئون الموظفين من الرابط الموجود بجانب المستخدم، ويتأكد أن التطبيق الصحيح فتح قبل التعامل مع أي بيانات. */
package Plugin_ERP.System_Modules.HumanResources;

import Plugin_ERP.Util.PropertyReader;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

import java.time.Duration;

public final class HrWorkspace {
    private record Entry(WebDriver driver, String origin) {}

    private static final ThreadLocal<Entry> ENTRY = new ThreadLocal<>();
    private final WebDriver driver;

    public HrWorkspace(WebDriver driver) {
        this.driver = driver;
    }

    public void enter() {
        enter(null);
    }

    /** For a selected Studio target, take the HR origin from the authenticated ERP link. */
    public void enterFrom(String erpUrl) {
        requireOrigin(driver.getCurrentUrl(), erpUrl);
        enter(erpUrl);
    }

    private void enter(String erpUrl) {
        var before = driver.getWindowHandles();
        String[] expected = {PropertyReader.getProperty("hr.application.url")};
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
                            if (erpUrl != null) {
                                requireOrigin(d.getCurrentUrl(), erpUrl);
                                expected[0] =
                                        linkOrigin(d.getCurrentUrl(), link.getDomProperty("href"));
                            }
                            link.click();
                            return true;
                        });
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(
                        d ->
                                d.getWindowHandles().stream().anyMatch(h -> !before.contains(h))
                                        || ready(d, expected[0]));
        var opened = driver.getWindowHandles().stream().filter(h -> !before.contains(h)).toList();
        if (opened.size() > 1) throw new IllegalStateException("أكثر من نافذة فتحت عند دخول HR");
        if (!opened.isEmpty()) driver.switchTo().window(opened.getFirst());
        try {
            new WebDriverWait(driver, Duration.ofSeconds(30))
                    .withMessage("لم يفتح تطبيق شئون الموظفين على البيئة المطلوبة")
                    .until(d -> ready(d, expected[0]));
        } catch (TimeoutException failure) {
            if (!sameOrigin(driver.getCurrentUrl(), expected[0])) throw failure;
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
        if (erpUrl != null) ENTRY.set(new Entry(driver, expected[0]));
    }

    private static boolean ready(WebDriver driver, String expected) {
        return sameOrigin(driver.getCurrentUrl(), expected)
                && Boolean.TRUE.equals(
                        Plugin_ERP.Util.VueComponentAccess.execute(
                                driver,
                                "return !!erpVue.root()?.$store?.state?.auth?.token &&"
                                    + " !!erpVue.root()?.$router?.options?.routes?.some(r=>r.path==='/employees')"));
    }

    static String linkOrigin(String erpPage, String href) {
        try {
            var page = java.net.URI.create(erpPage);
            if (href != null && !href.isBlank() && !href.strip().startsWith("#")) {
                var destination = page.resolve(href.strip());
                if (!destination.equals(page)) return origin(destination);
            }
        } catch (IllegalArgumentException invalid) {
            throw new IllegalStateException("رابط شؤون الموظفين غير متاح على الحساب المختار");
        }
        throw new IllegalStateException("رابط شؤون الموظفين غير متاح على الحساب المختار");
    }

    private static String origin(java.net.URI uri) {
        String scheme =
                java.util.Objects.toString(uri.getScheme(), "").toLowerCase(java.util.Locale.ROOT);
        if (!(scheme.equals("http") || scheme.equals("https"))
                || uri.getHost() == null
                || uri.getUserInfo() != null)
            throw new IllegalStateException("رابط شؤون الموظفين لازم يكون HTTP أو HTTPS");
        int port = uri.getPort();
        if (port == -1) port = scheme.equals("https") ? 443 : 80;
        return scheme + "://" + uri.getHost().toLowerCase(java.util.Locale.ROOT) + ":" + port;
    }

    public static void requireOrigin(String current, String expected) {
        if (!sameOrigin(current, expected))
            throw new IllegalStateException("لن نتعامل مع بيانات الدخول أو HR على بيئة مختلفة");
    }

    public static void requireOrigin(WebDriver driver) {
        var entry = ENTRY.get();
        if (entry != null && entry.driver() != driver)
            throw new IllegalStateException("جلسة المتصفح لا تطابق جلسة شؤون الموظفين");
        requireOrigin(
                driver.getCurrentUrl(),
                entry == null ? PropertyReader.getProperty("hr.application.url") : entry.origin());
    }

    public static void release(WebDriver driver) {
        var entry = ENTRY.get();
        if (entry != null && entry.driver() == driver) ENTRY.remove();
    }

    public static boolean sameOrigin(String first, String second) {
        try {
            return origin(java.net.URI.create(first)).equals(origin(java.net.URI.create(second)));
        } catch (IllegalArgumentException | IllegalStateException | NullPointerException invalid) {
            Plugin_ERP.Bots.LogUtils.debug("Invalid HR origin rejected.");
            return false;
        }
    }

    public void open(String route) {
        open(route, java.util.Map.of());
    }

    public void open(String route, java.util.Map<String, String> query) {
        requireOrigin(driver);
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

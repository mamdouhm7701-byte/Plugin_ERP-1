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

    /** Select the generated branch by its exact name and return its workspace ID. */
    public String selectRunBranch(String name) {
        if (!name.matches("QA-BUS-[a-f0-9]{16}"))
            throw new IllegalArgumentException("Invalid run-owned branch name");
        requireOrigin(driver);
        try {
            return activateRunBranch(name);
        } catch (TimeoutException first) {
            // Recovery is limited to navigation before fixture access in this HR session.
            requireOrigin(driver);
            driver.navigate().refresh();
            requireOrigin(driver);
            ensureDashboard();
            try {
                return activateRunBranch(name);
            } catch (RuntimeException second) {
                second.addSuppressed(first);
                throw second;
            }
        }
    }

    private String activateRunBranch(String name) {
        String active = activeRunBranchId(name);
        if (active != null) return active;
        String match = "[normalize-space()='" + name + "']";
        By option = By.xpath("//a[@role='menuitem']" + match);
        By toggle = By.xpath("//li[.//a[@role='menuitem']" + match + "]/a[@aria-haspopup='true']");
        var wait = new WebDriverWait(driver, Duration.ofSeconds(20));
        wait.until(d -> uniqueDisplayed(d, toggle)).click();
        WebElement link = wait.until(d -> uniqueDisplayed(d, option));
        new org.openqa.selenium.interactions.Actions(driver)
                .scrollToElement(link)
                .moveToElement(link)
                .click()
                .perform();
        return wait.withMessage("HR did not activate the prepared branch")
                .until(d -> activeRunBranchId(name));
    }

    private String activeRunBranchId(String name) {
        requireOrigin(driver);
        Object id = Plugin_ERP.Util.VueComponentAccess.execute(driver, """
            const store=erpVue.root()?.$store, branch=store?.getters['app/currentBranch'];
            const matches=Object.values(store?.getters['app/branches'] ?? {})
                .filter(b=>b?.arabicName===arguments[0] && b?.englishName===arguments[0]);
            return matches.length===1 && branch?.arabicName===arguments[0]
                && branch?.englishName===arguments[0]
                && String(branch.id)===String(matches[0].id)
                ? String(branch.id ?? '') : '';
            """, name);
        return id instanceof String value && !value.isBlank() ? value : null;
    }

    private static WebElement uniqueDisplayed(WebDriver driver, By locator) {
        var matches = driver.findElements(locator).stream().filter(WebElement::isDisplayed).toList();
        if (matches.size() > 1) throw new IllegalStateException("Ambiguous HR run branch menu");
        return matches.isEmpty() ? null : matches.getFirst();
    }

    private void enter(String erpUrl) {
        String erpWindow = driver.getWindowHandle();
        String erpPage = driver.getCurrentUrl();
        var before = java.util.Set.copyOf(driver.getWindowHandles());
        try {
            openWorkspace(erpUrl, before);
        } catch (TimeoutException first) {
            try {
                var handles = driver.getWindowHandles();
                var opened = handles.stream().filter(handle -> !before.contains(handle)).toList();
                if (!handles.contains(erpWindow) || opened.size() != 1) throw first;
                driver.switchTo().window(erpWindow);
                requireOrigin(driver.getCurrentUrl(), erpPage);
                driver.switchTo().window(opened.getFirst());
                driver.close();
                release(driver);
                driver.switchTo().window(erpWindow);
                Plugin_ERP.Bots.LogUtils.warn(
                        "HR dashboard timed out; reopening from the same ERP session.");
                refreshErpHandoff(erpPage);
                openWorkspace(erpUrl, before);
            } catch (RuntimeException | AssertionError second) {
                if (second != first) second.addSuppressed(first);
                throw second;
            }
        }
    }

    private void refreshErpHandoff(String erpPage) {
        requireOrigin(driver.getCurrentUrl(), erpPage);
        if (driver instanceof org.openqa.selenium.chromium.HasCdp cdp) {
            try {
                cdp.executeCdpCommand("Network.clearBrowserCache", java.util.Map.of());
            } catch (WebDriverException unavailable) {
                Plugin_ERP.Bots.LogUtils.warn(
                        "Browser cache clear unavailable; refreshing ERP before reopening HR.");
            }
        }
        // Reload the ERP page that supplies the link. Cookies and session storage stay intact.
        driver.navigate().refresh();
        requireOrigin(driver.getCurrentUrl(), erpPage);
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .withMessage("جلسة ERP لم تكتمل بعد تحديث الصفحة لإعادة فتح شؤون الموظفين")
                .until(
                        d -> {
                            requireOrigin(d.getCurrentUrl(), erpPage);
                            return Boolean.TRUE.equals(
                                    Plugin_ERP.Util.VueComponentAccess.execute(
                                            d,
                                            "return !!erpVue.root()?.$store?.state?.auth?.token"));
                        });
    }

    private void openWorkspace(String erpUrl, java.util.Set<String> before) {
        String[] expected = {PropertyReader.getProperty("hr.application.url")};
        String alternate =
                erpUrl == null
                        ? null
                        : PropertyReader.getProperty(
                                PropertyReader.getProperty("Tenant") + ".HrWorkspaceUrl");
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
                                        || ready(d, expected[0], alternate));
        var opened = driver.getWindowHandles().stream().filter(h -> !before.contains(h)).toList();
        if (opened.size() > 1) throw new IllegalStateException("أكثر من نافذة فتحت عند دخول HR");
        if (!opened.isEmpty()) driver.switchTo().window(opened.getFirst());
        try {
            new WebDriverWait(driver, Duration.ofSeconds(30))
                    .withMessage("لم يفتح تطبيق شئون الموظفين على البيئة المطلوبة")
                    .until(d -> ready(d, expected[0], alternate));
        } catch (TimeoutException failure) {
            try {
                captureEntryReadiness(expected[0], alternate);
            } catch (WebDriverException diagnosticFailure) {
                failure.addSuppressed(diagnosticFailure);
            }
            throw failure;
        }
        String current = driver.getCurrentUrl();
        if (!trustedEntryOrigin(current, expected[0], alternate))
            throw new IllegalStateException("HR workspace origin changed after authentication");
        ENTRY.set(new Entry(driver, origin(java.net.URI.create(current))));
        ensureDashboard();
    }

    private void captureEntryReadiness(String expected, String alternate) {
        String current = driver.getCurrentUrl();
        boolean originMatches = trustedEntryOrigin(current, expected, alternate);
        String destination =
                originMatches
                        ? "expected-origin"
                        : current.startsWith("about:blank")
                                ? "blank-tab"
                                : current.startsWith("chrome-error:")
                                        ? "browser-error"
                                        : "unexpected-origin";
        var evidence = new java.util.LinkedHashMap<String, Object>();
        evidence.put("destination", destination);
        if (destination.equals("unexpected-origin")) {
            evidence.put("linkOrigin", diagnosticOrigin(expected));
            evidence.put("openedOrigin", diagnosticOrigin(current));
        }
        if (originMatches) {
            Object state =
                    Plugin_ERP.Util.VueComponentAccess.execute(
                            driver,
                            """
                            const root=erpVue.root();return {documentState:document.readyState,
                            applicationMounted:!!root?._isMounted,
                            authenticated:!!root?.$store?.state?.auth?.token,
                            route:root?.$route?.path,
                            authenticationRejected:root?.$route?.path==='/host-access' && !root?.$store?.state?.auth?.token,
                            employeeRouteRegistered:!!root?.$router?.options?.routes?.some(r=>r.path==='/employees')};
                            """);
            if (state instanceof java.util.Map<?, ?> details) evidence.put("workspace", details);
        }
        Plugin_ERP.Bots.LogUtils.warn("HR entry readiness: " + evidence);
        io.qameta.allure.Allure.addAttachment(
                "HR entry readiness",
                "application/json",
                org.json.simple.JSONValue.toJSONString(evidence),
                ".json");
    }

    private static String diagnosticOrigin(String value) {
        try {
            return origin(java.net.URI.create(value));
        } catch (IllegalArgumentException | IllegalStateException | NullPointerException invalid) {
            return "unavailable";
        }
    }

    static boolean trustedEntryOrigin(String current, String expected, String alternate) {
        if (sameOrigin(current, expected)
                || (alternate != null && !alternate.isBlank() && sameOrigin(current, alternate)))
            return true;
        try {
            var target = java.net.URI.create(expected);
            var actual = java.net.URI.create(current);
            return actual.getUserInfo() == null
                    && "http".equalsIgnoreCase(target.getScheme())
                    && "https".equalsIgnoreCase(actual.getScheme())
                    && target.getHost() != null
                    && target.getHost().equalsIgnoreCase(actual.getHost())
                    && (target.getPort() == -1 || target.getPort() == 80)
                    && (actual.getPort() == -1 || actual.getPort() == 443);
        } catch (IllegalArgumentException | NullPointerException invalid) {
            return false;
        }
    }

    private static boolean ready(WebDriver driver, String expected, String alternate) {
        return trustedEntryOrigin(driver.getCurrentUrl(), expected, alternate)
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

    public void ensureDashboard() {
        requireOrigin(driver);
        if (!screenReady(driver, "employees-dashboard")) open("employees-dashboard");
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
                .until(d -> screenReady(d, route));
    }

    private static boolean screenReady(WebDriver driver, String route) {
        return Boolean.TRUE.equals(
                Plugin_ERP.Util.VueComponentAccess.execute(
                        driver,
                        """
                        const r=erpVue.root()?.$router?.currentRoute,v=r?.matched?.at(-1)?.instances?.default;
                        return !!erpVue.root()?.$store?.state?.auth?.token&&r?.path.replace(/\\/+$/g,'')==='/'+arguments[0].replace(/\\/+$/g,'')&&v?._isMounted&&v.$el?.isConnected;
                        """,
                        route));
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

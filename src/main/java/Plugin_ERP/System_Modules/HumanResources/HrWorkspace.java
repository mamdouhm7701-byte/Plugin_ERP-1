/* شرح الملف: يدخل شئون الموظفين من الرابط الموجود بجانب المستخدم، ويتأكد أن التطبيق الصحيح فتح قبل التعامل مع أي بيانات. */
package Plugin_ERP.System_Modules.HumanResources;

import Plugin_ERP.Util.BrowserSessionHealth;
import Plugin_ERP.Util.PropertyReader;
import Plugin_ERP.Util.VueComponentAccess;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

public final class HrWorkspace {
    private record Entry(WebDriver driver, String origin) {}

    private static final ThreadLocal<Entry> ENTRY = new ThreadLocal<>();
    private final WebDriver driver;
    private final Duration entryTimeout;

    public HrWorkspace(WebDriver driver) {
        this(driver, Duration.ofSeconds(30));
    }

    HrWorkspace(WebDriver driver, Duration entryTimeout) {
        this.driver = driver;
        this.entryTimeout = entryTimeout;
    }

    public void enter() {
        enter(driver.getCurrentUrl(), false);
    }

    /** For a selected Studio target, take the HR origin from the authenticated ERP link. */
    public void enterFrom(String erpUrl) {
        String erpPage = driver.getCurrentUrl();
        requireOrigin(erpPage, erpUrl);
        enter(erpPage, true);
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
        wait.ignoring(StaleElementReferenceException.class)
                .ignoring(ElementClickInterceptedException.class);
        wait.until(
                d -> {
                    requireOrigin(d);
                    WebElement control = uniqueDisplayed(d, toggle);
                    if (control == null) return false;
                    control.click();
                    return true;
                });
        wait.until(
                d -> {
                    requireOrigin(d);
                    return clickBranchOption(d, option);
                });
        return wait.withMessage("HR did not activate the prepared branch")
                .until(d -> activeRunBranchId(name));
    }

    static boolean clickBranchOption(WebDriver driver, By option) {
        WebElement link = uniqueDisplayed(driver, option);
        if (link == null || !link.isEnabled()) return false;
        // Let WebDriver scroll the menu and click without a separate viewport pointer move.
        link.click();
        return true;
    }

    private String activeRunBranchId(String name) {
        requireOrigin(driver);
        Object id =
                VueComponentAccess.execute(
                        driver,
                        """
                        const store=erpVue.root()?.$store, branch=store?.getters['app/currentBranch'];
                        const matches=Object.values(store?.getters['app/branches'] ?? {})
                            .filter(b=>b?.arabicName===arguments[0] && b?.englishName===arguments[0]);
                        return matches.length===1 && branch?.arabicName===arguments[0]
                            && branch?.englishName===arguments[0]
                            && String(branch.id)===String(matches[0].id)
                            ? String(branch.id ?? '') : '';
                        """,
                        name);
        return id instanceof String value && !value.isBlank() ? value : null;
    }

    private static WebElement uniqueDisplayed(WebDriver driver, By locator) {
        var matches =
                driver.findElements(locator).stream().filter(WebElement::isDisplayed).toList();
        if (matches.size() > 1) throw new IllegalStateException("Ambiguous HR run branch menu");
        return matches.isEmpty() ? null : matches.getFirst();
    }

    private void enter(String erpPage, boolean useLinkOrigin) {
        String erpWindow = driver.getWindowHandle();
        var before = Set.copyOf(driver.getWindowHandles());
        String alternate =
                useLinkOrigin
                        ? PropertyReader.getProperty(
                                PropertyReader.getProperty("Tenant") + ".HrWorkspaceUrl")
                        : null;
        String expected = clickHrLink(erpPage, useLinkOrigin, before);
        try {
            openWorkspace(expected, alternate, before);
        } catch (TimeoutException | NoSuchWindowException first) {
            if (!BrowserSessionHealth.available(driver) || BrowserSessionHealth.terminal(first))
                throw first;
            try {
                var handles = driver.getWindowHandles();
                var opened = handles.stream().filter(handle -> !before.contains(handle)).toList();
                if (!handles.containsAll(before) || opened.size() > 1) throw first;
                // A late popup that was never selected cannot be identified as our HR tab.
                if (!opened.isEmpty() && !opened.getFirst().equals(driver.getWindowHandle()))
                    throw first;
                driver.switchTo().window(erpWindow);
                String current = driver.getCurrentUrl();
                if (opened.isEmpty() && !current.equals(erpPage)) {
                    if (!trustedEntryOrigin(current, expected, alternate))
                        throw new IllegalStateException("تعذر الرجوع من صفحة غير معروفة إلى ERP");
                    driver.navigate().back();
                    if (!erpPage.equals(driver.getCurrentUrl()))
                        throw new IllegalStateException("لم يرجع المتصفح لصفحة ERP الأصلية");
                }
                requireOrigin(driver.getCurrentUrl(), erpPage);
                if (!opened.isEmpty()) {
                    driver.switchTo().window(opened.getFirst());
                    driver.close();
                    driver.switchTo().window(erpWindow);
                }
                release(driver);
                Plugin_ERP.Bots.LogUtils.warn(
                        "HR entry stalled; reopening once from the same ERP session.");
                refreshErpHandoff(erpPage);
                String reopened = clickHrLink(erpPage, useLinkOrigin, before);
                openWorkspace(reopened, alternate, before);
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
                cdp.executeCdpCommand("Network.clearBrowserCache", Map.of());
            } catch (WebDriverException unavailable) {
                Plugin_ERP.Bots.LogUtils.warn(
                        "Browser cache clear unavailable; refreshing ERP before reopening HR.");
            }
        }
        // Reload the ERP page that supplies the link. Cookies and session storage stay intact.
        driver.navigate().refresh();
        requireOrigin(driver.getCurrentUrl(), erpPage);
        new WebDriverWait(driver, entryTimeout)
                .withMessage("جلسة ERP لم تكتمل بعد تحديث الصفحة لإعادة فتح شؤون الموظفين")
                .until(
                        d -> {
                            requireOrigin(d.getCurrentUrl(), erpPage);
                            return Boolean.TRUE.equals(
                                    VueComponentAccess.execute(
                                            d,
                                            "return !!erpVue.root()?.$store?.state?.auth?.token"));
                        });
    }

    private String clickHrLink(String erpPage, boolean useLinkOrigin, Set<String> before) {
        return new WebDriverWait(driver, entryTimeout)
                .ignoring(ElementClickInterceptedException.class)
                .ignoring(StaleElementReferenceException.class)
                .withMessage("لم يظهر رابط شؤون الموظفين أو تعذر الضغط عليه")
                .until(
                        d -> {
                            String current = d.getCurrentUrl();
                            requireOrigin(current, erpPage);
                            var link =
                                    d.findElements(By.cssSelector("a")).stream()
                                            .filter(WebElement::isDisplayed)
                                            .filter(e -> e.getText().trim().equals("شئون الموظفين"))
                                            .findFirst()
                                            .orElse(null);
                            if (link == null) return null;
                            String expected =
                                    useLinkOrigin
                                            ? linkOrigin(current, link.getDomProperty("href"))
                                            : PropertyReader.getProperty("hr.application.url");
                            if (expected == null || expected.isBlank())
                                throw new IllegalStateException("HR workspace URL is missing");
                            if (!before.equals(d.getWindowHandles()))
                                throw new IllegalStateException(
                                        "تغيرت النوافذ قبل فتح شؤون الموظفين");
                            link.click();
                            return expected;
                        });
    }

    private void openWorkspace(String expected, String alternate, Set<String> before) {
        new WebDriverWait(driver, entryTimeout)
                .withMessage(
                        "لم تفتح نافذة شؤون الموظفين ولم يكتمل الدخول في نفس الصفحة بعد الضغط على الرابط")
                .until(
                        d ->
                                d.getWindowHandles().stream().anyMatch(h -> !before.contains(h))
                                        || ready(d, expected, alternate));
        var opened = driver.getWindowHandles().stream().filter(h -> !before.contains(h)).toList();
        if (opened.size() > 1) throw new IllegalStateException("أكثر من نافذة فتحت عند دخول HR");
        if (!opened.isEmpty()) driver.switchTo().window(opened.getFirst());
        try {
            new WebDriverWait(driver, entryTimeout)
                    .withMessage("لم يفتح تطبيق شئون الموظفين على البيئة المطلوبة")
                    .until(d -> ready(d, expected, alternate));
        } catch (TimeoutException failure) {
            try {
                captureEntryReadiness(expected, alternate);
            } catch (WebDriverException diagnosticFailure) {
                failure.addSuppressed(diagnosticFailure);
            }
            throw failure;
        }
        String current = driver.getCurrentUrl();
        if (!trustedEntryOrigin(current, expected, alternate))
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
                    VueComponentAccess.execute(
                            driver,
                            """
                            const root=erpVue.root();return {documentState:document.readyState,
                            applicationMounted:!!root?._isMounted,
                            authenticated:!!root?.$store?.state?.auth?.token,
                            route:root?.$route?.path,
                            authenticationRejected:root?.$route?.path==='/host-access' && !root?.$store?.state?.auth?.token,
                            employeeRouteRegistered:!!root?.$router?.options?.routes?.some(r=>r.path==='/employees')};
                            """);
            if (state instanceof Map<?, ?> details) evidence.put("workspace", details);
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
            Plugin_ERP.Bots.LogUtils.debug("Invalid HR diagnostic origin rejected.");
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
            Plugin_ERP.Bots.LogUtils.debug("Invalid HR entry origin rejected.");
            return false;
        }
    }

    private static boolean ready(WebDriver driver, String expected, String alternate) {
        return trustedEntryOrigin(driver.getCurrentUrl(), expected, alternate)
                && Boolean.TRUE.equals(
                        VueComponentAccess.execute(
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
        new HrWorkspaceNavigation(driver).open(route);
    }

    public void ensureDashboard() {
        new HrWorkspaceNavigation(driver).ensureDashboard();
    }

    public void open(String route, Map<String, String> query) {
        new HrWorkspaceNavigation(driver).open(route, query);
    }

    public void awaitRecord(Object id) {
        new HrWorkspaceNavigation(driver).awaitRecord(id);
    }
}

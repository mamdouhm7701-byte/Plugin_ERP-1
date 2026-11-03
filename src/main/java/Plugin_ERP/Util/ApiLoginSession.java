/* شرح الملف: يدخل بطلب المصادقة نفسه، ويجهز المتصفحات التالية بتصريح مؤقت لنفس البيئة والحساب دون كتابة بيانات الدخول كل مرة. */
package Plugin_ERP.Util;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

public final class ApiLoginSession {
    private record Session(String profile, long created) {}

    private static final Map<String, Session> SESSIONS = new ConcurrentHashMap<>();
    private static final Map<String, Object> LOCKS = new ConcurrentHashMap<>();
    private static final Duration CACHE_LIFETIME = Duration.ofMinutes(5);

    private ApiLoginSession() {}

    static final String LOGIN_FORM =
            """
            const pending=[erpVue.root()];let loginForm=null;
            while(pending.length){const component=pending.pop();if(!component)continue;
              if(typeof component.checkUserName==='function' && typeof component.loginApi==='function'){
                loginForm=component;break;}
              pending.push(...erpVue.children(component));}
            """;

    private static String origin(String url) {
        return java.net.URI.create(url).resolve("/").toString();
    }

    private static String key(String url, String user, String password) {
        try {
            return java.util.HexFormat.of()
                    .formatHex(
                            java.security.MessageDigest.getInstance("SHA-256")
                                    .digest(
                                            (origin(url) + "\n" + user + "\n" + password)
                                                    .getBytes(
                                                            java.nio.charset.StandardCharsets
                                                                    .UTF_8)));
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private static Session cached(String key) {
        Session result = SESSIONS.get(key);
        if (result != null && System.nanoTime() - result.created() >= CACHE_LIFETIME.toNanos()) {
            SESSIONS.remove(key, result);
            return null;
        }
        return result;
    }

    public static boolean restoreBeforeOpening(
            WebDriver driver, String application, String user, String password) {
        String key = key(application, user, password);
        Session session = cached(key);
        if (session == null) return false;
        try {
            // A small same-origin document establishes storage without loading the whole ERP twice.
            driver.get(origin(application) + "favicon.ico");
            if (!origin(driver.getCurrentUrl()).equals(origin(application)))
                throw new IllegalStateException("تغير عنوان البيئة أثناء تجهيز الجلسة");
            ((org.openqa.selenium.JavascriptExecutor) driver)
                    .executeScript(
                            """
                            const p=JSON.parse(arguments[0]);
                            localStorage.setItem('@ACCESS_TOKEN',p.token);
                            localStorage.setItem('@USER_PROFILE',JSON.stringify(p));
                            if(p.defaultBranchId)localStorage.setItem('@BRANCH_ID',p.defaultBranchId);
                            """,
                            session.profile());
            driver.get(application.replaceAll("/+$", "") + "/#/");
            authenticated(driver);
            return true;
        } catch (RuntimeException failure) {
            SESSIONS.remove(key, session);
            if (failure instanceof org.openqa.selenium.TimeoutException) return false;
            throw new IllegalStateException(
                    "تعذر تجهيز جلسة الدخول المحفوظة (" + failure.getClass().getSimpleName() + ")");
        }
    }

    public static void login(WebDriver driver, String user, String password) {
        String origin = origin(driver.getCurrentUrl());
        if (!origin.equals(origin(PropertyReader.getApplicationUrl())))
            throw new IllegalStateException(
                    "تغيرت بيئة الدخول؛ لن نرسل بيانات الحساب إلى عنوان مختلف");
        String key = key(origin, user, password);
        var wait = new WebDriverWait(driver, Duration.ofSeconds(30));
        if (!driver.getCurrentUrl().contains("/login")) {
            authenticated(driver);
            return;
        }
        wait.withMessage("لم يكتمل تحميل برنامج تسجيل الدخول")
                .until(
                        d ->
                                Boolean.TRUE.equals(
                                        VueComponentAccess.execute(
                                                d,
                                                LOGIN_FORM
                                                        + "return !!loginForm?.$el?.isConnected")));
        synchronized (LOCKS.computeIfAbsent(key, ignored -> new Object())) {
            Session session = cached(key);
            if (session != null) {
                VueComponentAccess.execute(
                        driver,
                        """
                        const p=JSON.parse(arguments[0]),s=erpVue.root().$store;
                        s.commit('auth/setToken',p.token);s.commit('auth/setProfile',p);
                        if(p.defaultBranchId)localStorage.setItem('@BRANCH_ID',p.defaultBranchId);
                        """,
                        session.profile());
                driver.get(origin);
                try {
                    authenticated(driver);
                    return;
                } catch (org.openqa.selenium.TimeoutException failure) {
                    Plugin_ERP.Bots.LogUtils.debug(
                            "Cached login session was not authenticated; returning to the login"
                                    + " page");
                    SESSIONS.remove(key, session);
                    driver.get(origin + "#/login");
                    wait.until(
                            d ->
                                    Boolean.TRUE.equals(
                                            VueComponentAccess.execute(
                                                    d,
                                                    LOGIN_FORM
                                                            + "return"
                                                            + " !!loginForm?.$el?.isConnected")));
                }
            }
            if (!origin(driver.getCurrentUrl()).equals(origin))
                throw new IllegalStateException(
                        "تغيرت بيئة الدخول؛ لن نرسل بيانات الحساب إلى عنوان مختلف");
            ApiLoginRequest.authenticate(driver, user, password);
            authenticated(driver);
            Object profile =
                    VueComponentAccess.execute(
                            driver,
                            "return JSON.stringify(erpVue.root().$store.state.auth.profile)");
            if (!(profile instanceof String value)
                    || !Boolean.TRUE.equals(
                            VueComponentAccess.execute(
                                    driver,
                                    "return !!erpVue.root().$store.state.auth.profile?.token")))
                throw new IllegalStateException("لم يرجع طلب الدخول بيانات الجلسة المتوقعة");
            SESSIONS.put(key, new Session(value, System.nanoTime()));
        }
    }

    private static void authenticated(WebDriver driver) {
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .withMessage("لم تكتمل المصادقة عبر طلب الدخول؛ راجع الحساب أو اتصال الخادم")
                .until(
                        d ->
                                Boolean.TRUE.equals(
                                        VueComponentAccess.execute(
                                                d,
                                                """
                                                const s=erpVue.root()?.$store;
                                                return !!s?.state?.auth?.token && !location.hash.includes('/login');
                                                """)));
    }
}

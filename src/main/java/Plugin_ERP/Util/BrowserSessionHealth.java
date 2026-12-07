/* شرح الملف: يوقف تكرار الأوامر على متصفح ثبت تعطله، مع السماح بإغلاقه وحفظ سجلات الاسترجاع. انتهاء انتظار عنصر وحده لا يعتبر تعطلًا للمتصفح. */
package Plugin_ERP.Util;

import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;

public final class BrowserSessionHealth {
    private record Session(WebDriver raw, AtomicBoolean blocked) {}

    private static final Map<WebDriver, Session> SESSIONS =
            Collections.synchronizedMap(new IdentityHashMap<>());

    private BrowserSessionHealth() {}

    public static WebDriver decorate(WebDriver raw) {
        if (SESSIONS.containsKey(raw)) return raw;
        var session = new Session(raw, new AtomicBoolean());
        SESSIONS.put(raw, session);
        return decorate(session, null);
    }

    static boolean managed(WebDriver driver) {
        return SESSIONS.containsKey(driver);
    }

    static WebDriver withRecording(WebDriver driver) {
        var session = SESSIONS.get(driver);
        if (session == null) throw new IllegalArgumentException("Unmanaged browser");
        var recorder = FailureVideoRecorder.prepare(session.raw());
        return recorder == null ? driver : decorate(session, recorder);
    }

    private static WebDriver decorate(Session session, FailureVideoRecorder recorder) {
        var decorator =
                new org.openqa.selenium.support.decorators.WebDriverDecorator<WebDriver>() {
                    @Override
                    public Object call(
                            org.openqa.selenium.support.decorators.Decorated<?> target,
                            Method method,
                            Object[] args)
                            throws Throwable {
                        if (session.blocked().get() && !method.getName().equals("quit"))
                            throw unavailable();
                        try {
                            if ((target.getOriginal() instanceof org.openqa.selenium.WebElement
                                            && Set.of("click", "sendKeys", "clear")
                                                    .contains(method.getName()))
                                    || method.getName().equals("perform"))
                                FeatureTourDismissal.dismissIfPresent(session.raw());
                            try {
                                return super.call(target, method, args);
                            } catch (Throwable actionFailure) {
                                Throwable cause =
                                        actionFailure
                                                        instanceof
                                                        InvocationTargetException invocation
                                                ? invocation.getTargetException()
                                                : actionFailure;
                                // An intercepted native click was not delivered. Retry only that
                                // click, once, when its reported receiver is the feature tour.
                                if (!(cause
                                                instanceof
                                                org.openqa.selenium.ElementClickInterceptedException
                                                        blocked)
                                        || !(target.getOriginal()
                                                instanceof org.openqa.selenium.WebElement)
                                        || !method.getName().equals("click")
                                        || !FeatureTourDismissal.recoverInterceptedClick(
                                                session.raw(), blocked)) throw actionFailure;
                                try {
                                    return super.call(target, method, args);
                                } catch (Throwable retryFailure) {
                                    Throwable retryCause =
                                            retryFailure
                                                            instanceof
                                                            InvocationTargetException invocation
                                                    ? invocation.getTargetException()
                                                    : retryFailure;
                                    retryCause.addSuppressed(blocked);
                                    throw retryFailure;
                                }
                            }
                        } catch (Throwable failure) {
                            if (terminal(failure)) session.blocked().set(true);
                            throw failure;
                        }
                    }

                    @Override
                    public void afterCall(
                            org.openqa.selenium.support.decorators.Decorated<?> target,
                            Method method,
                            Object[] args,
                            Object result) {
                        Object original = target.getOriginal();
                        if ((original instanceof WebDriver && method.getName().equals("get"))
                                || original instanceof WebDriver.Navigation
                                || (original instanceof WebDriver.TargetLocator
                                        && Set.of(
                                                        "newWindow",
                                                        "frame",
                                                        "parentFrame",
                                                        "defaultContent")
                                                .contains(method.getName()))
                                || (original instanceof org.openqa.selenium.WebElement
                                        && Set.of("click", "sendKeys").contains(method.getName()))
                                || method.getName().equals("perform")) {
                            // Switching to a report tab must return to its caller's readiness
                            // check before running ERP-specific JavaScript there. A native
                            // action still checks for a tour before it is delivered.
                            try {
                                FeatureTourDismissal.installWatcher(session.raw());
                            } catch (WebDriverException failure) {
                                if (terminal(failure)) session.blocked().set(true);
                                throw failure;
                            }
                        }
                        if (recorder != null)
                            recorder.afterAnyCall(target.getOriginal(), method, args, result);
                        if (!method.getName().equals("quit"))
                            LiveBrowserPreview.capture(session.raw());
                    }
                };
        var decorated = decorator.decorate(session.raw());
        SESSIONS.put(decorated, session);
        return decorated;
    }

    static void observe(WebDriver driver, Throwable failure) {
        var session = SESSIONS.get(driver);
        if (session != null && terminal(failure)) session.blocked().set(true);
    }

    public static void alias(WebDriver source, WebDriver alias) {
        var state = SESSIONS.get(source);
        if (state != null) SESSIONS.put(alias, state);
    }

    public static boolean available(WebDriver driver) {
        var state = SESSIONS.get(driver);
        return state == null || !state.blocked().get();
    }

    public static void require(WebDriver driver) {
        if (!available(driver))
            throw new org.testng.SkipException(
                    "BROWSER_SESSION_UNAVAILABLE: المتصفح توقف عن الاستجابة؛ لم تنفذ الحالة"
                            + " التالية. سجلات البيانات محفوظة للتنظيف.");
    }

    public static void release(WebDriver driver) {
        var state = SESSIONS.get(driver);
        if (state != null)
            synchronized (SESSIONS) {
                SESSIONS.entrySet().removeIf(e -> e.getValue() == state);
            }
    }

    private static WebDriverException unavailable() {
        return new WebDriverException(
                "BROWSER_SESSION_UNAVAILABLE: المتصفح توقف عن الاستجابة؛ لن نكرر الأوامر عليه."
                        + " سجلات البيانات محفوظة للاسترجاع.");
    }

    public static boolean terminal(Throwable failure) {
        var seen = Collections.newSetFromMap(new IdentityHashMap<Throwable, Boolean>());
        while (failure != null && seen.add(failure)) {
            String text = Objects.toString(failure.getMessage(), "").toLowerCase(Locale.ROOT);
            if (text.contains("timed out receiving message from renderer")
                    || text.contains("tab crashed")
                    || text.contains("chrome not reachable")
                    || text.contains("invalid session id")
                    || text.contains("disconnected: not connected to devtools")
                    || text.contains("session deleted because of page crash")) return true;
            failure = failure.getCause();
        }
        return false;
    }
}

/* شرح الملف: يثبت أن فشل الدخول يظهر سببه بوضوح ولا يكشف بيانات الحساب، وأن غياب رد صالح أو رفض المصادقة يمنع بدء التستات. لا يتصل بالبرنامج. */
package Plugin_ERP.Util;

import java.lang.reflect.Proxy;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.openqa.selenium.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class ApiLoginRequestTest {
    @Test
    public void loginSignalsKeepOnlyFixedCategoriesAndStatusCodes() {
        String path = "https://example.invalid/Users/auth?private-account";
        Assert.assertEquals(
                ApiLoginRequest.browserSignal(path + " net::ERR_CONNECTION_RESET"),
                "CONNECTION_RESET");
        Assert.assertEquals(
                ApiLoginRequest.browserSignal(path + " CORS policy private-token"), "CORS");
        Assert.assertEquals(
                ApiLoginRequest.browserSignal(
                        path + " server responded with a status of 403 (private)"),
                "HTTP 403");
        Assert.assertEquals(
                ApiLoginRequest.browserSignal(path + " private-password"), "unclassified");
        Assert.assertEquals(ApiLoginRequest.browserSignal("other net::ERR_FAILED"), "");
        Assert.assertEquals(
                ApiLoginRequest.safeSignal(
                        Map.of(
                                "observed",
                                true,
                                "resource",
                                true,
                                "resourceStatus",
                                401,
                                "url",
                                path)),
                "dispatch cross-origin response=401");
        Assert.assertEquals(
                ApiLoginRequest.safeSignal(
                        Map.of("resource", true, "sameOrigin", true, "resourceStatus", 9000)),
                "no-dispatch same-origin response=0");
        Assert.assertEquals(ApiLoginRequest.safeSignal(Map.of()), "no-dispatch no-resource-timing");
    }

    @DataProvider
    public Object[][] failures() {
        return new Object[][] {
            {"ACCOUNT_FORMAT_REJECTED", 0, "صيغة اسم المستخدم"},
            {"FORM_UNAVAILABLE", 0, "نموذج تسجيل الدخول"},
            {"INVALID_RESPONSE", 0, "دون تصريح جلسة صالح"},
            {"REQUEST_TIMEOUT", 0, "لم يرد خادم تسجيل الدخول"},
            {"REQUEST_NOT_OBSERVED", 0, "لم يبدأ طلب المصادقة"},
            {"REJECTED", 401, "HTTP 401"},
            {"REJECTED", 403, "HTTP 403"},
            {"REJECTED", 429, "HTTP 429"},
            {"REJECTED", 503, "HTTP 503"},
            {"REJECTED", 400, "HTTP 400"},
            {"REJECTED", 0, "تعذر الاتصال"},
            {"UNKNOWN", 0, "تعذر تحديد نتيجة"}
        };
    }

    @Test(dataProvider = "failures")
    public void reportsOnlySafeFailureCategory(String status, int http, String expected) {
        var result = new HashMap<String, Object>(Map.of("status", status, "httpStatus", http));
        result.put("message", "private-account private-password private-token");
        var failure =
                Assert.expectThrows(
                        IllegalStateException.class, () -> ApiLoginRequest.verify(result));
        Assert.assertTrue(failure.getMessage().contains(expected));
        Assert.assertTrue(failure.getMessage().contains("لم يبدأ أي اختبار"));
        Assert.assertFalse(failure.getMessage().contains("private-"));
        Assert.assertNull(failure.getCause());
    }

    @Test
    public void acceptsOnlyConfirmedAuthenticationResponse() {
        ApiLoginRequest.verify(Map.of("status", "ACCEPTED"));
        Assert.expectThrows(IllegalStateException.class, () -> ApiLoginRequest.verify(Map.of()));
    }

    @Test
    public void startupEvidenceMarksServerFailureBeforeAnyTestsOrBranchWrites() {
        var failure =
                Assert.expectThrows(
                        ApiLoginFailure.class,
                        () ->
                                ApiLoginRequest.verify(
                                        Map.of("status", "REJECTED", "httpStatus", 500)));
        var evidence = failure.safeDetails();
        Assert.assertEquals(evidence.get("outcome"), "ENVIRONMENT");
        Assert.assertEquals(evidence.get("httpStatus"), 500);
        Assert.assertEquals(evidence.get("testsStarted"), false);
        Assert.assertEquals(evidence.get("branchCreated"), false);
        Assert.assertEquals(evidence.get("phase"), "AUTHENTICATION");
        var contract =
                Assert.expectThrows(
                        ApiLoginFailure.class,
                        () -> ApiLoginRequest.verify(Map.of("status", "REQUEST_NOT_OBSERVED")));
        Assert.assertEquals(contract.safeDetails().get("outcome"), "NEEDS_REVIEW");
    }

    @Test
    public void doesNotSendIncompleteCredentials() {
        var requests = new AtomicInteger();
        WebDriver driver = stub(requests, false);
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> ApiLoginRequest.authenticate(driver, "", "secret"));
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> ApiLoginRequest.authenticate(driver, "user", null));
        Assert.assertEquals(requests.get(), 0);
    }

    @Test
    public void neverRetriesRejectionOrLeaksWebDriverCredentialArguments() {
        var requests = new AtomicInteger();
        var failure =
                Assert.expectThrows(
                        IllegalStateException.class,
                        () ->
                                ApiLoginRequest.authenticate(
                                        stub(requests, true), "private-user", "private-password"));
        Assert.assertEquals(requests.get(), 1);
        Assert.assertFalse(failure.getMessage().contains("private-"));
        Assert.assertNull(failure.getCause());
        requests.set(0);
        var rejected =
                Assert.expectThrows(
                        IllegalStateException.class,
                        () ->
                                ApiLoginRequest.authenticate(
                                        stub(requests, false), "private-user", "private-password"));
        Assert.assertTrue(rejected.getMessage().contains("HTTP 401"));
        Assert.assertEquals(requests.get(), 1);
    }

    private WebDriver stub(AtomicInteger requests, boolean driverFailure) {
        return (WebDriver)
                Proxy.newProxyInstance(
                        getClass().getClassLoader(),
                        new Class<?>[] {WebDriver.class, JavascriptExecutor.class},
                        (proxy, method, args) -> {
                            if (method.getName().equals("executeAsyncScript")) {
                                requests.incrementAndGet();
                                if (driverFailure)
                                    throw new JavascriptException(
                                            "command arguments: private-user private-password");
                                return Map.of("status", "REJECTED", "httpStatus", 401);
                            }
                            return null;
                        });
    }

    @org.testng.annotations.DataProvider(name = "authenticationOutcomes")
    public Object[][] authenticationOutcomes() {
        return new Object[][] {
            {"REJECTED", 0, true},
            {"REJECTED", 429, true},
            {"REJECTED", 503, true},
            {"REQUEST_TIMEOUT", 0, true},
            {"REJECTED", 401, false},
            {"REJECTED", 403, false},
            {"REJECTED", 400, false},
            {"REQUEST_NOT_OBSERVED", 0, false},
            {"INVALID_RESPONSE", 0, false}
        };
    }

    @Test(dataProvider = "authenticationOutcomes")
    public void persistedAuthenticationClassificationMatchesSafeStartupEvidence(
            String status, int http, boolean environment) {
        var failure =
                Assert.expectThrows(
                        ApiLoginFailure.class,
                        () -> ApiLoginRequest.verify(Map.of("status", status, "httpStatus", http)));
        var expected = environment ? "ENVIRONMENT" : "NEEDS_REVIEW";
        Assert.assertEquals(failure.safeDetails().get("outcome"), expected);
        Assert.assertEquals(
                Plugin_ERP.Util.Allur.OutcomeClassification.classify(
                                "broken", failure.getMessage(), "", "")
                        .kind()
                        .name(),
                expected);
        var test =
                new io.qameta.allure.model.TestResult()
                        .setStatus(io.qameta.allure.model.Status.BROKEN)
                        .setStatusDetails(
                                new io.qameta.allure.model.StatusDetails()
                                        .setMessage(failure.getMessage())
                                        .setTrace(""));
        new Plugin_ERP.Util.Allur.ReportResultMetadata().beforeTestWrite(test);
        Assert.assertTrue(test.getStatusDetails().getMessage().contains("OUTCOME:" + expected));
        Assert.assertEquals(test.getStatus(), io.qameta.allure.model.Status.BROKEN);
    }
}

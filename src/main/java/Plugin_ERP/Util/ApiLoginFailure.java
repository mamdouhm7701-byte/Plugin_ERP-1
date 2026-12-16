/* شرح الملف: يحتفظ بسبب تعطل الدخول ورقم رد الخادم فقط، ليظهر توقف التجهيز بوضوح دون حفظ بيانات الحساب. */
package Plugin_ERP.Util;

import java.util.Map;
import java.util.Set;

public final class ApiLoginFailure extends IllegalStateException {
    private final String status;
    private final int httpStatus;

    ApiLoginFailure(String status, int httpStatus, String reason) {
        super(
                (environment(status, httpStatus) ? "AUTHENTICATION_ENVIRONMENT: " : "")
                        + reason
                        + "؛ لم يبدأ أي اختبار");
        this.status =
                Set.of(
                                        "ACCOUNT_FORMAT_REJECTED",
                                        "FORM_UNAVAILABLE",
                                        "INVALID_RESPONSE",
                                        "REQUEST_TIMEOUT",
                                        "REQUEST_NOT_OBSERVED",
                                        "REJECTED")
                                .contains(status)
                        ? status
                        : "UNKNOWN";
        this.httpStatus = httpStatus >= 100 && httpStatus <= 599 ? httpStatus : 0;
    }

    private static boolean environment(String status, int httpStatus) {
        return "REQUEST_TIMEOUT".equals(status)
                || "REJECTED".equals(status)
                        && (httpStatus == 0
                                || httpStatus == 429
                                || httpStatus >= 500 && httpStatus <= 599);
    }

    public void writeDetails(java.nio.file.Path output) throws java.io.IOException {
        java.nio.file.Files.writeString(
                output.resolve("authentication-failure.json"),
                new org.openqa.selenium.json.Json().toJson(safeDetails()));
    }

    public Map<String, Object> safeDetails() {
        boolean environment = environment(status, httpStatus);
        return Map.of(
                "phase",
                "AUTHENTICATION",
                "status",
                "BLOCKED",
                "outcome",
                environment ? "ENVIRONMENT" : "NEEDS_REVIEW",
                "authenticationResult",
                status,
                "httpStatus",
                httpStatus,
                "reason",
                getMessage(),
                "testsStarted",
                false,
                "branchCreated",
                false);
    }
}

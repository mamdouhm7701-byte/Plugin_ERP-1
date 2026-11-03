/* شرح الملف: يحتفظ بسبب تعطل الدخول ورقم رد الخادم فقط، ليظهر توقف التجهيز بوضوح دون حفظ بيانات الحساب. */
package Plugin_ERP.Util;

import java.util.Map;
import java.util.Set;

public final class ApiLoginFailure extends IllegalStateException {
    private final String status;
    private final int httpStatus;

    ApiLoginFailure(String status, int httpStatus, String reason) {
        super(reason + "؛ لم يبدأ أي اختبار");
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

    public Map<String, Object> safeDetails() {
        boolean environment =
                status.equals("REQUEST_TIMEOUT")
                        || status.equals("REJECTED")
                                && (httpStatus == 0 || httpStatus == 429 || httpStatus >= 500);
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

package SuiteSupport;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import org.json.JSONObject;

final class StudioRunFailure {
    private static final String FILE = "launch-failure.json";
    private static final String DEFAULT =
            "التشغيل توقف قبل تأكيد اكتمال التنضيف";
    private StudioRunFailure() {}

    static JSONObject details(Throwable failure) {
        var result = new JSONObject().put("failureClass", failure.getClass().getSimpleName());
        var seen = Collections.newSetFromMap(new IdentityHashMap<Throwable, Boolean>());
        var delete = Pattern.compile("Fixture delete ([A-Za-z0-9-]+):");
        var status = Pattern.compile("\"status\"\\s*:\\s*(\\d{3})");
        for (Throwable cause = failure; cause != null && seen.add(cause); cause = cause.getCause()) {
            String text = String.valueOf(cause.getMessage());
            var endpoint = delete.matcher(text);
            var code = status.matcher(text);
            if (endpoint.find() && code.find()) {
                result.put("stage", "fixture-cleanup");
                result.put("endpoint", endpoint.group(1));
                result.put("httpStatus", Integer.parseInt(code.group(1)));
                break;
            }
        }
        // Persist only categorized facts, never raw exceptions, credentials or response bodies.
        return result;
    }

    static void save(Path output, Throwable failure) {
        try {
            Files.writeString(output.resolve(FILE), details(failure).toString(2));
        } catch (IOException unavailable) {
            // Failure to write extra diagnostics must not change the failed run's outcome.
        }
    }

    static String message(Path output) {
        try {
            var detail = new JSONObject(Files.readString(output.resolve(FILE)));
            if ("fixture-cleanup".equals(detail.optString("stage"))
                    && "Stores".equals(detail.optString("endpoint"))
                    && detail.optInt("httpStatus") >= 500)
                return "تعذر تأكيد التنضيف: خدمة حذف المخازن رجعت خطأ خادم HTTP "
                        + detail.getInt("httpStatus")
                        + ". سجلات البيانات محفوظة للاسترجاع";
        } catch (IOException | org.json.JSONException unavailable) {
            // Older rounds retain their original unconfirmed-cleanup message.
        }
        return DEFAULT;
    }
}

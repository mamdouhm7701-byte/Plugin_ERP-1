package SuiteSupport;

import org.testng.*;

import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;
import java.util.List;

/** Cooperative stop: never interrupt an in-flight write or suppress teardown. */
final class StudioStopControl implements IInvokedMethodListener, IMethodInterceptor {
    static final String FILE = "stop-requested.json";

    static void request(Path output) throws IOException {
        Files.createDirectories(output);
        try {
            Files.writeString(
                    output.resolve(FILE),
                    new org.json.JSONObject()
                            .put("requestedAt", Instant.now().toString())
                            .toString(),
                    StandardOpenOption.CREATE_NEW);
        } catch (FileAlreadyExistsException alreadyRequested) {
            // Repeated clicks are idempotent; preserve the original request time.
        }
    }

    static boolean requested() {
        String file = System.getProperty("erp.studio.stop.file", "");
        return !file.isBlank() && Files.isRegularFile(Path.of(file));
    }

    @Override
    public List<IMethodInstance> intercept(List<IMethodInstance> methods, ITestContext context) {
        return requested() ? List.of() : methods;
    }

    @Override
    public void beforeInvocation(IInvokedMethod invoked, ITestResult result) {
        if (!requested()) return;
        var method = invoked.getTestMethod();
        if (invoked.isTestMethod()
                || method.isBeforeMethodConfiguration()
                || method.isBeforeClassConfiguration()
                || method.isBeforeTestConfiguration()
                || method.isBeforeSuiteConfiguration()) {
            throw new SkipException("تم طلب إيقاف التشغيل؛ لم تبدأ الحالة حفاظًا على التنضيف");
        }
    }
}

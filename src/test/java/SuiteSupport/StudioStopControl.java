package SuiteSupport;

import org.testng.*;

import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;
import java.util.List;

/** Cooperative run control at invocation and round boundaries. */
final class StudioStopControl implements IInvokedMethodListener, IMethodInterceptor {
    static final String FILE = "stop-requested.json";
    private static final String PAUSE_FILE = "pause-requested";
    private static final String STOP_PATH = "erp.studio.stop.file";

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
        String file = System.getProperty(STOP_PATH, "");
        return !file.isBlank() && Files.isRegularFile(Path.of(file));
    }

    static void setPaused(Path output, boolean paused) throws IOException {
        Path marker = output.resolve(PAUSE_FILE);
        if (paused) {
            Files.createDirectories(output);
            try {
                Files.createFile(marker);
            } catch (FileAlreadyExistsException alreadyPaused) {
                // Pause requests are idempotent.
            }
        } else Files.deleteIfExists(marker);
    }

    static boolean awaitResumeOrStop() {
        String file = System.getProperty(STOP_PATH, "");
        if (file.isBlank()) return true;
        Path output = Path.of(file).toAbsolutePath().getParent();
        long owner = Long.getLong("erp.studio.owner.pid", 0L);
        while (!requested() && Files.isRegularFile(output.resolve(PAUSE_FILE))) {
            if (owner > 0 && ProcessHandle.of(owner).filter(ProcessHandle::isAlive).isEmpty()) {
                try {
                    request(output);
                } catch (IOException failure) {
                    throw new IllegalStateException(
                            "Could not stop paused run after Studio closed", failure);
                }
                return false;
            }
            try {
                Thread.sleep(200);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Studio pause wait interrupted", interrupted);
            }
        }
        return !requested();
    }

    @Override
    public List<IMethodInstance> intercept(List<IMethodInstance> methods, ITestContext context) {
        return requested() ? List.of() : methods;
    }

    @Override
    public void beforeInvocation(IInvokedMethod invoked, ITestResult result) {
        var method = invoked.getTestMethod();
        boolean startsWork =
                invoked.isTestMethod()
                        || method.isBeforeMethodConfiguration()
                        || method.isBeforeClassConfiguration()
                        || method.isBeforeTestConfiguration()
                        || method.isBeforeSuiteConfiguration()
                        || method.isBeforeGroupsConfiguration();
        if (startsWork && !awaitResumeOrStop()) {
            throw new SkipException("تم طلب إيقاف التشغيل؛ لم تبدأ الحالة حفاظًا على التنضيف");
        }
    }
}

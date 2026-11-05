/* شرح الملف: يعرف هل فيه تشغيل محلي ماسك قفل المشروع، حتى تفضل شاشة الإعداد آمنة أثناء الرن الموجود. */
package SuiteSupport;

import java.nio.channels.*;
import java.nio.file.*;

final class DesktopWorkspaceStatus {
    private DesktopWorkspaceStatus() {}

    static boolean active(Path project) {
        Path lock = project.resolve("target/erp-live-run.lock");
        if (!Files.isRegularFile(lock)) return false;
        try (var channel = FileChannel.open(lock, StandardOpenOption.WRITE)) {
            try (var lease = channel.tryLock()) {
                return lease == null;
            }
        } catch (OverlappingFileLockException busy) {
            return true;
        } catch (java.io.IOException unavailable) {
            return true;
        }
    }
}

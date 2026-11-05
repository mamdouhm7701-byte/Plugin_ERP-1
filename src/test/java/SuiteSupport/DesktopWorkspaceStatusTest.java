/* شرح الملف: يثبت أن شاشة التشغيل تتعرف على الرن المحلي الموجود من قفل المشروع، من غير إيقافه أو تغيير بياناته. */
package SuiteSupport;

import java.nio.channels.FileChannel;
import java.nio.file.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public class DesktopWorkspaceStatusTest {
    @Test
    public void detectsAnOwnedLiveLockAndReleasesItsReadOnlyProbe() throws Exception {
        Path project = Files.createTempDirectory("desktop-lock-");
        Files.createDirectories(project.resolve("target"));
        Path file = project.resolve("target/erp-live-run.lock");
        try (var channel =
                FileChannel.open(file, StandardOpenOption.CREATE, StandardOpenOption.WRITE)) {
            Assert.assertFalse(DesktopWorkspaceStatus.active(project));
            try (var lease = channel.lock()) {
                Assert.assertTrue(DesktopWorkspaceStatus.active(project));
            }
            Assert.assertFalse(DesktopWorkspaceStatus.active(project));
        }
    }
}

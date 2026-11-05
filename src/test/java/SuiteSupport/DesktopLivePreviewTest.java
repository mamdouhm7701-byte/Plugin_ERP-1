/* شرح الملف: يراجع قراءة الصور وحالة التشغيل، وربط المعاينة برقم الرن ومحاولة التشغيل الصحيحين، دون اتصال فعلي بـGitHub. */
package SuiteSupport;

import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import org.testng.Assert;
import org.testng.annotations.Test;

public class DesktopLivePreviewTest {
    @Test
    public void existingRunLinksResolveToOneCanonicalGitHubIdentity() {
        var expected =
                new DesktopGitHubClient.Receipt(
                        "owner/repo", 42, "https://github.com/owner/repo/actions/runs/42");
        Assert.assertEquals(DesktopGitHubClient.reference("owner/repo", "42"), expected);
        Assert.assertEquals(
                DesktopGitHubClient.reference("", expected.url() + "?check_suite_focus=true"),
                expected);
        Assert.expectThrows(
                IllegalArgumentException.class,
                () ->
                        DesktopGitHubClient.reference(
                                "owner/repo",
                                "https://github.com.evil.invalid/owner/repo/actions/runs/42"));
        Assert.expectThrows(
                IllegalArgumentException.class, () -> DesktopGitHubClient.reference("", "42"));
    }

    @Test
    public void loadsOnlyNamedBrowserImagesAndPreservesCounters() throws Exception {
        Path folder = Files.createTempDirectory("desktop-live-preview-");
        Files.writeString(
                folder.resolve("state.json"), "{\"passed\":3,\"failed\":1,\"phase\":\"running\"}");
        var image = new BufferedImage(20, 10, BufferedImage.TYPE_INT_RGB);
        ImageIO.write(image, "jpg", folder.resolve("browser-17.jpg").toFile());
        ImageIO.write(image, "jpg", folder.resolve("unrelated.jpg").toFile());
        Files.writeString(
                folder.resolve("browser-17.json"), "{\"capturedAt\":\"2026-11-05T12:00:00Z\"}");
        var snapshot = DesktopLiveSnapshot.read(folder);
        Assert.assertEquals(snapshot.state().getInt("passed"), 3);
        Assert.assertEquals(snapshot.frames().size(), 1);
        Assert.assertEquals(snapshot.frames().getFirst().worker(), "17");
        Assert.assertEquals(snapshot.frames().getFirst().image().getWidth(), 20);
        Assert.assertEquals(snapshot.frames().getFirst().capturedAt(), "2026-11-05T12:00:00Z");
    }

    @Test
    public void rejectsOversizedStateBeforeParsing() throws Exception {
        Path folder = Files.createTempDirectory("desktop-live-state-");
        Files.writeString(folder.resolve("state.json"), " ".repeat(100001));
        Assert.expectThrows(IllegalArgumentException.class, () -> DesktopLiveSnapshot.read(folder));
    }

    @Test
    public void ignoresPreviousAttemptArtifactsAndNeverDownloadsAnotherRun() throws Exception {
        List<List<String>> calls = new ArrayList<>();
        var client =
                new DesktopGitHubClient(
                        (command, env, input) -> {
                            calls.add(command);
                            if (command.contains("user"))
                                return new DesktopCommands.Result(0, "{\"login\":\"tester\"}", "");
                            String path = command.get(2);
                            if (path.endsWith("/artifacts?per_page=100"))
                                return new DesktopCommands.Result(
                                        0,
                                        "{\"artifacts\":[{\"id\":8,\"name\":\"erp-live-preview-42-1\",\"expired\":false,\"size_in_bytes\":100}]}",
                                        "");
                            return new DesktopCommands.Result(
                                    0, "{\"id\":42,\"run_attempt\":2}", "");
                        });
        Assert.assertTrue(
                client.preview(
                                new DesktopGitHubClient.Receipt(
                                        "owner/repo",
                                        42,
                                        "https://github.com/owner/repo/actions/runs/42"))
                        .isEmpty());
        Assert.assertTrue(calls.stream().noneMatch(command -> command.contains("download")));
        var wrong =
                new DesktopGitHubClient(
                        (command, env, input) ->
                                new DesktopCommands.Result(
                                        0,
                                        command.contains("user")
                                                ? "{\"login\":\"tester\"}"
                                                : "{\"id\":99,\"run_attempt\":1}",
                                        ""));
        Assert.expectThrows(
                IllegalStateException.class,
                () -> wrong.preview(new DesktopGitHubClient.Receipt("owner/repo", 42, "")));
    }
}

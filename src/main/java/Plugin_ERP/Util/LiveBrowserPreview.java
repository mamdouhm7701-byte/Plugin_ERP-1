/* شرح الملف: يلتقط صورة متجددة من متصفح تشغيل الاستوديو أو GitHub لعرض ما يحدث، ويتجاوز صفحات الدخول والحقول السرية. */
package Plugin_ERP.Util;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import javax.imageio.ImageIO;
import org.openqa.selenium.*;

public final class LiveBrowserPreview {
    private static final ThreadLocal<Long> NEXT = ThreadLocal.withInitial(() -> 0L);

    private LiveBrowserPreview() {}

    public static Path directory() {
        String configured =
                Boolean.getBoolean("erp.react.studio")
                        ? System.getProperty("erp.studio.preview.dir")
                        : "true".equals(System.getenv("GITHUB_ACTIONS"))
                                ? System.getenv("ERP_LIVE_PREVIEW_DIR")
                                : null;
        if (configured == null || configured.isBlank()) return null;
        Path target = Path.of("target").toAbsolutePath().normalize();
        Path folder = Path.of(configured).toAbsolutePath().normalize();
        if (!folder.startsWith(target))
            throw new IllegalArgumentException("Preview must be inside target");
        return folder;
    }

    public static void capture(WebDriver driver) {
        Path folder = directory();
        if (folder == null || !(driver instanceof TakesScreenshot camera)) return;
        long now = System.nanoTime();
        if (now < NEXT.get()) return;
        NEXT.set(now + java.time.Duration.ofSeconds(4).toNanos());
        try {
            if (!permitsFrame(driver)) return;
            BufferedImage original =
                    ImageIO.read(
                            new ByteArrayInputStream(camera.getScreenshotAs(OutputType.BYTES)));
            if (original == null) return;
            write(folder, Long.toString(Thread.currentThread().threadId()), original);
        } catch (IOException | WebDriverException unavailable) {
            Plugin_ERP.Bots.LogUtils.debug(
                    "Live preview frame unavailable: " + unavailable.getClass().getSimpleName());
        }
    }

    static boolean permitsFrame(WebDriver driver) {
        String url = driver.getCurrentUrl().toLowerCase(java.util.Locale.ROOT);
        if (!url.startsWith("http") || url.contains("login")) return false;
        return driver.findElements(By.cssSelector("input[type='password']")).stream()
                .noneMatch(WebElement::isDisplayed);
    }

    static void write(Path folder, String worker, BufferedImage original) throws IOException {
        if (!worker.matches("[0-9]+")) throw new IllegalArgumentException("Invalid preview worker");
        int width = Math.min(1000, original.getWidth());
        int height = Math.max(1, original.getHeight() * width / original.getWidth());
        BufferedImage frame = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = frame.createGraphics();
        try {
            graphics.drawImage(original, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        Files.createDirectories(folder);
        Path temporary = folder.resolve("browser-" + worker + ".tmp");
        ImageIO.write(frame, "jpg", temporary.toFile());
        Files.move(
                temporary,
                folder.resolve("browser-" + worker + ".jpg"),
                StandardCopyOption.REPLACE_EXISTING);
        Files.writeString(
                folder.resolve("browser-" + worker + ".json"),
                "{\"capturedAt\":\"" + java.time.Instant.now() + "\"}");
    }
}

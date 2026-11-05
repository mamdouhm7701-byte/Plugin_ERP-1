/* شرح الملف: يقرأ صور المتصفحات وحالة التشغيل من ملف المعاينة الخاص بنفس رن GitHub، ليعرضها في شاشة المتابعة. */
package SuiteSupport;

import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import org.json.JSONObject;

record DesktopLiveSnapshot(JSONObject state, List<Frame> frames) {
    record Frame(String worker, BufferedImage image, String capturedAt) {}

    static DesktopLiveSnapshot read(Path folder) throws Exception {
        Path stateFile = folder.resolve("state.json");
        if (Files.isSymbolicLink(stateFile))
            throw new IllegalArgumentException("Invalid preview state file");
        if (Files.size(stateFile) > 100_000)
            throw new IllegalArgumentException("Preview state exceeds limit");
        JSONObject state = new JSONObject(Files.readString(stateFile));
        List<Frame> frames = new ArrayList<>();
        try (var files = Files.list(folder)) {
            for (Path file : files.sorted().toList()) {
                String name = file.getFileName().toString();
                if (!name.matches("browser-[0-9]+\\.jpg") || Files.isSymbolicLink(file)) continue;
                if (frames.size() == 8 || Files.size(file) > 2_000_000) continue;
                try (var input = ImageIO.createImageInputStream(file.toFile())) {
                    var readers = ImageIO.getImageReaders(input);
                    if (!readers.hasNext()) continue;
                    var reader = readers.next();
                    try {
                        reader.setInput(input);
                        if (reader.getWidth(0) > 4096 || reader.getHeight(0) > 4096) continue;
                        String time = "";
                        Path metadata = folder.resolve(name.replace(".jpg", ".json"));
                        if (Files.isRegularFile(metadata)
                                && !Files.isSymbolicLink(metadata)
                                && Files.size(metadata) < 1024)
                            time =
                                    new JSONObject(Files.readString(metadata))
                                            .optString("capturedAt");
                        frames.add(
                                new Frame(
                                        name.replace("browser-", "").replace(".jpg", ""),
                                        reader.read(0),
                                        time));
                    } finally {
                        reader.dispose();
                    }
                }
            }
        }
        return new DesktopLiveSnapshot(state, List.copyOf(frames));
    }
}

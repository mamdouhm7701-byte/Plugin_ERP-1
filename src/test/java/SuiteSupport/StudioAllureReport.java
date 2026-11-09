package SuiteSupport;

import Plugin_ERP.Util.Allur.AllureBinaryManger;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.FileTime;
import java.util.Comparator;
import java.util.Optional;

final class StudioAllureReport {
    private final Path runs;

    StudioAllureReport(Path runs) {
        this.runs = runs.toAbsolutePath().normalize();
    }

    boolean available(String id) {
        try {
            return results(id).isPresent();
        } catch (IOException unavailable) {
            return false;
        }
    }

    String latestCompleted() {
        try (var folders = Files.list(runs)) {
            return folders.filter(
                            folder -> Files.isRegularFile(folder.resolve("round-completion.json")))
                    .filter(folder -> available(folder.getFileName().toString()))
                    .max(Comparator.comparing(StudioAllureReport::completedAt))
                    .map(folder -> folder.getFileName().toString())
                    .orElse("");
        } catch (IOException unavailable) {
            return "";
        }
    }

    private static FileTime completedAt(Path folder) {
        try {
            return Files.getLastModifiedTime(folder.resolve("round-completion.json"));
        } catch (IOException unavailable) {
            return FileTime.fromMillis(0);
        }
    }

    private Optional<Path> results(String id) throws IOException {
        if (!id.matches("[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}")) return Optional.empty();
        Path folder = runs.resolve(id).resolve("allure-results");
        if (!Files.isDirectory(folder, LinkOption.NOFOLLOW_LINKS)
                || !folder.toRealPath().equals(folder)) return Optional.empty();
        try (var entries = Files.newDirectoryStream(folder, "*-result.json")) {
            for (var entry : entries)
                if (Files.isRegularFile(entry, LinkOption.NOFOLLOW_LINKS))
                    return Optional.of(folder);
        }
        return Optional.empty();
    }

    synchronized Path prepare(String id) throws Exception {
        return prepare(id, false);
    }

    synchronized Path prepare(String id, boolean preview) throws Exception {
        Path results =
                results(id)
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "مفيش نتائج Allure متاحة للتشغيل ده"));
        Path run = results.getParent();
        if (preview) {
            // Every opening is an immutable snapshot; never cache it as the final report.
            Path staged = Files.createTempDirectory(run, "allure-preview-");
            Path snapshot = Files.createDirectory(staged.resolve("results"));
            int completed = 0;
            try (var files = Files.newDirectoryStream(results)) {
                for (Path file : files) {
                    if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) continue;
                    Path copy = snapshot.resolve(file.getFileName());
                    if (file.toString().endsWith(".json")) {
                        try {
                            String json = Files.readString(file);
                            Object value = new org.json.JSONTokener(json).nextValue();
                            if (!(value instanceof org.json.JSONObject
                                    || value instanceof org.json.JSONArray)) continue;
                            Files.writeString(copy, json);
                            if (file.toString().endsWith("-result.json")) completed++;
                        } catch (org.json.JSONException | IOException writing) {
                            // A result being written will be included on the next opening.
                        }
                    } else Files.copy(file, copy);
                }
            }
            if (completed == 0)
                throw new IllegalStateException("استنى أول نتيجة تكتمل وافتح التقرير تاني");
            Path report = staged.resolve("report");
            AllureBinaryManger.generateSingleFileReport(snapshot, report);
            Path index = report.resolve("index.html");
            if (!Files.isRegularFile(index) || Files.size(index) == 0)
                throw new IllegalStateException("تعذر تجهيز معاينة Allure");
            return index;
        }
        Path destination = run.resolve("report-open-directly");
        Path index = destination.resolve("index.html");
        if (Files.exists(destination, LinkOption.NOFOLLOW_LINKS)
                && (!Files.isDirectory(destination, LinkOption.NOFOLLOW_LINKS)
                        || !destination.toRealPath().equals(destination)))
            throw new IllegalStateException("مسار تقرير Allure غير صالح");
        if (!Files.isRegularFile(index, LinkOption.NOFOLLOW_LINKS) || Files.size(index) == 0) {
            // Generate in a fresh owned directory. Keep any report that already exists.
            Path staged = Files.createTempDirectory(run, "allure-studio-");
            AllureBinaryManger.generateSingleFileReport(results, staged);
            Path generated = staged.resolve("index.html");
            if (!Files.isRegularFile(generated) || Files.size(generated) == 0)
                throw new IllegalStateException("تعذر تجهيز تقرير Allure");
            Files.createDirectories(destination);
            Files.move(generated, index, StandardCopyOption.REPLACE_EXISTING);
            try {
                Files.delete(staged);
            } catch (IOException unavailable) {
                // The report was published; leave any remaining generator output intact.
            }
        }
        return index;
    }
}

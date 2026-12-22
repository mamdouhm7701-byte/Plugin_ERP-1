/* شرح الملف: تشغيل أداة تجهيز تقرير النتائج وفتحه.
 */
package Plugin_ERP.Util.Allur;

import Plugin_ERP.Bots.LogUtils;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class AllureBinaryManger {

    private static final String ALLURE_VERSION = "2.31.0";

    // ========================= Public APIs =========================

    public static void cleanAllure(boolean cleanResults, boolean cleanReport) {
        if (cleanResults) deleteDirIfExists(AllureConstants.ALLURE_RESULTS_DIR);
        if (cleanReport) deleteDirIfExists(AllureConstants.ALLURE_REPORT_DIR);
    }

    /** Clears the previous raw results while retaining Allure's trend history. */
    public static void prepareResultsForRun() {
        Map<String, byte[]> historyFiles = new HashMap<>();
        Path reportHistory = AllureConstants.REPORT_HISTORY_DIR;
        if (Files.isDirectory(reportHistory)) {
            try (var paths = Files.walk(reportHistory)) {
                for (Path source : paths.filter(Files::isRegularFile).toList()) {
                    historyFiles.put(
                            reportHistory.relativize(source).toString(),
                            Files.readAllBytes(source));
                }
            } catch (Exception e) {
                LogUtils.error("Failed to read previous Allure history: " + e.getMessage());
            }
        }

        cleanAllure(true, false);
        try {
            Files.createDirectories(AllureConstants.ALLURE_RESULTS_DIR);
            try (var categories =
                    AllureBinaryManger.class.getResourceAsStream("/allure-categories.json")) {
                if (categories == null)
                    throw new IOException("Allure category definitions missing");
                Files.copy(
                        categories,
                        AllureConstants.ALLURE_RESULTS_DIR.resolve("categories.json"),
                        StandardCopyOption.REPLACE_EXISTING);
            }
            long nextBuildOrder = 1;
            byte[] trend = historyFiles.get("history-trend.json");
            if (trend != null) {
                String trendJson = new String(trend, StandardCharsets.UTF_8);
                var matcher =
                        java.util.regex.Pattern.compile("\\\"buildOrder\\\"\\s*:\\s*(\\d+)")
                                .matcher(trendJson);
                while (matcher.find())
                    nextBuildOrder = Math.max(nextBuildOrder, Long.parseLong(matcher.group(1)) + 1);
            }

            for (Map.Entry<String, byte[]> entry : historyFiles.entrySet()) {
                byte[] contents = entry.getValue();
                if (entry.getKey().equals("history.json")) {
                    String historyJson = new String(contents, StandardCharsets.UTF_8);
                    historyJson =
                            historyJson.replaceAll(
                                    "\\\"reportUrl\\\":\\\"\\\",", "\"reportUrl\":\"/#history\",");
                    contents = historyJson.getBytes(StandardCharsets.UTF_8);
                }
                Path destination = AllureConstants.RESULTS_HISTORY_DIR.resolve(entry.getKey());
                Files.createDirectories(destination.getParent());
                Files.write(destination, contents);
            }
            System.setProperty("allure.previous.build.order", Long.toString(nextBuildOrder - 1));
            LogUtils.info(
                    "Prepared Allure results with " + historyFiles.size() + " history file(s).");
        } catch (Exception e) {
            LogUtils.error("Failed to prepare Allure history for this run: " + e.getMessage());
        }
    }

    public static void copyHistoryFromReportToResults() {
        try {
            Path srcHistory = AllureConstants.ALLURE_REPORT_DIR.resolve("history");
            Path destHistory = AllureConstants.ALLURE_RESULTS_DIR.resolve("history");

            if (!Files.exists(srcHistory) || !Files.isDirectory(srcHistory)) {
                LogUtils.info("No Allure history to copy (source not found): " + srcHistory);
                return;
            }

            Files.createDirectories(destHistory.getParent());
            try (var paths = Files.walk(srcHistory)) {
                for (Path src : paths.toList()) {
                    Path rel = srcHistory.relativize(src);
                    Path dest = destHistory.resolve(rel);
                    if (Files.isDirectory(src)) Files.createDirectories(dest);
                    else Files.copy(src, dest, StandardCopyOption.REPLACE_EXISTING);
                }
            }

            LogUtils.info("Allure history copied to results: " + destHistory);

        } catch (Exception e) {
            LogUtils.error("Failed to copy Allure history: " + e.getMessage());
        }
    }

    /** Portable HTML for email, without separate script attachments. */
    public static void generateSingleFileReport(Path destination) throws Exception {
        generateSingleFileReport(AllureConstants.ALLURE_RESULTS_DIR, destination);
    }

    public static void generateSingleFileReport(Path results, Path destination) throws Exception {
        runCommand(
                prepareAllureCLI().toString(),
                "generate",
                results.toString(),
                "-o",
                destination.toString(),
                "--single-file",
                "--clean");
    }

    /** Generate static report only */
    public static void generateReportOnly() {
        try {
            Path exe = prepareAllureCLI();
            runCommand(
                    exe.toString(),
                    "generate",
                    AllureConstants.ALLURE_RESULTS_DIR.toString(),
                    "-o",
                    AllureConstants.ALLURE_REPORT_DIR.toString(),
                    "--clean");
            LogUtils.info(
                    "Allure report generated: "
                            + AllureConstants.ALLURE_REPORT_DIR.toAbsolutePath());
        } catch (Exception e) {
            LogUtils.error("Allure generate failed: " + e.getMessage());
            throw new RuntimeException(e);
        }
    }

    /**
     * Generate + Open DETACHED (IntelliJ run will finish normally) - generate report - start:
     * allure open <reportDir> (no wait) - discard stdout/stderr so Java doesn't keep handles open
     *
     * <p>NOTE: On some Windows/JDK combos, redirectInput(DISCARD) throws: "Redirect invalid for
     * reading: WRITE" -> so we DO NOT redirect input.
     */
    public static void generateAndOpenDetached() {
        AllureReportPolicy policy = AllureReportPolicy.current();
        if (!policy.generate()) return;
        try {
            Path exe = prepareAllureCLI();

            // 1) generate
            runCommand(
                    exe.toString(),
                    "generate",
                    AllureConstants.ALLURE_RESULTS_DIR.toString(),
                    "-o",
                    AllureConstants.ALLURE_REPORT_DIR.toString(),
                    "--clean");

            if (!policy.open()) {
                LogUtils.info("Allure report generated; automatic opening disabled.");
                return;
            }

            // 2) open (detached)
            ProcessBuilder pb =
                    new ProcessBuilder(
                            allureCommand(
                                    exe.toString(),
                                    "open",
                                    AllureConstants.ALLURE_REPORT_DIR.toString(),
                                    "--host",
                                    "localhost",
                                    "--port",
                                    "0"));

            pb.redirectErrorStream(true);
            pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
            // IMPORTANT: do NOT redirect input (fixes Windows "Redirect invalid for reading:
            // WRITE")

            pb.start(); // fire & forget

            LogUtils.info(
                    "Allure report opened (detached): "
                            + AllureConstants.ALLURE_REPORT_DIR.toAbsolutePath());

        } catch (Exception e) {
            // IMPORTANT: Don't fail the whole run if Allure fails
            LogUtils.error("Allure generate/open (detached) failed: " + e.getMessage());
        }
    }

    // ========================= CLI Prep =========================

    private static Path prepareAllureCLI() throws Exception {
        Files.createDirectories(AllureConstants.EXTRACTED);
        Files.createDirectories(AllureConstants.DOWNLOAD_DIR);

        // 1) if already exists
        Optional<Path> existing = findPreferredAllureExecutableUnder(AllureConstants.EXTRACTED);
        if (existing.isPresent()) return prepareExecutable(existing.get());

        // 2) download & unzip
        Path zip = downloadZip();
        unzip(zip, AllureConstants.EXTRACTED);

        // 3) search again
        Optional<Path> after = findPreferredAllureExecutableUnder(AllureConstants.EXTRACTED);
        if (after.isPresent()) return prepareExecutable(after.get());

        throw new IllegalStateException(
                "Allure executable not found after extract under: " + AllureConstants.EXTRACTED);
    }

    private static Path prepareExecutable(Path executable) throws IOException {
        // ZIP extraction does not preserve Unix executable permissions.
        if (!System.getProperty("os.name").toLowerCase().contains("win")
                && !Files.isExecutable(executable)
                && !executable.toFile().setExecutable(true, true)) {
            throw new IOException("Cannot enable execution of the extracted Allure launcher");
        }
        return executable;
    }

    /** On Windows, prefer allure.bat for ProcessBuilder. On Linux/Mac, "allure" works. */
    private static Optional<Path> findPreferredAllureExecutableUnder(Path root) throws IOException {
        if (!Files.exists(root)) return Optional.empty();
        boolean isWindows = System.getProperty("os.name").toLowerCase().contains("win");

        if (isWindows) {
            Optional<Path> bat =
                    Files.walk(root)
                            .filter(Files::isRegularFile)
                            .filter(p -> p.getFileName().toString().equalsIgnoreCase("allure.bat"))
                            .findFirst();
            if (bat.isPresent()) return bat;
        }

        return Files.walk(root)
                .filter(Files::isRegularFile)
                .filter(
                        p -> {
                            String name = p.getFileName().toString().toLowerCase();
                            return isWindows
                                    ? name.equals("allure.bat")
                                            || name.equals("allure.cmd")
                                            || name.equals("allure.exe")
                                    : name.equals("allure");
                        })
                .findFirst();
    }

    private static Path downloadZip() throws Exception {
        String url =
                AllureConstants.ALLURE_ZIP_BASE_URL
                        + ALLURE_VERSION
                        + "/allure-"
                        + ALLURE_VERSION
                        + ".zip";

        Path zipPath = AllureConstants.DOWNLOAD_DIR.resolve("allure-" + ALLURE_VERSION + ".zip");

        if (Files.exists(zipPath) && Files.size(zipPath) > (1024 * 1024)) {
            LogUtils.info("Allure zip already exists: " + zipPath);
            return zipPath;
        }

        LogUtils.info("Downloading Allure CLI: " + url);

        HttpClient client =
                HttpClient.newBuilder().followRedirects(HttpClient.Redirect.ALWAYS).build();

        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).GET().build();

        HttpResponse<Path> response =
                client.send(request, HttpResponse.BodyHandlers.ofFile(zipPath));

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new RuntimeException(
                    "Failed to download Allure zip. HTTP: " + response.statusCode());
        }

        LogUtils.info("Allure zip downloaded: " + zipPath);
        return zipPath;
    }

    private static void unzip(Path zip, Path toDir) throws Exception {
        try (ZipInputStream zis =
                new ZipInputStream(new BufferedInputStream(Files.newInputStream(zip)))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                Path out = toDir.resolve(entry.getName());
                if (entry.isDirectory()) {
                    Files.createDirectories(out);
                } else {
                    Files.createDirectories(out.getParent());
                    Files.copy(zis, out, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    private static java.util.List<String> allureCommand(String... cmd) {
        if (!System.getProperty("os.name").toLowerCase().contains("win")
                || !(cmd[0].toLowerCase().endsWith(".bat")
                        || cmd[0].toLowerCase().endsWith(".cmd"))) return java.util.List.of(cmd);
        // The batch launcher expands APP_HOME to a non-ASCII absolute classpath.
        // Launch the same installed CLI main class directly with project-relative paths.
        Path home = Path.of(cmd[0]).toAbsolutePath().getParent().getParent();
        var command = new java.util.ArrayList<String>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "java.exe").toString());
        command.add("-Dfile.encoding=UTF-8");
        command.add("-cp");
        command.add(
                cliPath(home.resolve("lib") + java.io.File.separator + "*")
                        + java.io.File.pathSeparator
                        + cliPath(home.resolve("lib/config").toString()));
        command.add("io.qameta.allure.CommandLine");
        for (int index = 1; index < cmd.length; index++) command.add(cliPath(cmd[index]));
        return command;
    }

    private static String cliPath(String value) {
        Path project = AllureConstants.PROJECT_DIR.toAbsolutePath().normalize();
        // Wildcard classpath components are not valid Windows Path values.
        String prefix = project + java.io.File.separator;
        if (value.startsWith(prefix)) return value.substring(prefix.length());
        return value;
    }

    private static void runCommand(String... cmd) throws Exception {
        ProcessBuilder pb = new ProcessBuilder(allureCommand(cmd));
        pb.redirectErrorStream(true);
        pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
        // IMPORTANT: do NOT redirect input (fixes Windows "Redirect invalid for reading: WRITE")

        Process p = pb.start();

        boolean done = p.waitFor(5, TimeUnit.MINUTES);
        if (!done) {
            p.destroyForcibly();
            throw new RuntimeException("Command timed out: " + String.join(" ", cmd));
        }

        if (p.exitValue() != 0) {
            throw new RuntimeException(
                    "Command failed (" + p.exitValue() + "): " + String.join(" ", cmd));
        }
    }

    private static void deleteDirIfExists(Path dir) {
        Path target = AllureConstants.outputPath(AllureConstants.PROJECT_DIR, dir.toString());
        try {
            Path existing = target;
            while (!Files.exists(existing)) existing = existing.getParent();
            if (!existing.toRealPath().startsWith(AllureConstants.PROJECT_DIR.toRealPath()))
                throw new IllegalArgumentException("Refusing Allure cleanup outside the project");
        } catch (IOException failure) {
            throw new IllegalStateException("Cannot validate Allure cleanup path", failure);
        }
        try {
            if (!Files.exists(target)) return;
            try (var paths = Files.walk(target)) {
                paths.sorted(Comparator.reverseOrder())
                        .forEach(
                                p -> {
                                    try {
                                        Files.deleteIfExists(p);
                                    } catch (Exception ignored) {
                                        Plugin_ERP.Bots.LogUtils.debug(
                                                "AllureBinaryManger fallback: "
                                                        + ignored.getClass().getSimpleName());
                                    }
                                });
            }
        } catch (Exception ignored) {
            Plugin_ERP.Bots.LogUtils.debug(
                    "AllureBinaryManger fallback: " + ignored.getClass().getSimpleName());
        }
    }
}

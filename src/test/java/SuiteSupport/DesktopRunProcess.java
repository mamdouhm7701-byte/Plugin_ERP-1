/* شرح الملف: يبدأ التشغيل المختار في عملية مستقلة ويعرض سجلها، ويحافظ على بيانات الاسترجاع عند حدوث مشكلة. */
package SuiteSupport;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;
import org.json.JSONObject;

final class DesktopRunProcess {
    private DesktopRunProcess() {}

    static JSONObject request(BusinessRunDialog.Selection choice) {
        if (RunCodeFingerprint.isCostV2Level(choice.level())
                && !Boolean.getBoolean("costv2.localOnly"))
            throw new IllegalArgumentException("Open Cost V2 from its isolated workspace launcher");
        var request = new JSONObject(choice.target().description());
        request.put("sharingSettingsVersion", Plugin_ERP.Util.FixtureSharingSettings.VERSION);
        request.put("codeFingerprint", RunCodeFingerprint.capture(Path.of("").toAbsolutePath()));
        request.put("activity", choice.business().activity().name());
        request.put("discount", choice.business().discount().name());
        request.put("tax", choice.business().tax().name());
        request.put("stocktaking", choice.business().stocktaking().name());
        request.put("additionalTax", choice.business().additionalTax());
        request.put("directSales", choice.business().directSales());
        request.put("directPurchases", choice.business().directPurchases());
        request.put("costPolicy", choice.business().costPolicy());
        request.put("level", choice.level());
        var openingScope = CostV2OpeningSelection.requested(choice.level());
        var testNames = CostV2OpeningSelection.requested(choice.level(), "costv2.suite.contexts");
        if (testNames != null && openingScope != null)
            throw new IllegalArgumentException("Choose one Cost V2 context filter");
        if (testNames != null) {
            request.put("costV2TestNames", testNames);
            String configurations = System.getProperty("costv2.configuration", "");
            if (!configurations.isBlank())
                request.put("costV2PurchaseConfigurations", configurations);
            String purchaseScope = System.getProperty("costv2.purchase.scope", "");
            if (!purchaseScope.isBlank()) request.put("costV2PurchaseScope", purchaseScope);
        }
        if (openingScope != null) {
            request.put("costV2OpeningPaths", openingScope);
            String recipes = System.getProperty("costv2.opening.selection", "");
            if (!recipes.isBlank()) request.put("costV2OpeningRecipes", recipes);
        }
        request.put("execution", choice.execution());
        request.put("workers", choice.workers());
        request.put("resourceProtection", choice.resourceProtection());
        return request;
    }

    static List<String> command(Path folder, String classpath) {
        folder = folder.toAbsolutePath().normalize();
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        var arguments =
                new ArrayList<>(
                        List.of(
                                java,
                                "-Dfile.encoding=UTF-8",
                                "-Dstdout.encoding=UTF-8",
                                "-Dstderr.encoding=UTF-8",
                                "-Ddesktop.run.progress=true",
                                "-Derp.levels.include.hr=true",
                                "-Dallure.results.directory=" + folder.resolve("allure-results"),
                                "-Dallure.report.directory=" + folder.resolve("allure-report"),
                                "-Dallure.report.generate=false",
                                "-Dallure.report.open=false",
                                "-cp",
                                classpath,
                                BusinessStabilityChild.class.getName(),
                                folder.resolve("request.json").toString(),
                                folder.toString()));
        String reference = System.getProperty(RunCodeFingerprint.REFERENCE_PROPERTY, "");
        if (!reference.isBlank())
            arguments.add(
                    1,
                    "-D"
                            + RunCodeFingerprint.REFERENCE_PROPERTY
                            + "="
                            + Path.of(reference).toAbsolutePath());
        return arguments;
    }

    static List<String> launchCommand(List<String> arguments, Path project) {
        Path root = project.toAbsolutePath().normalize();
        var portable = new ArrayList<String>();
        boolean classpath = false;
        for (String argument : arguments) {
            if (classpath) {
                var entries = new ArrayList<String>();
                for (String entry :
                        argument.split(
                                java.util.regex.Pattern.quote(java.io.File.pathSeparator), -1))
                    entries.add(relativeLaunchPath(entry, root));
                portable.add(String.join(java.io.File.pathSeparator, entries));
                classpath = false;
            } else if (argument.startsWith("-D") && argument.contains("=")) {
                int separator = argument.indexOf('=');
                portable.add(
                        argument.substring(0, separator + 1)
                                + relativeLaunchPath(argument.substring(separator + 1), root));
            } else {
                portable.add(relativeLaunchPath(argument, root));
                classpath = argument.equals("-cp") || argument.equals("-classpath");
            }
        }
        return portable;
    }

    private static String relativeLaunchPath(String value, Path root) {
        if (value.isEmpty()) return value;
        try {
            Path path = Path.of(value);
            if (path.isAbsolute() && path.normalize().startsWith(root)) {
                String relative = root.relativize(path.normalize()).toString();
                return relative.isEmpty() ? "." : relative;
            }
        } catch (InvalidPathException ignored) {
            // Non-path JVM switches and class names must pass through unchanged.
        }
        return value;
    }

    static int run(BusinessRunDialog.Selection choice, Path folder, Consumer<String> progress)
            throws Exception {
        return run(choice, folder, progress, false);
    }

    static List<String> studioCommand(Path folder, String classpath, StudioRunOptions options) {
        folder = folder.toAbsolutePath().normalize();
        var arguments = new ArrayList<>(command(folder, classpath));
        arguments.addAll(
                1,
                List.of(
                        "-Derp.react.studio=true",
                        "-Dallure.run.id=" + folder.getFileName(),
                        "-Derp.studio.preview.dir=" + StudioSmokeRun.previewDirectory(folder),
                        "-Derp.studio.stop.file=" + folder.resolve(StudioStopControl.FILE),
                        "-Derp.studio.owner.pid=" + ProcessHandle.current().pid(),
                        "-Dvideo.enabled=" + options.recordVideo(),
                        "-Dfixture.pagination.scope=" + options.paginationScope(),
                        "-Dfixture.master.browse.scope=" + options.masterBrowseScope(),
                        "-Dfixture.purchase.filters.scope=" + options.purchaseFilterScope(),
                        "-Dsuite.activityMasters.parallel=" + options.parallelActivityMasters(),
                        "-Dfixture.sales.browse.scope="
                                + (options.shareSalesBrowseData() ? "measured" : "case"),
                        "-Dfixture.cleanup.enabled=" + options.cleanUpTestData(),
                        "-Dvideo.folder=" + folder.resolve("video").toAbsolutePath(),
                        "-Derp.rerun.store=" + folder.resolve("rerun-context").toAbsolutePath(),
                        "-Dreport.mail.enabled=" + false));
        return arguments;
    }

    static int run(
            BusinessRunDialog.Selection choice,
            Path folder,
            Consumer<String> progress,
            boolean studio)
            throws Exception {
        return run(choice, folder, progress, studio, StudioRunOptions.DEFAULT);
    }

    static int run(
            BusinessRunDialog.Selection choice,
            Path folder,
            Consumer<String> progress,
            boolean studio,
            StudioRunOptions options)
            throws Exception {
        var credentials = choice.target().settings();
        try {
            Files.createDirectories(folder);
            var saved = request(choice);
            if (studio) {
                options.json().toMap().forEach(saved::put);
                if (!options.rerunSource().isEmpty()) {
                    Path original = folder.getParent().resolve(options.rerunSource());
                    saved.put(
                            "expectedSharingSettings",
                            Objects.requireNonNull(
                                    StudioFailedReplay.sharingSettings(original),
                                    "Saved effective sharing settings are required for replay"));
                    var contexts =
                            StudioFailedReplay.contexts(
                                    Path.of("").toAbsolutePath(),
                                    folder.getParent().resolve(options.rerunSource()));
                    saved.put("rerunContexts", filterRerun(contexts, options.rerunMethods()));
                }
            }
            Files.writeString(folder.resolve("request.json"), saved.toString(2));
            if (studio && options.sendMail()) StudioReportMail.status(folder, "waiting");
            var arguments =
                    studio
                            ? studioCommand(folder, System.getProperty("java.class.path"), options)
                            : command(folder, System.getProperty("java.class.path"));
            Path project = Path.of("").toAbsolutePath().normalize();
            var launched = launchCommand(arguments, project);
            var builder =
                    new ProcessBuilder(launched)
                            .directory(project.toFile())
                            .redirectErrorStream(true);
            builder.environment().put("REPORT_MAIL_ENABLED", "false");
            var process = builder.start();
            try (var input = process.getOutputStream()) {
                input.write(
                        new JSONObject(credentials).toString().getBytes(StandardCharsets.UTF_8));
            }
            try (var reader = process.inputReader(StandardCharsets.UTF_8);
                    var log = Files.newBufferedWriter(folder.resolve("run.log"))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    // Never persist credentials echoed by a downstream dependency.
                    for (var item : credentials.entrySet())
                        if (item.getKey().endsWith(".Password")
                                || item.getKey().endsWith(".Username"))
                            if (!item.getValue().isBlank())
                                line = line.replace(item.getValue(), "[hidden]");
                    log.write(line);
                    log.newLine();
                    log.flush();
                    progress.accept(line);
                }
            }
            int exit = process.waitFor();
            return BusinessStabilityLauncher.roundExit(folder, exit);
        } finally {
            credentials.clear();
            choice.target().clearSecrets();
        }
    }

    static java.util.List<org.json.JSONObject> filterRerun(
            java.util.List<org.json.JSONObject> contexts, String selected) {
        if (selected == null || selected.isBlank()) return contexts;
        var wanted = new org.json.JSONArray(selected);
        var allowed = new java.util.HashSet<String>();
        for (int i = 0; i < wanted.length(); i++) allowed.add(wanted.getString(i));
        var filtered = new java.util.ArrayList<org.json.JSONObject>();
        for (var context : contexts) {
            var methods = new org.json.JSONArray();
            var original = context.getJSONArray("failedMethods");
            for (int i = 0; i < original.length(); i++)
                if (allowed.contains(original.getString(i))) methods.put(original.getString(i));
            if (!methods.isEmpty())
                filtered.add(
                        new org.json.JSONObject(context.toString()).put("failedMethods", methods));
        }
        if (filtered.isEmpty())
            throw new IllegalArgumentException("الحالات المحددة ليست ضمن فشل التشغيل الأصلي");
        return filtered;
    }
}

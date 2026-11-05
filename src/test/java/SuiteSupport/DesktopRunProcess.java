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
        var request = new JSONObject(choice.target().description());
        request.put("activity", choice.business().activity().name());
        request.put("discount", choice.business().discount().name());
        request.put("tax", choice.business().tax().name());
        request.put("stocktaking", choice.business().stocktaking().name());
        request.put("additionalTax", choice.business().additionalTax());
        request.put("level", choice.level());
        request.put("execution", choice.execution());
        request.put("workers", choice.workers());
        request.put("resourceProtection", choice.resourceProtection());
        return request;
    }

    static List<String> command(Path folder, String classpath) {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        return List.of(
                java,
                "-Dfile.encoding=UTF-8",
                "-Ddesktop.run.progress=true",
                "-Dallure.results.directory=" + folder.resolve("allure-results"),
                "-Dallure.report.directory=" + folder.resolve("allure-report"),
                "-Dallure.report.generate=false",
                "-Dallure.report.open=false",
                "-cp",
                classpath,
                BusinessStabilityChild.class.getName(),
                folder.resolve("request.json").toString(),
                folder.toString());
    }

    static int run(BusinessRunDialog.Selection choice, Path folder, Consumer<String> progress)
            throws Exception {
        var credentials = choice.target().settings();
        try {
            Files.createDirectories(folder);
            Files.writeString(folder.resolve("request.json"), request(choice).toString(2));
            var builder =
                    new ProcessBuilder(command(folder, System.getProperty("java.class.path")))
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
            return BusinessStabilityLauncher.roundExit(folder, process.waitFor());
        } finally {
            credentials.clear();
            choice.target().clearSecrets();
        }
    }
}

/* شرح الملف: يتأكد من انتقال اختيارات التشغيل كما هي ومن عدم وضع كلمة السر في ملف الطلب أو أمر التشغيل، بدون الاتصال بالبرنامج. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import java.nio.file.Path;
import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.Test;

public class DesktopRunProcessTest {
    @Test
    public void preservesBusinessChoicesWithoutPersistingSecrets() {
        var target =
                new BusinessRunTarget(
                        "Cloud",
                        "Example",
                        "https://example.invalid",
                        "private-user",
                        "private-password".toCharArray());
        try {
            var choice =
                    new BusinessRunDialog.Selection(
                            new BusinessRunRequest(
                                    ActivityType.RESTAURANT,
                                    DiscountLevel.ITEMS,
                                    TaxPolicy.PRICE_INCLUDED,
                                    StocktakingMethod.CONTINUOUS,
                                    true),
                            "XML:suites/levels/smoke-testng.xml",
                            "LocalHeadless",
                            target,
                            6,
                            false);
            var request = DesktopRunProcess.request(choice);
            Assert.assertEquals(request.getString("activity"), "RESTAURANT");
            Assert.assertEquals(request.getString("discount"), "ITEMS");
            Assert.assertEquals(request.getString("tax"), "PRICE_INCLUDED");
            Assert.assertEquals(request.getString("stocktaking"), "CONTINUOUS");
            Assert.assertTrue(request.getBoolean("additionalTax"));
            Assert.assertEquals(request.getInt("workers"), 6);
            Assert.assertFalse(request.getBoolean("resourceProtection"));
            Assert.assertEquals(request.getString("level"), choice.level());
            Assert.assertEquals(request.getString("execution"), choice.execution());
            Assert.assertFalse(request.toString().contains("private-"));
            var command =
                    DesktopRunProcess.command(
                            Path.of("target", "desktop-test"), "classes with spaces");
            Assert.assertTrue(command.contains("classes with spaces"));
            Assert.assertTrue(command.contains(BusinessStabilityChild.class.getName()));
            Assert.assertFalse(command.toString().contains("private-"));
        } finally {
            target.clearSecrets();
        }
    }

    @Test
    public void searchesArabicLabelsAndEnglishPaths() {
        var entry =
                new XmlSuiteCatalog.Entry(
                        "suites/levels/smoke-testng.xml", "أهم حالات البيع", "اسموك", "المبيعات");
        Assert.assertTrue(ErpDesktopLauncher.matches(entry, "المبيعات"));
        Assert.assertTrue(ErpDesktopLauncher.matches(entry, " SMOKE "));
        Assert.assertTrue(ErpDesktopLauncher.matches(entry, "حالات البيع"));
        Assert.assertFalse(ErpDesktopLauncher.matches(entry, "المشتريات"));
    }

    @Test
    public void childReadsRequestAndOutputPropertiesFromNonAsciiProjectPath() throws Exception {
        Path project = Path.of("").toAbsolutePath();
        Path folder = project.resolve("target/studio path contract-" + java.util.UUID.randomUUID());
        java.nio.file.Files.createDirectories(folder);
        java.nio.file.Files.writeString(folder.resolve("request.json"), "local-path-contract");
        var command =
                DesktopRunProcess.studioCommand(
                        folder, System.getProperty("java.class.path"), StudioRunOptions.DEFAULT);
        command.set(
                command.indexOf(BusinessStabilityChild.class.getName()), PathProbe.class.getName());
        var portable = DesktopRunProcess.launchCommand(command, project);
        Assert.assertFalse(portable.stream().anyMatch(arg -> arg.contains(project.toString())));
        Process process =
                new ProcessBuilder(portable)
                        .directory(project.toFile())
                        .redirectErrorStream(true)
                        .start();
        try {
            Assert.assertTrue(
                    process.waitFor(30, java.util.concurrent.TimeUnit.SECONDS),
                    "Local path probe timed out");
            String output =
                    new String(
                            process.getInputStream().readAllBytes(),
                            java.nio.charset.StandardCharsets.UTF_8);
            Assert.assertEquals(process.exitValue(), 0, output);
            Assert.assertTrue(output.contains("local-path-contract-ok"), output);
        } finally {
            if (process.isAlive()) process.destroyForcibly();
        }
    }

    @Test
    public void selectedReplayKeepsOnlyRequestedFailedMethods() {
        var contexts =
                java.util.List.of(
                        new JSONObject()
                                .put(
                                        "failedMethods",
                                        new org.json.JSONArray()
                                                .put("Invoice.Sales#first")
                                                .put("Invoice.Sales#second")));
        var filtered =
                DesktopRunProcess.filterRerun(
                        contexts, new org.json.JSONArray().put("Invoice.Sales#first").toString());
        Assert.assertEquals(filtered.size(), 1);
        Assert.assertEquals(filtered.get(0).getJSONArray("failedMethods").length(), 1);
        Assert.assertEquals(
                filtered.get(0).getJSONArray("failedMethods").getString(0), "Invoice.Sales#first");
        Assert.expectThrows(
                IllegalArgumentException.class,
                () ->
                        DesktopRunProcess.filterRerun(
                                contexts,
                                new org.json.JSONArray().put("Invoice.Sales#missing").toString()));
    }

    public static final class PathProbe {
        public static void main(String[] args) throws Exception {
            Path request = Path.of(args[0]).toAbsolutePath().normalize();
            Path output = Path.of(args[1]).toAbsolutePath().normalize();
            if (!java.nio.file.Files.readString(request).equals("local-path-contract")
                    || !request.getParent().equals(output)
                    || !Path.of(System.getProperty("erp.studio.preview.dir"))
                            .toAbsolutePath()
                            .normalize()
                            .equals(output.resolve("live-preview"))
                    || !Path.of(System.getProperty("erp.rerun.store"))
                            .toAbsolutePath()
                            .normalize()
                            .equals(output.resolve("rerun-context")))
                throw new IllegalStateException("Child launch paths did not survive transport");
            System.out.println("local-path-contract-ok");
        }
    }
}

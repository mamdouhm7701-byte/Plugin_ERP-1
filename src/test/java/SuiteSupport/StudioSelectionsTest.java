/* شرح الملف: يثبت اختيار الحزم الصحيحة وتطابق إعداداتها ومنع مسارات خارج دليل التشغيل. */
package SuiteSupport;

import java.nio.file.Path;
import org.json.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class StudioSelectionsTest {
    static JSONObject input() {
        return new JSONObject()
                .put("environment", "Cloud")
                .put("tenant", "Demo")
                .put("activity", "RESTAURANT")
                .put("tax", "NET_BASED")
                .put("discount", "ITEMS")
                .put("stocktaking", "PERIODIC")
                .put("additionalTax", true)
                .put("workers", 3)
                .put("headless", true)
                .put("resourceProtection", false);
    }

    @Test
    public void exposesEveryExistingErpSuiteWithoutHrOrInternalFiles() {
        var catalog = StudioSelections.catalog(Path.of(""));
        for (var entry : XmlSuiteCatalog.load(Path.of(""))) {
            Assert.assertEquals(
                    StudioSelections.suite(input().put("suite", entry.path())), entry.path());
            Assert.assertFalse(entry.path().startsWith("hr-"));
        }
        Assert.assertEquals(catalog.length(), XmlSuiteCatalog.load(Path.of("")).size() + 1);
        Assert.assertEquals(
                StudioSelections.suite(input().put("suite", StudioSelections.MATRIX)),
                StudioSelections.MATRIX);
    }

    @Test
    public void rejectsForgedPathsAndPreservesBusinessSettingsForGitHub() {
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> StudioSelections.suite(input().put("suite", "../ci-testng.xml")));
        var draft = StudioSelections.draft(input());
        Assert.assertTrue(draft.business().additionalTax());
        Assert.assertFalse(draft.resourceProtection());
        Assert.assertEquals(draft.workers(), 3);
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> StudioSelections.draft(input().put("workers", 7)));
    }

    @Test
    public void matrixCompletionRequiresNonemptyConfirmedRounds() throws Exception {
        var output = java.nio.file.Files.createTempDirectory("studio-matrix-completion-");
        var summary =
                new JSONObject()
                        .put("plannedRounds", 2)
                        .put("complete", false)
                        .put("blocked", true);
        java.nio.file.Files.writeString(output.resolve("matrix-summary.json"), summary.toString());
        Assert.assertFalse(BusinessStabilityChild.matrixCompleted(output));
        summary.put("complete", true).put("blocked", false);
        java.nio.file.Files.writeString(output.resolve("matrix-summary.json"), summary.toString());
        Assert.assertTrue(BusinessStabilityChild.matrixCompleted(output));
        summary.put("plannedRounds", 0);
        java.nio.file.Files.writeString(output.resolve("matrix-summary.json"), summary.toString());
        Assert.assertFalse(BusinessStabilityChild.matrixCompleted(output));
    }
}

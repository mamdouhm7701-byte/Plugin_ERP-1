/* شرح الملف: يمنع اعتبار بيئة أو منفذ آخر هو HR، ويحافظ على استقلال ملف تشغيل شئون الموظفين عن حزم ERP. */
package Plugin_ERP.Util;

import Plugin_ERP.System_Modules.HumanResources.HrWorkspace;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class HrWorkspaceContractTest {
    @Test
    public void matchesOnlySameOrigin() {
        Assert.assertTrue(
                HrWorkspace.sameOrigin(
                        "http://example.invalid:1011/#/employees", "http://example.invalid:1011"));
        Assert.assertFalse(
                HrWorkspace.sameOrigin(
                        "http://example.invalid:1113/#/", "http://example.invalid:1011"));
        Assert.assertFalse(
                HrWorkspace.sameOrigin("http://other.invalid:1011", "http://example.invalid:1011"));
    }

    @Test
    public void mainErpSuitesDoNotIncludeHr() throws Exception {
        for (String level : java.util.List.of("smoke", "sanity", "regression", "e2e")) {
            String xml =
                    java.nio.file.Files.readString(
                            java.nio.file.Path.of("src/test/resources", level + "-testng.xml"));
            Assert.assertFalse(
                    xml.contains("HumanResourcesTest") || xml.contains("hr-master-review"),
                    level + " must retain its existing ERP scope");
        }
    }

    @Test
    public void hrLaunchUsesItsOwnSuiteWithoutBusinessPreparation() throws Exception {
        String launch =
                java.nio.file.Files.readString(
                        java.nio.file.Path.of(".run", "HR - Review.run.xml"));
        Assert.assertTrue(launch.contains("additional/internal/reviews/hr/hr-review-testng.xml"));
        Assert.assertFalse(launch.contains("business-interactive"));
        String hr =
                java.nio.file.Files.readString(
                        java.nio.file.Path.of(
                                "src/test/resources/additional/internal/reviews/hr/hr-review-testng.xml"));
        Assert.assertFalse(
                hr.contains("BusinessRunListener") || hr.contains("XmlReviewSuiteListener"));
    }
}

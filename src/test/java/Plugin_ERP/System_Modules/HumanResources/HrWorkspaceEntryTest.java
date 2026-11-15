package Plugin_ERP.System_Modules.HumanResources;

import org.testng.Assert;
import org.testng.annotations.Test;

public final class HrWorkspaceEntryTest {
    @Test
    public void hrHandoffPinsLinkOriginWithoutRetainingSsoParameters() {
        String erp = "https://tenant.example.invalid/erp/#/dashboard";
        String expected =
                HrWorkspace.linkOrigin(
                        erp, "//hr.tenant.example.invalid:8443/hr?tempToken=synthetic");
        Assert.assertEquals(expected, "https://hr.tenant.example.invalid:8443");
        HrWorkspace.requireOrigin("https://hr.tenant.example.invalid:8443/#/employees", expected);
        Assert.expectThrows(
                IllegalStateException.class,
                () ->
                        HrWorkspace.requireOrigin(
                                "https://hr.tenant.example.invalid/#/employees", expected));
        Assert.expectThrows(
                IllegalStateException.class, () -> HrWorkspace.requireOrigin(expected, erp));
        Assert.assertTrue(HrWorkspace.sameOrigin("https://TENANT.example.invalid:443/erp", erp));
        Assert.expectThrows(IllegalStateException.class, () -> HrWorkspace.linkOrigin(erp, "#"));
        Assert.expectThrows(
                IllegalStateException.class,
                () -> HrWorkspace.linkOrigin(erp, "javascript:void(0)"));
    }
}

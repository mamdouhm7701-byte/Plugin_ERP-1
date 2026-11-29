package Plugin_ERP.System_Modules.HumanResources;

import org.testng.Assert;
import org.testng.annotations.Test;

public final class HrWorkspaceEntryTest {
    @Test
    public void normalizesHomeAndEmployeePathsWithoutLosingTheRootSlash() {
        for (String root : java.util.List.of("", "/", "///"))
            Assert.assertEquals(HrWorkspaceNavigation.normalizedRoute(root), "/");
        for (String employees : java.util.List.of("employees", "/employees", "employees/"))
            Assert.assertEquals(HrWorkspaceNavigation.normalizedRoute(employees), "/employees");
        Assert.assertEquals(
                HrWorkspaceNavigation.normalizedRoute("/employees/edit/owned/"),
                "/employees/edit/owned");
    }

    @Test
    public void permitsStandardHttpsUpgradeButRequiresExplicitTrustForAnotherOrigin() {
        String link = "http://hr.example.invalid";
        String redirect = "https://workspace.example.invalid";
        Assert.assertTrue(
                HrWorkspace.trustedEntryOrigin(
                        "https://hr.example.invalid/#/employees", link, null));
        Assert.assertFalse(
                HrWorkspace.trustedEntryOrigin(link, "https://hr.example.invalid", null));
        Assert.assertFalse(
                HrWorkspace.trustedEntryOrigin("https://hr.example.invalid:8443", link, null));
        Assert.assertFalse(HrWorkspace.trustedEntryOrigin(redirect, link, null));
        Assert.assertTrue(
                HrWorkspace.trustedEntryOrigin(redirect + "/#/employees", link, redirect));
    }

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

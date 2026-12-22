package TestSupport;

import Plugin_ERP.BranchProfiles.*;
import java.time.Duration;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;

public final class ConcreteReviewScope {
    private ConcreteReviewScope() {}

    public static void require(WebDriver driver) {
        var profile = BranchProfiles.selected().orElseThrow();
        Assert.assertTrue(
                profile.name().matches("business-[a-f0-9]{16}"), "Owned Business branch required");
        Assert.assertEquals(
                profile.expected().activityType(), BranchPolicies.ActivityType.CONCRETE);
        Assert.assertEquals(profile.expected().taxPolicy(), BranchPolicies.TaxPolicy.NET_BASED);
        profile.verify(BranchProfileReader.capture(driver, Duration.ofSeconds(30)));
    }
}

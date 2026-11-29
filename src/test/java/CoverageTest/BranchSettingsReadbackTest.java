package CoverageTest;

import Plugin_ERP.BranchProfiles.BranchProfile;
import Plugin_ERP.BranchProfiles.BranchProfileScope;
import Plugin_ERP.BranchProfiles.BranchSettingsPage;
import Plugin_ERP.Tests.LoginTest.BaseTest;

import io.qameta.allure.Story;

import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

public final class BranchSettingsReadbackTest extends BaseTest {
    private BranchProfile ownedProfile() {
        var profile = BranchProfileScope.currentOrSelected().orElseThrow();
        Assert.assertTrue(
                profile.name().matches("business-[a-f0-9]{16}"),
                "Branch form checks require a fresh Business run branch");
        return profile;
    }

    private String owner(BranchProfile profile) {
        return "QA-BUS-" + profile.name().substring("business-".length());
    }

    @DataProvider
    public Object[][] nameFields() {
        return new Object[][] {{"arabicName"}, {"englishName"}};
    }

    @DataProvider
    public Object[][] policyFields() {
        return new Object[][] {
            {"activityType"}, {"discountLevel"}, {"taxPolicy"}, {"stocktakingMethod"}
        };
    }

    @Test(dataProvider = "nameFields")
    @Story("نموذج الفرع يعرض اسمه المحفوظ في حقل اللغة الصحيح")
    public void nameFieldMatchesOwnedBranchIdentity(String field) {
        var profile = ownedProfile();
        var page = new BranchSettingsPage(driver, profile.expected());
        page.openForm();
        page.awaitName(field, owner(profile));
        Assert.assertEquals(page.formValues().get(field), owner(profile));
    }

    @Test(dataProvider = "policyFields")
    @Story("نموذج الفرع يعرض النشاط والخصم والضريبة والجرد المحددة للتشغيل")
    public void visiblePolicyMatchesRequestedBranchConfiguration(String field) {
        var profile = ownedProfile();
        var page = new BranchSettingsPage(driver, profile.expected());
        page.openForm();
        page.awaitDisplayedPolicy(field, profile.expected().fields().get(field));
    }

    @Test
    @Story("تحديث نموذج الفرع يلغي تعديل الاسم غير المحفوظ دون تغيير إعداداته")
    public void reloadDiscardsUnsavedBranchNameAndKeepsPolicies() {
        var profile = ownedProfile();
        var page = new BranchSettingsPage(driver, profile.expected());
        page.openForm();
        page.awaitName("englishName", owner(profile));
        String unsaved = "QA-UNSAVED-" + java.util.UUID.randomUUID();
        page.editEnglishNameWithoutSaving(unsaved);
        page.awaitName("englishName", unsaved);
        page.discardUnsavedChanges();
        page.awaitName("arabicName", owner(profile));
        page.awaitName("englishName", owner(profile));
        profile.verify(page.current());
    }
}

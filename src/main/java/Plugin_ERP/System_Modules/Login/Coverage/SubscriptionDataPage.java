package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.BranchProfiles.BranchProfileGuard;
import Plugin_ERP.Util.VueComponentAccess;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

/** Read-only identity and native legacy quota-card interactions. */
public final class SubscriptionDataPage {
    private final WebDriver driver;
    private final ScreenPage screen;
    private final BranchProfileGuard guard = BranchProfileGuard.capture();
    private static final String COMPONENT =
            """
            const root=erpVue.root(),route=root?.$router?.currentRoute;
            if(route?.path!=='/subscription-data')throw Error('Unexpected subscription route');
            const pending=[route.matched.at(-1)?.instances?.default];let vm;
            while(pending.length){const c=pending.shift();if(!c)continue;
              if(c.lookups&&Object.hasOwn(c,'companyName')){vm=c;break;}
              pending.push(...erpVue.children(c));}
            if(!vm?.lookups?.planArabicName)return null;
            """;

    public SubscriptionDataPage(WebDriver driver) {
        this.driver = driver;
        screen = new ScreenPage(driver);
    }

    private String label(String key) {
        return String.valueOf(
                VueComponentAccess.execute(driver, "return erpVue.root().$t(arguments[0]);", key));
    }

    public void open() {
        guard.verify(driver);
        screen.open("subscription-data", label("subscriptionData"));
        new WebDriverWait(driver, Duration.ofSeconds(30)).until(d -> source() != null);
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> source() {
        guard.verify(driver);
        return (Map<String, Object>)
                VueComponentAccess.execute(
                        driver,
                        COMPONENT
                                + """
                                return {companyName:vm.companyName,planName:vm.isRight?vm.lookups.planArabicName:vm.lookups.planEnglishName,
                                  commercialRegisterNumber:vm.commercialRegisterNumber,taxNumber:vm.taxNumber,
                                  startSubscraptionDate:vm.subscriptionStartDate,endSubscraptionDate:vm.subscriptionEndDate,
                                  quotas:Object.fromEntries(['Branches','Stores','Users'].map(k=>[k,{plan:vm.lookups['plan'+k],used:vm.lookups['used'+k]}]))};
                                """);
    }

    public String identity(String key) {
        if (!Set.of(
                        "companyName",
                        "planName",
                        "commercialRegisterNumber",
                        "taxNumber",
                        "startSubscraptionDate",
                        "endSubscraptionDate")
                .contains(key)) throw new IllegalArgumentException("Unknown subscription identity");
        return screen.visibleElement(
                        By.xpath(
                                "//p[contains(@class,'h2') and normalize-space(.)="
                                        + ScreenPage.literal(label(key) + " :")
                                        + "]/ancestor::div[contains(@class,'row')][1]//span[contains(@class,'h4')]"))
                .getText();
    }

    private WebElement card(String kind) {
        String key =
                switch (kind) {
                    case "Branches" -> "branchesData";
                    case "Stores" -> "storesData";
                    case "Users" -> "usersData";
                    default -> throw new IllegalArgumentException("Unknown subscription quota");
                };
        return screen.visibleElement(
                By.xpath(
                        "//*[contains(@class,'card-statistics')][.//*[contains(@class,'card-title')"
                                + " and normalize-space(.)="
                                + ScreenPage.literal(label(key))
                                + "]]"));
    }

    public void flip(String kind) {
        guard.verify(driver);
        card(kind).findElement(By.cssSelector("svg.clickable")).click();
    }

    public String quotaValue(String kind, String labelKey) {
        return card(kind)
                .findElement(
                        By.xpath(
                                ".//*[contains(@class,'card-title') and normalize-space(.)="
                                        + ScreenPage.literal(label(labelKey))
                                        + "]/following-sibling::*[contains(@class,'card-text')]"))
                .getText();
    }

    public boolean chartVisible(String kind) {
        return card(kind).findElements(By.cssSelector("[name='front'] svg")).stream()
                .anyMatch(WebElement::isDisplayed);
    }
}

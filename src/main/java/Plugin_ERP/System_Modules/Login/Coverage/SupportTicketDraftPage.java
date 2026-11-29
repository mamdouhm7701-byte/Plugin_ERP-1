package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.BranchProfiles.BranchProfileGuard;
import Plugin_ERP.Util.VueComponentAccess;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.util.List;
import java.util.Map;

/** Native ticket composition and cancellation; no send or attachment-upload operation. */
public final class SupportTicketDraftPage {
    private final WebDriver driver;
    private final ScreenPage screen;
    private final BranchProfileGuard guard = BranchProfileGuard.capture();
    private static final String MODAL = ".modal.show ";

    public SupportTicketDraftPage(WebDriver driver) {
        this.driver = driver;
        screen = new ScreenPage(driver);
    }

    private String label(String key) {
        return String.valueOf(
                VueComponentAccess.execute(driver, "return erpVue.root().$t(arguments[0]);", key));
    }

    public void open() {
        guard.verify(driver);
        screen.open("support-tickets", label("supportTickets"));
    }

    public void newDraft() {
        guard.verify(driver);
        screen.click(By.cssSelector("button[data-action-type='new']"));
        screen.visibleElement(By.cssSelector(MODAL + "input[name='title']"));
    }

    public void fill(String title, String phone, String email, String message) {
        screen.type(By.cssSelector(MODAL + "input[name='title']"), title);
        screen.type(
                By.xpath(
                        "//div[contains(@class,'modal') and contains(@class,'show')]"
                                + "//*[self::label or self::legend][normalize-space(.)="
                                + ScreenPage.literal(label("phone"))
                                + "]/following::input[1]"),
                phone);
        screen.type(By.cssSelector(MODAL + "input[name='email']"), email);
        screen.type(By.cssSelector(MODAL + "textarea#textarea"), message);
    }

    public String field(String name) {
        return screen.value(By.cssSelector(MODAL + "input[name='" + name + "']"));
    }

    public String message() {
        return screen.value(By.cssSelector(MODAL + "textarea#textarea"));
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> draft() {
        guard.verify(driver);
        return (Map<String, Object>)
                VueComponentAccess.execute(
                        driver,
                        """
                        const vm=erpVue.root().$router.currentRoute.matched.at(-1).instances.default;
                        if(erpVue.root().$route.path!=='/support-tickets')throw Error('Unexpected ticket route');
                        return Object.fromEntries(['id','title','phone','email','message','type']
                          .map(k=>[k,vm.selectedItem[k]??null]));
                        """);
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> types() {
        guard.verify(driver);
        return (List<Map<String, Object>>)
                VueComponentAccess.execute(
                        driver,
                        """
                        return erpVue.root().$router.currentRoute.matched.at(-1).instances.default.supportTicketsTypes
                          .map(t=>({id:t.id,label:t.arabicName}));
                        """);
    }

    public void chooseType(String text) {
        screen.choose(label("ticketType"), text);
    }

    public void cancel() {
        screen.closeModal();
    }

    public long writeRequests() {
        guard.verify(driver);
        return ((Number)
                        VueComponentAccess.execute(
                                driver,
                                """
                                return performance.getEntriesByType('resource').filter(e=>{
                                  const u=new URL(e.name,location.origin);
                                  return u.pathname.toLowerCase().endsWith('/tickets')&&!u.search;
                                }).length;
                                """))
                .longValue();
    }
}

/* شرح الملف: يبحث في فواتير المبيعات من شاشة الإجراءات، ويقرأ نوع وتاريخ وسداد الفاتورة المطابقة، أو يؤكد خلو نتيجة البحث. يتيح فتح نسخة غير محفوظة دون تعديل الأصل. */
package Plugin_ERP.System_Modules.Login.Invoice;

import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.Util.VueComponentAccess;
import io.qameta.allure.Step;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;

public final class SalesActionsPage {
    private final ScreenPage screen;
    private final WebDriver driver;
    private final WebDriverWait ready;

    public SalesActionsPage(WebDriver driver) {
        this.driver = driver;
        screen = new ScreenPage(driver);
        ready = new WebDriverWait(driver, Duration.ofSeconds(30));
    }

    @Step("فتح الإجراءات واختيار البحث في فواتير المبيعات")
    public void openInvoices() {
        screen.open("actions", "الاجراءات");
        screen.choose("نوع الحركة", "الفواتير");
        screen.choose("الحركه", "مبيعات");
    }

    @Step("البحث عن فاتورة المبيعات بالكود: {code}")
    public void search(String code) {
        if (code == null || code.isBlank())
            throw new IllegalArgumentException("Invoice code is required");
        screen.type(By.id("code"), code);
        VueComponentAccess.execute(
                driver,
                """
                window.__salesActionsSearch={started:0,pending:0,failed:false};
                const store=erpVue.root().$store;
                if(store.__salesActionsSearchInstalled)return;
                store.__salesActionsSearchInstalled=true;
                const base=store.dispatch.bind(store);
                store.dispatch=function(action,payload,...args){
                  const match=action==='app/get'&&typeof payload?.url==='string'
                    &&new URL(payload.url,location.origin).pathname.endsWith('/Actions/transactions');
                  const cap=match?window.__salesActionsSearch:null;
                  if(cap){cap.started++;cap.pending++;}
                  return base(action,payload,...args).then(result=>{if(cap)cap.pending--;return result;})
                    .catch(error=>{if(cap){cap.pending--;cap.failed=true;}throw error;});
                };
                """);
        screen.click(
                By.xpath(
                        "//button[@type='submit' and .//*[local-name()='svg' and"
                                + " contains(@class,'feather-search')]]"));
        ready.withMessage("لم تكتمل نتيجة البحث عن فاتورة المبيعات بالكود " + code)
                .until(
                        d ->
                                Boolean.TRUE.equals(
                                        VueComponentAccess.execute(
                                                d,
                                                "return"
                                                        + " window.__salesActionsSearch.started>0&&window.__salesActionsSearch.pending===0")));
        if (Boolean.TRUE.equals(
                VueComponentAccess.execute(driver, "return window.__salesActionsSearch.failed")))
            throw new AssertionError("تعذر تحميل نتيجة البحث عن فاتورة المبيعات بالكود " + code);
        VueComponentAccess.executeAsync(
                driver,
                "const done=arguments[arguments.length-1];erpVue.root().$nextTick(()=>done(true))");
    }

    @Step("قراءة نوع وتاريخ وسداد فاتورة المبيعات ذات الكود: {code}")
    public Map<String, String> summary(String code) {
        return summaryText(screen.visibleElement(card(code)).getText());
    }

    @Step("قراءة الفواتير الظاهرة في نتيجة البحث")
    public List<String> visibleInvoices() {
        return driver.findElements(By.cssSelector(".card.border-primary")).stream()
                .filter(WebElement::isDisplayed)
                .map(WebElement::getText)
                .toList();
    }

    @Step("فتح نسخة غير محفوظة من فاتورة المبيعات ذات الكود: {code}")
    public void copy(String code) {
        screen.click(
                By.xpath(
                        cardExpression(code)
                                + "//button[.//*[local-name()='svg' and"
                                + " contains(@class,'feather-copy')]]"));
    }

    static Map<String, String> summaryText(String text) {
        var lines = text.lines().map(String::strip).filter(s -> !s.isBlank()).toList();
        var labels = List.of("نوع الحركة", "تاريخ الحركة", "نوع السداد");
        var result = new LinkedHashMap<String, String>();
        for (String label : labels) {
            var indexes =
                    java.util.stream.IntStream.range(0, lines.size())
                            .filter(i -> lines.get(i).equals(label))
                            .boxed()
                            .toList();
            if (indexes.size() != 1
                    || indexes.getFirst() + 1 >= lines.size()
                    || labels.contains(lines.get(indexes.getFirst() + 1)))
                throw new AssertionError(
                        "بيان الفاتورة غائب أو ملتبس في نتيجة الإجراءات: " + label);
            result.put(label, lines.get(indexes.getFirst() + 1));
        }
        return result;
    }

    private By card(String code) {
        return By.xpath(cardExpression(code));
    }

    private String cardExpression(String code) {
        return "//div[contains(concat(' ',normalize-space(@class),' '),' card ') and"
                + " contains(@class,'border-primary')][.//span[normalize-space(.)="
                + ScreenPage.literal(code)
                + "]]";
    }
}

/* شرح الملف: يضغط زر إكسيل أو PDF في استعراض HR ويقرأ الملف الذي أنشأه الزر نفسه. إذا لم ينتج ملفًا، يسجل سبب المتصفح بدل اعتبار ضغطة الزر نجاحًا. */
package Plugin_ERP.System_Modules.HumanResources;

import java.time.Duration;
import java.util.Base64;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

public final class HrTableExportPage {
    private final WebDriver driver;

    public HrTableExportPage(WebDriver driver) {
        this.driver = driver;
    }

    public byte[] download(String format) {
        if (!format.equals("excel") && !format.equals("pdf"))
            throw new IllegalArgumentException("صيغة تصدير غير معروفة");
        beginCapture();
        String selector =
                format.equals("pdf")
                        ? "button:has(img[src*='pdf.'])"
                        : "button:has(img[src*='xls.'])";
        var wait = new WebDriverWait(driver, Duration.ofSeconds(15));
        wait.ignoring(StaleElementReferenceException.class)
                .ignoring(ElementClickInterceptedException.class)
                .until(
                        d -> {
                            for (var button : d.findElements(By.cssSelector(selector)))
                                if (button.isDisplayed() && button.isEnabled()) {
                                    ((JavascriptExecutor) d)
                                            .executeScript(
                                                    "arguments[0].scrollIntoView({block:'center',behavior:'instant'})",
                                                    button);
                                    button.click();
                                    return true;
                                }
                            return false;
                        });
        byte[] contents = readBytes(format);
        io.qameta.allure.Allure.addAttachment(
                "ملف الاستعراض الناتج من الزر",
                format.equals("pdf")
                        ? "application/pdf"
                        : "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                new java.io.ByteArrayInputStream(contents),
                format.equals("pdf") ? ".pdf" : ".xlsx");
        return contents;
    }

    void beginCapture() {
        ((JavascriptExecutor) driver)
                .executeScript(
                        """
           if(!window.__hrExportInstalled){
             window.__hrExportInstalled=true;const original=URL.createObjectURL.bind(URL);
             URL.createObjectURL=function(blob){if(window.__hrExportCapture&&blob instanceof Blob)window.__hrExportCapture.blobs.push(blob);return original(blob);};
             const record=e=>{if(window.__hrExportCapture)window.__hrExportCapture.errors.push(String(e?.message||e).replace(/https?:[^ ]+/g,'[URL]'));};
             window.addEventListener('error',e=>record(e.message));window.addEventListener('unhandledrejection',e=>record(e.reason));
             const originalError=console.error.bind(console);console.error=function(...args){args.forEach(record);return originalError(...args);};
             document.addEventListener('click',e=>{const anchor=e.target.closest?.('a');if(window.__hrExportCapture&&anchor?.href?.startsWith('blob:'))window.__hrExportCapture.href=anchor.href;},true);
           }
           window.__hrExportCapture={blobs:[],href:'',errors:[]};
           """);
    }

    byte[] readBytes(String format) {
        var wait = new WebDriverWait(driver, Duration.ofSeconds(15));
        try {
            wait.withMessage("التصدير لم ينتج ملفًا قابلًا للقراءة")
                    .until(
                            d ->
                                    Boolean.TRUE.equals(
                                            ((JavascriptExecutor) d)
                                                    .executeScript(
                                                            "return !!(window.__hrExportCapture.blobs.length||window.__hrExportCapture.href)")));
        } catch (TimeoutException failure) {
            Object errors =
                    ((JavascriptExecutor) driver)
                            .executeScript("return window.__hrExportCapture.errors");
            throw new AssertionError(
                    "لم ينتج تصدير " + format + " ملفًا؛ أخطاء المتصفح: " + errors, failure);
        }
        Object data =
                ((JavascriptExecutor) driver)
                        .executeAsyncScript(
                                """
           const done=arguments[arguments.length-1],cap=window.__hrExportCapture;
           const finish=blob=>{const reader=new FileReader();reader.onload=()=>done(reader.result);reader.onerror=()=>done(null);reader.readAsDataURL(blob);};
           if(cap.blobs.length)finish(cap.blobs[0]);else fetch(cap.href).then(r=>r.blob()).then(finish).catch(()=>done(null));
           """);
        if (!(data instanceof String url) || !url.contains(","))
            throw new AssertionError("محتوى ملف التصدير غير قابل للقراءة");
        byte[] contents = Base64.getDecoder().decode(url.substring(url.indexOf(',') + 1));
        if (contents.length == 0) throw new AssertionError("ملف التصدير فارغ");
        return contents;
    }
}

/* شرح الملف: يراقب حفظ حركة HR لموظف التجربة فقط، ويحتفظ بنتيجة الطلب وتوقيته للتفريق بين رفض الخدمة وعدم إرسال النموذج. لا يعيد إرسال طلب الحفظ. */
package Plugin_ERP.System_Modules.HumanResources;

import Plugin_ERP.Util.VueComponentAccess;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;

final class HrMovementWrite {
    private final WebDriver driver;

    HrMovementWrite(WebDriver driver, Object employeeId, HrMovementRecords.Kind kind) {
        this.driver = driver;
        var employee = new HrEmployeePage(driver).readId(employeeId);
        if (!Objects.toString(employee.get("arabicName"), "").startsWith("QA-HR-"))
            throw new IllegalStateException("لن نحفظ حركة لموظف غير مملوك للتجربة");
        String endpoint = kind.endpoint + (kind.advance == null ? "" : "/" + kind.advance);
        VueComponentAccess.execute(
                driver,
                """
          const store=erpVue.root().$store;
          if(!store.__hrMovementOriginal){
            store.__hrMovementOriginal=store.dispatch.bind(store);
            store.dispatch=function(action,payload,...rest){
              const guard=store.__hrMovementGuard;
              if(['app/create','app/update'].includes(action)&&guard?.active&&payload?.url===guard?.endpoint){
                if(String(payload.data?.employeeId)!==guard.employee)throw Error('Refusing movement outside owned HR employee');
                const record={endpoint:guard.endpoint,status:'PENDING',started:Date.now(),sent:JSON.parse(JSON.stringify(payload.data))};
                window.__hrMovementWrite=record;
                return store.__hrMovementOriginal(action,payload,...rest).then(data=>{
                  window.__hrMovementWrite={...record,status:'SAVED',finished:Date.now(),result:data};return data;
                },error=>{
                  window.__hrMovementWrite={...record,status:'FAILED',finished:Date.now(),httpStatus:error?.status||error?.response?.status||0};throw error;
                });
              }
              return store.__hrMovementOriginal(action,payload,...rest);
            };
          }
          store.__hrMovementGuard={employee:String(arguments[0]),endpoint:arguments[1],active:true};
          window.__hrMovementWrite={status:'NO_REQUEST'};
          """,
                employeeId,
                endpoint);
    }

    Map<?, ?> awaitSaved() {
        try {
            return new WebDriverWait(driver, Duration.ofSeconds(45))
                    .withMessage("لم تؤكد الخدمة حفظ حركة موظف التجربة؛ راجع الطلب ورسالة الواجهة")
                    .until(
                            d -> {
                                Object value =
                                        VueComponentAccess.execute(
                                                d, "return window.__hrMovementWrite");
                                if (!(value instanceof Map<?, ?> state)) return null;
                                if ("FAILED".equals(state.get("status")))
                                    throw new AssertionError(
                                            "خدمة HR رفضت حفظ الحركة: HTTP "
                                                    + state.get("httpStatus"));
                                return "SAVED".equals(state.get("status")) ? state : null;
                            });
        } finally {
            Object evidence =
                    VueComponentAccess.execute(
                            driver,
                            """
               return {request:window.__hrMovementWrite,
               validation:[...document.querySelectorAll('.invalid-feedback,.swal2-html-container')]
                 .filter(e=>e.getClientRects().length).map(e=>e.textContent.trim())};
               """);
            io.qameta.allure.Allure.addAttachment(
                    "HR owned movement request",
                    "application/json",
                    org.json.simple.JSONValue.toJSONString(evidence),
                    ".json");
        }
    }
}

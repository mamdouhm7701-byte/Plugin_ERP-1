/* شرح الملف: يتابع نتيجة طلب الدخول الفعلي بدل انتظار الصفحة فقط، ويفصل رفض الحساب وتعطل الخادم وانقطاع الاتصال دون إظهار كلمة المرور أو تصريح الجلسة. لا يغير طريقة دخول البرنامج نفسه. */
package Plugin_ERP.Util;

import java.util.Map;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;

final class ApiLoginRequest {
    private ApiLoginRequest() {}

    static void authenticate(WebDriver driver, String user, String password) {
        if (user == null || user.isBlank() || password == null || password.isBlank())
            throw new IllegalArgumentException("بيانات تسجيل الدخول غير مكتملة في إعدادات التشغيل");
        Object result;
        try {
            result = VueComponentAccess.executeAsync(driver, script(), user, password);
        } catch (WebDriverException failure) {
            // WebDriver command dumps can include the credentials supplied as script arguments.
            throw new IllegalStateException(
                    "تعذر متابعة طلب الدخول ("
                            + failure.getClass().getSimpleName()
                            + ")؛ لم يبدأ أي اختبار");
        }
        if (!(result instanceof Map<?, ?> response))
            throw new IllegalStateException("تعذر قراءة نتيجة طلب الدخول؛ لم يبدأ أي اختبار");
        try {
            verify(response);
        } catch (ApiLoginFailure failure) {
            if ("true".equals(System.getenv("GITHUB_ACTIONS"))) {
                System.err.println("Login diagnostic: " + safeSignal(response));
                try {
                    for (var entry : driver.manage().logs().get("browser")) {
                        String category = browserSignal(entry.getMessage());
                        if (!category.isEmpty()) System.err.println("Login browser: " + category);
                    }
                } catch (RuntimeException unavailable) {
                    System.err.println("Login browser: unavailable");
                }
            }
            throw failure;
        }
    }

    static String safeSignal(Map<?, ?> response) {
        String stage = Boolean.TRUE.equals(response.get("observed")) ? "dispatch" : "no-dispatch";
        if (!Boolean.TRUE.equals(response.get("resource"))) return stage + " no-resource-timing";
        int status = response.get("resourceStatus") instanceof Number n ? n.intValue() : 0;
        return stage
                + (Boolean.TRUE.equals(response.get("sameOrigin"))
                        ? " same-origin"
                        : " cross-origin")
                + " response="
                + (status >= 100 && status <= 599 ? status : 0);
    }

    static String browserSignal(String message) {
        if (message == null || !message.toLowerCase(java.util.Locale.ROOT).contains("/users/auth"))
            return "";
        if (message.contains("CORS policy")) return "CORS";
        if (message.contains("Mixed Content")) return "mixed-content";
        if (message.contains("Content Security Policy")) return "content-security-policy";
        for (String error :
                java.util.List.of(
                        "NAME_NOT_RESOLVED",
                        "CONNECTION_REFUSED",
                        "CONNECTION_RESET",
                        "CONNECTION_TIMED_OUT",
                        "TIMED_OUT",
                        "ADDRESS_UNREACHABLE",
                        "CERT_AUTHORITY_INVALID",
                        "CERT_DATE_INVALID",
                        "SSL_PROTOCOL_ERROR",
                        "EMPTY_RESPONSE",
                        "BLOCKED_BY_CLIENT",
                        "FAILED")) {
            if (message.contains("net::ERR_" + error)) return error;
        }
        var status =
                java.util.regex.Pattern.compile("responded with a status of ([45][0-9]{2})\\b")
                        .matcher(message);
        return status.find() ? "HTTP " + status.group(1) : "unclassified";
    }

    static String script() {
        return ApiLoginSession.LOGIN_FORM
                + """
                const [user,password,done]=arguments;
                if(!loginForm)return done({status:'FORM_UNAVAILABLE'});
                loginForm.userName=user;loginForm.updatedUserName=null;loginForm.checkUserName();
                if(typeof loginForm.updatedUserName!=='string'||!loginForm.updatedUserName.trim())
                  return done({status:'ACCOUNT_FORMAT_REJECTED'});
                const store=erpVue.root().$store,original=store.dispatch;
                const started=performance.now();
                let finished=false,observed=false;
                const finish=result=>{
                  if(finished)return;finished=true;clearTimeout(timer);
                  if(store.dispatch===watch)store.dispatch=original;
                  if(result.status!=='ACCEPTED'){
                    result.observed=observed;
                    try{
                      const last=performance.getEntriesByType('resource').filter(r=>
                        r.startTime>=started&&['fetch','xmlhttprequest'].includes(r.initiatorType)&&
                        new URL(r.name).pathname.toLowerCase().replace(/[/]+$/,'').endsWith('/users/auth')).pop();
                      if(last){
                        result.resource=true;
                        result.sameOrigin=new URL(last.name).origin===location.origin;
                        result.resourceStatus=Number(last.responseStatus||0);
                      }
                    }catch(ignored){}
                  }
                  done(result);
                };
                const rejected=error=>finish({status:'REJECTED',httpStatus:Number(error?.response?.status||error?.status||0)});
                const watch=function(...args){
                  const type=typeof args[0]==='string'?args[0]:args[0]?.type;
                  const payload=typeof args[0]==='string'?args[1]:args[0];
                  const request=original.apply(store,args);
                  if(type==='app/create'&&['Users/auth','/Users/auth'].includes(payload?.url)){
                    observed=true;
                    Promise.resolve(request).then(profile=>{
                      if(typeof profile?.token!=='string'||!profile.token.trim())
                        return finish({status:'INVALID_RESPONSE'});
                      finish({status:'ACCEPTED'});
                    },rejected);
                  }
                  return request;
                };
                const timer=setTimeout(()=>finish({status:observed?'REQUEST_TIMEOUT':'REQUEST_NOT_OBSERVED'}),25000);
                store.dispatch=watch;
                try{
                  Promise.resolve(store.dispatch('auth/login',{userName:loginForm.updatedUserName,password})).catch(rejected);
                }catch(error){rejected(error);}
                """;
    }

    static void verify(Map<?, ?> response) {
        String status = String.valueOf(response.get("status"));
        if (status.equals("ACCEPTED")) return;
        int http = response.get("httpStatus") instanceof Number number ? number.intValue() : 0;
        String reason =
                switch (status) {
                    case "ACCOUNT_FORMAT_REJECTED" ->
                            "صيغة اسم المستخدم غير مناسبة لرابط البيئة المختار؛ راجع بادئة الشركة";
                    case "FORM_UNAVAILABLE" -> "لم يكتمل تحميل نموذج تسجيل الدخول";
                    case "INVALID_RESPONSE" -> "رد خادم الدخول دون تصريح جلسة صالح";
                    case "REQUEST_TIMEOUT" -> "لم يرد خادم تسجيل الدخول خلال المهلة المحددة";
                    case "REQUEST_NOT_OBSERVED" ->
                            "لم يبدأ طلب المصادقة المتوقع؛ يلزم مراجعة توافق مسار الدخول";
                    case "REJECTED" ->
                            http == 401 || http == 403
                                    ? "رفض الخادم تسجيل الدخول؛ راجع صلاحية الحساب وبياناته (HTTP "
                                            + http
                                            + ")"
                                    : http == 429
                                            ? "رفض الخادم تكرار طلب الدخول مؤقتًا (HTTP 429)"
                                            : http >= 500
                                                    ? "تعطل خادم تسجيل الدخول (HTTP " + http + ")"
                                                    : http > 0
                                                            ? "رفض خادم الدخول الطلب (HTTP "
                                                                    + http
                                                                    + ")"
                                                            : "تعذر الاتصال بخادم تسجيل الدخول أو"
                                                                    + " لم يرجع استجابة HTTP";
                    default -> "تعذر تحديد نتيجة طلب تسجيل الدخول";
                };
        throw new ApiLoginFailure(status, http, reason);
    }
}

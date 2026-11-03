/* شرح الملف: يتابع نتيجة طلب الدخول الفعلي بدل انتظار الصفحة فقط، ويفصل رفض الحساب وتعطل الخادم وانقطاع الاتصال دون إظهار كلمة المرور أو تصريح الجلسة. لا يغير طريقة دخول البرنامج نفسه. */
package Plugin_ERP.Util;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;

import java.util.Map;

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
        verify(response);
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
                let finished=false,observed=false;
                const finish=result=>{
                  if(finished)return;finished=true;clearTimeout(timer);
                  if(store.dispatch===watch)store.dispatch=original;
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

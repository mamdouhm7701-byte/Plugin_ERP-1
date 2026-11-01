/* شرح الملف: يستخدم نفس أسلوب تجهيز بيانات المشروع: جلسة موثقة وطلب app/get أو create أو delete مع الفرع الحالي، وقراءة رد الخدمة قبل متابعة الحالة. خاص بخدمات HR فقط. */
package HumanResourcesTest;

import Plugin_ERP.Util.*;
import TestSupport.*;
import java.util.*;
import org.openqa.selenium.WebDriver;

final class HrFixtureApi {
    private final WebDriver driver;
    private final FixtureSession session;

    HrFixtureApi(WebDriver driver, FixtureSession session) {
        this.driver = driver;
        this.session = session;
    }

    @SuppressWarnings("unchecked")
    Map<String, Object> call(String action, String endpoint, Map<String, Object> values) {
        return FixtureCreateRetry.run(
                action,
                endpoint,
                () -> {
                    session.verify();
                    driver.manage()
                            .timeouts()
                            .scriptTimeout(
                                    java.time.Duration.ofSeconds(
                                            action.equals("delete") ? 60 : 30));
                    Object raw =
                            VueComponentAccess.executeAsync(
                                    driver,
                                    """
               const [action,endpoint,values,branchId,done]=arguments;
               const args={url:endpoint};
               if(action==='create'||action==='update')args.data={...values,branchId};
               else if(values.id!=null)args.id=values.id;
               erpVue.root().$store.dispatch('app/'+action,args).then(result=>{
                 if(action==='delete'){done({ok:true});return;}
                 const entity=result?.data??result;
                 done({id:entity?.id??((typeof entity==='number'||typeof entity==='string')?entity:null),
                   entity:JSON.parse(JSON.stringify(entity??null))});
               }).catch(e=>done({status:e?.response?.status||e?.status||e?.data?.status||0,
                 error:JSON.stringify(e?.response?.data||e?.data||{message:String(e)})}));
               """,
                                    action,
                                    endpoint,
                                    values,
                                    session.branchId);
                    if (!(raw instanceof Map<?, ?> response))
                        throw new AssertionError("خدمة تجهيز HR لم ترجع نتيجة معروفة");
                    if (response.get("error") != null)
                        throw new FixtureApiFailure(
                                response.get("status") instanceof Number status
                                        ? status.intValue()
                                        : 0,
                                "HR fixture "
                                        + action
                                        + " "
                                        + endpoint
                                        + ": "
                                        + response.get("error"));
                    return (Map<String, Object>) response;
                });
    }
}

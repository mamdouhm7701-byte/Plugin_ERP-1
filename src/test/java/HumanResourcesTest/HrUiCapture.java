/* شرح الملف: يتابع طلبات حفظ سجلات HR المحجوزة للحالات بنفس أسلوب التقاط بيانات المشروع، وينتظر انتهاءها قبل التنظيف ويحفظ أرقام السجلات التي أُنشئت فعلًا. لا يلتقط بيانات الدخول. */
package HumanResourcesTest;

import Plugin_ERP.Util.VueComponentAccess;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

final class HrUiCapture {
    private final WebDriver driver;

    HrUiCapture(WebDriver driver, String marker, Set<String> endpoints) {
        this.driver = driver;
        VueComponentAccess.execute(
                driver,
                """
           const store=erpVue.root().$store,key='qa-hr-'+arguments[0];
           const previous=sessionStorage.getItem(key);
           window.__hrOwnedCapture=previous?JSON.parse(previous):{key,pending:0,names:[],employees:[],attempts:[]};
           if(store.__hrOwnedCaptureInstalled)return;
           store.__hrOwnedCaptureInstalled=true;
           const dispatch=store.dispatch.bind(store),masters=new Set(arguments[1].map(x=>x.toLowerCase()));
           const movements=new Set(['employeebenefitsdeductions','requestvacation','calculatesaleries']);
           const persist=cap=>sessionStorage.setItem(cap.key,JSON.stringify(cap));
           store.dispatch=function(action,payload,...rest){
             const cap=window.__hrOwnedCapture,values=payload?.data,base=(payload?.url||'').split('/')[0].toLowerCase();
             const write=['app/create','app/update'].includes(action);
             if(write&&(payload?.url||'').toLowerCase()==='employees/data-migration'){
               const approved=cap.importFile,file=values instanceof FormData?values.get('file'):null;
               if(!approved||!file||file.name!==approved.name||file.size!==approved.size||!approved.names.every(n=>cap.names.includes(n)))
                 throw Error('Refusing HR import outside the approved owned workbook');
               cap.importFile=null;cap.pending++;
               const attempt={endpoint:payload.url,action,status:'PENDING',values:{names:approved.names,fileName:file.name,size:file.size}};
               cap.attempts.push(attempt);persist(cap);
               return file.arrayBuffer().then(buffer=>{
                 let binary='';const bytes=new Uint8Array(buffer);
                 for(let offset=0;offset<bytes.length;offset+=8192)binary+=String.fromCharCode(...bytes.subarray(offset,offset+8192));
                 if(btoa(binary)!==approved.base64)throw Error('Approved HR workbook changed before upload');
                 return dispatch(action,payload,...rest);
               }).then(result=>{cap.pending--;attempt.status='SAVED';persist(cap);return result;},
                 error=>{cap.pending--;attempt.status='FAILED';attempt.httpStatus=error?.status||error?.response?.status||0;
                   attempt.reason=String(error?.data?.detail||error?.data?.message||error?.data?.errors?.[0]?.message||error?.message||error?.data||'Unknown import failure').split(/\\r?\\n/)[0].slice(0,500).replace(/https?:[^ ]+/g,'[URL]');
                   persist(cap);throw error;});
             }
             const named=masters.has(base)&&['arabicName','englishName'].some(k=>cap.names.includes(values?.[k]));
             const employee=movements.has(base)&&cap.employees.includes(String(values?.employeeId));
             if(write&&masters.has(base)&&!named)throw Error('Refusing named HR write outside the current reserved test records');
             const owned=write&&(named||employee);let attempt;
             if(owned){
               const sent=JSON.parse(JSON.stringify(values));delete sent.password;delete sent.passwordHash;
               attempt={endpoint:payload.url,action,status:'PENDING',values:sent};
               cap.pending++;cap.attempts.push(attempt);persist(cap);
             }
             let response;
             try{response=dispatch(action,payload,...rest);}catch(error){if(owned){cap.pending--;attempt.status='FAILED';persist(cap);}throw error;}
             return Promise.resolve(response).then(result=>{
               if(owned){const entity=result?.data??result;cap.pending--;attempt.status='SAVED';
                 attempt.id=attempt.values.id||entity?.id||((typeof entity==='number'||typeof entity==='string')?entity:null);persist(cap);}
               return result;
             },error=>{if(owned){cap.pending--;attempt.status='FAILED';attempt.httpStatus=error?.status||error?.response?.status||0;persist(cap);}throw error;});
           };
           """,
                marker,
                new ArrayList<>(endpoints));
    }

    void reserve(String name) {
        VueComponentAccess.execute(
                driver,
                """
           const cap=window.__hrOwnedCapture;if(!cap.names.includes(arguments[0]))cap.names.push(arguments[0]);
           sessionStorage.setItem(cap.key,JSON.stringify(cap));
           """,
                name);
    }

    void employee(Object id) {
        VueComponentAccess.execute(
                driver,
                """
           const cap=window.__hrOwnedCapture,id=String(arguments[0]);if(!cap.employees.includes(id))cap.employees.push(id);
           sessionStorage.setItem(cap.key,JSON.stringify(cap));
           """,
                id);
    }

    void awaitSettled() {
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .withMessage(
                        "حفظ بيانات HR لم ينته؛ سجل الاسترجاع محفوظ ولن نحذف بيانات الطلب المعلق")
                .until(
                        d ->
                                Boolean.TRUE.equals(
                                        VueComponentAccess.execute(
                                                d,
                                                "return (window.__hrOwnedCapture?.pending||0)===0")));
        VueComponentAccess.execute(
                driver,
                """
           const store=erpVue.root().$store;
           if(store.__hrMovementGuard)store.__hrMovementGuard.active=false;
           if(store.__hrPayrollGuard)store.__hrPayrollGuard.active=false;
           window.__hrReportScopeActive=false;
           """);
    }

    @SuppressWarnings("unchecked")
    List<Map<String, Object>> completed() {
        return (List<Map<String, Object>>)
                VueComponentAccess.execute(
                        driver,
                        "return window.__hrOwnedCapture?.attempts?.filter(x=>x.status==='SAVED')||[]");
    }

    Object evidence() {
        return VueComponentAccess.execute(driver, "return window.__hrOwnedCapture?.attempts||[]");
    }

    void retain(List<String> names, List<Object> employees) {
        VueComponentAccess.execute(
                driver,
                """
           const cap=window.__hrOwnedCapture;if(cap.pending)throw Error('Cannot reset pending HR writes');
           cap.names=arguments[0];cap.employees=arguments[1].map(String);cap.attempts=[];
           sessionStorage.setItem(cap.key,JSON.stringify(cap));
           """,
                names,
                employees);
    }
}

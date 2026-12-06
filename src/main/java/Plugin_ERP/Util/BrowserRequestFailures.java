package Plugin_ERP.Util;

import java.util.*;
import org.openqa.selenium.*;

/** Bounded failure-only observation; no request bodies/headers, retries or changed responses. */
public final class BrowserRequestFailures {
    private BrowserRequestFailures() {}

    static final String INSTALL =
            """
        try{if(!window.__erpFailureRequests){
          const rows=[],meta=new WeakMap();
          const safePath=value=>{try{const u=new URL(value,location.href);
            if(u.origin!==location.origin||/login|token|password|auth|signin/i.test(u.pathname))return null;
            return u.pathname;}catch(e){return null;}};
          const record=(method,url,status,body)=>{try{
            const path=safePath(url);if(!path||status<400)return;
            let message='';try{const d=JSON.parse(String(body||'').slice(0,8192));
              message=typeof d.message==='string'?d.message:typeof d.title==='string'?d.title:'';
            }catch(e){}
            // Never retain arbitrary server text containing credential-shaped material.
            if(/password|token|authorization|bearer|secret|username|كلمة.*مرور/i.test(message))message='';
            rows.push({method:String(method||'').toUpperCase(),path,status:Number(status),message:message.slice(0,400)});
            if(rows.length>12)rows.shift();
          }catch(e){}};
          const open=XMLHttpRequest.prototype.open;
          XMLHttpRequest.prototype.open=function(method,url){
            meta.set(this,{method,url});
            this.addEventListener('loadend',()=>{try{const m=meta.get(this);
              record(m?.method,m?.url,this.status,this.responseType===''||this.responseType==='text'?this.responseText:'');}catch(e){}},{once:true});
            return Reflect.apply(open,this,arguments);
          };
          const fetch=window.fetch;
          if(fetch)window.fetch=function(input,options){const pending=Reflect.apply(fetch,this,arguments);
            pending.then(response=>{try{if(response.status>=400)response.clone().text().then(body=>
              record(options?.method||input?.method||'GET',response.url,response.status,body),()=>{});}catch(e){}},()=>{});
            return pending;};
          window.__erpFailureRequests=rows;
        }}catch(e){}
        """;

    public static void begin(WebDriver driver) {
        if (!(driver instanceof JavascriptExecutor js)) return;
        try {
            js.executeScript(INSTALL + "window.__erpFailureRequests.length=0;");
        } catch (RuntimeException ignored) {
            Plugin_ERP.Bots.LogUtils.debug("Request failure observer unavailable.");
        }
    }

    public static List<Map<String, Object>> read(WebDriver driver) {
        if (!(driver instanceof JavascriptExecutor js)) return List.of();
        try {
            Object raw = js.executeScript("return window.__erpFailureRequests||[];");
            if (!(raw instanceof List<?> list)) return List.of();
            var safe = new ArrayList<Map<String, Object>>();
            for (Object value : list) {
                if (!(value instanceof Map<?, ?> row)
                        || !(row.get("status") instanceof Number status)
                        || status.intValue() < 400) continue;
                String path = Objects.toString(row.get("path"), "");
                if (!path.matches("/[A-Za-z0-9_./%~:-]*") || path.contains("..")) continue;
                String message = Objects.toString(row.get("message"), "");
                for (String secret :
                        List.of(
                                Objects.toString(PropertyReader.getValidUsername(), ""),
                                Objects.toString(PropertyReader.getValidPassword(), "")))
                    if (!secret.isBlank()) message = message.replace(secret, "[محجوب]");
                safe.add(
                        Map.of(
                                "method",
                                Objects.toString(row.get("method"), ""),
                                "path",
                                path,
                                "status",
                                status.intValue(),
                                "message",
                                message));
            }
            return List.copyOf(safe);
        } catch (RuntimeException ignored) {
            Plugin_ERP.Bots.LogUtils.debug("Request failure readback unavailable.");
            return List.of();
        }
    }
}

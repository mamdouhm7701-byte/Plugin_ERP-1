package CostCalculationV2;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.Drivers.WebDriverFactory;
import Plugin_ERP.Util.VueComponentAccess;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import org.json.JSONObject;
import org.openqa.selenium.WebDriver;

/** Explicitly invoked read-only discovery; never saves forms or enumerates business records. */
public final class CostBehaviorDiscovery {
    public static void main(String[] args) throws Exception {
        Path output=Path.of("CostCalculationV2/evidence/behavior-discovery-"+UUID.randomUUID());
        Files.createDirectories(output);
        var result=new LinkedHashMap<String,Object>();
        result.put("scope","Ordinary Test: route definitions and current branch form control metadata only; no business writes");
        result.put("executionTarget",SuiteSupport.CostV2Target.configuration());
        WebDriver driver=null;
        try {
            driver=CostV2Session.open();
            result.put("routes",VueComponentAccess.execute(driver,"""
                const routes=erpVue.root()?.$router?.options?.routes||[];
                function read(rows){return rows.map(r=>({path:r.path,name:r.name||'',children:read(r.children||[])}));}
                return read(routes);
                """));
            var identity=BranchProfileReader.capture(driver,Duration.ofSeconds(45));
            var page=new BranchSettingsPage(driver,identity);page.openForm();
            var values=page.formValues();
            var allowed=new LinkedHashMap<String,Object>();
            for(String key:List.of("negativeItemBalancePolicy","enableStorageTransferAcceptance","costPricePolicy",
                    "immediatelyUpdateItemBalanceOnSales","immediatelyUpdateItemBalanceOnPurch"))
                allowed.put(key,values.get(key));
            result.put("branchPolicyFields",allowed);
            result.put("branchPermissionOptions",VueComponentAccess.execute(driver,"""
                const q=[erpVue.root()],seen=new Set();
                while(q.length){const vm=q.shift();if(!vm||seen.has(vm))continue;seen.add(vm);q.push(...erpVue.children(vm));
                  if(vm.$data?.selectedItem&&'negativeItemBalancePolicy' in vm.$data.selectedItem&&Array.isArray(vm.branchPrem))
                    return vm.branchPrem.map(v=>Object.fromEntries(Object.entries(v).filter(([k,x])=>/^(id|value|text|name|label|arabicName|englishName)$/.test(k)&&['string','number','boolean'].includes(typeof x))));
                }return [];
                """));
            result.put("branchPolicyRender",VueComponentAccess.execute(driver,"""
                const q=[erpVue.root()],seen=new Set(),out=[];
                while(q.length){const vm=q.shift();if(!vm||seen.has(vm))continue;seen.add(vm);q.push(...erpVue.children(vm));
                  if(!vm.$data?.selectedItem||!('negativeItemBalancePolicy' in vm.$data.selectedItem))continue;
                  const source=String(vm.$options.render||'');
                  for(const field of ['negativeItemBalancePolicy','enableStorageTransferAcceptance','immediatelyUpdateItemBalanceOnPurch','costPricePolicy']){
                    const i=source.indexOf(field);if(i>=0)out.push({field,render:source.slice(Math.max(0,i-900),i+900)});
                  }
                }return out;
                """));
            result.put("policyMetadata",VueComponentAccess.execute(driver,"""
                const q=[erpVue.root()],seen=new Set(),out=[];
                while(q.length){const vm=q.shift();if(!vm||seen.has(vm))continue;seen.add(vm);q.push(...erpVue.children(vm));
                  for(const [key,value] of Object.entries(vm.$data||{})){
                    if(!/negative|transfer.*accept|accept.*transfer/i.test(key))continue;
                    if(Array.isArray(value)&&value.length<30){
                      out.push({key,options:value.map(v=>typeof v==='object'&&v!==null
                        ?Object.fromEntries(Object.entries(v).filter(([k,x])=>/^(id|value|text|name|label|arabicName|englishName)$/.test(k)&&['string','number','boolean'].includes(typeof x)))
                        :typeof v==='string'||typeof v==='number'?v:null)});
                    }
                  }
                }return out;
                """));
            Plugin_ERP.Util.FeatureTourDismissal.dismissIfPresent(driver);
            var tabs=driver.findElements(org.openqa.selenium.By.cssSelector("[role='tab']")).stream()
                    .filter(org.openqa.selenium.WebElement::isDisplayed).map(org.openqa.selenium.WebElement::getText).map(String::trim).distinct().toList();
            var tabMetadata=new ArrayList<Object>();
            for(String name:tabs) {
                var activeDriver=driver;
                new org.openqa.selenium.support.ui.WebDriverWait(driver,Duration.ofSeconds(20)).until(d->{
                    var tab=d.findElements(org.openqa.selenium.By.cssSelector("[role='tab']")).stream()
                            .filter(e->e.isDisplayed()&&name.equals(e.getText().trim())).findFirst().orElse(null);
                    if(tab==null)return false;tab.click();return "true".equals(tab.getDomAttribute("aria-selected"));
                });
                tabMetadata.add(Map.of("tab",name,"negativeOptions",VueComponentAccess.execute(activeDriver,"""
                    const q=[erpVue.root()],seen=new Set(),out=[];
                    while(q.length){const vm=q.shift();if(!vm||seen.has(vm))continue;seen.add(vm);q.push(...erpVue.children(vm));
                      const options=vm.$props?.options;
                      if(!Array.isArray(options)||options.length>30)continue;
                      const label=vm.$props?.label||'label';
                      if(!options.some(v=>/سالب|negative/i.test(typeof v==='object'?String(v?.[label]||v?.name||v?.text||''):String(v))))continue;
                      out.push({component:vm.$options?.name||'',label,options:options.map(v=>typeof v==='object'&&v!==null
                        ?Object.fromEntries(Object.entries(v).filter(([k,x])=>(k===label||/^(id|value|text|name|label|arabicName|englishName)$/.test(k))&&['string','number','boolean'].includes(typeof x)))
                        :v)});
                    }return out;
                    """)));
            }
            result.put("branchTabMetadata",tabMetadata);
            result.put("status","Read-only discovery completed");
        } catch(Throwable failure) {
            result.put("status","Discovery incomplete");result.put("errorType",failure.getClass().getSimpleName());
            throw failure;
        } finally {
            if(driver!=null)WebDriverFactory.quitDriver(driver);
            Files.writeString(output.resolve("result.json"),new JSONObject(result).toString(2));
            System.out.println("Cost behavior discovery evidence: "+output);
        }
    }
}

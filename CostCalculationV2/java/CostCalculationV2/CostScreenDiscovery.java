package CostCalculationV2;

import Plugin_ERP.Drivers.WebDriverFactory;
import Plugin_ERP.Util.VueComponentAccess;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import org.json.JSONObject;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

/** Read-only compiled-form contracts. No fixture creation, Save, Delete, report execution or retries. */
public final class CostScreenDiscovery {
    public static void main(String[] args)throws Exception {
        var output=Path.of("CostCalculationV2/evidence/screen-contract-discovery-"+UUID.randomUUID());Files.createDirectories(output);
        var result=new LinkedHashMap<String,Object>();var screens=new ArrayList<Object>();result.put("screens",screens);
        result.put("scope","Read-only form templates, field names and report catalogue definitions on ordinary Test");
        result.put("executionTarget",SuiteSupport.CostV2Target.configuration());WebDriver driver=null;
        try {
            driver=CostV2Session.open();
            var routes=args.length==0?List.of("storage-transfer/new","purch-invoice/new","manufacturing-order/new","items-reports","return-sales/new","return-purch/new"):List.of(args);
            if(!Set.of("storage-transfer/new","purch-invoice/new","manufacturing-order/new","items-reports","return-sales/new","return-purch/new","Items/new","inventory/new","inventory","invoice/new","exchange-order/new","warehouses","view/0","orders").containsAll(routes))
                throw new IllegalArgumentException("Only explicitly reviewed read-only discovery routes allowed");
            for(String route:routes) {
                driver.get(CostV2Session.ORIGIN+"/#/"+route);
                new WebDriverWait(driver,Duration.ofSeconds(45)).until(d->Boolean.TRUE.equals(VueComponentAccess.execute(d,
                        "const r=erpVue.root()?.$router?.currentRoute;return r?.path===arguments[0]&&!!r.matched.at(-1)?.instances?.default;","/"+route)));
                // Opening an unsaved native warehouse editor is read-only; never submit it.
                if(route.equals("warehouses"))new Plugin_ERP.System_Modules.Login.BasicData.StorePage(driver).ClickNew();
                screens.add(VueComponentAccess.execute(driver,"""
                    const r=erpVue.root().$router.currentRoute,vm=r.matched.at(-1).instances.default;
                    const item=vm.selectedItem||vm.document||{},source=String(vm.$options.render||'');
                    const terms=['storageTransferStatus','sourceTransactionId','exchange-order','ExchangeOrder','exchangeOrder','immediatelyUpdateItemBalanceOnSales','isActive','approval','Approval','acceptance','Acceptance','userId','UserId','waste','Waste','wastage','consumption','consumed','requiredQuantity','additional','Additional','expenses','Expenses','openExpensesModal','costPrice','transactionDate','manufacturing','Manufacturing','itemCard','ItemCard','subUnits','conversionRate','components','removeUnitFromTable','editUnit','reopen','reOpen','cancel','closeInventory'];
                    const excerpts=[];
                    for(const term of terms){let start=0,count=0;while(count<3){const i=source.indexOf(term,start);if(i<0)break;
                      excerpts.push({term,source:source.slice(Math.max(0,i-(term==='openExpensesModal'?1800:350)),i+650)});start=i+term.length;count++;}}
                    const primitiveKeys=Object.keys(item).filter(k=>!/(password|token|secret|email|phone)/i.test(k));
                    const reports=[];
                    for(const [key,value] of Object.entries(vm.$data||{})){
                      if(!/report/i.test(key)||!Array.isArray(value)||value.length>200)continue;
                      reports.push({key,definitions:value.map(v=>v&&typeof v==='object'
                        ?Object.fromEntries(Object.entries(v).filter(([k,x])=>/^(id|key|name|title|arabicName|englishName|reportName|value)$/.test(k)&&typeof x==='string')):typeof v==='string'?v:null)});
                    }
                    const components=[];
                    const componentNames=Object.keys(vm.$options.components||{}).filter(n=>/expense|^items$|unit|component|store/i.test(n));
                    for(const name of componentNames){
                      const registered=vm.$options.components?.[name],option=registered?.options||registered;
                      if(!option)continue;
                      const functions=[];
                      for(const group of ['computed','methods'])for(const [key,value] of Object.entries(option[group]||{}))
                        if(typeof value==='function'&&(name==='expenses'||/expense|cost|total|balance|validat|item|unit|component/i.test(key)||/isActive|costPrice|sourceTransactionId|conversionRate|requiredQuantity/.test(String(value))))functions.push({group,key,source:String(value).slice(0,7000)});
                      if(name==='expenses')for(const hook of ['created','mounted']){
                        const hooks=Array.isArray(option[hook])?option[hook]:[option[hook]];
                        for(const value of hooks)if(typeof value==='function')functions.push({group:'lifecycle',key:hook,source:String(value).slice(0,9000)});
                      }
                      components.push({name,render:String(option.render||'').slice(0,name==='items'?0:22000),functions});
                    }
                    const pageFunctions=[];
                    for(const group of ['computed','methods'])for(const [key,value] of Object.entries(vm.$options[group]||{}))
                      if(typeof value==='function'&&(/save|validat|confirm|unit|component|source|exchange|manufactur|view|edit|print|getData|reopen|cancel|close|inventory/i.test(key)||/isActive|costPrice|sourceTransactionId|transactionDate|negativeItemBalancePolicy|immediatelyUpdateItemBalance|conversionRate|requiredQuantity|subUnits/.test(String(value))))
                        pageFunctions.push({group,key,source:String(value).slice(0,9000)});
                    if(r.path==='/view/0')for(const hook of ['created','mounted']){
                      const hooks=Array.isArray(vm.$options[hook])?vm.$options[hook]:[vm.$options[hook]];
                      for(const value of hooks)if(typeof value==='function')pageFunctions.push({group:'lifecycle',key:hook,source:String(value).slice(0,12000)});
                    }
                    return {route:r.path,component:vm.$options.name||'',unboundTemplateProbe:r.path==='/view/0',recordEvidenceQualified:false,
                      unboundPageRender:r.path==='/view/0'?source.slice(0,26000):null,
                      listTemplateRender:r.path==='/orders'?source.slice(0,40000):null,
                      documentFieldNames:primitiveKeys,renderExcerpts:excerpts,reports,components,pageFunctions,
                      visibleReportLabels:[...document.querySelectorAll('li.nav-item-report')].filter(e=>e.getClientRects().length).map(e=>e.innerText.trim())};
                    """));
                Files.writeString(output.resolve("result.json"),new JSONObject(result).toString(2));
            }
            result.put("status","Read-only screen discovery completed");
        } catch(Throwable failure){result.put("status","Incomplete");result.put("errorType",failure.getClass().getSimpleName());throw failure;}
        finally{if(driver!=null)WebDriverFactory.quitDriver(driver);Files.writeString(output.resolve("result.json"),new JSONObject(result).toString(2));System.out.println(output);}
    }
}

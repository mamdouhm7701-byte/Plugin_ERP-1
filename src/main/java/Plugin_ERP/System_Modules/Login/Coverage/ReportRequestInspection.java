package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.Util.VueComponentAccess;
import java.util.Map;
import org.openqa.selenium.WebDriver;

/** Reads reviewed report parameters while excluding tokens and arbitrary payload values. */
final class ReportRequestInspection {
    private ReportRequestInspection() {}

    @SuppressWarnings("unchecked")
    static Map<String, Object> read(WebDriver driver) {
        return (Map<String, Object>)
                VueComponentAccess.execute(
                        driver,
                        """
                        const u=new URL(location.href),q=u.searchParams.get('q');
                        if(!q)return {reportName:u.searchParams.get('reportName'),parameterKeys:[]};
                        const p=JSON.parse(new TextDecoder().decode(Uint8Array.from(atob(q),c=>c.charCodeAt(0))));
                        const reportName=u.searchParams.get('reportName');
                        const allowed=['branchId','branchIds','branchIdList','hideZeroBalances','dealerId','dealerIds','customerId','customerIds',
                          'supplierId','supplierIds','agentId','areaId','mainDealerId','expenseId','incomeId','paymentMethodId','storeId',
                          'itemId','accountId',...(reportName==='AccountStatementDetails-Analytical-ar'?['id']:[]),'code','fromCode','toCode','fromDate','toDate','dateFrom','dateTo',
                          ...(reportName==='ConcreteReservationsReport-ar'?
                            ['projectId','reservationFromDate','reservationToDate','deliveryFromDate','deliveryToDate']:[]),
                          'groupBy','isDetailed','isTotal'];
                        const shape=v=>({kind:v===null?'null':Array.isArray(v)?'array':typeof v,
                          keys:v&&typeof v==='object'&&!Array.isArray(v)?Object.keys(v):[],
                          identity:v&&typeof v==='object'&&!Array.isArray(v)?Object.fromEntries(
                            ['id','value','key','dealerId','customerId','supplierId'].filter(k=>Object.hasOwn(v,k))
                              .filter(k=>v[k]==null||['string','number','boolean'].includes(typeof v[k]))
                              .map(k=>[k,v[k]])):null});
                        return {reportName:u.searchParams.get('reportName'),parameterKeys:Object.keys(p),
                          filterShapes:Object.fromEntries(allowed.filter(k=>Object.hasOwn(p,k)).map(k=>[k,shape(p[k])])),
                          filters:Object.fromEntries(allowed.filter(k=>Object.hasOwn(p,k)).map(k=>[k,p[k]])
                            .filter(([k,v])=>v==null||['string','number','boolean'].includes(typeof v)||
                              Array.isArray(v)&&v.every(x=>['string','number','boolean'].includes(typeof x))))};
                        """);
    }
}

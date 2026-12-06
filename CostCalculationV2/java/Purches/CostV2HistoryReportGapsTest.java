package Purches;

import Invoice.SalesProfitReport;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import TestSupport.ReportTableAssertions;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.json.JSONObject;
import org.testng.annotations.*;

/** Reconcile actual report rows after an owned historical price change or middle receipt deletion. */
public final class CostV2HistoryReportGapsTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] missing()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(String id:List.of("CV2-203","CV2-204"))
            for(var policy:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"history-reports-"+id,"history-reports-final"))
                rows.add(new Object[]{policy[0],id});
        return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="missing",groups={"cost-v2","historical-report-reconciliation"})
    public void reportsReconcileAfterHistoricalPurchaseMutation(String policy,String id)throws Exception{
        CostV2OwnedCase.run(this,policy,"history-reports-"+id,c->{
            c.result.put("caseIds",List.of(id));boolean deletion=id.equals("CV2-204");
            var item=c.item("history-report",0,0);var today=LocalDate.now(ZoneId.of("Africa/Cairo"));var p=new CostV2PurchaseGaps(c);
            var first=p.create(item,"10","10",today.minusDays(3));
            PurchaseTestData.Record middle=deletion?p.create(item,"10","50",today.minusDays(2)):null;
            var last=p.create(item,"10","30",today.minusDays(1));
            c.result.put("purchaseReportControls",List.of(reference(c.data.read(first)),reference(c.data.read(last))));
            var sales=CostV2GapCasesTest.flow(c,item);var sale=sales.sell("4");
            if(deletion){c.result.put("deletedSourceReference",reference(c.data.read(middle)));p.delete(middle);c.result.put("deletedPurchaseId",middle.id());}
            else if(!p.editPrice(first,item,"20")){
                c.steps.add(new LinkedHashMap<>(Map.of("phase","historical-edit-unavailable","caseIds",List.of(id),"status","Blocked",
                        "reason","Native historical purchase edit unavailable; no service update")));c.persist();return;
            }
            String cost=policy.equals("LastPrice")?"30":deletion?"20":"25";
            String cogs=policy.equals("LastPrice")?"120":deletion?"80":"100";
            String profit=policy.equals("LastPrice")?"280":deletion?"320":"300";
            String inventory=policy.equals("LastPrice")?"480":deletion?"320":"400";
            var saved=sales.readOwned(sale);c.result.put("saleAfterMutation",saved);
            c.snapshot(item,1,"stock-after-history-mutation","16",cost,id);
            for(String report:deletion?List.of("movements","profit","valuation","detail"):List.of("movements","profit","valuation")){
                var evidence=new LinkedHashMap<String,Object>();evidence.put("phase","history-"+report);evidence.put("caseIds",List.of(id));
                try{
                    verifyReport(c,item,saved,report,deletion?"400":"500",cogs,profit,cost,inventory);
                    evidence.put("numericalStatus","Matched");
                }catch(AssertionError mismatch){
                    evidence.put("numericalStatus","Mismatch");evidence.put("assertion",mismatch.getMessage());
                    c.differences.add(id+" "+report+" disagrees after historical mutation");
                }
                c.steps.add(evidence);c.persist();
            }
            c.snapshot(item,1,"history-reports-final","16",cost,id);
        });
    }
    private static void verifyReport(CostV2OwnedCase c,PurchaseTestData.Record item,Map<String,Object> sale,String kind,
            String purchases,String cogs,String profit,String cost,String inventory)throws Exception{
        try(var page=new ReportCataloguePage(c.driver)){
            switch(kind){
                case "profit"->{var report=SalesProfitReport.INVOICE;page.open("sales-reports","تقارير المبيعات",report.title(),report.key());page.choose("العميل",c.data.customer().name());page.show("استعراض");}
                case "movements"->{page.open("items-reports","تقارير الأصناف","تقرير اجمالي الحركات علي الأصناف","itemTransactionsTotalsReport");page.choose("المخزن",c.data.store(1).name());page.show("استعراض");}
                case "valuation"->{page.open("items-reports","تقارير الأصناف","تقرير تقييم المخزن","storeEvalutionReport");page.choose("المخزن",c.data.store(1).name());page.show("استعراض تقييم المخزن بسعر التكلفة");}
                case "detail"->{page.open("items-reports","تقارير الأصناف","تقرير حركة الأصناف تفصيلي","itemTransactionsDetailsReport");page.choose("المخزن",c.data.store(1).name());page.show("استعراض");}
                default->throw new IllegalArgumentException("Unknown history report");
            }
            var cells=page.cells();var captured=cells.stream().map(v->Map.of("text",v.text(),"x",v.x(),"y",v.y(),"width",v.width(),"height",v.height(),"page",v.page())).toList();
            Files.writeString(c.output.resolve("history-"+kind+"-cells.json"),new JSONObject(Map.of("filters",page.requestedFilters(),"cells",captured,"renderingErrors",page.renderingErrors())).toString(2));
            if(kind.equals("profit")){
                SalesProfitReport.INVOICE.verify(cells,new SalesProfitReport.Sale(sale.get("code").toString(),sale.get("transactionDate").toString().substring(0,10),
                        c.data.customer().name(),item.name(),item.values().get("mainUnitBarcode").toString()),cogs,profit,java.util.Optional.of("400"));
            }else if(kind.equals("detail")){
                ReportTableAssertions.labeledText(cells,"الصنف",item.name());
                for(var value:(List<?>)c.result.get("purchaseReportControls")){
                    var control=(Map<?,?>)value;
                    ReportTableAssertions.row(cells,control.get("code").toString(),"رقم الحركة","تاريخ الحركة",control.get("date").toString());
                }
                var deleted=(Map<?,?>)c.result.get("deletedSourceReference");
                ReportTableAssertions.excludesRow(cells,deleted.get("code").toString(),"رقم الحركة","تاريخ الحركة",deleted.get("date").toString());
            }else{
                var row=ReportTableAssertions.row(cells,item.name(),"الصنف");
                if(kind.equals("valuation")){
                    ReportTableAssertions.amount(cells,row,"رصيد","16");ReportTableAssertions.amount(cells,row,"تكلفة",cost);
                    ReportTableAssertions.amount(cells,row,"اجمالي تكلفه",inventory);
                }else{
                    ReportTableAssertions.amount(cells,row,"كمية المشتريات","20");ReportTableAssertions.amount(cells,row,"قيمة المشتريات",purchases);
                    ReportTableAssertions.amount(cells,row,"كمية المبيعات","4");ReportTableAssertions.amount(cells,row,"قيمةالمبيعات","400");
                }
            }
        }
    }
    private static Map<String,String> reference(Map<String,Object> document){
        return Map.of("id",document.get("id").toString(),"code",document.get("code").toString(),"date",document.get("transactionDate").toString().substring(0,10));
    }
}

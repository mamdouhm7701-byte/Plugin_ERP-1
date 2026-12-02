package Purches;

import Invoice.SalesProfitReport;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import TestSupport.ReportTableAssertions;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.json.JSONObject;
import org.testng.annotations.*;

/** Missing profit and historical-balance reconciliation, with actual rendered cells and filters. */
public final class CostV2ReportGapsTest {
    @DataProvider public Object[][] missing()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(String id:List.of("CV2-199","CV2-201"))
            for(var policy:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"report-"+id,"report-final-stock"))
                rows.add(new Object[]{policy[0],id});
        return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="missing",groups={"cost-v2","cost-report-reconciliation"})
    public void profitAndHistoricalBalanceMatchIndependentAmounts(String policy,String id)throws Exception{
        CostV2OwnedCase.run(policy,"report-"+id,c->{
            c.result.put("caseIds",List.of(id));boolean historical=id.equals("CV2-201");
            var item=c.item("report-"+id,historical?0:100,historical?0:10);var today=LocalDate.now(ZoneId.of("Africa/Cairo"));
            if(historical)new CostV2PurchaseGaps(c).create(item,"100","10",today.minusDays(2));
            var sales=CostV2GapCasesTest.flow(c,item);var sale=sales.sell(historical?"20":"4");var saved=sales.readOwned(sale);
            c.result.put("savedSale",saved);c.snapshot(item,1,"current-stock-before-report",historical?"80":"96","10",id);
            try(var report=new ReportCataloguePage(c.driver)){
                if(historical){
                    report.open("items-reports","تقارير الأصناف","تقرير رصيد المخزن","storeBalanceReport");
                    report.choose("المخزن",c.data.store(1).name());report.period(today.minusDays(2).toString(),today.minusDays(1).toString());
                    report.show("استعراض");
                }else{
                    var kind=SalesProfitReport.INVOICE;report.open("sales-reports","تقارير المبيعات",kind.title(),kind.key());
                    report.choose("العميل",c.data.customer().name());report.show("استعراض");
                }
                var cells=report.cells();var filters=report.requestedFilters();
                var cellEvidence=cells.stream().map(v->Map.of("text",v.text(),"x",v.x(),"y",v.y(),"width",v.width(),"height",v.height(),"page",v.page())).toList();
                Files.writeString(c.output.resolve("report-cells.json"),new JSONObject(Map.of("filters",filters,"cells",cellEvidence,"renderingErrors",report.renderingErrors())).toString(2));
                c.result.put("reportFilters",filters);c.persist();
                boolean matched=true;
                try{if(historical){
                    var row=ReportTableAssertions.row(cells,item.name(),"الصنف");
                    ReportTableAssertions.amount(cells,row,"رصيد اخر الفترة","100");
                }else{
                    var facts=new SalesProfitReport.Sale(saved.get("code").toString(),saved.get("transactionDate").toString().substring(0,10),
                            c.data.customer().name(),item.name(),item.values().get("mainUnitBarcode").toString());
                    SalesProfitReport.INVOICE.verify(cells,facts,"40","360",java.util.Optional.of("400"));
                }}catch(AssertionError mismatch){matched=false;c.differences.add(id+" rendered report failed independent reconciliation");c.result.put("reportMismatch",mismatch.getMessage());}
                c.steps.add(new LinkedHashMap<>(Map.of("phase","report-reconciled","caseIds",List.of(id),"numericalStatus",matched?"Matched":"Mismatch",
                        "expected",historical?"Historical closing quantity100; current quantity80":"Revenue400, COGS40, profit360; tax excluded from revenue comparison")));
                c.persist();
            }
            c.snapshot(item,1,"report-final-stock",historical?"80":"96","10",id);
        });
    }
}

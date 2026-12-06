package Purches;

import Invoice.SalesProfitReport;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import TestSupport.ReportTableAssertions;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.json.JSONObject;
import org.testng.annotations.*;
import org.testng.Assert;

/** Missing profit and historical-balance reconciliation, with actual rendered cells and filters. */
public final class CostV2ReportGapsTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] itemCard()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"item-card-movement-reconciliation","item-card-reconciliation-final");
    }
    @Test(dataProvider="itemCard",groups={"cost-v2","item-card-movement-reconciliation"})
    public void nativeItemCostAndDetailedMovementsMatchOwnedPurchaseAndSale(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"item-card-movement-reconciliation",c->{
            String id="CV2-198";c.result.put("caseIds",List.of(id));var item=c.item("item-card-movement",0,0);
            var day=LocalDate.now(ZoneId.of("Africa/Cairo"));var purchase=new CostV2PurchaseGaps(c).create(item,"10","10",day);
            var sales=CostV2GapCasesTest.flow(c,item);var sale=sales.sell("4");var bought=c.data.read(purchase);var sold=sales.readOwned(sale);
            c.result.put("sourcePurchase",bought);c.result.put("sourceSale",sold);
            for(var saved:List.of(bought,sold)){
                var line=(Map<?,?>)((List<?>)saved.get("lines")).getFirst();Assert.assertEquals(line.get("itemId"),item.id());
                Assert.assertEquals(line.get("unitId"),c.data.unit(1).id(),"Both source documents must use the same owned base unit");
            }
            c.snapshot(item,1,"before-item-card-and-reports","6","10",id);
            var card=CostV2NativeItemCost.open(c,item,"movement-reconciliation-item-card");
            Assert.assertEquals(Plugin_ERP.Util.DecimalAmountComparison.decimal(card.displayedCost()).compareTo(new java.math.BigDecimal("10")),0);
            try(var report=new ReportCataloguePage(c.driver)){
                report.open("items-reports","تقارير الأصناف","تقرير حركة الأصناف تفصيلي","itemTransactionsDetailsReport");
                report.choose("المخزن",c.data.store(1).name());report.period(day.toString(),day.toString());report.show("استعراض");
                var cells=report.cells();Files.writeString(c.output.resolve("item-card-movement-cells.json"),new JSONObject(Map.of(
                        "filters",report.requestedFilters(),"cells",cells.stream().map(v->Map.of("text",v.text(),"x",v.x(),"y",v.y(),"width",v.width(),"height",v.height(),"page",v.page())).toList())).toString(2));
                ReportTableAssertions.labeledText(cells,"الصنف",item.name());
                var purchaseRow=ReportTableAssertions.row(cells,bought.get("code").toString(),"رقم الحركة","نوع الحركة","مشتريات");
                ReportTableAssertions.text(cells,purchaseRow,"تاريخ الحركة",bought.get("transactionDate").toString().substring(0,10));
                ReportTableAssertions.amount(cells,purchaseRow,"الوارد","10");ReportTableAssertions.amount(cells,purchaseRow,"الصادر","0");
                var saleRow=ReportTableAssertions.row(cells,sold.get("code").toString(),"رقم الحركة","نوع الحركة","مبيعات");
                ReportTableAssertions.text(cells,saleRow,"تاريخ الحركة",sold.get("transactionDate").toString().substring(0,10));
                ReportTableAssertions.amount(cells,saleRow,"الوارد","0");ReportTableAssertions.amount(cells,saleRow,"الصادر","-4");
                ReportTableAssertions.amount(cells,saleRow,"الرصيد الحالي","6");
            }
            c.snapshot(item,1,"after-item-card-and-reports","6","10",id);
            var balance=card.fields().entrySet().stream().filter(e->Set.of("الرصيدالحالي","الرصيدالحالى").contains(e.getKey().replaceAll("\\s+","").replace("ـ",""))).toList();
            boolean nativeBalance=balance.size()==1;
            if(nativeBalance)Assert.assertEquals(Plugin_ERP.Util.DecimalAmountComparison.decimal(balance.getFirst().getValue()).compareTo(new java.math.BigDecimal("6")),0);
            var end=new LinkedHashMap<String,Object>();end.put("phase","item-card-reconciliation-final");end.put("caseIds",List.of(id));
            end.put("numericalStatus",nativeBalance?"Matched":"Observed");
            if(!nativeBalance){end.put("status","Blocked");end.put("reason","Native cost and detailed purchase/sale movements qualified; no unique labelled native current-balance field on item card. API balance6 is not presented as native card balance coverage.");}
            c.steps.add(end);c.persist();
        });
    }
    @DataProvider public Object[][] missing()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(String id:List.of("CV2-199","CV2-201"))
            for(var policy:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"report-"+id,"report-final-stock"))
                rows.add(new Object[]{policy[0],id});
        return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="missing",groups={"cost-v2","cost-report-reconciliation"})
    public void profitAndHistoricalBalanceMatchIndependentAmounts(String policy,String id)throws Exception{
        CostV2OwnedCase.run(this,policy,"report-"+id,c->{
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

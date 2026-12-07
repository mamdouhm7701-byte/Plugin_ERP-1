package Purches;

import Invoice.CostV2SalesEdits;
import Invoice.SalesWorkflow;
import TestSupport.WorkflowEntity;
import java.time.*;
import java.util.*;
import org.testng.annotations.*;

/** Remaining checklist IDs selected independently of completed smoke and compound journeys. */
public final class CostV2RemainingCasesTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] policies(java.lang.reflect.Method method)throws Exception {
        String[] scope=switch(method.getName()) {
            case "editSaleQuantityPriceDatesAndDelete"->new String[]{"sales-edits","sale-service-deleted"};
            case "latestPurchaseQuantityPriceAndLines"->new String[]{"latest-purchase","remove-line-b"};
            case "chainedTransfersReturnAndReverse"->new String[]{"chained-transfers","delete-first-store3"};
            case "rejectedPurchaseInputsPreserveCostAndStock"->new String[]{"purchase-inputs","mixed-valid-invalid-valid-line-atomic"};
            case "returnQuantityCumulativeFullAndDeletion"->new String[]{"return-mutations","full-return-service-deleted"};
            case "fractionalAndFreePurchase"->new String[]{"fractional-free","free-inward"};
            default->throw new IllegalArgumentException("Unknown remaining cost lifecycle");
        };
        return CostV2ExecutionIndex.pending(java.nio.file.Path.of("CostCalculationV2/evidence"),scope[0],scope[1]);
    }

    @Test(dataProvider="policies",groups={"cost-v2","sales-cost-lifecycle"})
    public void editSaleQuantityPriceDatesAndDelete(String policy) throws Exception {
        CostV2OwnedCase.run(this,policy,"sales-edits",c->{
            c.result.put("caseIds",List.of("CV2-038","CV2-039","CV2-040","CV2-041","CV2-089","CV2-090"));
            var item=c.item("sales-edits",100,10);var control=c.item("control",17,7);
            Object controlBefore=c.data.read(control).get("stores");
            var flow=new SalesWorkflow(c.driver,ref(item),ref(c.data.store(1)),ref(c.data.customer()),ref(c.data.agent(false)));
            c.dependencies.add(flow);
            var sale=flow.sell("4");
            var edits=new CostV2SalesEdits(c.driver,flow,item.name());
            var stored=edits.edit(sale,"quantity","6");
            if(Boolean.TRUE.equals(stored.get("costEditBlocked"))) {
                c.result.put("nativeEditRestriction",stored);
                c.steps.add(new LinkedHashMap<>(Map.of("phase","native-invoice-readonly","caseIds",
                        List.of("CV2-038","CV2-039","CV2-040","CV2-089","CV2-090"),"status","Blocked",
                        "reason","Saved invoice form has no native Save action; quantity and price are read-only")));
                // A fixture cleanup DELETE is not a supported native business deletion.
                var persisted=flow.readOwned(sale);c.result.put("unchangedReadonlySale",persisted);
                saleCost(c,persisted,"4","10","CV2-040");
                c.snapshot(item,1,"readonly-sale-preserves-stock","96","10","CV2-040");
                c.steps.add(new LinkedHashMap<>(Map.of("phase","native-sale-delete-unqualified","caseIds",List.of("CV2-041"),
                        "status","Blocked","reason","No native invoice delete was qualified; original owner cleanup is separate and is not used as a business reversal test")));
                c.result.put("deletionMode","Not executed as business action; original owned cleanup runs after case observation");c.persist();return;
            }
            c.result.put("quantityEditedSale",stored);c.snapshot(item,1,"sale-quantity-edit","94","10","CV2-040");
            saleCost(c,stored,"6","10","CV2-040");
            stored=edits.edit(sale,"price","125");c.result.put("priceEditedSale",stored);
            c.snapshot(item,1,"sale-price-only","94","10","CV2-089");saleCost(c,stored,"6","10","CV2-089");
            LocalDate today=LocalDate.now(ZoneId.of("Africa/Cairo"));
            stored=edits.edit(sale,"date",today.minusDays(2).toString());c.result.put("backdatedSale",stored);
            c.snapshot(item,1,"sale-backdated","94","10","CV2-038","CV2-090");saleCost(c,stored,"6","10","CV2-038","CV2-090");
            stored=edits.edit(sale,"date",today.toString());c.result.put("currentDateSale",stored);
            c.snapshot(item,1,"sale-date-restored","94","10","CV2-039");saleCost(c,stored,"6","10","CV2-039");
            flow.close();c.dependencies.remove(flow);
            c.result.put("deletionMode","Existing owned service cleanup; native UI delete not qualified by this phase");
            c.snapshot(item,1,"sale-service-deleted","100","10","CV2-041");
            org.testng.Assert.assertEquals(c.data.read(control).get("stores"),controlBefore);
        });
    }

    @Test(dataProvider="policies",groups={"cost-v2","latest-purchase-mutations"})
    public void latestPurchaseQuantityPriceAndLines(String policy)throws Exception {
        CostV2OwnedCase.run(this,policy,"latest-purchase",c->new CostV2LatestPurchase(c).execute());
    }

    @Test(dataProvider="policies",groups={"cost-v2","chained-transfers"})
    public void chainedTransfersReturnAndReverse(String policy)throws Exception {
        CostV2OwnedCase.run(this,policy,"chained-transfers",CostV2ChainedTransfers::execute);
    }

    @Test(dataProvider="policies",groups={"cost-v2","purchase-negative-input"})
    public void rejectedPurchaseInputsPreserveCostAndStock(String policy)throws Exception {
        CostV2OwnedCase.run(this,policy,"purchase-inputs",c->new CostV2PurchaseBoundaries(c).execute());
    }

    @Test(dataProvider="policies",groups={"cost-v2","return-quantity-lifecycle"})
    public void returnQuantityCumulativeFullAndDeletion(String policy)throws Exception {
        CostV2OwnedCase.run(this,policy,"return-mutations",c->{
            c.result.put("caseIds",List.of("CV2-045","CV2-046","CV2-098","CV2-099"));
            var item=c.item("return-mutations",100,10);
            var source=new SalesWorkflow(c.driver,ref(item),ref(c.data.store(1)),ref(c.data.customer()),ref(c.data.agent(false)));
            c.dependencies.add(source);var sale=source.sell("10");
            var first=new SalesWorkflow(c.driver,ref(item),ref(c.data.store(1)),ref(c.data.customer()),ref(c.data.agent(false)));
            c.dependencies.add(first);var returned=first.returnPart(sale,"4");
            var edited=new CostV2SalesEdits(c.driver,first,item.name()).edit(returned,"quantity","6");
            boolean blocked=Boolean.TRUE.equals(edited.get("costEditBlocked"));
            if(blocked){c.steps.add(new LinkedHashMap<>(Map.of("phase","return-quantity-readonly","caseIds",List.of("CV2-045"),"status","Blocked")));c.persist();}
            else {c.result.put("editedReturn",edited);c.snapshot(item,1,"return-quantity-edit","96","10","CV2-045");saleCost(c,edited,"6","10","CV2-045");}
            var second=new SalesWorkflow(c.driver,ref(item),ref(c.data.store(1)),ref(c.data.customer()),ref(c.data.agent(false)));
            c.dependencies.add(second);var other=second.returnPart(sale,blocked?"6":"4");
            c.result.put("cumulativeReturn",second.readOwned(other));c.snapshot(item,1,"two-partial-returns-total-sold","100","10","CV2-099");
            second.close();c.dependencies.remove(second);first.close();c.dependencies.remove(first);
            c.result.put("returnDeletionMode","Owned service deletion; UI delete remains unqualified");
            c.snapshot(item,1,"partial-returns-service-deleted","90","10","CV2-046");
            var full=new SalesWorkflow(c.driver,ref(item),ref(c.data.store(1)),ref(c.data.customer()),ref(c.data.agent(false)));
            c.dependencies.add(full);var fullDocument=full.returnPart(sale,"10");c.result.put("fullReturn",full.readOwned(fullDocument));
            c.snapshot(item,1,"full-return","100","10","CV2-098");saleCost(c,full.readOwned(fullDocument),"10","10","CV2-098");
            full.close();c.dependencies.remove(full);c.snapshot(item,1,"full-return-service-deleted","90","10","CV2-046");
        });
    }

    @Test(dataProvider="policies",groups={"cost-v2","purchase-cost-boundaries"})
    public void fractionalAndFreePurchase(String policy)throws Exception {
        CostV2OwnedCase.run(this,policy,"fractional-free",c->{
            c.result.put("caseIds",List.of("CV2-075","CV2-208"));
            c.result.put("freeAverageRule","OWNER-CONFIRMED-20261207: opening100@10 plus10@0 leaves110 units/value1000, average9.090909 at6decimals");
            var fraction=c.item("fractional",0,0);var free=c.item("free",100,10);
            var page=new Plugin_ERP.System_Modules.Login.purches.PurchaseModulePage(c.driver);
            String suffix=java.util.UUID.randomUUID().toString().substring(0,12);
            var purchase=new CostV2PurchaseLifecycle();
            var fractional=purchase.openingFollowUp(page,c.data,fraction,"QA-PU-fraction-"+suffix,c.output,"1.25","20");
            c.result.put("fractionalInvoice",c.data.read(fractional));
            c.snapshot(fraction,1,"fractional-inward","1.25","20","CV2-208");
            var originalZeroPrice=CostScenarioSettings.apply(c.driver,c.data::call,Map.of("allowZeroItemPrice",true),c.output.resolve("free-price-enabled.json"));
            try{
                var gift=purchase.openingFollowUp(page,c.data,free,"QA-PU-free-"+suffix,c.output,"10","0");
                c.result.put("freeInvoice",c.data.read(gift));
            String expected=CostCalculationV2.CostOracle.openingReference(policy.equals("LastPrice")
                    ?CostCalculationV2.CostOracle.Policy.LAST_PRICE:CostCalculationV2.CostOracle.Policy.AVERAGE,
                    new java.math.BigDecimal("100"),java.math.BigDecimal.TEN,new java.math.BigDecimal("10"),
                    java.math.BigDecimal.ZERO,java.math.BigDecimal.ZERO).displayedUnitCost().toPlainString();
            c.snapshot(free,1,"free-inward","110",expected,"CV2-075");
            var card=new Plugin_ERP.System_Modules.Login.Products.AddProductsPage(c.driver);
            card.prOpen(Plugin_ERP.Enums.Pages.ADDITEM);card.prSearch(free.name());card.prWaitRow(free.name());card.prEdit(free.name());
            Object nativeCard=new org.openqa.selenium.support.ui.WebDriverWait(c.driver,Duration.ofSeconds(30)).until(d->
                    Plugin_ERP.Util.VueComponentAccess.execute(d,"""
                    const vm=erpVue.root()?.$router?.currentRoute?.matched?.at(-1)?.instances?.default;
                    const item=vm?.selectedItem;if(item?.id!==arguments[0])return null;
                    const stock=item.stores?.find(s=>s.storeId===arguments[1]);
                    return stock?{itemId:item.id,storeId:stock.storeId,currentBalance:stock.currentBalance,
                      openingBalance:stock.openingBalance,costPrice:stock.costPrice}:null;
                    """,free.id(),c.data.store(1).id()));
            c.result.put("freePurchaseNativeItemCard",nativeCard);
            var stockRows=c.driver.findElements(org.openqa.selenium.By.xpath("//form//tr[.//td[contains(normalize-space(),'"+c.data.store(1).name()+"')]]"))
                    .stream().filter(org.openqa.selenium.WebElement::isDisplayed).toList();
            if(stockRows.size()==1){new org.openqa.selenium.interactions.Actions(c.driver).scrollToElement(stockRows.getFirst()).perform();
                c.result.put("freePurchaseNativeStockRow",stockRows.getFirst().getText());}
            Plugin_ERP.Util.ScreenShotsUtils.takeScreenShot(c.driver,"CV2-075-free-purchase-native-cost");
            c.snapshot(free,1,"free-purchase-after-native-readback","110",expected,"CV2-075");c.persist();
            }finally{
                CostScenarioSettings.apply(c.driver,c.data::call,originalZeroPrice,c.output.resolve("free-price-restored.json"));
            }
        });
    }

    private static void saleCost(CostV2OwnedCase c,Map<String,Object> stored,String quantity,String cost,String... ids)throws Exception {
        var line=(Map<?,?>)((List<?>)stored.get("lines")).getFirst();
        var actual=CostV2OwnedCase.number(line.get("costPrice")).multiply(CostV2OwnedCase.number(line.get("quantity")));
        var expected=CostV2OwnedCase.number(quantity).multiply(CostV2OwnedCase.number(cost));
        var row=new LinkedHashMap<String,Object>();c.steps.add(row);row.put("phase","saved-sale-cost");row.put("caseIds",List.of(ids));
        row.put("expectedCOGS",expected);row.put("actualCOGS",actual);row.put("documentId",stored.get("id"));
        row.put("numericalStatus",actual.compareTo(expected)==0?"Matched":"Mismatch");
        if(actual.compareTo(expected)!=0)c.differences.add("Saved sale COGS for "+String.join(",",ids));c.persist();
    }
    private static WorkflowEntity ref(PurchaseTestData.Record r){return new WorkflowEntity(r.id(),r.name());}
}

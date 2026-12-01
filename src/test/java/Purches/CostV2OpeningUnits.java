package Purches;

import CostCalculationV2.CostOracle;
import Invoice.SalesWorkflow;
import StoreTest.CostV2OpeningVoucherWorkflow;
import Plugin_ERP.System_Modules.Login.purches.PurchaseModulePage;
import TestSupport.WorkflowEntity;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.json.JSONObject;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;

/** Compare native master base units and a receiving voucher entered in a 10:1 secondary unit. */
final class CostV2OpeningUnits implements AutoCloseable {
    private final WebDriver driver;
    private final PurchaseTestData data;
    private final PurchaseTestData.Record master, store;
    private final Path output;
    private final List<String> differences;
    private final List<SalesWorkflow> sales=new ArrayList<>();
    private CostV2OpeningVoucherWorkflow voucher;

    CostV2OpeningUnits(WebDriver driver,PurchaseTestData data,PurchaseTestData.Record master,
            PurchaseTestData.Record store,Path output,List<String> differences) {
        this.driver=driver;this.data=data;this.master=master;this.store=store;
        this.output=output;this.differences=differences;
    }

    @SuppressWarnings("unchecked")
    Map<String,Object> execute(String policy,CostV2OpeningPaired.Checkpoint checkpoint,
            CostV2OpeningPaired.Valuation valuation) throws Exception {
        var result=new LinkedHashMap<String,Object>();var movements=new ArrayList<Map<String,Object>>();
        result.put("caseId","COST-V2-OPEN-13");result.put("movements",movements);
        result.put("variant","OPEN-PURCHASE-SALE");
        result.put("inverseUnitRestriction","Published native addUnitToItem requires conversionRate>1; no reciprocal0.1 conversion is configured");
        result.put("conversion", "1 secondary carton = 10 normalized pieces; each item retains its own main-unit basis");
        try {
            var carton=data.unit(2);
            var cartonMaster=CostV2NativeMasterOpening.create(driver,data,master.name()+"-carton",UUID.randomUUID().toString().substring(0,12),
                    store,result,new CostV2NativeMasterOpening.Opening("10","100",carton),
                    page -> {});
            checkpoint.read(cartonMaster,"after-uom-carton-master-opening","10","100");
            var recipe=new PurchaseFixtureDefinitions(data).itemValues();var source=data.read(master);
            for(var key:new ArrayList<>(recipe.keySet()))
                if(!Set.of("stores","mainUnitBarcode","subUnits").contains(key) && source.containsKey(key))recipe.put(key,source.get(key));
            ((List<Map<String,Object>>)recipe.get("stores")).forEach(row -> {row.put("openingBalance",0);row.put("costPrice",0);});
            recipe.put("subUnits",List.of(PurchaseTestData.fields("unitId",carton.id(),"conversionRate",10,
                    "barcode","CV2C"+UUID.randomUUID().toString().replace("-",""),"salesPrice",1000,"minSalesPrice",900,"maxSalesPrice",1100)));
            var received=data.fixture("uom-v","Items",recipe);
            var agent=data.agent();
            voucher=new CostV2OpeningVoucherWorkflow(driver,entity(received),entity(store),entity(agent),output);
            checkpoint.read(received,"before-uom-voucher-opening","0","0");
            var document=voucher.create("10","100",LocalDate.now(ZoneId.of("Africa/Cairo")),carton.name());
            result.put("openingVoucher",document.values());
            var incoming=((List<Map<String,Object>>)document.values().get("lines")).getFirst();
            Assert.assertEquals(incoming.get("unitId"),carton.id(),"Selected secondary unit must persist");
            if(incoming.get("unitConversionRate")==null || decimal(incoming.get("unitConversionRate")).compareTo(BigDecimal.TEN)!=0)
                differences.add("UOM receiving conversion rate differs from native configured factor10");
            checkpoint.read(received,"after-uom-voucher-opening","100","10");
            var items=List.of(master,cartonMaster,received);
            for(var item:items) {
                boolean cartonBasis=item==cartonMaster;
                String path=item==master?"master-pieces":cartonBasis?"master-cartons":"voucher-cartons";
                var otherBefore=new LinkedHashMap<String,Object>();
                for(var other:items)if(other!=item)otherBefore.put(other.name(),data.read(other).get("stores"));
                var reference=CostOracle.openingReference(policy.equals("LastPrice")?CostOracle.Policy.LAST_PRICE:CostOracle.Policy.AVERAGE,
                        new BigDecimal(cartonBasis?"10":"100"),new BigDecimal(cartonBasis?"100":"10"),
                        new BigDecimal(cartonBasis?"5":"50"),new BigDecimal(cartonBasis?"200":"20"),new BigDecimal(cartonBasis?"3":"30"));
                var movement=new LinkedHashMap<String,Object>();movements.add(movement);movement.put("path",path);
                movement.put("expected",Map.of("quantity",reference.quantity(),"unitCost",reference.displayedUnitCost(),"COGS",reference.saleCost(),"inventoryValue",reference.inventoryValue()));
                checkpoint.read(item,"before-uom-"+path+"-purchase",cartonBasis?"10":"100",cartonBasis?"100":"10");
                Path purchaseOutput=output.resolve("uom-"+path+"-purchase");Files.createDirectories(purchaseOutput);
                var purchase=new CostV2PurchaseLifecycle().openingFollowUp(new PurchaseModulePage(driver),data,item,item.name()+"-uom-purchase",
                        purchaseOutput,cartonBasis?"5":"50",cartonBasis?"200":"20");
                movement.put("purchase",data.read(purchase));
                checkpoint.read(item,"after-uom-"+path+"-purchase",cartonBasis?"15":"150",reference.displayedUnitCost().toPlainString());
                for(var other:items)if(other!=item)Assert.assertEquals(data.read(other).get("stores"),otherBefore.get(other.name()),"UOM purchase changed another item");
                checkpoint.read(item,"before-uom-"+path+"-sale",cartonBasis?"15":"150",reference.displayedUnitCost().toPlainString());
                var workflow=new SalesWorkflow(driver,entity(item),entity(store),entity(data.customer()),entity(data.agent(false)),"COST_V2_TEST-");
                sales.add(workflow);var sold=workflow.sell(cartonBasis?"3":"30");var stored=workflow.readOwned(sold);
                var line=((List<Map<String,Object>>)stored.get("lines")).getFirst();
                BigDecimal cogs=decimal(line.get("costPrice")).multiply(decimal(line.get("quantity")));
                movement.put("sale",stored);movement.put("expectedCOGS",reference.saleCost());movement.put("actualCOGS",cogs);
                if(cogs.setScale(2,java.math.RoundingMode.HALF_UP).compareTo(reference.saleCost())!=0)
                    differences.add("UOM "+path+" saved sale COGS differs from independent normalized reference");
                checkpoint.read(item,"after-uom-"+path+"-sale",reference.quantity().toPlainString(),reference.displayedUnitCost().toPlainString());
                for(var other:items)if(other!=item)Assert.assertEquals(data.read(other).get("stores"),otherBefore.get(other.name()),"UOM sale changed another item");

                Path reportPath=output.resolve("uom-"+path+"-valuation");Files.createDirectories(reportPath);
                var report=new LinkedHashMap<String,Object>();movement.put("valuation",report);
                try {valuation.read(item,reference,reportPath,report);}
                catch(Exception | AssertionError failure) {report.put("failureType",failure.getClass().getName());differences.add("UOM "+path+" valuation failed");}
                Files.writeString(output.resolve("opening-unit-normalization.json"),new JSONObject(result).toString(2));
            }
            result.put("status","Blocked – remaining configuration coverage incomplete");return result;
        } finally {
            result.put("primaryStores",data.read(master).get("stores"));
            Files.writeString(output.resolve("opening-unit-normalization.json"),new JSONObject(result).toString(2));
        }
    }

    private static BigDecimal decimal(Object value) {return new BigDecimal(value.toString());}
    private static WorkflowEntity entity(PurchaseTestData.Record record) {return new WorkflowEntity(record.id(),record.name());}
    @Override public void close() throws Exception {
        Throwable failure=null;
        for(var workflow:sales)try {workflow.close();}catch(Throwable problem){if(failure==null)failure=problem;}
        if(failure!=null)throw new IllegalStateException("UOM sales cleanup incomplete; preserve dependent opening",failure);
        if(voucher!=null)voucher.close();
    }
}

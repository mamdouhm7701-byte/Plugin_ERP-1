package StoreTest;

import java.math.BigDecimal;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import org.json.JSONObject;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;

/** CV2-018: two distinct component costs, output quantity edit and exact reversal. */
final class CostV2MultiComponentManufacturing {
    private final CostV2InventoryLifecycle owner;
    private final Path output;
    private final Map<String,Object> result=new LinkedHashMap<>();
    private final List<Map<String,Object>> steps=new ArrayList<>();
    private final List<String> differences=new ArrayList<>();
    private StoreTestData.Record first,second,product,control;
    private Object controlBefore;

    CostV2MultiComponentManufacturing(CostV2InventoryLifecycle owner,Path output) {
        this.owner=owner;this.output=output;
    }

    void execute(String policy) throws Exception {
        Files.createDirectories(output);
        result.put("caseIds",List.of("CV2-018"));result.put("costPolicy",policy);
        result.put("steps",steps);result.put("differences",differences);
        try {
            first=fixture("raw-a",100,10);second=fixture("raw-b",100,30);
            control=fixture("control",17,7);controlBefore=owner.data.read(control).get("stores");
            var values=values(0,0);
            values.put("isManufacturingItem",true);
            values.put("componentsStoreId",owner.data.store(1).id());
            values.put("components",List.of(component(first,2),component(second,3)));
            product=owner.data.fixture("cost-multi-product","Items",values);
            owner.item=product;
            snapshot("before",0);
            owner.page.smOpen("manufacturing-order/new");
            owner.page.smCapture(owner.marker,owner.data.store(1).id(),product.id());
            owner.page.smChoose("المخزن",owner.data.store(1).name());
            owner.page.smAddPicker(product.name());owner.page.smQuantity(product.name(),"4");
            var document=owner.save(false);result.put("createdDocument",owner.data.read(document));
            snapshot("create",4);
            owner.page.smEdit("manufacturing-order",document.id(),document.name(),product.name());
            owner.page.smCapture(owner.marker,owner.data.store(1).id(),product.id());
            owner.page.smQuantity(product.name(),"5");
            var edited=owner.save(false);Assert.assertEquals(edited.id(),document.id());
            result.put("updatedDocument",owner.data.read(edited));snapshot("update-quantity",5);
            owner.find(document);owner.page.smDeleteOwn(document.name(),true);
            new WebDriverWait(owner.caseDriver(),Duration.ofSeconds(30)).until(d->owner.data.read(document)==null);
            snapshot("delete",0);
            Assert.assertTrue(differences.isEmpty(),String.join("; ",differences));
            result.put("status","Scoped multi-component numerical checks matched");
        } catch(Exception|AssertionError failure) {
            result.put("status","Incomplete or failed; inspect numerical checkpoints");
            result.put("errorType",failure.getClass().getSimpleName());throw failure;
        } finally {
            result.put("cleanup","Owned class cleanup pending; see parent cleanup.json");persist();
        }
    }

    private Map<String,Object> component(StoreTestData.Record raw,int quantity) {
        return StoreTestData.fields("componentId",raw.id(),"unitId",owner.data.unit(1).id(),"requiredQuantity",quantity);
    }

    private StoreTestData.Record fixture(String name,int quantity,int cost) {
        return owner.data.fixture("cost-multi-"+name,"Items",values(quantity,cost));
    }

    private Map<String,Object> values(int quantity,int cost) {
        var values=owner.data.itemValues();
        values.put("stores",List.of(StoreTestData.fields("storeId",owner.data.store(1).id(),
                "openingBalance",quantity,"currentBalance",quantity,"costPrice",cost,
                "isActive",true,"minimumLimit",0,"reorderLimit",0,"itemPlace","QA")));
        return values;
    }

    private void snapshot(String phase,int produced) throws Exception {
        check(first,phase+"-raw-a",100-produced*2,10);
        check(second,phase+"-raw-b",100-produced*3,30);
        check(product,phase+"-product",produced,produced==0?null:110);
        Assert.assertEquals(owner.data.read(control).get("stores"),controlBefore,"Manufacturing changed independent control");
    }

    private void check(StoreTestData.Record item,String phase,int quantity,Integer cost) throws Exception {
        try {
            new WebDriverWait(owner.caseDriver(),Duration.ofSeconds(15)).until(d->{
                var actual=stock(item);
                return number(actual.get("currentBalance")).compareTo(BigDecimal.valueOf(quantity))==0
                        && (cost==null||number(actual.get("costPrice")).compareTo(BigDecimal.valueOf(cost))==0);
            });
        }catch(org.openqa.selenium.TimeoutException mismatch){ /* Preserve actual financial differences. */ }
        var stock=stock(item);var row=new LinkedHashMap<String,Object>();steps.add(row);
        row.put("phase",phase);row.put("item",item.name());row.put("expectedQuantity",quantity);
        row.put("actualQuantity",stock.get("currentBalance"));row.put("expectedUnitCost",cost);
        row.put("actualUnitCost",stock.get("costPrice"));
        row.put("derivedInventoryValue",number(stock.get("currentBalance")).multiply(number(stock.get("costPrice"))));
        if(number(stock.get("currentBalance")).compareTo(BigDecimal.valueOf(quantity))!=0)differences.add(phase+" quantity");
        if(cost!=null&&number(stock.get("costPrice")).compareTo(BigDecimal.valueOf(cost))!=0)differences.add(phase+" cost");
        persist();
    }

    private Map<?,?> stock(StoreTestData.Record item) {
        return ((List<?>)owner.data.read(item).get("stores")).stream().map(v->(Map<?,?>)v)
                .filter(v->owner.data.store(1).id().equals(v.get("storeId"))).findFirst().orElseThrow();
    }
    private static BigDecimal number(Object value){return new BigDecimal(value.toString());}
    private void persist() throws Exception {Files.writeString(output.resolve("result.json"),new JSONObject(result).toString(2));}
}

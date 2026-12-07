package StoreTest;

import java.nio.file.*;
import java.util.*;
import org.json.JSONArray;
import org.testng.Assert;
import org.testng.annotations.Test;
import TestSupport.WorkflowEntity;

public final class CostOwnedReferencesTest {
    private static final String OWNER="12345678-abc.json", SUFFIX="abcdef12-123";
    private static Map<String,Object> row(String endpoint,String id,String name) {
        return Map.of("origin","http://owned","branchId","branch","endpoint",endpoint,"id",id,
                "name",name,"values",Map.of("arabicName",name));
    }
    private static Path setup() throws Exception {
        Path root=Files.createTempDirectory("cost-owner-contract-");Files.createDirectories(root.resolve("purchase-fixtures"));
        Files.writeString(root.resolve("purchase-fixtures").resolve(OWNER),new JSONArray(List.of(
                row("Items","item","COST_V2_TEST-item"),row("Stores","store","COST_V2_TEST-store"))).toString());
        return root;
    }
    private static Map<String,Object> live(StoreTestData.Record r){return Map.of("arabicName",r.name());}
    private static void bind(CostOwnedReferences refs){refs.bind(new WorkflowEntity("item","COST_V2_TEST-item"),
            new WorkflowEntity("store","COST_V2_TEST-store"),CostOwnedReferencesTest::live);}

    @Test public void durableReferencesProveMovementWithoutOwningParents() throws Exception {
        Path root=setup();var refs=new CostOwnedReferences(root,SUFFIX,"http://owned","branch");bind(refs);
        var parents=new CostOwnedReferences(root,SUFFIX,"http://owned","branch").verified(CostOwnedReferencesTest::live);
        var created=new ArrayList<StoreTestData.Record>();
        var values=Map.<String,Object>of("storeId","store","lines",List.of(Map.of("itemId","item","unitId","unit")));
        var movement=new StoreTestData.Record("ManufacturingOrders","movement","COST_V2_TEST-movement",values);
        var stored=new HashMap<>(values);stored.put("notes","");
        Assert.assertFalse(TestSupport.FixtureOwnership.owns("COST_V2_TEST-",Set.of("ManufacturingOrders"),movement,stored,created));
        Assert.assertTrue(TestSupport.FixtureOwnership.owns("COST_V2_TEST-",Set.of("ManufacturingOrders"),movement,stored,parents));
        Assert.assertTrue(created.isEmpty(),"Borrowed masters must never enter deletion list");
        stored.put("lines",List.of(Map.of("itemId","item","unitId","wrong")));
        Assert.assertFalse(TestSupport.FixtureOwnership.owns("COST_V2_TEST-",Set.of("ManufacturingOrders"),movement,stored,parents));
        stored.put("storeId","unrelated");
        Assert.assertFalse(TestSupport.FixtureOwnership.owns("COST_V2_TEST-",Set.of("ManufacturingOrders"),movement,stored,parents));
    }
    @Test public void wrongContextAndLiveIdentityFailClosed() throws Exception {
        Path root=setup();Assert.expectThrows(AssertionError.class,()->bind(new CostOwnedReferences(root,SUFFIX,"http://other","branch")));
        Assert.expectThrows(AssertionError.class,()->bind(new CostOwnedReferences(root,SUFFIX,"http://owned","other")));
        var refs=new CostOwnedReferences(root,SUFFIX,"http://owned","branch");bind(refs);
        Assert.expectThrows(AssertionError.class,()->refs.verified(r->Map.of("arabicName","foreign")));
    }
    @Test public void purchasePrefixNeedsDurableProofAndExactManufacturingIdentity()throws Exception{
        Path root=setup();Path owner=root.resolve("purchase-fixtures").resolve(OWNER);
        Files.writeString(owner,new JSONArray(List.of(row("Items","item","QA-PU-item"),row("Stores","store","QA-PU-store"))).toString());
        var refs=new CostOwnedReferences(root,SUFFIX,"http://owned","branch");
        refs.bind(new WorkflowEntity("item","QA-PU-item"),new WorkflowEntity("store","QA-PU-store"),CostOwnedReferencesTest::live);
        var values=Map.<String,Object>of("storeId","store","lines",List.of(Map.of("itemId","item","unitId","unit")));
        var movement=new StoreTestData.Record("ManufacturingOrders","movement","COST_V2_TEST-movement",values);
        var stored=new HashMap<>(values);stored.put("id","movement");stored.put("notes","");
        Assert.assertTrue(refs.ownsManufacturing(movement,stored,CostOwnedReferencesTest::live));
        stored.put("id","foreign");Assert.assertFalse(refs.ownsManufacturing(movement,stored,CostOwnedReferencesTest::live));
        stored.put("id","movement");stored.put("lines",List.of(Map.of("itemId","item","unitId","wrong")));
        Assert.assertFalse(refs.ownsManufacturing(movement,stored,CostOwnedReferencesTest::live));
        stored.put("lines",values.get("lines"));stored.put("storeId","foreign");
        Assert.assertFalse(refs.ownsManufacturing(movement,stored,CostOwnedReferencesTest::live));
        stored.put("storeId","store");
        Assert.expectThrows(AssertionError.class,()->refs.ownsManufacturing(movement,stored,r->Map.of("arabicName","renamed")));
        Files.writeString(owner,"[]");Assert.expectThrows(AssertionError.class,()->refs.ownsManufacturing(movement,stored,CostOwnedReferencesTest::live));
    }
    @Test public void removedOrChangedOriginalOwnerCannotAuthorizeRecovery() throws Exception {
        Path root=setup();var refs=new CostOwnedReferences(root,SUFFIX,"http://owned","branch");bind(refs);
        Files.writeString(root.resolve("purchase-fixtures").resolve(OWNER),"[]");
        Assert.expectThrows(AssertionError.class,()->refs.verified(CostOwnedReferencesTest::live));
    }
    @Test public void ambiguousOwnerCannotBeBound() throws Exception {
        Path root=setup();Files.copy(root.resolve("purchase-fixtures").resolve(OWNER),root.resolve("purchase-fixtures/87654321-def.json"));
        Assert.expectThrows(AssertionError.class,()->bind(new CostOwnedReferences(root,SUFFIX,"http://owned","branch")));
    }
    @Test public void authorizedMasterEditsPreserveIdentityButRenamingDoesNot() throws Exception {
        Path root=setup();var refs=new CostOwnedReferences(root,SUFFIX,"http://owned","branch");bind(refs);
        var edited=new LinkedHashMap<>(row("Items","item","COST_V2_TEST-item"));edited.put("values",Map.of("components",List.of("new-bom")));
        Path owner=root.resolve("purchase-fixtures").resolve(OWNER);
        Files.writeString(owner,new JSONArray(List.of(edited,row("Stores","store","COST_V2_TEST-store"))).toString());
        Assert.assertEquals(refs.verified(CostOwnedReferencesTest::live).size(),2);
        edited.put("name","COST_V2_TEST-another-item");
        Files.writeString(owner,new JSONArray(List.of(edited,row("Stores","store","COST_V2_TEST-store"))).toString());
        Assert.expectThrows(AssertionError.class,()->refs.verified(CostOwnedReferencesTest::live));
    }
}

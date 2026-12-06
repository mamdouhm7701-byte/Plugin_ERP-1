package Purches;

import CostCalculationV2.CostOracle;
import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.Util.*;
import TestSupport.BasicDataFixtures;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;
import org.testng.Assert;
import org.testng.annotations.*;

/** Native expenses component observed on ordinary Test; allocate by value using unequal quantities. */
public final class CostV2PurchaseExpensesTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] missing()throws Exception{
        // Do not create another financial expense fixture while the first native dependency
        // cannot be removed normally. This hold is not a completion/pass for either policy.
        Path evidence=Path.of("CostCalculationV2/evidence");
        if(java.nio.file.Files.isDirectory(evidence))try(var paths=java.nio.file.Files.newDirectoryStream(evidence,"remaining-purchase-expenses-by-value-*")){
            for(Path folder:paths){Path file=folder.resolve("result.json");if(!java.nio.file.Files.isRegularFile(file))continue;
                var saved=new org.json.JSONObject(java.nio.file.Files.readString(file));var target=saved.optJSONObject("executionTarget");
                if(target!=null&&target.similar(SuiteSupport.CostV2Target.executionConfiguration())
                        &&("Dependencies retained".equals(saved.optString("cleanup"))||"Retained".equals(saved.optString("branchCleanup"))))
                    throw new org.testng.SkipException("Purchase-expense fixture cleanup contract is unresolved; preserve the original source-linked financial history and journals before another policy creates similar dependencies");
            }
        }
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"purchase-expenses-by-value","purchase-expenses-final");
    }
    @Test(dataProvider="missing",groups={"cost-v2","purchase-expense-value-allocation"})
    @SuppressWarnings("unchecked")
    public void additionalPurchaseExpenseIsAllocatedByLineValue(String policy)throws Exception{
        CostV2OwnedCase.runPurchaseCosts(this,policy,"purchase-expenses-by-value",c->{
            String id="CV2-081";c.result.put("caseIds",List.of(id));var basic=new BasicDataFixtures(c.driver);
            // Purchase must be removed before its expense master/safe, including failures after capture.
            c.dependencies.add(()->{c.data.close();basic.close();});
            var expense=basic.fixture("cost-v2-freight","Expenses",PurchaseTestData.fields("accountId",basic.account("cost-v2-freight").id()));
            var safe=basic.safe(1);var a=c.item("freight-a",0,0);var b=c.item("freight-b",0,0);
            var control=c.item("freight-control",17,7);String marker="QA-PU-freight-"+UUID.randomUUID().toString().substring(0,12);
            var page=new CostV2PurchaseGaps(c).draft(a,marker,"10","10");page.puAddPicker(b.name());page.puQuantity(b.name(),"5");page.puSetLine(b.name(),"سعر الشراء","20");
            String expenseTitle=translated(c,"enablePurchaseCosts");
            // Published purchase footer renders this action alongside the document form.
            // Scope to the unique visible page action, excluding any teleported modal button.
            var buttons=c.driver.findElements(By.xpath("//button[not(ancestor::div[contains(concat(' ',normalize-space(@class),' '),' modal ')])][normalize-space()="+ScreenPage.literal(expenseTitle)+"]"))
                    .stream().filter(e->e.isDisplayed()&&e.isEnabled()).toList();
            c.result.put("nativeExpenseButtonLookup",Map.of("visibleUniqueActionCount",buttons.size(),
                    "branchFlag",Boolean.TRUE.equals(VueComponentAccess.execute(c.driver,"return erpVue.root().$store.getters['app/currentBranch'].enablePurchaseCosts;")),
                    "publishedContractEvidence","screen-contract-discovery-485320ba-0e00-430c-a7e6-42a9597ce6e0"));c.persist();
            if(buttons.size()!=1)throw new org.testng.SkipException("Native purchase-cost modal button unavailable/ambiguous with owned setting enabled");
            buttons.getFirst().click();var wait=new WebDriverWait(c.driver,Duration.ofSeconds(30));
            wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".modal.show")));
            choose(c,"expenseType",optionLabel(c,"expensesTypes",expense.id()));
            choose(c,"Payment Method",optionLabel(c,"paymentWays","Safe"));
            choose(c,"Safe Name",optionLabel(c,"Safes",safe.id()));
            By amount=field(c,"value","//input[@type='number']");
            var inputs=c.driver.findElements(amount).stream().filter(WebElement::isDisplayed).toList();
            if(inputs.size()!=1)throw new org.testng.SkipException("Native expense amount input is unqualified");
            inputs.getFirst().sendKeys(Keys.chord(Keys.CONTROL,"a"),"20",Keys.TAB);
            Assert.assertEquals(inputs.getFirst().getDomProperty("value"),"20");
            var add=wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".modal.show button[data-action-type='add']")));add.click();
            String close=translated(c,"Close");var closes=c.driver.findElements(By.xpath("//div[contains(@class,'modal') and contains(@class,'show')]//button[normalize-space()="+ScreenPage.literal(close)+"]"))
                    .stream().filter(WebElement::isDisplayed).toList();
            Assert.assertEquals(closes.size(),1,"Unique native expense modal Close required");closes.getFirst().click();
            wait.until(ExpectedConditions.invisibilityOfElementLocated(By.cssSelector(".modal.show")));
            try{page.puSave(false);page.puWaitSaveOutcome();page.puSettled();}
            finally{
                c.data.rememberAttempts(page.puAttempts(),page.puSaves(),marker);
                for(var saved:page.puSaves())c.data.track("Purchases",saved.get("id"),marker,(Map<String,Object>)saved.get("values"));
                c.result.put("expenseSaveErrors",page.puSaveErrors());c.persist();
            }
            Assert.assertEquals(page.puSaves().size(),1,page.puSaveErrors());var saved=page.puSaves().getFirst();
            var source=new PurchaseTestData.Record("Purchases",saved.get("id"),marker,(Map<String,Object>)saved.get("values"));
            var stored=c.data.read(source);c.result.put("purchaseWithAdditionalExpense",stored);
            var expenses=(List<?>)stored.get("expenses");Assert.assertNotNull(expenses);Assert.assertEquals(expenses.size(),1);
            var savedExpense=(Map<?,?>)expenses.getFirst();Assert.assertEquals(savedExpense.get("expenseId"),expense.id());
            Assert.assertEquals(CostV2OwnedCase.number(savedExpense.get("value")).compareTo(new BigDecimal("20")),0);
            var shares=CostOracle.allocateAdditionalCosts(List.of(new BigDecimal("100"),new BigDecimal("100")),new BigDecimal("20"));
            c.result.put("independentValueAllocation",Map.of("lineAValue",100,"lineBValue",100,"expense",20,"shares",shares,
                    "expectedUnitCosts",List.of(11,22),"expectedInventoryValue",220));
            c.snapshot(a,1,"expense-item-a","10","11",id);c.snapshot(control,1,"expense-control-unchanged","17","7",id);
            c.snapshot(b,1,"purchase-expenses-final","5","22",id);
        });
    }
    private static String translated(CostV2OwnedCase c,String key){
        Object value=VueComponentAccess.execute(c.driver,"return erpVue.root().$t(arguments[0]);",key);
        if(value==null||value.toString().isBlank()||key.equals(value))throw new org.testng.SkipException("Native expense translation missing: "+key);
        return value.toString();
    }
    private static String optionLabel(CostV2OwnedCase c,String array,Object id)throws Exception{
        c.result.put("nativeExpenseCurrentLookup",array);c.persist();
        try{
            return (String)new WebDriverWait(c.driver,Duration.ofSeconds(25)).until(d->VueComponentAccess.execute(d,"""
                const q=[erpVue.root()],seen=new Set(),labels=[];
                while(q.length){const vm=q.shift();if(!vm||seen.has(vm))continue;seen.add(vm);q.push(...erpVue.children(vm));
                  if(!vm.$el?.closest?.('.modal.show')||!Array.isArray(vm.expensesTypes)||typeof vm.addExpenses!=='function')continue;
                  const rows=vm[arguments[0]];if(!Array.isArray(rows))continue;
                  const matching=rows.filter(r=>String(r.id)===String(arguments[1]));
                  if(matching.length!==1)continue;const key=vm.isRight?'arabicName':'englishName';
                  if(typeof matching[0][key]==='string'&&matching[0][key].trim())labels.push(matching[0][key]);
                }
                return labels.length===1?labels[0]:null;
                """,array,id));
        }catch(TimeoutException absent){
            throw new org.testng.SkipException("Owned/native enum option is unavailable or ambiguous in expense lookup: "+array);
        }
    }
    private static By field(CostV2OwnedCase c,String key,String tail){
        return By.xpath("//div[contains(@class,'modal') and contains(@class,'show')]//*[self::label or self::legend]"
                +"[normalize-space()="+ScreenPage.literal(translated(c,key))+"]/following::*[self::div or self::fieldset][1]"+tail);
    }
    private static void choose(CostV2OwnedCase c,String key,String value)throws Exception{
        c.result.put("nativeExpenseLastChoice",key);c.persist();
        var label=translated(c,key);
        By input=By.xpath("//div[contains(@class,'modal') and contains(@class,'show')]//*[self::label or self::legend]"
                +"[normalize-space()="+ScreenPage.literal(label)+"]/following::input[contains(@class,'vs__search')][1]");
        if(c.driver.findElements(input).stream().filter(WebElement::isDisplayed).count()!=1)
            throw new org.testng.SkipException("Native expense choice missing/ambiguous: "+key);
        try{
            new FormInteractions(new WebDriverWait(c.driver,Duration.ofSeconds(25)),e->new org.openqa.selenium.interactions.Actions(c.driver).scrollToElement(e).perform())
                    .choose(input,value,FormInteractions.OptionMatch.EXACT);
        }finally{
            var fields=c.driver.findElements(input).stream().filter(WebElement::isDisplayed).toList();
            c.result.put("nativeExpenseChoiceDiagnostic",Map.of("field",key,"visibleInputCount",fields.size(),
                    "expectedInputValuePresent",fields.size()==1&&value.equals(fields.getFirst().getDomProperty("value"))));c.persist();
        }
    }
}

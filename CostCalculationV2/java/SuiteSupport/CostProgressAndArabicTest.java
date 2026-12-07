package SuiteSupport;

import java.nio.file.*;
import java.util.List;
import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.*;
import Plugin_ERP.Util.Allur.*;
import io.qameta.allure.model.TestResult;

public final class CostProgressAndArabicTest {
    @Test public void progressUsesTheOriginalStudioPreviewDirectory()throws Exception{
        Path folder=Files.createTempDirectory(Files.createDirectories(Path.of("target")),"cost-counts-");
        var oldProgress=System.getProperty("erp.run.progress.dir");var oldPreview=System.getProperty("erp.studio.preview.dir");
        var oldStudio=System.getProperty("erp.react.studio");
        System.clearProperty("erp.run.progress.dir");System.setProperty("erp.studio.preview.dir",folder.toString());System.setProperty("erp.react.studio","true");
        try{
            var suite=new XmlSuite();suite.setName("Counter contract");var test=new XmlTest(suite);test.setName("One family");
            test.setXmlClasses(List.of(new XmlClass(CounterCase.class)));
            try(var progress=new GitHubRunProgress()){
                progress.plan(List.of(suite));
                var state=new JSONObject(Files.readString(folder.resolve("state.json")));
                Assert.assertEquals(state.getInt("totalCases"),1);Assert.assertEquals(state.getInt("remainingCases"),1);
                Assert.assertEquals(Plugin_ERP.Util.LiveBrowserPreview.directory(),folder.toAbsolutePath());
                Assert.assertFalse(Files.exists(folder.resolve("frame.jpg")),"Planning counters alone must not capture a browser");
            }
        }finally{
            restore("erp.run.progress.dir",oldProgress);restore("erp.studio.preview.dir",oldPreview);restore("erp.react.studio",oldStudio);
        }
    }
    private static void restore(String key,String value){if(value==null)System.clearProperty(key);else System.setProperty(key,value);}
    public static final class CounterCase {@Test public void sample(){}}
    @Test public void everyCanonicalCostMethodHasArabicDataStepsAndExpected()throws Exception{
        var methods=new JSONObject(Files.readString(Path.of("CostCalculationV2/catalog.json"))).getJSONArray("entries")
                .getJSONObject(0).getJSONArray("methods");
        for(Object value:methods){
            String[] reference=value.toString().split("#",2);
            String title=ScenarioCaseDescriptions.title(reference[0],reference[1]);
            String html=ScenarioCaseDescriptions.html(reference[0],reference[1]);
            Assert.assertNotNull(title,value.toString());Assert.assertTrue(title.matches("(?s).*\\p{IsArabic}.*"),title);
            Assert.assertNotNull(html);Assert.assertTrue(html.contains("بيانات التجربة")&&html.contains("خطوات التجربة")&&html.contains("النتيجة المطلوبة"));
            Assert.assertTrue(html.contains("دقة مقارنة التكلفة"),value.toString());
            String visible=html.replaceAll("<[^>]+>"," ");
            Assert.assertFalse(visible.matches("(?s).*[A-Za-z].*"),value+": "+visible);
            Assert.assertTrue(html.contains("<ol>")&&html.contains("اعمل إيه؟")&&html.contains("المفروض يحصل إيه؟"));
            Assert.assertFalse(visible.contains("||"));
        }
    }
    @Test public void costAllureResultsUseTheOriginalScenarioReportCatalog(){
        var result=new TestResult().setName("purchaseThenSaleHasExpectedCostAndBalance")
                .setFullName("Purches.CostV2PurchaseSmoke.purchaseThenSaleHasExpectedCostAndBalance");
        try{Plugin_ERP.Util.Allur.ScenarioReportCatalog.apply(result,"Purches.CostV2PurchaseSmoke",
                Class.forName("Purches.CostV2PurchaseSmoke").getMethod("purchaseThenSaleHasExpectedCostAndBalance"));}
        catch(ReflectiveOperationException failure){throw new AssertionError(failure);}
        Assert.assertTrue(result.getName().matches("(?s).*\\p{IsArabic}.*"));
        Assert.assertTrue(result.getDescriptionHtml().contains("الحالة"));
        Assert.assertEquals(result.getFullName(),"Purches.CostV2PurchaseSmoke.purchaseThenSaleHasExpectedCostAndBalance");
    }
    @Test public void savedSaleCostExplanationDoesNotRepriceTheExistingInvoice(){
        String html=ScenarioCaseDescriptions.scopedCostHtml("Purches.CostV2GapCasesTest","purchasePriceEditAfterSale",java.util.Set.of(51));
        Assert.assertTrue(html.contains("تكلفة الوحدة المباعة 10"));
        Assert.assertTrue(html.contains("تكلفة المبيعات 200"));
        Assert.assertFalse(html.contains("تكلفة البيع 300"));
        Assert.assertTrue(html.contains("عند حفظها"));
    }
}

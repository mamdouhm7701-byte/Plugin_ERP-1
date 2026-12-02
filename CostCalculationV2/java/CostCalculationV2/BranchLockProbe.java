package CostCalculationV2;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.Drivers.WebDriverFactory;
import Plugin_ERP.Util.VueComponentAccess;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

public final class BranchLockProbe {
    @org.testng.annotations.Test(groups={"cost-v2", "branch-lock"})
    public void lockedFieldsSurviveNativeListReturn() throws Exception {
        main(new String[0]);
    }
    @SuppressWarnings("unchecked")
    private static Set<String> locked(WebDriver driver) {
        Object value=VueComponentAccess.execute(driver,"""
            return [...new Set([...document.querySelectorAll('input,select,textarea')]
              .filter(e=>e.getClientRects().length&&(e.disabled||e.readOnly))
              .map(e=>document.querySelector('label[for="'+CSS.escape(e.id)+'"]')?.textContent.trim()
                ||e.closest('fieldset')?.querySelector('legend')?.textContent.trim()
                ||e.name).filter(Boolean))].sort();
            """);
        return new LinkedHashSet<>((List<String>)value);
    }
    public static void main(String[] args) throws Exception {
        Path output=Path.of("CostCalculationV2/evidence/branch-lock-native-" + UUID.randomUUID());
        Files.createDirectories(output);
        var result=new LinkedHashMap<String,Object>();
        result.put("caseId","COST-V2-BRN-LOCK-NATIVE-001");
        result.put("scope","Native list return and reopening; observed locked controls across existing tabs; no field writes or Save");
        WebDriver driver=null;
        try {
            driver=CostV2Session.open();
            var identity=BranchProfileReader.capture(driver,Duration.ofSeconds(60));
            var page=new BranchSettingsPage(driver,identity);
            page.openForm();
            page.formValues();
            Object code=page.formValues().get("code");
            var baseline=lockedTabs(driver);
            result.put("baselineLockedLabels",baseline);
            var observations=new ArrayList<Map<String,Object>>();
            result.put("observations",observations);
            if (baseline.values().stream().allMatch(Set::isEmpty)) {
                result.put("status","Blocked");
                result.put("reason","No labelled locked control in current visible form");
            } else {
                boolean stable=true;
                for(int i=0;i<3;i++) {
                    nativeLink(driver, "/branches");
                    new WebDriverWait(driver, Duration.ofSeconds(30)).until(d ->
                            java.net.URI.create(d.getCurrentUrl()).getFragment().replaceAll("/+$", "").equals("/branches"));
                    if (!nativeBranchLink(driver, "/branches/edit/" + identity.branchId()))
                        new Plugin_ERP.System_Modules.Login.Coverage.ScreenPage(driver).rowAction(code.toString(), "edit");
                    page.formValues();
                    var actual=lockedTabs(driver);
                    observations.add(Map.of("step","leave-and-reopen-"+(i+1),"locked",actual));
                    for(var tab:baseline.entrySet()) stable &= actual.getOrDefault(tab.getKey(), Set.of()).containsAll(tab.getValue());
                }
                driver.navigate().refresh();
                page.formValues();
                var refreshed=lockedTabs(driver);
                observations.add(Map.of("step","refresh","locked",refreshed));
                for(var tab:baseline.entrySet()) stable &= refreshed.getOrDefault(tab.getKey(), Set.of()).containsAll(tab.getValue());
                result.put("status",stable?"Passed":"Failed – Product Bug");
            }
        } catch(Throwable failure) {
            result.put("status","Failed – Automation Issue");
            result.put("errorType",failure.getClass().getSimpleName());
        } finally {
            if(driver!=null) WebDriverFactory.quitDriver(driver);
            Files.writeString(output.resolve("result.json"),new org.json.JSONObject(result).toString(2));
        }
        if ("Blocked".equals(result.get("status"))) throw new org.testng.SkipException(result.get("reason").toString());
        org.testng.Assert.assertEquals(result.get("status"), "Passed", "Inspect native branch-lock evidence");
    }

    private static Map<String, Set<String>> lockedTabs(WebDriver driver) {
        Plugin_ERP.Util.FeatureTourDismissal.dismissIfPresent(driver);
        var names=driver.findElements(By.cssSelector("[role='tab']")).stream()
                .filter(WebElement::isDisplayed).map(WebElement::getText).map(String::trim).distinct().toList();
        var states=new LinkedHashMap<String, Set<String>>();
        if(names.isEmpty()) states.put("visible-form", locked(driver));
        for(String name:names) {
            new WebDriverWait(driver, Duration.ofSeconds(15)).until(d -> {
                var tab=d.findElements(By.cssSelector("[role='tab']")).stream()
                        .filter(e -> e.isDisplayed() && name.equals(e.getText().trim())).findFirst().orElse(null);
                if(tab==null)return false;tab.click();return "true".equals(tab.getDomAttribute("aria-selected"));
            });
            states.put(name, locked(driver));
        }
        return states;
    }

    private static boolean nativeBranchLink(WebDriver driver, String fragment) {
        for(var link:driver.findElements(By.cssSelector("a[href]"))) {
            String href=link.getDomAttribute("href");
            if(href!=null && link.isDisplayed() && href.contains("#"+fragment)) {
                link.sendKeys(Keys.ENTER);return true;
            }
        }
        return false;
    }

    private static void nativeLink(WebDriver driver, String fragment) {
        new WebDriverWait(driver, Duration.ofSeconds(20)).until(d -> {
            for(var link:d.findElements(By.cssSelector("a[href]"))) {
                String href=link.getDomAttribute("href");
                if(href==null||!href.contains("#"))continue;
                String path=href.substring(href.indexOf('#')+1).replaceAll("/+$", "");
                if(path.equals(fragment)&&link.isDisplayed()){link.sendKeys(Keys.ENTER);return true;}
            }return false;
        });
    }
}

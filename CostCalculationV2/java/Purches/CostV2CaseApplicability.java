package Purches;

import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;

/** Record settings-incompatible recipes before their provider creates any financial fixture. */
final class CostV2CaseApplicability {
    private CostV2CaseApplicability() {}
    static boolean applies(String scenario) throws Exception {
        String direct=System.getProperty("business.directPurchases");
        if(direct==null)return true;
        boolean requiresIndirect=scenario.startsWith("indirect-chain-")
                || Set.of("confirmed-receiving-limit","indirect-source-delete-guard","purchase-return-study-CV2-144").contains(scenario);
        if(!requiresIndirect||!Boolean.parseBoolean(direct))return true;
        String output=System.getProperty("erp.run.evidence.output","");
        if(!output.isBlank()){
            Path folder=Path.of(output).resolve("not-applicable");Files.createDirectories(folder);
            Files.writeString(folder.resolve(scenario+".json"),new JSONObject()
                    .put("scenario",scenario).put("selectedDirectPurchases",true)
                    .put("requiredDirectPurchases",false).put("outcome","Not applicable; not executed and not passed")
                    .put("reason","This recipe requires indirect purchasing. Select indirect purchasing in a separate run; never change the used branch mode.").toString(2));
        }
        return false;
    }
}

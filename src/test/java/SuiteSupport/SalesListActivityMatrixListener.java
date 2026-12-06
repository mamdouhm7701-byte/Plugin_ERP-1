/* شرح الملف: يشغل مراجعة استعراض المبيعات مرة لكل نشاط، بفرع تجربة مستقل لكل جولة. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType;
import Plugin_ERP.BranchProfiles.BusinessRunRequest;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import org.testng.xml.XmlSuite;

public class SalesListActivityMatrixListener extends BusinessMatrixSuiteListener {
    static final String FILE = "sales-list-activity-matrix-testng.xml";
    private static final String REVIEW =
            "XML:additional/internal/sales-list-all-activities-testng.xml";

    @Override
    List<BusinessRegressionMatrix.Round> planRounds(Path folder) throws Exception {
        return plan(selectedBusiness(), folder);
    }

    static List<BusinessRegressionMatrix.Round> plan(BusinessRunRequest first, Path folder)
            throws Exception {
        var activities = new LinkedHashSet<ActivityType>();
        activities.add(first.activity());
        activities.addAll(List.of(ActivityType.values()));
        var rounds = new ArrayList<BusinessRegressionMatrix.Round>();
        for (var activity : activities) {
            var choice =
                    new BusinessRunRequest(
                            activity,
                            first.discount(),
                            first.tax(),
                            first.stocktaking(),
                            activity == ActivityType.RESTAURANT && first.additionalTax(),
                            first.directSales(),
                            first.directPurchases(),
                            first.costPolicy());
            var suites =
                    BusinessRunSuites.plan(
                            Path.of("").toAbsolutePath(),
                            choice,
                            REVIEW,
                            folder.resolve(activity.code()));
            rounds.add(
                    new BusinessRegressionMatrix.Round(
                            choice, BusinessRegressionMatrix.methods(suites)));
        }
        return rounds;
    }

    @Override
    List<XmlSuite> planSuites(BusinessRegressionMatrix.Round round, int workers, Path folder)
            throws Exception {
        return BusinessRunSuites.plan(
                Path.of("").toAbsolutePath(), round.business(), REVIEW, workers, folder);
    }
}

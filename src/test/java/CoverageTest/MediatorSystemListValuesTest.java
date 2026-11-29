package CoverageTest;

import java.util.Map;

public final class MediatorSystemListValuesTest extends ActivityNamedMasterListScenario {
    protected String endpoint() {
        return "MediatorSystems";
    }

    protected String route() {
        return "mediatorSystem";
    }

    protected String title() {
        return "نظام الوسيط";
    }

    protected String nameHeading() {
        return "نظام الوسيط";
    }

    protected Map<String, Object> fixtureValues() {
        return Map.of(
                "mediatorType", "Customers",
                "mediatorAgreementNature", "QA owned browse agreement");
    }
}

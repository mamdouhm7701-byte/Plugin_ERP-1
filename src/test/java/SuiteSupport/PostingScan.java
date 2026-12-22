package SuiteSupport;

import java.nio.file.Path;
import java.util.UUID;
import org.json.JSONObject;

public final class PostingScan {
    private PostingScan() {}

    public static void main(String[] args) throws Exception {
        var id = UUID.fromString(System.getenv("ERP_UI_SCAN"));
        var input =
                new JSONObject(
                                """
                {"environment":"Test","tenant":"TestURL","activity":"PUBLIC",
                 "workers":1,"resourceProtection":true,"headless":true,
                 "discount":"TRANSACTION","tax":"NET_BASED","additionalTax":false,
                 "sendMail":false,"recordVideo":false,
                 "suite":"suites/modules/sales/posting-testng.xml"}
                """)
                        .put("stocktaking", args[0]);
        var choice = StudioSelections.selection(input);
        System.exit(
                DesktopRunProcess.run(
                        choice,
                        Path.of("target/ui/archive", id.toString(), "run"),
                        line -> {},
                        true,
                        StudioRunOptions.from(input)));
    }
}

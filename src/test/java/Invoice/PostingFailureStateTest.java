package Invoice;

import org.json.*;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.nio.file.*;

public final class PostingFailureStateTest {
    @Test
    public void retainsPostedInvoiceIdentityAndBlocksCleanupWithoutRetry() throws Exception {
        Path file = Files.createTempDirectory("posting-state-contract-").resolve("journal.json");
        Files.writeString(
                file,
                new JSONArray()
                        .put(new JSONObject().put("sourceId", "owned").put("branchId", "branch"))
                        .toString());
        PostingFailureState.preserve(file, true, "HTTP_500");
        var state = new JSONArray(Files.readString(file)).getJSONObject(0);
        Assert.assertEquals(state.getString("sourceId"), "owned");
        Assert.assertEquals(state.getString("invoiceState"), "POSTED_MANUAL_UNPOST_REQUIRED");
        Assert.assertTrue(state.getBoolean("cleanupBlocked"));
        Assert.assertFalse(state.getBoolean("automaticUnpostRetryAllowed"));
        PostingFailureState.preserve(file, null, "read-failed");
        Assert.assertEquals(
                new JSONArray(Files.readString(file)).getJSONObject(0).getString("invoiceState"),
                "UNPOST_RESULT_UNCERTAIN");
    }
}

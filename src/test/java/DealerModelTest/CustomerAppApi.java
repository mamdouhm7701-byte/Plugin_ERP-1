/* شرح الملف: استدعاءات «تطبيق العملاء» كما يرسلها التطبيق نفسه، دون جلسة الموظف (البلاغ 8503). */
package DealerModelTest;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.json.JSONObject;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;

public final class CustomerAppApi {
    public record Reply(int status, String body) {
        public JSONObject json() {
            return new JSONObject(body);
        }
    }

    private final HttpClient http =
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();
    private final String base;

    private CustomerAppApi(String base) {
        this.base = base;
    }

    /** عنوان الـ API هو نفسه الذي نادته شاشة العميل، فلا يوجد رابط ثابت في الاختبار. */
    public static CustomerAppApi usedBy(WebDriver driver) {
        String url =
                String.valueOf(
                        ((JavascriptExecutor) driver)
                                .executeScript(
                                        "return performance.getEntriesByType('resource').map(e =>"
                                                + " e.name).find(n => /\\/Customers\\/[^?]*\\/plugin-trade/i"
                                                + ".test(n)) || ''"));
        int cut = url.toLowerCase().indexOf("customers/");
        if (cut < 0) throw new AssertionError("Customer app API address was not observed");
        return new CustomerAppApi(url.substring(0, cut));
    }

    public Reply login(String companyCode, String userName, String password) {
        return send(
                "POST",
                "PluginTradeClients/auth",
                null,
                new JSONObject()
                        .put("companyCode", companyCode)
                        .put("userName", userName)
                        .put("password", password)
                        .put("device", "QA-Automation-Device"),
                null);
    }

    public Reply changePassword(String token, String current, String next) {
        return send(
                "POST",
                "PluginTradeClients/change-password",
                token,
                new JSONObject()
                        .put("currentPassword", current)
                        .put("newPassword", next)
                        .put("passwordConfirmation", next),
                null);
    }

    Reply items(String token) {
        return send("GET", "PluginTradeItems?pageNumber=1&pageSize=200", token, null, null);
    }

    Reply orders(String token) {
        return send("GET", "PluginTradeSalesOrders?pageNumber=1&pageSize=50", token, null, null);
    }

    Reply createOrder(String token, int fiscalYear, JSONObject order) {
        return send("POST", "PluginTradeSalesOrders", token, order, fiscalYear);
    }

    public Reply accountStatement(String token, String from, String to, int fiscalYear) {
        return send(
                "GET",
                "PluginTradeAccountStatements?fromDate=" + from + "&toDate=" + to,
                token,
                null,
                fiscalYear);
    }

    private Reply send(
            String method, String path, String token, JSONObject body, Integer fiscalYear) {
        var request =
                HttpRequest.newBuilder(URI.create(base + path))
                        .timeout(Duration.ofSeconds(30))
                        .header("Language", "ar")
                        .header("Content-Type", "application/json")
                        .method(
                                method,
                                body == null
                                        ? HttpRequest.BodyPublishers.noBody()
                                        : HttpRequest.BodyPublishers.ofString(
                                                body.toString(), StandardCharsets.UTF_8));
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (fiscalYear != null) request.header("FiscalYear", fiscalYear.toString());
        try {
            HttpResponse<String> response =
                    http.send(
                            request.build(),
                            HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return new Reply(response.statusCode(), response.body());
        } catch (IOException failure) {
            throw new AssertionError("Customer app call failed: " + path, failure);
        } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Customer app call interrupted: " + path, failure);
        }
    }
}

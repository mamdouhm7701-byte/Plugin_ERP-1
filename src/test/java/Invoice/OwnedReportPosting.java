/* شرح الملف: يرحّل فاتورة التجربة المحددة فقط، ويتحقق من إنشاء قيدها. بعد المراجعة يلغي الترحيل ويحذف القيد الملغى ثم يرجع الربط المحاسبي، مع الاحتفاظ بدليل الاسترجاع إذا لم يكتمل ذلك. */
package Invoice;

import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.Util.VueComponentAccess;
import TestSupport.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;

final class OwnedReportPosting implements AutoCloseable {
    private final WebDriver driver;
    private final SalesTestData data;
    private final SalesTestData.Record source;
    private final String code;
    private final Path journal;
    private final OwnedBranchAccountingBindings binding;
    private final SalesTestData.Record revenueAccount, costAccount;
    private Object voucherId;
    private boolean submitted, restored;
    private boolean unpostAttempted;

    OwnedReportPosting(
            WebDriver driver,
            SalesTestData data,
            SalesTestData.Record source,
            SalesTestData.Record account)
            throws Exception {
        this(driver, data, source, account, false);
    }

    static OwnedReportPosting forFinancialStatements(
            WebDriver driver,
            SalesTestData data,
            SalesTestData.Record source,
            SalesTestData.Record account)
            throws Exception {
        return new OwnedReportPosting(driver, data, source, account, true);
    }

    private OwnedReportPosting(
            WebDriver driver,
            SalesTestData data,
            SalesTestData.Record source,
            SalesTestData.Record account,
            boolean financialStatements)
            throws Exception {
        this.driver = driver;
        this.data = data;
        this.source = source;
        code = data.read(source).get("code").toString();
        var session = new FixtureSession(driver);
        journal = Path.of("target/posting-recovery/report-" + source.id() + ".json");
        var unused = data.account("report-unused");
        var links = new LinkedHashMap<String, Object>();
        for (String key :
                List.of(
                        "salesAccountId",
                        "returnSalesAccountId",
                        "outTaxesAccountId",
                        "soldGoodsCostAccountId",
                        "salesDiscountAccountId",
                        "purchAccountId",
                        "returnPurchAccountId",
                        "suppliersAccountId",
                        "purchDiscountAccountId",
                        "profitAccountId",
                        "boxAccountId",
                        "inTaxesAccountId",
                        "expensesAccountId",
                        "incomesAccountId",
                        "banksAccountId",
                        "damageAdjustmentAccountId",
                        "agentsAccountId",
                        "exchangeDestinationsAccountId",
                        "additionalTaxAccountId")) links.put(key, unused.id());
        if (Plugin_ERP.BranchProfiles.BranchProfiles.selected()
                        .orElseThrow()
                        .expected()
                        .stocktakingMethod()
                == Plugin_ERP.BranchProfiles.BranchPolicies.StocktakingMethod.CONTINUOUS) {
            links.put("overflowAdjustmentAccountId", unused.id());
            links.put("shortageAdjustmentAccountId", unused.id());
        }
        revenueAccount =
                financialStatements
                        ? data.account("report-revenue", "Credit", "IncomeList")
                        : data.account("report-revenue");
        costAccount =
                financialStatements ? data.account("report-cost", "Debit", "IncomeList") : unused;
        links.put("salesAccountId", revenueAccount.id());
        if (financialStatements) {
            links.put("soldGoodsCostAccountId", costAccount.id());
            links.put("profitAccountId", data.account("report-profit", "Credit", "Budget").id());
        }
        links.put(
                "outTaxesAccountId",
                (financialStatements
                                ? data.account("report-vat", "Credit", "Budget")
                                : data.account("report-vat"))
                        .id());
        links.put("storageAccountId", data.store(1).values().get("accountId"));
        links.put("customersAccountId", account.id());
        links.put("mainCustomersAccountId", account.values().get("parentId"));
        for (String key :
                List.of("mainSuppliersAccountId", "mainIncomesAccountId", "mainExpensesAccountId"))
            links.put(key, unused.values().get("parentId"));
        if (financialStatements) {
            links.put("mainIncomesAccountId", revenueAccount.values().get("parentId"));
            links.put("mainExpensesAccountId", costAccount.values().get("parentId"));
        }
        binding = new OwnedBranchAccountingBindings(driver, links);
        FixtureJournals.write(
                journal,
                List.of(
                        SalesTestData.fields(
                                "origin",
                                session.origin,
                                "branchId",
                                session.branchId,
                                "sourceId",
                                source.id(),
                                "code",
                                code,
                                "notes",
                                source.name())));
    }

    SalesTestData.Record revenueAccount() {
        return revenueAccount;
    }

    SalesTestData.Record costAccount() {
        return costAccount;
    }

    private ScreenPage open() {
        var screen = new ScreenPage(driver);
        screen.open("post-vouchers", "الترحيل الي الحسابات");
        screen.type(By.cssSelector("input[label-text='fromCode']"), code);
        screen.type(By.cssSelector("input[label-text='toCode']"), code);
        screen.check("المبيعات", true);
        VueComponentAccess.execute(
                driver,
                """
                    window.__releaseReportPosting?.();
                const store=erpVue.root().$store,previous=store.dispatch,base=previous.bind(store),code=String(arguments[0]);
                    window.__reportPosting={operations:[]};
                    const guarded=store.dispatch=function(action,payload,...rest){
                      if(action!=='app/create'||!['Posting/post','Posting/unPost'].includes(payload?.url))return base(action,payload,...rest);
                      const d=payload.data,op={url:payload.url,state:'guard'};window.__reportPosting.operations.push(op);
                      if(String(d?.fromCode)!==code||String(d?.toCode)!==code||d?.includeSales!==true||
                        Object.entries(d||{}).some(([k,v])=>k.startsWith('include')&&k!=='includeSales'&&v===true))
                          throw Error('Refusing posting outside exact owned sales code');
                      op.state='pending';return Promise.resolve(base(action,payload,...rest)).then(result=>{
                        op.state='done';op.postedCount=result?.postedCount??null;op.failedCount=result?.failedCount??null;return result;
                      },error=>{op.state='rejected';op.status=error?.status??error?.response?.status??null;throw error;});
                    };
                """,
                code);
        return screen;
    }

    private void await(String url) {
        new WebDriverWait(driver, Duration.ofSeconds(120))
                .withMessage("لم تنته نتيجة طلب الترحيل المحدد: " + url)
                .until(
                        d -> {
                            Object result =
                                    VueComponentAccess.execute(
                                            d,
                                            "return"
                                                    + " window.__reportPosting?.operations.filter(op=>op.url===arguments[0]).at(-1)||null",
                                            url);
                            if (!(result instanceof Map<?, ?> op)) return false;
                            if ("rejected".equals(op.get("state"))
                                    || "guard".equals(op.get("state")))
                                throw new AssertionError("رفض طلب الترحيل المحدد: " + op);
                            if ("done".equals(op.get("state"))
                                    && op.get("failedCount") instanceof Number count
                                    && count.intValue() != 0)
                                throw new AssertionError("الترحيل أعاد حركات فاشلة: " + op);
                            return "done".equals(op.get("state"));
                        });
    }

    void post() {
        io.qameta.allure.Allure.step(
                "ترحيل كود الفاتورة " + code + " وحده والتحقق من القيد الناتج");
        var screen = open();
        submitted = true;
        screen.click("ترحيل");
        await("Posting/post");
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(d -> Boolean.TRUE.equals(data.read(source).get("isPosted")));
        screen.dismissSuccess();
        var matches = ownedVouchers();
        Assert.assertEquals(matches.size(), 1, "قيد واحد للفاتورة المحددة");
        voucherId = matches.getFirst().get("id");
    }

    private List<Map<String, Object>> ownedVouchers() {
        var result = new ArrayList<Map<String, Object>>();
        var listing = data.lookup("vouchers?pageNumber=1&pageSize=500");
        Assert.assertTrue(listing.get("pageData") instanceof List<?>, "لم يرجع استعراض القيود");
        for (Object value : (List<?>) listing.get("pageData")) {
            var row = (Map<?, ?>) value;
            if (!"Sales".equals(row.get("sourceTransactionType"))) continue;
            var detail = data.lookup("Vouchers/" + row.get("id"));
            if (source.id().equals(detail.get("sourceTransactionId"))) result.add(detail);
        }
        return result;
    }

    boolean restored() {
        return restored;
    }

    @Override
    public void close() throws Exception {
        if (restored) return;
        if (unpostAttempted)
            throw new IllegalStateException(
                    "إلغاء الترحيل السابق غير محسوم؛ راجع الـjournal، ولا إعادة تلقائية");
        if (submitted) {
            io.qameta.allure.Allure.step(
                    "إلغاء ترحيل الفاتورة " + code + " وتنظيف قيدها الملغى قبل الحسابات");
            Object pending =
                    VueComponentAccess.execute(
                            driver,
                            "return"
                                    + " !!window.__reportPosting?.operations.some(op=>op.state==='pending')");
            if (Boolean.TRUE.equals(pending)) await("Posting/post");
            var screen = open();
            unpostAttempted = true;
            try {
                screen.click("الغاء الترحيل");
                screen.confirm(true);
                await("Posting/unPost");
            } catch (Exception | AssertionError failure) {
                Object posted = null;
                try {
                    posted = data.read(source).get("isPosted");
                } catch (Exception | AssertionError readFailure) {
                    failure.addSuppressed(readFailure);
                }
                try {
                    PostingFailureState.preserve(
                            journal, posted, failure.getClass().getSimpleName());
                } catch (Exception evidenceFailure) {
                    failure.addSuppressed(evidenceFailure);
                }
                throw failure;
            }
            new WebDriverWait(driver, Duration.ofSeconds(30))
                    .until(d -> Boolean.FALSE.equals(data.read(source).get("isPosted")));
            screen.dismissSuccess();
            var matches = ownedVouchers();
            if (voucherId != null)
                Assert.assertTrue(
                        matches.stream().anyMatch(v -> voucherId.equals(v.get("id"))),
                        "قيد المصدر يجب أن يبقى معروفًا قبل تنظيفه");
            var session = new FixtureSession(driver);
            var api =
                    new SalesFixtureApi(driver, session.origin, session.branchId, session::verify);
            for (var voucher : matches) {
                Assert.assertEquals(voucher.get("isCanceled"), true, "لا تحذف قيدًا فعالًا");
                Assert.assertEquals(voucher.get("sourceTransactionId"), source.id());
                api.call("delete", "Vouchers", Map.of("id", voucher.get("id")));
            }
            Assert.assertTrue(ownedVouchers().isEmpty(), "قيد التجربة الملغى لم يحذف");
        }
        binding.close();
        VueComponentAccess.execute(driver, "window.__releaseReportPosting?.();");
        FixtureJournals.write(journal, List.of());
        restored = true;
    }
}

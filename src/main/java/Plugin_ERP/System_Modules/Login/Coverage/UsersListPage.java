/* شرح الملف: استعراض المستخدمين والبحث فيهم بالاسم أو اسم الدخول، وقراءة صف المستخدم تحت عناوين الكود والاسم والوظيفة والحالة، مع التأكد من انتهاء النتيجة قبل قراءتها. */
package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.Util.*;

import io.qameta.allure.Step;

import org.openqa.selenium.*;

import java.util.*;

public final class UsersListPage extends ScreenPage {
    public UsersListPage(WebDriver driver) {
        super(driver);
    }

    @Step("فتح استعراض المستخدمين")
    public void openList() {
        open("users", "المستخدمين");
        ready.withMessage("لم يكتمل تحميل قائمة المستخدمين")
                .until(
                        d ->
                                Boolean.TRUE.equals(
                                        VueComponentAccess.execute(
                                                d,
                                                """
                                                const root=erpVue.root(),route=root?.$router?.currentRoute,view=route?.matched.at(-1)?.instances?.default;
                                                if(!view||!Array.isArray(view.items))return false;
                                                const queue=[view];while(queue.length){const vm=queue.shift();queue.push(...(erpVue.children(vm)||[]));
                                                  if(vm.$options.name==='BTable'&&vm.$el?.getClientRects().length)
                                                    return !vm.computedBusy&&Array.isArray(vm.localItems)&&vm.localItems.length===view.items.length&&view.items.length>0;}
                                                return false;
                                                """)));
    }

    @Step("البحث عن المستخدم بالعبارة: {value}")
    public void search(String value) {
        SearchInput.submit(driver, By.cssSelector("input[placeholder='بحث ....']"), value);
        VueComponentAccess.executeAsync(
                driver,
                "const done=arguments[arguments.length-1];erpVue.root().$nextTick(()=>done(true))");
    }

    @Step("التحقق من ظهور المستخدم صاحب الكود {code} وحده")
    public Map<String, String> onlyUser(String code) {
        return ready.withMessage("لم يظهر المستخدم المطلوب وحده في نتيجة البحث")
                .until(
                        d -> {
                            var rows = DisplayedTableRow.visibleRows(d, "الكود");
                            return rows != null && DisplayedTableRow.codesMatch(rows, Set.of(code))
                                    ? rows.getFirst()
                                    : null;
                        });
    }

    @Step("مطابقة نتيجة بحث المستخدم تحت حقل {field}")
    public Map<String, String> onlyUser(String code, String field) {
        if (!Set.of("fullName", "userName").contains(field))
            throw new IllegalArgumentException("Unsupported user search field");
        try {
            return onlyUser(code);
        } catch (TimeoutException failure) {
            Object diagnostic;
            try {
                diagnostic =
                        VueComponentAccess.execute(
                                driver,
                                """
                                const route=erpVue.root().$router.currentRoute,view=route.matched.at(-1).instances.default;
                                const queue=[view];let table;while(queue.length){const vm=queue.shift();queue.push(...(erpVue.children(vm)||[]));if(vm.$options.name==='BTable'&&vm.$el?.getClientRects().length){table=vm;break;}}
                                const source=(table?.localItems||[]).find(r=>String(r.code)===arguments[0]);
                                return {field:arguments[1],ownUserPresent:!!source,typedOwnValue:!!source&&table?.filter===source[arguments[1]],
                                    fieldExcluded:Array.isArray(table?.filterIncludedFields)&&table.filterIncludedFields.length>0&&!table.filterIncludedFields.includes(arguments[1]),
                                    busy:!!table?.computedBusy,visibleRows:[...view.$el.querySelectorAll('tbody tr')].filter(e=>e.getClientRects().length&&!e.classList.contains('b-table-empty-row')).length};
                                """,
                                code,
                                field);
            } catch (RuntimeException diagnosticFailure) {
                failure.addSuppressed(diagnosticFailure);
                throw failure;
            }
            if (diagnostic instanceof Map<?, ?> state
                    && Boolean.TRUE.equals(state.get("ownUserPresent"))
                    && Boolean.TRUE.equals(state.get("typedOwnValue"))
                    && Boolean.TRUE.equals(state.get("fieldExcluded"))
                    && Boolean.FALSE.equals(state.get("busy"))
                    && state.get("visibleRows") instanceof Number rows
                    && rows.intValue() == 0) {
                io.qameta.allure.Allure.addAttachment(
                        "دليل ربط بحث المستخدمين",
                        "application/json",
                        org.json.simple.JSONValue.toJSONString(state),
                        ".json");
                throw new AssertionError(
                        "USERS_SEARCH_FIELD_IGNORED: المستخدم موجود في بيانات القائمة لكن البحث"
                                + " بقيمة حقل "
                                + field
                                + " الصحيحة لا يعرضه؛ الحقل غير مشمول في ربط البحث",
                        failure);
            }
            throw failure;
        }
    }

    @Step("التحقق من خلو نتيجة بحث المستخدمين")
    public void waitEmpty() {
        ready.withMessage("ما زالت نتيجة بحث المستخدمين تعرض صفوفًا")
                .until(
                        d -> {
                            var rows = DisplayedTableRow.visibleRows(d, "الكود");
                            return rows != null && rows.isEmpty();
                        });
    }

    @Step("التحقق من رجوع مستخدمي التجربة بعد مسح البحث")
    public void waitOwnUsers(Set<String> codes) {
        ready.withMessage("لم يرجع مستخدمو التجربة بعد مسح البحث")
                .until(
                        d -> {
                            var rows = DisplayedTableRow.visibleRows(d, "الكود");
                            if (rows == null) return false;
                            var own =
                                    rows.stream()
                                            .map(r -> r.get("الكود"))
                                            .filter(codes::contains)
                                            .toList();
                            return own.size() == codes.size() && new HashSet<>(own).equals(codes);
                        });
    }

    @Step("قراءة صف مستخدم التجربة صاحب الكود {code}")
    public Map<String, String> user(String code) {
        return DisplayedTableRow.findByText(driver, "الكود", code);
    }
}

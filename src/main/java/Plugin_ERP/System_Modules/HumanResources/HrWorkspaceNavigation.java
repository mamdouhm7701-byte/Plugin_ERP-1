package Plugin_ERP.System_Modules.HumanResources;

import Plugin_ERP.Util.VueComponentAccess;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.Map;

/** Keeps HR route readiness and record loading separate from the authenticated ERP handoff. */
final class HrWorkspaceNavigation {
    private final WebDriver driver;

    HrWorkspaceNavigation(WebDriver driver) {
        this.driver = driver;
    }

    public void open(String route) {
        open(route, Map.of());
    }

    public void ensureDashboard() {
        HrWorkspace.requireOrigin(driver);
        if (!screenReady(driver, "employees-dashboard")) open("employees-dashboard");
    }

    public void open(String route, Map<String, String> query) {
        HrWorkspace.requireOrigin(driver);
        VueComponentAccess.execute(
                driver,
                """
                const s=erpVue.root()?.$store;
                if(!s?.state?.auth?.token)throw Error('HR session is not authenticated');
                const search=new URLSearchParams(location.search);
                if(search.has('tempToken')||search.has('TempToken'))
                    history.replaceState(history.state,'',location.pathname+location.hash);
                """);
        Object navigation =
                VueComponentAccess.executeAsync(
                        driver,
                        """
                        const route=arguments[0],query=arguments[1],done=arguments[arguments.length-1],root=erpVue.root(),router=root.$router;
                        const current=router.currentRoute.path.replace(/\\/+$/g,'');
                        const move=async()=>{
                          if(current===route.replace(/\\/+$/g,'')){
                            await router.push(route==='/employees-dashboard'?'/employees':'/employees-dashboard');
                            await root.$nextTick();
                          }
                          await router.push({path:route,query});done({ok:true});
                        };
                        move().catch(e=>done({ok:e?.name==='NavigationDuplicated',error:e?.name||'NavigationError'}));
                        """,
                        normalizedRoute(route),
                        query);
        if (!(navigation instanceof Map<?, ?> result) || !Boolean.TRUE.equals(result.get("ok")))
            throw new IllegalStateException("تعذر فتح شاشة HR المطلوبة: " + route);
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .withMessage("شاشة HR المطلوبة لم تكتمل: " + route)
                .until(d -> screenReady(d, route));
    }

    static String normalizedRoute(String route) {
        return "/" + route.replaceAll("^/+|/+$", "");
    }

    private static boolean screenReady(WebDriver driver, String route) {
        return Boolean.TRUE.equals(
                VueComponentAccess.execute(
                        driver,
                        """
                        const r=erpVue.root()?.$router?.currentRoute,v=r?.matched?.at(-1)?.instances?.default;
                        return !!erpVue.root()?.$store?.state?.auth?.token&&typeof r?.path==='string'&&(r.path.replace(/\\/+$/g,'')||'/')===arguments[0]&&v?._isMounted&&v.$el?.isConnected;
                        """,
                        normalizedRoute(route)));
    }

    public void awaitRecord(Object id) {
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .withMessage("لم تكتمل بيانات سجل HR المطلوب: " + id)
                .until(
                        d ->
                                Boolean.TRUE.equals(
                                        VueComponentAccess.execute(
                                                d,
                                                """
                                                const view=erpVue.root()?.$router?.currentRoute?.matched?.at(-1)?.instances?.default;
                                                return view?._isMounted&&String(view.selectedItem?.id)===String(arguments[0]);
                                                """,
                                                id)));
    }
}

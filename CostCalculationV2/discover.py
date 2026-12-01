"""Inspect the authorized ERP UI. Never persist sessions, form values or response bodies."""
import json
import os
from pathlib import Path
from urllib.parse import urlsplit

from playwright.sync_api import sync_playwright

ORIGIN = "http://test.plugin-erp.com:2346"
EVIDENCE = Path(__file__).parent / "evidence"


def discover():
    EVIDENCE.mkdir(exist_ok=True)
    evidence = {"authenticated": False, "blocked_hosts": [], "responses": [], "navigation": []}
    with sync_playwright() as runtime:
        browser = runtime.chromium.launch(channel="chrome", args=["--no-proxy-server"])
        context = browser.new_context(service_workers="block", locale="ar-EG")

        def guard(route):
            url = urlsplit(route.request.url)
            if (url.scheme, url.netloc) in {
                    ("http", "test.plugin-erp.com:2346"),
                    ("http", "api.test.plugin-erp.com:2345"),
                    ("https", "api.test.plugin-erp.com:2345")}:
                route.continue_()
            else:
                host = url.netloc
                if host and host not in evidence["blocked_hosts"]:
                    evidence["blocked_hosts"].append(host)
                route.abort()

        context.route("**/*", guard)
        page = context.new_page()

        def record(response):
            if response.request.resource_type in ("xhr", "fetch", "document"):
                path = urlsplit(response.url).path
                if path.lower().startswith(("/api/", "/auth/")):
                    path = "/".join(part if part.isalpha() else "…" for part in path.split("/"))
                evidence["responses"].append([response.request.method, path, response.status])
                if response.request.method == "GET" and any(
                        term in path.lower() for term in ("startup", "branches", "companies")):
                    try:
                        data = response.json()
                        findings = {}
                        def scan(value, prefix="", depth=0):
                            if depth > 8:
                                return
                            if isinstance(value, dict):
                                if "activityType" in value and "id" in value:
                                    allowed={"id","arabicName","activityType","costPricePolicy","taxPolicy",
                                             "stocktakingMethod","immediatelyUpdateItemBalanceOnSales",
                                             "immediatelyUpdateItemBalanceOnPurch"}
                                    profile={k:v for k,v in value.items() if k in allowed}
                                    profiles=evidence.setdefault("branch_profiles",{})
                                    profiles[str(value["id"])]=profile
                                for key, item in value.items():
                                    if any(term in key.lower() for term in ("secret", "password", "token", "key")):
                                        continue
                                    if any(term in key.lower() for term in ("cost", "version", "disbur", "direct", "v2", "immediately")) and isinstance(item, (str, int, float, bool)):
                                        findings[prefix + key] = item
                                    elif isinstance(item, (dict, list)):
                                        scan(item, prefix + key + ".", depth + 1)
                            elif isinstance(value, list):
                                for item in value[:20]:
                                    scan(item, prefix, depth + 1)
                        scan(data)
                        evidence.setdefault("configuration_flags", []).append({"path": path, "flags": findings})
                    except Exception:
                        pass

        page.on("response", record)
        try:
            page.goto(ORIGIN, wait_until="commit", timeout=30000)
            password = page.locator("input[type=password]")
            password.wait_for(timeout=120000)
            evidence["login_form"] = True
            page.screenshot(path=EVIDENCE / "login-empty.png")
            page.locator("#login-email").fill(os.environ["ERP_TEST_USER"])
            password.fill(os.environ["ERP_TEST_PASS"])
            page.get_by_role("button", name="تسجيل الدخول").click()
            try:
                password.wait_for(state="hidden", timeout=20000)
            except Exception:
                evidence["login_form_after_submit"] = password.is_visible()
                alerts = page.locator(".swal2-html-container:visible, [role=alert]:visible")
                evidence["alerts"] = [
                    message.replace(os.environ["ERP_TEST_USER"], "[redacted]")
                    .replace(os.environ["ERP_TEST_PASS"], "[redacted]")
                    for message in alerts.all_inner_texts()]
            try:
                page.wait_for_function("""() => {
                    const store=document.querySelector('#app')?.__vue__?.$store;
                    return !!store?.state?.auth?.token && !!store?.getters['app/currentBranch']?.id
                        && !location.hash.includes('login');
                }""", timeout=90000)
            except Exception:
                evidence["authentication_readiness"] = "Timed out waiting for authenticated branch"
            evidence["authenticated"] = page.evaluate("""() => {
                const root = document.querySelector('#app')?.__vue__;
                return !!root?.$store?.state?.auth?.token && !location.hash.includes('login');
            }""")
            evidence["route"] = page.evaluate("location.hash.split('?')[0]")
            if evidence["authenticated"]:
                if os.environ.get("COST_V2_DISCOVERY_SCOPE") == "opening":
                    inspect_opening(page, evidence)
                    return
                evidence["navigation"] = page.locator("a[href*='#/']").evaluate_all(
                    """els => els.map(e => [e.innerText.trim(), e.hash.split('?')[0]])
                       .filter(([text]) => text)""")
                evidence["cost_settings"] = page.evaluate("""() => {
                    const store = document.querySelector('#app')?.__vue__?.$store;
                    const found = {};
                    function visit(obj, path, depth) {
                        if (!obj || typeof obj !== 'object' || Array.isArray(obj) || depth > 5) return;
                        for (const [k,v] of Object.entries(obj)) {
                            if (/password|credential|token|secret/i.test(k)) continue;
                            if (/cost|disbursement/i.test(k) && ['boolean','number','string'].includes(typeof v))
                                found[path+k] = v;
                            else if (v && typeof v === 'object') visit(v,path+k+'.',depth+1);
                        }
                    }
                    visit(store?.state,'',0); return found;
                }""")
                page.goto(ORIGIN + "/#/company", wait_until="domcontentloaded")
                page.wait_for_timeout(2000)
                evidence["version_and_policy"] = page.evaluate("""async () => {
                    const store=document.querySelector('#app').__vue__.$store;
                    const company=await store.dispatch('app/get',{url:'Companies/@current'});
                    const branch=store.getters['app/currentBranch'];
                    const select = obj => Object.fromEntries(Object.entries(obj||{}).filter(
                        ([k,v])=>/cost|version|calculat|disburs|direct|taxPolicy|activityType|stocktakingMethod/i.test(k)
                        && ['string','number','boolean'].includes(typeof v)
                        && !/accountId/i.test(k)));
                    const forms=[];
                    const q=[document.querySelector('#app').__vue__],seen=new Set();
                    while(q.length){const vm=q.shift();if(!vm||seen.has(vm))continue;seen.add(vm);
                        q.push(...(vm.$children||[]));
                        for(const [k,v] of Object.entries(vm.$data||{})){
                            if(v&&typeof v==='object'&&!Array.isArray(v)){
                                const flags=select(v);if(Object.keys(flags).length)forms.push({field:k,flags});
                            }
                        }
                    }
                    return {company:select(company),companyKeys:Object.keys(company||{}),
                        branch:select(branch),forms};
                }""")
                evidence["settings_screens"] = []
                branch_id = page.evaluate("document.querySelector('#app').__vue__.$store.getters['app/currentBranch'].id")
                routes = ["branches/edit/" + branch_id, "branches", "company", "Items", "items-reports"]
                if os.environ.get("COST_V2_DISCOVERY_SCOPE") == "policies":
                    routes = routes[:1]
                for route in routes:
                    page.goto(ORIGIN + "/#/" + route, wait_until="domcontentloaded")
                    page.wait_for_function(r"""expected => {
                        const route=document.querySelector('#app')?.__vue__?.$router?.currentRoute;
                        const vm=route?.matched?.at(-1)?.instances?.default;
                        return route?.path.replace(/\/$/,'')==='/'+expected.replace(/\/$/,'')
                            && vm?._isMounted&&!vm?._isDestroyed&&vm?.$el?.isConnected
                            && !!vm.$el.getClientRects().length;
                    }""",arg=route,timeout=45000)
                    page.locator("div.b-overlay:visible, .loading-bg:visible").wait_for(state="hidden",timeout=30000)
                    if route.startswith("branches/edit/"):
                        tab = page.get_by_role("tab", name="اعدادات الفرع", exact=True)
                        evidence["branch_tab"] = tab.evaluate_all("els=>els.map(e=>({tag:e.tagName,html:e.outerHTML,visible:!!e.getClientRects().length}))")
                        for _ in range(8):
                            tour = page.locator(".introjs-tooltip.plugin-tour-tooltip:visible")
                            if not tour.count():
                                break
                            close = tour.locator(".introjs-skipbutton:visible")
                            if close.count():
                                close.click()
                            else:
                                tour.locator(".introjs-nextbutton:not(.introjs-hidden):not(.introjs-disabled)").click()
                            page.wait_for_timeout(400)
                        tab.scroll_into_view_if_needed(timeout=10000)
                        page.screenshot(path=EVIDENCE / "branch-before-settings.png")
                        tab.click(timeout=10000)
                        page.wait_for_timeout(1200)
                        evidence["configured_branches"] = page.evaluate("""async () => {
                            const store=document.querySelector('#app').__vue__.$store;
                            const found=new Map();let total=null;
                            for(let page=1;page<=200;page++){
                                const dto=await store.dispatch('app/get',{url:'Branches?pageNumber='+page+'&pageSize=500'});
                                if(!Array.isArray(dto?.pageData)||!Number.isInteger(dto.totalRecords))
                                    return {complete:false,reason:'Unexpected pagination shape'};
                                if(total!==null&&total!==dto.totalRecords)
                                    return {complete:false,reason:'Total changed during read'};
                                total=dto.totalRecords;const before=found.size;
                                for(const row of dto.pageData){
                                    if(!row.id)return {complete:false,reason:'Missing branch identity'};
                                    found.set(row.id,Object.fromEntries(Object.entries(row).filter(([k])=>
                                        ['id','arabicName','activityType','costPricePolicy','taxPolicy'].includes(k))));
                                }
                                if(found.size===total)return {complete:true,total,records:[...found.values()]};
                                if(found.size===before||found.size>total)
                                    return {complete:false,reason:'Pagination made no progress',total};
                            }return {complete:false,reason:'Existing pagination safety bound reached',total};
                        }""")
                        evidence["branch_policy_options"] = page.evaluate("""() => {
                            const queue=[document.querySelector('#app').__vue__],seen=new Set(),found=[];
                            while(queue.length){
                                const vm=queue.shift();if(!vm||seen.has(vm))continue;seen.add(vm);
                                queue.push(...(vm.$children||[]));
                                const options=vm.$props?.options;
                                if(!Array.isArray(options)||!options.length)continue;
                                const text=JSON.stringify(options);
                                if(/PricesAverage|NetBased|PriceIncluded|ItemBased/.test(text))
                                    found.push(options.map(o=>typeof o==='object'
                                        ? Object.fromEntries(Object.entries(o).filter(([k,v])=>
                                            /^(id|code|value|label|text|name|arabicName|englishName)$/.test(k)
                                            && ['string','boolean','number'].includes(typeof v)))
                                        : o));
                            }return found;
                        }""")

                    if route == "branches":
                        evidence["branch_edit_links"] = page.locator("a[href*='branches/edit']").evaluate_all(
                            "els=>els.map(e=>({href:e.getAttribute('href'),text:e.innerText,title:e.title}))")
                    evidence["settings_screens"].append({
                        "route": route,
                        "cost_labels": page.locator("label, h4, h5, button").all_inner_texts(),
                        "visible_tabs": page.locator("[role=tab]").all_inner_texts(),
                        "cost_text": [line for line in page.locator("body").inner_text().splitlines() if any(term in line for term in ["تكلف", "V2", "ضريب", "الصرف", "الجرد"])],
                        "switches": page.locator("input[type=checkbox]").evaluate_all(
                            "els => els.map(e=>({id:e.id,checked:e.checked,disabled:e.disabled}))")
                    })
        except Exception as error:
            evidence["failure"] = type(error).__name__
            evidence["failure_detail"] = str(error).replace(os.environ["ERP_TEST_USER"], "[redacted]").replace(os.environ["ERP_TEST_PASS"], "[redacted]")[:1200]
            evidence["failure_route"] = page.evaluate("location.hash")
            evidence["failure_controls"] = page.locator("button, [role=tab], h4").all_inner_texts()
        finally:
            browser.close()
            (EVIDENCE / "discovery.json").write_text(
                json.dumps(evidence, ensure_ascii=False, indent=2), encoding="utf-8")


def inspect_opening(page, evidence):
    """Read actual router/forms without saving, posting or changing branch settings."""
    routes = page.evaluate("""() => {
      const router=document.querySelector('#app').__vue__.$router;
      const output=[];
      function visit(routes,parent='') { for(const r of routes) {
        const path=r.path.startsWith('/')?r.path:parent+'/'+r.path;
        output.push({path,name:r.name||null});visit(r.children||[],path);
      }}
      if(typeof router.getRoutes==='function') return router.getRoutes().map(r=>({path:r.path,name:r.name||null}));
      visit(router.options.routes);return output;
    }""")
    relevant = [r for r in routes if any(t in (r['path']+' '+str(r['name'])).lower()
                for t in ('item', 'addition', 'receiv', 'opening', 'costhistory', 'cost-history'))]
    evidence['opening_routes'] = relevant
    evidence['opening_forms'] = []
    for route in relevant:
        path=route['path']
        if path.lower().rstrip('/') not in ('/items/new', '/addition-order/new'):
            continue
        page.goto(ORIGIN+'/#'+path, wait_until='domcontentloaded')
        page.wait_for_function("""expected => {
          const r=document.querySelector('#app')?.__vue__?.$router?.currentRoute;
          return r?.path.toLowerCase().replace(/\/$/,'')===expected.toLowerCase().replace(/\/$/,'') && r.matched.length>0;
        }""", arg=path, timeout=30000)
        page.locator('form:visible').first.wait_for(timeout=45000)
        page.screenshot(path=EVIDENCE / ('opening-'+path.strip('/').replace('/','-')+'.png'), full_page=True)
        form = {'path':path}
        form['labels'] = page.locator('[data-title],label,button,[role=tab],h4').evaluate_all(
            "els=>els.filter(e=>e.getClientRects().length).map(e=>({tag:e.tagName,title:e.getAttribute('data-title'),text:e.innerText?.trim()}))")
        form['fields'] = page.locator('input,select').evaluate_all(
            "els=>els.filter(e=>e.getClientRects().length).map(e=>({name:e.name,type:e.type,disabled:e.disabled,title:e.closest('[data-title]')?.getAttribute('data-title')}))")
        form['options'] = page.locator('select option').all_text_contents()
        form['text'] = page.locator('form:visible').all_inner_texts()
        form['vue_keys'] = page.evaluate("""() => {
          const q=[document.querySelector('#app').__vue__],seen=new Set(),out=[];
          while(q.length){const v=q.shift();if(!v||seen.has(v))continue;seen.add(v);q.push(...(v.$children||[]));
            const keys=Object.keys(v.$data||{});if(keys.some(k=>/item|order|transaction/i.test(k)))out.push({name:v.$options.name||null,keys});
          }return out;
        }""")
        evidence['opening_forms'].append(form)


if __name__ == "__main__":
    discover()

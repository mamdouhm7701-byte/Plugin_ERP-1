package SuiteSupport;

import org.json.JSONArray;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;

final class UiElementCapture {
    private UiElementCapture() {}

    static JSONArray capture(WebDriver driver) {
        return new JSONArray(
                (java.util.Collection<?>)
                        ((JavascriptExecutor) driver)
                                .executeScript(
                                        """
                                        const nodes = [...document.querySelectorAll('body *:not(script,style,svg *,noscript)')];
                                        const shown=e=>!!e?.getClientRects().length && e.checkVisibility({opacityProperty:true,visibilityProperty:true});
                                        const locate=e=>{
                                          const tag=e.localName;
                                          let css='', node=e, strategy='position';
                                          while(node){
                                            const id=node.id;
                                            if(id && !/^(?:apexcharts|__BVID|vs[0-9]|.*[0-9]{4})/.test(id) && /^[a-zA-Z_][a-zA-Z0-9_-]{0,70}$/.test(id) &&
                                                document.querySelectorAll('#'+CSS.escape(id)).length===1){
                                              css='#'+CSS.escape(id)+css;
                                              if(node===e) strategy='id';
                                              break;
                                            }
                                            let i=1;
                                            for(let p=node.previousElementSibling;p;p=p.previousElementSibling)
                                              if(p.localName===node.localName)i++;
                                            css=CSS.escape(node.localName)+':nth-of-type('+i+')'+css;
                                            node=node.parentElement;
                                            if(node)css='>'+css;
                                          }
                                          if(strategy==='position'){
                                            for(const key of ['data-testid','data-test','name','placeholder','aria-label']){
                                              const value=e.getAttribute(key);
                                              if(!value || value.length>70 || /[0-9]{4}/.test(value))continue;
                                              const candidate=CSS.escape(tag)+'['+key+'='+CSS.escape(value)+']';
                                              if(document.querySelectorAll(candidate).length===1){
                                                css=candidate; strategy=key; break;
                                              }
                                            }
                                          }
                                          return {css,strategy};
                                        };
                                        const title=e=>e?.innerText?.replace(/\\s*\\(Click to sort[^)]*\\)/gi,'').trim().slice(0,70)||null;
                                        const context=e=>{
                                          if(!e.matches('table,th,button,input,textarea,select,[role=combobox],.app-date-picker__trigger'))return {};
                                          const table=e.closest('table'), cell=e.closest('td');
                                          const dialog=!!e.closest('[role=dialog],.modal');
                                          const scope=e.closest('thead')?'header':cell?'row':e.matches('table')?'table':e.closest('form')?'form':'page';
                                          const extra={scope,dialog};
                                          if(e.matches('table')){
                                            const rows=[...e.tBodies].flatMap(b=>[...b.rows]).filter(r=>shown(r)&&!r.matches('.b-table-empty-row,.b-table-busy-slot'));
                                            return {...extra,listPage:!!e.closest('.ps-list-page'),rowCount:rows.length,keyedRows:rows.length>0&&rows.every(r=>r.hasAttribute('data-pk'))};
                                          }
                                          if(cell && table?.tHead?.rows.length===1){
                                            const headers=[...table.tHead.rows[0].cells];
                                            const index=cell.getAttribute('aria-colindex');
                                            const head=index&&headers.find(h=>h.getAttribute('aria-colindex')===index);
                                            if(head || [...headers,...cell.parentElement.cells].every(c=>c.colSpan===1))
                                              extra.column=title(head||headers[cell.cellIndex]);
                                          }
                                          const field=e.closest('fieldset'), before=field?.previousElementSibling;
                                          extra.field=title(field?.querySelector(':scope > legend')) ||
                                            (before?.matches('h5,h6,label')?title(before):null);
                                          const date=e.closest('.app-date-picker'), select=e.closest('.v-select');
                                          if(date && e.matches('.app-date-picker__trigger,input'))extra.widget=date.matches('.app-date-picker--range')?'date-range':'date';
                                          if(select)extra.widget='combobox';
                                          const proxy=e.matches('input[type=checkbox],input[type=radio]')?
                                            [...(e.labels||[])].find(shown):e.matches('input.vs__search')?select?.querySelector('.vs__dropdown-toggle'):null;
                                          if(shown(proxy)){
                                            const target=locate(proxy);
                                            if(document.querySelectorAll(target.css).length===1)extra.proxyCss=target.css;
                                          }
                                          return extra;
                                        };
                                        return nodes.map(e=>{
                                          const tag=e.localName;
                                          const {css,strategy}=locate(e);
                                          const matches=document.querySelectorAll(css);
                                          const attr=k=>e.getAttribute(k);
                                          return {tag,css,strategy,...context(e),unique:matches.length===1&&matches[0]===e,count:matches.length,
                                            controlLabel:e.labels?.[0]?.innerText?.trim().slice(0,60)||null,
                                            testId:attr('data-testid')||attr('data-test'),ariaLabel:attr('aria-label'),
                                            type:attr('type'),name:attr('name'),role:attr('role'),placeholder:attr('placeholder'),
                                            label:['button','label','th'].includes(tag)?title(e):null,
                                            periodOption:attr('role')==='option' && /من تاريخ.*[اإ]ل[ىي] تاريخ|from date.*to date/i.test(title(e))?true:null,
                                            visible:shown(e),
                                            disabled:e.matches(':disabled')||!!e.closest('[aria-disabled=true],.vs--disabled,[inert]'),readonly:e.matches('[readonly],[aria-readonly=true]'),
                                            required:e.matches(':required,[aria-required=true]'),expanded:attr('aria-expanded'),
                                            checked:e.matches('input[type=checkbox],input[type=radio]')?e.checked:null,
                                            dynamicHint:!!e.closest('[aria-expanded],[aria-live],tbody,[role=dialog],.v-select,.dropdown')};
                                        });
                                        """));
    }
}

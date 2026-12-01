from pathlib import Path
import json,html,re
root=Path(__file__).parent
data=json.loads((root/"results.json").read_text(encoding="utf8"))
path=root/"COST_V2_FINAL_REPORT.html"
text=path.read_text(encoding="utf8")
rows=[]
for case in data["cases"]:
 values=[case.get(k,"") for k in ("id","module","screen","title","designStatus")]
 labels={"Blocked":"متعذر","Not Executed":"لم ينفذ","Failed – Automation Issue":"تعثر الأتمتة أو التنظيف","Passed":"ناجح"}
 values+=[labels.get(case["status"],case["status"])]
 rows.append("<tr>"+"".join("<td>"+html.escape(str(v))+"</td>" for v in values)+"</tr>")
text=re.sub(r"<tbody>.*?</tbody>","<tbody>"+"".join(rows)+"</tbody>",text,flags=re.S)
text=re.sub(r"السيناريوهات الأولية [^،]+،","السيناريوهات الأولية "+str(len(data["cases"]))+"،",text)
if data["attempts"]:
 count=len({a["caseId"] for a in data["attempts"]})
 runs=len(data["attempts"])
 paragraph=f"التغطية الفعلية غير مكتملة. الأدلة الأصلية محفوظة: {count} معرفات مستقلة عبر {runs} تنفيذات تاريخية؛ لا تشمل هذه الأرقام كل الجولات اللاحقة. جولة الاستوديو المحلية توقفت مع عدم اكتمال التنظيف؛ عداداتها الخام 1 ناجح و5 فاشلة و10 متخطاة، ولم يبدأ ذيل المخزون والفروع. مجموعة الافتتاحي تضم15 عائلة سيناريو؛ حالة كل منها وأدلتها موضحة أدناه. فحوص الحسابات والاسترداد المحلية منفصلة عن التنفيذ الفعلي. توضيح المستخدم يعتمد صحة الأرقام المرتجعة كدليل وظيفي على تاريخ التكلفة؛ لم تفحص صفوف قاعدة البيانات. العيوب الحرجة وفجوات المطابقة تمنع اعتماد الإصدار."
 text=re.sub(r"نُفذت حالة شراء فعلية واحدة.*?لم يثبت بعد\.",paragraph,text,flags=re.S)
 text=re.sub(r"(?:نُفذت \d+ حالتين مستقلتين|عدد الحالات المستقلة المنفذة \d+).*?لم يكتملا\.",paragraph,text,flags=re.S)
 text=re.sub(r"التغطية الفعلية غير مكتملة.*?تمنع اعتماد الإصدار\.",paragraph,text,flags=re.S)
if data.get("defects"):
 defects="<section><h2>فروق تحت التحقيق</h2>"+"".join("<h3>"+html.escape(b["id"]+" — "+b["title"])+"</h3><p>"+html.escape(b["actual"])+"</p><p>"+html.escape(b["remainingInvestigation"])+"</p>" for b in data["defects"])+"</section>"
 text=re.sub(r"<section data-defects>.*?</section>","",text,flags=re.S)
 text=text.replace("</main>",defects.replace("<section>","<section data-defects>",1)+"</main>")
opening=[c for c in data['cases'] if c.get('group')=='Opening Balance & Cost Initialization']
if opening:
 section='<section data-opening id="opening-balance"><h2>الرصيد الافتتاحي وتهيئة التكلفة</h2><p dir="ltr">Opening Balance &amp; Cost Initialization</p><p>المساران المشاهدان: كارت الصنف، وإذن استلام مع اختيار «إذن إفتتاحي». النتائج المتوقعة والفعلية منفصلة لكل خطوة؛ لا يعني تجهيز الأتمتة نجاح التنفيذ. الدليل المعتمد لتاريخ التكلفة هو مطابقة الأرقام المرتجعة وفق توضيح المستخدم، دون فحص قاعدة البيانات مباشرة. إعادة الحساب التاريخي مشروطة بالدعم، والتقريب المعروض لا يثبت دقة المحرك الداخلية.</p>'
 for c in opening:
  section+='<details><summary>'+html.escape(c['id']+' — '+c['title'])+'</summary><p>'+html.escape(str(c.get('actualResult') or c.get('blockReason') or 'لم ينفذ'))+'</p><ol>'
  for step in c['steps']:
   section+='<li><p>'+html.escape(step['action'])+'</p><p><strong>المتوقع: </strong>'+html.escape(step['expected'])+'</p><p><strong>الفعلي: </strong>'+html.escape(str(step.get('actual') or 'لم ينفذ'))+'</p></li>'
  section+='</ol>'
  if c.get('executions'):
   section+='<h3>النتائج حسب سياسة التكلفة</h3><ul>'
   for run in c['executions']:
    values=[str(run.get('costPolicy','')),str(run.get('actualResult') or run.get('actual') or 'لم ينفذ')]
    if run.get('screen'): values.insert(1,str(run['screen']))
    if run.get('expectedCOGS') is not None:
     values.append('تكلفة البيع: المتوقع '+str(run['expectedCOGS'])+'؛ الفعلي '+str(run.get('actualCOGS','لم يتحقق')))
    section+='<li>'+html.escape(' — '.join(values))+'</li>'
   section+='</ul>'
  section+='</details>' 
 section+='</section>'
 text=re.sub(r'<section data-opening.*?</section>','',text,flags=re.S)
 text=text.replace('</main>',section+'</main>')
if checklist := data.get("baseChecklist"):
 counts=checklist["counts"]
 labels={"Partial":"تحقق جزئي","Failed":"فرق مثبت","Passed":"ناجحة","Not Executed":"بلا دليل تنفيذ مطابق","Blocked":"متعذرة"}
 sections={}
 for c in checklist["cases"]: sections.setdefault(c["section"],[]).append(c)
 block=['<section data-base-checklist id="base-checklist"><h2>مطابقة قائمة الحالات الأساسية</h2>',
        f'<p>تضم القائمة {counts["baseCases"]} حالة في {counts["sections"]} قسمًا. ترتبط {counts["withIdentifiedSuiteMethod"]} حالة باختبار محدد في حزمة الاستوديو. يُحسب كل معرّف مرة واحدة.</p>',
        '<p>'+' · '.join(f'{label} {counts["byStatus"].get(key,0)}' for key,label in labels.items())+'</p>']
 for section,cases in sections.items():
  block.append('<details><summary>'+html.escape(section)+f' ({len(cases)})</summary><ul>')
  for c in cases:
   links=' '.join('<a href="'+html.escape(ref,quote=True)+'">دليل '+str(i)+'</a>' for i,ref in enumerate(c.get("evidence",[]),1))
   block.append('<li><bdi>'+html.escape(c['id'])+'</bdi> '+html.escape(c['title'])+' — '+labels[c['status']]+' '+links+'</li>')
  block.append('</ul></details>')
 block.append('</section>')
 text=re.sub(r'<section data-base-checklist.*?</section>','',text,flags=re.S)
 text=text.replace('<main>','<main>'+''.join(block),1)
path.write_text(text,encoding="utf8")

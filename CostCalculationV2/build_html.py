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
 paragraph=f"التغطية الفعلية غير مكتملة. الأدلة الأصلية محفوظة: {count} معرفات مستقلة عبر {runs} تنفيذات تاريخية؛ لا تشمل هذه الأرقام كل الجولات اللاحقة. تُراجع الحالة الحالية من قائمة الـ٢٤٨ حالة وأدلة كل حالة أدناه. التشغيل المنقطع دون ملف ختام لا يثبت اكتمال الاختبارات أو التنظيف. فحوص الحسابات والاسترداد المحلية منفصلة عن التنفيذ الفعلي. توضيح المستخدم يعتمد صحة الأرقام المرتجعة كدليل وظيفي على تاريخ التكلفة؛ لم تفحص صفوف قاعدة البيانات. العيوب الحرجة وفجوات المطابقة تمنع اعتماد الإصدار."
 text=re.sub(r"نُفذت حالة شراء فعلية واحدة.*?لم يثبت بعد\.",paragraph,text,flags=re.S)
 text=re.sub(r"(?:نُفذت \d+ حالتين مستقلتين|عدد الحالات المستقلة المنفذة \d+).*?لم يكتملا\.",paragraph,text,flags=re.S)
 text=re.sub(r"التغطية الفعلية غير مكتملة.*?تمنع اعتماد الإصدار\.",paragraph,text,flags=re.S)
if data.get("defects"):
 defects="<section><h2>فروق تحت التحقيق</h2>"+"".join("<h3>"+html.escape(b["id"]+" — "+b["title"])+"</h3><p>"+html.escape(b["actual"])+"</p><p>"+html.escape(b["remainingInvestigation"])+"</p>" for b in data["defects"])+"</section>"
 for bug in data["defects"]:
  for evidence in bug.get("ordinaryTestReproductions20261202",[]):
   extra='<p><b>'+html.escape(bug['id'])+' — دليل إضافي على التست العادي:</b> '+html.escape(evidence['caseId'])
   if evidence.get('lineObservations'):
    extra+='؛ '+html.escape(' · '.join('تكلفة صنف '+str(i)+': المتوقع '+str(row['expectedUnitCost'])+' والفعلي '+str(row['actualUnitCost']) for i,row in enumerate(evidence['lineObservations'],1)))
   else:
    extra+='؛ تكلفة الوحدة المتوقعة '+html.escape(evidence['expectedUnitCostAtSix'])+' والفعلية '+html.escape(evidence['actualUnitCost'])
   extra+='؛ القيمة المتوقعة '+html.escape(evidence['expectedInventoryValue'])+' والفعلية المحسوبة '+html.escape(evidence['actualDerivedInventoryValue'])
   extra+='. <a href="'+html.escape(evidence['evidence'],quote=True)+'">الأرقام المحفوظة</a>؛ وضع تجهيز دون ادعاء تفعيل V2.</p>'
   defects=defects.replace('</section>',extra+'</section>')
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
if continuation:=data.get("continuation20261202"):
 text=re.sub(r'<section data-continuation.*?</section>','',text,flags=re.S)
 current='<section data-continuation id="current-continuation"><h2>استكمال التكلفة المعزولة — ٢ ديسمبر ٢٠٢٦</h2>'
 current+='<p><strong>التغطية غير مكتملة، والدمج في المشروع العام مؤجل.</strong> شملت الجولة ثمانية تنفيذات فعلية ذات قراءات مالية: توليفتان للتحويل إلى مخزن بتكلفة مختلفة، وتوليفتان للشراء ثم التحويل ثم البيع، وتوليفتان للاستلام المرتبط، وتوليفتان للتصنيع بخامتين. طابقت توليفة واحدة المقارنات، وظهرت فروق عددية في سبع. محاولتا تجهيز القبول ومحاولة اختيار الفرع التي لم تصل للحركات منفصلة عن هذه الأرقام.</p>'
 current+='<ul><li><bdi>COST-V2-BUG-010</bdi>: متوسط تكلفة مخزن الوجهة أصبح ١٠ بدل ١٣٫٣٣٣٣٣٣؛ فرق قيمة محسوب ٥٠٠.</li><li><bdi>COST-V2-BUG-002</bdi>: الرحلة المركبة أكدت تكلفة مبيعات صفر بدل ٢٠ تحت السياستين.</li><li><bdi>COST-V2-BUG-011</bdi>: الاستلام حفظ أربع وحدات بتكلفة ٢٠، لكن تكلفة المخزن بقيت صفرًا بعد نافذة الملاحظة.</li></ul>'
 current+='<p>تأكد تنظيف التنفيذات المالية الثمانية، بما فيها استرجاع محدد للتنفيذ الأخير. بقي سجل تجهيز سابق واحد يضم مخزنًا وحسابيه التابعين؛ حُفظ السجل والفرع دون حذف بالقوة. فحوص التنظيف والنتائج المالية منفصلة. اختبارات القبول والرفض المعلق تحتاج تجهيزًا مناسبًا؛ التحويل داخل الفرع نفسه مقبول تلقائيًا.</p>'
 current+='<p><a href="#base-checklist">الحالات الأساسية وروابط الأدلة</a> · ملفات Excel السابقة تحتفظ بنتائج إصدارها؛ هذا التقرير وسجل النتائج هما نسخة الاستكمال الحالية.</p></section>'
 text=text.replace('<main>','<main>'+current,1)
text=re.sub(r'<section data-environment-blocker.*?</section>','',text,flags=re.S)
if data.get("environmentBlocker20261202") and not data.get("ordinaryTestPreparation20261202"):
 block='<section data-environment-blocker><h2>التاسك غير مكتملة — تعذر دخول بيئة التكلفة</h2>'
 block+='<p>التنفيذ الحي متعذر حاليًا لأن المتصفح يمنع اتصال واجهة بيئة التكلفة بخدمة الدخول بسبب إعداد CORS. حالات التغطية الجديدة ما زالت مجهزة ولم تُنفّذ؛ لا تُحسب محاولات الدخول اختبارات تكلفة ناجحة أو فاشلة.</p>'
 block+='<p>نجح ٤٠ فحصًا محليًا، والحزمة المستقلة تضم ٣٠ اختيارًا و١٦ عائلة اختبار. حارس التنفيذ يستبعد التوليفة التي وصلت لنهاية التحقق من قبل، حتى لو كشفت عيب تطبيق. الدمج محظور حتى يصدر أمر صريح من صاحب المشروع.</p>'
 block+='<p><a href="evidence/connectivity-diagnosis-bad7ac86-ad67-4791-887e-0637904e3ce5/result.json">دليل حجب اتصال المتصفح</a> · <a href="remaining-execution-queue-rebuilt-20261202.json">اختيارات الاستكمال المحددة</a></p></section>'
 text=text.replace('<main>','<main>'+block,1)
text=re.sub(r'<section data-ordinary-preparation.*?</section>','',text,flags=re.S)
if data.get("ordinaryTestPreparation20261202"):
 prep='<section data-ordinary-preparation><h2>تجهيز الحالات على التست العادي</h2><p>الهدف الحالي <bdi>http://test.plugin-erp.com:15055</bdi> لتجهيز الأتمتة واختبارها في مساحة معزولة. فحص الدخول الأولي نجح دون إنشاء حركات؛ نتائج الأتمتة اللاحقة منفصلة أدناه. هدف التحقق من تعديل الديف سيُحدد لاحقًا، والدمج يتطلب أمرًا صريحًا.</p>'
 prep+='<p>نسخة التصميم تضم ٢٤٨ حالة بنفس معرّفات القائمة الأصلية. الشروط والأسئلة موضحة داخل كل حالة. أرقام القائمة التاريخية لا تمثل نجاح جميع حالات التجهيز الحالية.</p><p><a href="MANUAL_TEST_CASES.html">افتح حالات الاختبار بالعربي مع البحث</a> · <a href="manual-cases.json">المصدر القابل للتتبع</a></p></section>'
 text=text.replace('<main>','<main>'+prep,1)
text=re.sub(r'<section data-ordinary-automation.*?</section>','',text,flags=re.S)
if current:=data.get('ordinaryAutomationGaps20261202'):
 block='<section data-ordinary-automation><h2>استكمال أتمتة التكلفة — التست العادي</h2>'
 block+=f'<p>أضيفت {current["newMethods"]} عائلة اختبار لعدد {current["newManualCount"]} حالة ناقصة، مع إعادة استخدام تغطية {len(current.get("reusedManualIds",[]))} حالات دون تكرارها. الحزمة المعزولة تضم {current["canonicalContexts"]} اختيارًا و{current["canonicalMethodFamilies"]} عائلة. نجح {current["localContractsPassed"]} فحصًا محليًا؛ لا تعني هذه الأرقام اكتمال التنفيذ الحي.</p>'
 block+='<p>النتائج التالية تخص الدومين العادي وفي وضع التجهيز. لا تثبت تفعيل V2 أو قبول تعديل الديف. التنظيف والنتيجة الحسابية مستقلان، والدمج غير مصرح به.</p><ul>'
 if current.get('unreadableExecutionEvidence'):
  block+='<li><strong>يوجد دليل تنفيذ غير مقروء بعد انقطاع الجولة.</strong> لا يعد نجاحًا أو عدم تنفيذ، ولا تعاد الحالة أو تحذف بياناتها قبل حسم سجل الاسترجاع. <a href="evidence/ordinary-interrupted-null-evidence-20261202/result.json">تفاصيل الملفات المحفوظة وحدود الاسترجاع</a></li>'
 for execution in current.get('executions',[]):
  label=' · '.join([','.join(execution.get('caseIds',[])),execution.get('costPolicy',''),execution.get('status') or 'قيد التنفيذ',
                   'نقاط فحص غير مطابقة: '+str(execution.get('numericalMismatches',0)), 'التنظيف: '+str(execution.get('cleanup') or 'قيد المتابعة'),
                   'الفرع: '+str(execution.get('branchCleanup') or 'قيد المتابعة')])
  block+='<li>'+html.escape(label)+' <a href="'+html.escape(execution['evidence'],quote=True)+'">الدليل</a></li>'
  if execution.get('subsequentCleanupEvidence'):
   block+='<li><a href="'+html.escape(execution['subsequentCleanupEvidence'],quote=True)+'">تأكيد الاسترجاع المحدد اللاحق لهذه الحالة</a>؛ نتيجة الجولة الأصلية محفوظة دون تعديل.</li>'
  if execution.get('interpretationEvidence'):
   block+='<li><a href="'+html.escape(execution['interpretationEvidence'],quote=True)+'">تفسير الدليل وحدود الحكم</a>؛ النتيجة الأصلية محفوظة، وعدم تطابق فحص الأتمتة لا يثبت وحده عيبًا في التطبيق.</li>'
 block+='</ul><p><a href="remaining-execution-queue-rebuilt-20261202.json">الحالات المتبقية وحالة الجولة الجارية</a></p></section>'
 text=text.replace('<main>','<main>'+block,1)
path.write_text(text,encoding="utf8")

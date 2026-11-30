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
 paragraph=f"عدد الحالات المستقلة المنفذة {count} عبر {runs} تنفيذات بتوليفات بيانات مختلفة. شراء10 وحدات بسعر10 أثبت تكلفة مخزون10 ورصيد10. البيع احتفظ بتكلفة البداية80 أو0 بدل10؛ في حالة البداية صفر ثبت الرصيد النهائي6. نجح20 اختبارًا محليًا. التنظيف احتفظ بحسابات ومخازن مملوكة رفض النظام حذفها، والتحقيق مستمر. التغطية الكاملة وربط الاستوديو لم يكتملا."
 text=re.sub(r"نُفذت حالة شراء فعلية واحدة.*?لم يثبت بعد\.",paragraph,text,flags=re.S)
 text=re.sub(r"(?:نُفذت \d+ حالتين مستقلتين|عدد الحالات المستقلة المنفذة \d+).*?لم يكتملا\.",paragraph,text,flags=re.S)
if data.get("defects"):
 defects="<section><h2>فروق تحت التحقيق</h2>"+"".join("<h3>"+html.escape(b["id"]+" — "+b["title"])+"</h3><p>"+html.escape(b["actual"])+"</p><p>"+html.escape(b["remainingInvestigation"])+"</p>" for b in data["defects"])+"</section>"
 text=re.sub(r"<section data-defects>.*?</section>","",text,flags=re.S)
 text=text.replace("</main>",defects.replace("<section>","<section data-defects>",1)+"</main>")
path.write_text(text,encoding="utf8")

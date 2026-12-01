import fs from "node:fs/promises";
import { createRequire } from "node:module";
import { pathToFileURL } from "node:url";
const runtimeRequire = createRequire(new URL("./evidence/report-runtime/package.json", import.meta.url));
const { Workbook, SpreadsheetFile, FileBlob } = await import(pathToFileURL(runtimeRequire.resolve("@oai/artifact-tool")).href);
const root = new URL("./", import.meta.url);
const data = JSON.parse(await fs.readFile(new URL("results.json", root), "utf8"));
const state = value => ({"Not Executed":"لم ينفذ","Blocked":"متعذر","Passed":"نجح","Failed – Product Bug":"فشل بسبب عيب في المنتج","Failed – Automation Issue":"تعثر الأتمتة أو التنظيف"}[value] || value);
const definitions = [
 ["COST_V2_TEST_CASES", ["رقم الحالة","المتطلب","الوحدة","الشاشة","العنوان","الهدف","سياسة التكلفة","سياسة الضريبة","الصرف","النشاط","الشروط السابقة","اكتمال التصميم","الحالة","الخطوات والنتائج المتوقعة","النتيجة الفعلية","تفصيل الحساب","سبب التعذر"],
 c => [c.id,c.requirement,c.module,c.screen,c.title,c.objective,c.costPolicy,c.taxPolicy,c.disbursement,c.activity,c.preconditions,c.designStatus,state(c.status),(c.steps||[]).map(s=>s.step+". "+s.action+" — المتوقع "+s.expected).join("\n"),c.actualResult,c.calculation||null,c.blockReason||null]],
 ["COST_V2_COVERAGE_MATRIX", ["رقم الحالة","المتطلب","الوحدة","الشاشة","سياسة التكلفة","سياسة الضريبة","الصرف","النشاط","التغطية المصممة","التغطية المؤتمتة","التنفيذ","طريقة الاختيار"],
 c => [c.id,c.requirement,c.module,c.screen,c.costPolicy,c.taxPolicy,c.disbursement,c.activity,c.designStatus||"مسودة",c.automationStatus||"لم تؤتمت",state(c.status),c.configurationCoverage||"التوليفات الفعلية لم تحصر بعد"]],
 ["COST_V2_EXECUTION_REPORT", ["رقم الحالة","الوحدة","الشاشة","سياسة التكلفة","السياسة الضريبية","الصرف","الحالة","التكلفة المتوقعة","التكلفة الفعلية","فرق التكلفة","الرصيد المتوقع","الرصيد الفعلي","فرق الرصيد","النتيجة وحدود التنفيذ"],
 c => [c.id,c.module,c.screen,c.costPolicy,c.taxPolicy,c.disbursement,state(c.status),c.expectedCost,c.actualCost,null,c.expectedBalance,c.actualBalance,null,c.actualResult||c.blockReason||"تفصيل خطوات الحالة وتجهيز الأتمتة لم يكتمل"]],
 ["COST_V2_BUG_REPORT", ["رقم العيب","الوحدة","الشاشة","سياسة التكلفة","الصرف","الحالة","العنوان","الخطورة","الشروط السابقة","خطوات الإعادة","المتوقع","الفعلي","الفارق العددي","الأثر","التحقيق المتبقي","الأدلة"],
 null]
];
const inspectOnly=process.argv.includes("--inspect-only");
const states={"Not Executed":"لم ينفذ","Blocked":"متعذر","Passed":"نجح","Failed – Product Bug":"فشل بسبب عيب في المنتج","Failed – Automation Issue":"تعثر الأتمتة أو التنظيف"};
function replaceTable(sheet,headers,rows){
 const previous=sheet.getUsedRange().values;
 const width=previous[0].length, height=previous.length;
 const existing=sheet.tables.items[0];
 const tableName=existing.name, tableStyle=existing.style;
 for(let col=width;col<headers.length;col++){
  sheet.getRangeByIndexes(0,col,height,1).copyFrom(sheet.getRangeByIndexes(0,width-1,height,1),"all");
  sheet.getRangeByIndexes(0,col,1,1).format.columnWidth=24;
 }
 for(let index=height;index<=rows.length;index++){
  sheet.getRangeByIndexes(index,0,1,headers.length).copyFrom(sheet.getRangeByIndexes(1,0,1,headers.length),"all");
  sheet.getRangeByIndexes(index,0,1,headers.length).format.rowHeight=sheet.getRange("A2").format.rowHeight;
 }
 if(width!==headers.length || rows.length!==height-1){
  existing.delete();
  const fresh=sheet.tables.add(`A1:${String.fromCharCode(64+headers.length)}${rows.length+1}`,true,tableName);
  fresh.style=tableStyle;
 }
 sheet.getRange("A1").write([headers,...rows]);
 sheet.getRangeByIndexes(0,0,1,headers.length).format.horizontalAlignment="center";
 sheet.getRangeByIndexes(0,0,rows.length+1,headers.length).format.verticalAlignment="center";
}
for (const [name, headers, row] of definitions) {
 const destination=new URL(name+".xlsx",root).pathname.replace(/^\/([A-Za-z]:)/,"$1");
 const wb=await SpreadsheetFile.importXlsx(await FileBlob.load(destination));
 if(process.argv.includes("--help-table")){
  console.log(wb.help("table",{search:"resize|range|columns",include:"index,examples,notes",maxChars:2500}).ndjson);break;
 }
 if(inspectOnly){
  const summary=await wb.inspect({kind:"workbook,sheet,table",maxChars:3000,tableMaxRows:3,tableMaxCols:6});
  await fs.writeFile(new URL("evidence/"+name+"-before.ndjson",root),summary.ndjson);
  const image=await wb.render({sheetName:"المتابعة",range:"A1:F4",format:"png"});
  await fs.writeFile(new URL("evidence/"+name+"-before.png",root),new Uint8Array(await image.arrayBuffer()));continue;
 }
 const sheet=wb.worksheets.getItem("المتابعة");
 const caseRows=name==="COST_V2_EXECUTION_REPORT"
  ? data.cases.flatMap(c=>c.executions?.length?c.executions.map(e=>({...c,...e})): [c]) : data.cases;
 const rows=(row?caseRows.map(row):data.defects.map(b=>[b.id,b.module,b.screen,b.costPolicy||"متوسط التكلفة",b.disbursement||"مباشر",b.status.startsWith("Confirmed")?"مؤكد ضمن الإعداد المنفذ":"قيد التحقيق",b.title,b.severity==="Critical"?"حرج":"مرتفع",b.preconditions||null,(b.steps||[]).map((s,i)=>(i+1)+". "+s).join("\n"),b.expected,b.actual,b.variance,b.impact,b.remainingInvestigation,b.evidence.join("\n")])).map(values=>values.map(value=>value??null));
 if(name==="COST_V2_EXECUTION_REPORT")for(const values of rows)for(const col of [7,8,10,11]){
  if(typeof values[col]==="string" && /^-?\d+(\.\d+)?$/.test(values[col]))values[col]=Number(values[col]);
 }
 replaceTable(sheet,headers,rows);
 if(name==="COST_V2_EXECUTION_REPORT")for(let i=0;i<rows.length;i++){
  const r=i+2, values=rows[i];
  if(typeof values[7]==="number" && typeof values[8]==="number")sheet.getRange(`J${r}`).formulas=[[`=I${r}-H${r}`]];
  if(typeof values[10]==="number" && typeof values[11]==="number")sheet.getRange(`M${r}`).formulas=[[`=L${r}-K${r}`]];
 }
 if(name==="COST_V2_TEST_CASES"){
  const steps=wb.worksheets.getItem("خطوات الاختبار");
  const details=[];
  for(const c of data.cases)for(const step of c.steps||[])details.push([c.id,step.step,step.action,step.expected,step.actual||null,step.executionStatus||"لم ينفذ"]);
  replaceTable(steps,["رقم الحالة","رقم الخطوة","الإجراء","المتوقع","الفعلي","حالة التنفيذ"],details);
 }
 await wb.recalculate();
 const checked=await wb.inspect({kind:"table",sheetId:sheet.name,range:`A1:${String.fromCharCode(64+headers.length)}${rows.length+1}`,include:"values,formulas",tableMaxRows:3,tableMaxCols:6,maxChars:2600});
 await fs.writeFile(new URL(name+".inspect.ndjson",root),checked.ndjson);
 const errors=await wb.inspect({kind:"match",searchTerm:"#REF!|#DIV/0!|#VALUE!|#NAME\\?|#NUM!",options:{useRegex:true,maxResults:20},maxChars:1400});
 await fs.writeFile(new URL("evidence/"+name+"-errors.ndjson",root),errors.ndjson);
 const file=await SpreadsheetFile.exportXlsx(wb);await file.save(destination);
 const first=Math.max(1,rows.length-3);
 const image=await wb.render({sheetName:sheet.name,range:`A${first}:F${rows.length+1}`,format:"png"});
 await fs.writeFile(new URL("evidence/"+name+"-updated.png",root),new Uint8Array(await image.arrayBuffer()));
}
console.log(inspectOnly?"Inspected existing workbooks without changing them":"Updated four existing workbooks from results.json");

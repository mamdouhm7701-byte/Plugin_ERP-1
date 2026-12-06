package Purches;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import io.qameta.allure.Allure;
import io.qameta.allure.model.Parameter;
import java.nio.file.*;
import java.util.*;

/** Arabic presentation and evidence only; never schedules, creates fixtures or changes an outcome. */
final class CostRunExplanation {
    private CostRunExplanation(){}
    static Set<Integer> planned(TaxPolicy tax,boolean direct,boolean taxable,boolean linkedOnly){
        var ids=new LinkedHashSet<Integer>();
        if(!linkedOnly)ids.addAll(List.of(2,5,6,7,9,10,69,70,79,149));
        if(direct&&!linkedOnly)ids.add(1);
        if(!direct)ids.addAll(List.of(8,80,82));
        if(taxable&&!linkedOnly)ids.addAll(switch(tax){
            case NET_BASED->List.of(160,162);case ITEM_BASED->List.of(165,167);case PRICE_INCLUDED->List.of(170,172);
        });
        return Set.copyOf(ids);
    }
    static String tax(TaxPolicy tax){return switch(tax){
        case NET_BASED->"الضريبة على صافي الفاتورة";case ITEM_BASED->"الضريبة على كل صنف";case PRICE_INCLUDED->"السعر شامل الضريبة";};}
    static Map<String,String> values(BranchSnapshot branch,TaxPolicy tax,String cost,boolean direct,boolean taxable){
        var values=new LinkedHashMap<String,String>();
        values.put("نطاق رحلة الشراء","تستخدم سياسة الضريبة ووضع المشتريات وطريقة التكلفة المختارين في الاستوديو؛ تُختبر الاختيارات الأخرى في تشغيلات منفصلة");
        values.put("طريقة الضريبة عند بدء الجولة",tax(branch.taxPolicy()));
        values.put("طريقة الضريبة في هذه التجربة",tax(tax));values.put("نسبة الضريبة",taxable?"15٪":"الأصناف غير خاضعة للضريبة");
        values.put("طريقة الخصم",branch.discountLevel()==DiscountLevel.TRANSACTION?"خصم على الفاتورة":"خصم على كل صنف");
        values.put("قيمة الخصم في هذه التجربة","صفر، إلا عند وجود خطوة تنص على غير ذلك");
        values.put("طريقة حساب التكلفة",cost.equals("LastPrice")?"آخر سعر شراء":"متوسط التكلفة");
        values.put("تأثير الشراء على المخزون",direct?"يزيد المخزون عند حفظ الشراء":"يزيد المخزون عند استلام الكمية");
        values.put("وضع المبيعات المختار",StockEffectSelection.sales()?"مباشر":"غير مباشر");
        values.put("ثبات الإعدادات","وضع المبيعات والمشتريات وطريقة التكلفة ثابتة منذ إنشاء الفرع؛ الحالة التي تحتاج وضعًا مختلفًا تخص تشغيلًا منفصلًا");
        values.put("طريقة الجرد",branch.stocktakingMethod()==StocktakingMethod.PERIODIC?"جرد دوري":"جرد مستمر");
        return values;
    }
    static void describe(BranchSnapshot branch,TaxPolicy tax,String cost,boolean direct,boolean taxable,
            Path output,Map<String,Object> result,boolean verified)throws Exception{
        var values=values(branch,tax,cost,direct,taxable);result.put("settingsArabic",values);result.put("settingsVerified",verified);
        var ids=planned(tax,direct,taxable,CostV2PurchaseLifecycle.linkedReceiptOnly(direct));result.put("plannedManualCaseIds",ids.stream().sorted().toList());
        String settingsHtml="<div lang=\"ar\" dir=\"rtl\"><h2>إعدادات هذه التجربة</h2><p>"+
                (verified?"تمت مراجعة الإعدادات الفعلية قبل بدء الحركات.":"هذه الإعدادات المطلوبة؛ لم يكتمل التأكد منها بعد.")+"</p><ul>";
        for(var entry:values.entrySet())settingsHtml+="<li style=\"margin-bottom:12px\"><strong>"+entry.getKey()+": </strong>"+entry.getValue()+"</li>";
        settingsHtml+="</ul><p>الحالات التالية مطلوبة لهذه التجربة، وليست حالات ناجحة تلقائيًا. نتيجة الخطوات المنفذة موضحة في مرفق نتيجة الرحلة.</p></div>";
        String html=settingsHtml+Plugin_ERP.Util.Allur.ScenarioCaseDescriptions.scopedCostHtml(
                "Purches.CostV2PurchaseLifecycle","createEditItemsDatesAndDelete",ids);
        Files.writeString(output.resolve("شرح-هذه-التجربة.html"),html);
        if(Allure.getLifecycle().getCurrentTestCase().isPresent()){
            final String description=html;
            Allure.getLifecycle().updateTestCase(test->{
                test.setName("رحلة الشراء — "+tax(tax)+" — "+(cost.equals("LastPrice")?"آخر سعر":"متوسط التكلفة")+" — "+(direct?"مباشر":"استلام منفصل"));
                test.setDescriptionHtml(description);
                test.getParameters().removeIf(p->p.getName().matches("arg[0-9]+"));
                for(var entry:values.entrySet()){
                    test.getParameters().removeIf(p->p.getName().equals(entry.getKey()));
                    test.getParameters().add(new Parameter().setName(entry.getKey()).setValue(entry.getValue()));
                }
            });
        }
    }
    static void attach(BranchSnapshot branch,TaxPolicy tax,String cost,boolean direct,boolean taxable,
            Path output,Map<String,Object> result)throws Exception{describe(branch,tax,cost,direct,taxable,output,result,true);}
    static void completed(Path output,Map<String,Object> result,List<Map<String,Object>> steps,Throwable problem)throws Exception{
        var lines=new ArrayList<String>();lines.add("نتيجة رحلة الشراء");
        lines.add(Boolean.TRUE.equals(result.get("settingsVerified"))?"تم التأكد من إعدادات التجربة.":"التجربة توقفت قبل التأكد من الإعدادات؛ لا توجد تغطية مالية مكتملة.");
        lines.add("عدد نقاط مراجعة الرصيد التي وصلت إليها التجربة: "+steps.size());
        lines.add(problem==null?"اكتملت الخطوات التي لم يمنعها البرنامج؛ راجع النتيجة النهائية وأي خطوة لم تتنفذ.":"توقفت الرحلة؛ الخطوات التالية لم تُنفذ، ولا تُحسب الحالات المرتبطة ناجحة.");
        result.put("manualCoverageClaim","No independent manual case pass inferred from a grouped journey");
        Files.writeString(output.resolve("نتيجة-الرحلة.txt"),String.join("\n",lines));
        if(Allure.getLifecycle().getCurrentTestCase().isPresent())Allure.addAttachment("نتيجة الخطوات المنفذة",String.join("\n",lines));
    }
}

package Purches;

import java.math.BigDecimal;
import java.util.*;

/** Compare immutable financial fields; return-status/link metadata may legitimately change. */
final class CostV2SourceDocument {
    private CostV2SourceDocument(){}
    static List<String> differences(Map<String,Object> before,Map<String,Object> after){
        var differences=new ArrayList<String>();
        for(String key:List.of("id","storeId","dealerId","transactionDate","total","discountValue","netBeforeTaxes","totalTaxes","net"))
            compare(before,after,key,key,differences);
        var a=(List<?>)before.get("lines");var b=(List<?>)after.get("lines");
        if(a==null||b==null||a.size()!=b.size()){differences.add("lines.count");return differences;}
        for(int i=0;i<a.size();i++)for(String key:List.of("id","itemId","unitId","unitConversionRate","quantity","price","costPrice","net"))
            compare((Map<?,?>)a.get(i),(Map<?,?>)b.get(i),key,"lines["+i+"]."+key,differences);
        return differences;
    }
    private static void compare(Map<?,?> a,Map<?,?> b,String key,String path,List<String> differences){
        Object left=a.get(key),right=b.get(key);
        if(left instanceof Number&&right instanceof Number){
            if(new BigDecimal(left.toString()).compareTo(new BigDecimal(right.toString()))!=0)differences.add(path);
        }else if(!Objects.equals(left,right))differences.add(path);
    }
}

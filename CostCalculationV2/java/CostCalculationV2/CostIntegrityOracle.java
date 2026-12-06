package CostCalculationV2;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

/** Offline reconciliation of future owned traces. Never submits/retries requests or infers commit order. */
public final class CostIntegrityOracle {
    private CostIntegrityOracle() {}
    public record Stock(BigDecimal quantity, BigDecimal cost) {
        public Stock { Objects.requireNonNull(quantity); Objects.requireNonNull(cost); }
    }
    public record Purchase(String id, Instant createdAt, BigDecimal quantity, BigDecimal price) {
        public Purchase {
            if(id==null||id.isBlank()||createdAt==null||quantity==null||price==null
                    ||quantity.signum()<=0||price.signum()<0)throw new IllegalArgumentException("Invalid persisted purchase");
        }
    }
    /** CV2-222: a definitive complete marker query is essential; timeout itself proves neither branch. */
    public static void interruptedCreate(boolean definitiveQuery,List<Purchase> persisted,Stock stock) {
        if(!definitiveQuery)throw new IllegalStateException("Commit outcome remains unknown; never retry automatically");
        if(persisted.size()>1)throw new AssertionError("Duplicate owned create");
        if(persisted.isEmpty()){equal(stock.quantity(),"0");return;}
        var purchase=persisted.getFirst();equal(purchase.quantity(),"10");equal(purchase.price(),"10");
        equal(stock.quantity(),"10");equal(stock.cost(),"10");
    }
    /** CV2-223: zero opening stock; timestamps must be server-persisted, not response arrival times. */
    public static void concurrentPurchases(CostOracle.Policy policy,List<Purchase> persisted,Stock stock) {
        Objects.requireNonNull(policy,"Explicit cost policy required");
        if(persisted.size()!=2||persisted.get(0).id().equals(persisted.get(1).id()))
            throw new AssertionError("Exactly two distinct persisted purchases required");
        var sorted=persisted.stream().sorted(Comparator.comparing(Purchase::createdAt)).toList();
        if(sorted.get(0).createdAt().equals(sorted.get(1).createdAt()))
            throw new IllegalStateException("Ambiguous persisted creation order");
        var prices=new HashSet<BigDecimal>();
        for(var p:sorted){equal(p.quantity(),"10");prices.add(p.price().stripTrailingZeros());}
        if(!prices.equals(Set.of(new BigDecimal("10").stripTrailingZeros(),new BigDecimal("30").stripTrailingZeros())))
            throw new AssertionError("Trace differs from the independently specified 10@10 and10@30 recipe");
        equal(stock.quantity(),"20");
        equal(stock.cost(),policy==CostOracle.Policy.LAST_PRICE?sorted.getLast().price():new BigDecimal("20"));
    }
    /** CV2-224: opening5@10, each request4; one commit plus one definitive stock rejection. */
    public static void concurrentSales(boolean negativePrevented,int commits,int stockRejections,
                                       BigDecimal committedQuantity,BigDecimal committedCogs,Stock stock) {
        if(!negativePrevented)throw new IllegalStateException("Negative prevention not established");
        if(commits!=1||stockRejections!=1)throw new AssertionError("Expected one committed sale and one stock rejection");
        equal(committedQuantity,"4");equal(committedCogs,"40");equal(stock.quantity(),"1");equal(stock.cost(),"10");
    }
    /** CV2-225: one sole-source purchase, price-only edit. Booleans are verified commits, not HTTP success. */
    public static void editVersusDelete(boolean editCommitted,boolean deleteCommitted,boolean sourcePresent,
                                        BigDecimal sourcePrice,Stock stock) {
        if(deleteCommitted){
            if(sourcePresent)throw new AssertionError("Deleted source reappeared");
            equal(stock.quantity(),"0");return; // Empty-stock cost retention is not specified.
        }
        if(!sourcePresent)throw new AssertionError("Source vanished without a confirmed deletion");
        var expected=editCommitted?new BigDecimal("20"):new BigDecimal("10");
        equal(sourcePrice,expected);equal(stock.quantity(),"10");equal(stock.cost(),expected);
    }
    public static void consumedLine(Stock raw,Stock output,BigDecimal consumedQuantity,BigDecimal consumedValue) {
        equal(consumedQuantity,"12");equal(consumedValue,"120");
        equal(raw.quantity(),"88");equal(raw.cost(),"10");equal(output.quantity(),"4");equal(output.cost(),"30");
    }
    private static void equal(BigDecimal actual,String expected){equal(actual,new BigDecimal(expected));}
    private static void equal(BigDecimal actual,BigDecimal expected){
        if(actual==null||actual.compareTo(expected)!=0)throw new AssertionError("Expected "+expected+", actual "+actual);
    }
}

package CostCalculationV2;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

/** One item in one warehouse, in base units. Order is the verified document-creation sequence;
 * document dates are retained as evidence and do not reorder the user-confirmed r6 history.
 * Exact divisions only until the tenant's intermediate rounding rules have been confirmed. */
public final class CostOracle {
    public enum Policy { AVERAGE, LAST_PRICE }
    public enum Kind { RECEIPT, ISSUE, RETURN }
    public record Movement(String id, LocalDate date, int order, Kind kind,
                           BigDecimal quantity, BigDecimal price) {
        public Movement {
            if (id == null || id.isBlank() || date == null || kind == null
                    || quantity == null || quantity.signum() <= 0)
                throw new IllegalArgumentException("Missing movement identity or positive quantity");
            if (kind == Kind.RECEIPT && (price == null || price.signum() < 0))
                throw new IllegalArgumentException("A receipt needs a nonnegative net base-unit cost");
            if (kind != Kind.RECEIPT && price != null)
                throw new IllegalArgumentException("Issue and current-date return costs are derived");
        }
    }
    public record State(BigDecimal quantity, BigDecimal unitCost) {
        public BigDecimal valuation() { return quantity.multiply(unitCost); }
    }
    public record Step(Movement movement, State before, BigDecimal transactionCost, State after,
                       boolean inCostHistory) {}
    public record Component(BigDecimal baseQuantity, BigDecimal historicalUnitCost) {}
    private CostOracle() {}

    public record OpeningReference(BigDecimal quantity, BigDecimal displayedUnitCost,
                                   BigDecimal saleCost, BigDecimal inventoryValue) {}

    /** Independent reference for the supplemental opening/purchase/sale baseline.
     * Divide aggregate values only at the final display boundary; never multiply a rounded
     * average by sale quantity. This does not prescribe the ERP's intermediate precision. */
    public static OpeningReference openingReference(Policy policy, BigDecimal openingQuantity,
            BigDecimal openingCost, BigDecimal purchasedQuantity, BigDecimal purchaseCost,
            BigDecimal soldQuantity) {
        if (policy == null || openingQuantity.signum() < 0 || purchasedQuantity.signum() < 0
                || openingCost.signum() < 0 || purchaseCost.signum() < 0 || soldQuantity.signum() < 0)
            throw new IllegalArgumentException("Nonnegative baseline inputs required");
        var total = openingQuantity.add(purchasedQuantity);
        if (total.signum() <= 0 || soldQuantity.compareTo(total) > 0)
            throw new IllegalArgumentException("Positive stock and nonnegative remaining stock required");
        var remaining = total.subtract(soldQuantity);
        var value = openingQuantity.multiply(openingCost).add(purchasedQuantity.multiply(purchaseCost));
        var numerator = policy == Policy.AVERAGE ? value
                : total.multiply(purchasedQuantity.signum() > 0 ? purchaseCost : openingCost);
        var rounding = java.math.RoundingMode.HALF_UP;
        return new OpeningReference(remaining, numerator.divide(total, 6, rounding),
                numerator.multiply(soldQuantity).divide(total, 2, rounding),
                numerator.multiply(remaining).divide(total, 2, rounding));
    }

    /** User-confirmed purchase tax example: entered 100 with 15% included -> 86.96. */
    public static BigDecimal purchaseUnitCost(String taxPolicy, BigDecimal price, BigDecimal taxRate) {
        return switch (taxPolicy) {
            case "NetBased", "ItemBased" -> price;
            case "PriceIncluded" -> price.divide(BigDecimal.ONE.add(taxRate.movePointLeft(2)),
                    2, java.math.RoundingMode.HALF_UP);
            default -> throw new IllegalArgumentException("Unconfirmed tax policy");
        };
    }

    /** Replay from zero after inserting, replacing or removing a document.
     * RETURN is only used for a return at the end of today's actual chronology. */
    public static List<Step> replay(Policy policy, List<Movement> movements) {
        if (policy == null) throw new IllegalArgumentException("Missing cost policy");
        var sorted = movements.stream().sorted(Comparator.comparingInt(Movement::order)).toList();
        var identities = new HashSet<String>();
        var steps = new ArrayList<Step>();
        State state = new State(BigDecimal.ZERO, BigDecimal.ZERO);
        Movement previous = null;
        for (Movement move : sorted) {
            if (!identities.add(move.id())) throw new IllegalArgumentException("Duplicate movement");
            if (previous != null && move.order() == previous.order())
                throw new IllegalArgumentException("Ambiguous document-creation order");
            if (steps.isEmpty() && move.kind() != Kind.RECEIPT)
                throw new IllegalArgumentException("Missing historical cost");
            boolean inward = move.kind() != Kind.ISSUE;
            BigDecimal cost = move.kind() == Kind.RECEIPT ? move.price() : state.unitCost();
            BigDecimal quantity = state.quantity().add(inward ? move.quantity() : move.quantity().negate());
            BigDecimal nextCost = state.unitCost();
            boolean returnStillNegative=move.kind()==Kind.RETURN&&state.quantity().signum()<0&&quantity.signum()<0;
            if (inward&&!returnStillNegative) {
                if (state.quantity().signum() < 0)
                    throw new IllegalArgumentException("Inward movement from negative balance requires clarification");
                nextCost = policy == Policy.LAST_PRICE ? cost
                        : state.valuation().add(cost.multiply(move.quantity())).divide(quantity);
            }
            State after = new State(quantity, nextCost);
            steps.add(new Step(move, state, cost, after, inward));
            state = after;
            previous = move;
        }
        return List.copyOf(steps);
    }

    /** User-confirmed value allocation; repeating divisions require an explicit rounding contract. */
    public static List<BigDecimal> allocateAdditionalCosts(List<BigDecimal> lineValues,BigDecimal expense) {
        if(lineValues==null||lineValues.isEmpty()||expense==null||expense.signum()<0
                ||lineValues.stream().anyMatch(v->v==null||v.signum()<0))
            throw new IllegalArgumentException("Nonnegative line values and expense required");
        var total=lineValues.stream().reduce(BigDecimal.ZERO,BigDecimal::add);
        if(total.signum()==0)throw new IllegalArgumentException("All-zero value allocation requires a business rule");
        return lineValues.stream().map(v->expense.multiply(v).divide(total)).toList();
    }

    public static BigDecimal manufacturingUnitCost(List<Component> components, BigDecimal output) {
        if (components.isEmpty() || output.signum() <= 0)
            throw new IllegalArgumentException("Positive output and at least one component required");
        BigDecimal total = BigDecimal.ZERO;
        for (Component component : components) {
            if (component.baseQuantity().signum() <= 0 || component.historicalUnitCost().signum() < 0)
                throw new IllegalArgumentException("Invalid component");
            total = total.add(component.baseQuantity().multiply(component.historicalUnitCost()));
        }
        return total.divide(output);
    }
    public record OpeningInitialization(BigDecimal quantity,BigDecimal unitCost,BigDecimal inventoryValue) {}
    /** User-approved manual initialization rules; calculated moving-average precision is unchanged. */
    public static OpeningInitialization openingInitialization(BigDecimal quantity,BigDecimal enteredCost,int branchDigits) {
        if(quantity.signum()<0 || branchDigits<0)throw new IllegalArgumentException("Negative opening quantity or invalid branch precision");
        BigDecimal cost=enteredCost.setScale(branchDigits,java.math.RoundingMode.HALF_UP);
        return new OpeningInitialization(quantity,cost,quantity.multiply(cost));
    }

}

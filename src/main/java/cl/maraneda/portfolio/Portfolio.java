package cl.maraneda.portfolio;


import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/** A class representing portfolios.<br>
 * A simple portfolio contains a map to store stocks identifying each one of them by
 * its symbol.
 * NOTE: This class has a default constructor.
 * @author Marco araneda
 */
public class Portfolio {

    private static final int QUANTITY_SCALE = 8;

    // Stocks currently held by the portfolio.
    private final Map<String, Stock> stocks = new HashMap<>();

    // Target allocation expressed as percentages.
    // Example: META -> 0.40, AAPL -> 0.60.
    private final Map<String, BigDecimal> allocations = new HashMap<>();

    /** Adds a stock to the current stock list, identifying it by its symbol}
     *
     * @param stock The stock to be added
     */
    public void addStock(Stock stock) {
        stocks.put(stock.getSymbol(), stock);
    }

    /** Sets the allocation percentage for the given symbol among all stocks in
     * this portfolio
     *
     * @param symbol A stock's symbol for which the allocation will be made
     * @param percentage The allocation percentage
     * @throws IllegalArgumentException if {@code percentage} is null or negative.
     */
    public void setAllocation(String symbol, BigDecimal percentage) {

        if (percentage == null || percentage.signum() < 0) {
            throw new IllegalArgumentException("Invalid allocation");
        }

        allocations.put(symbol, percentage);
    }

    /** Validates that all allocations add up to exactly 100%.
     * @throws IllegalStateException if the first of the following situations
     * happens:
     * <li>
     *     <ul>The validation fails</ul>
     *     <ul>No allocations are present</ul>
     *     <ul>At least one symbol to be allocated is not present among the
     *     stocks in this portfolio</ul>
     *     <ul>All stocks currently present in this portfolio has a negative
     *     current price</ul>
     * </li>
     */
    private void validateAllocations() {

        BigDecimal totalAllocation = allocations.values()
                .stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalAllocation.compareTo(BigDecimal.ONE) != 0) {
            throw new IllegalStateException(
                    "Total allocation must equal 100%. Current: "
                            + totalAllocation.multiply(BigDecimal.valueOf(100))
                            + "%"
            );
        }

        if (allocations.isEmpty()) {
            throw new IllegalStateException("No allocations defined");
        }

        for (String symbol : allocations.keySet()) {

            Stock stock = stocks.get(symbol);

            if (stock == null) {
                throw new IllegalStateException(
                        "Allocated stock not found: " + symbol
                );
            }

            if (stock.getCurrentPrice().signum() <= 0) {
                throw new IllegalStateException(
                        "Missing current price for: " + symbol
                );
            }
        }

        // Every existing holding must have a valid current price.
        for (Stock stock : stocks.values()) {
            if (stock.getCurrentPrice().signum() <= 0) {
                throw new IllegalStateException(
                        "Missing current price for: " + stock.getSymbol()
                );
            }
        }
    }

    /** Calculates the total current market value of the portfolio.
     *
     * @return The sum of the market value for all stocks in this portfolio
     */
    public BigDecimal getTotalValue() {

        return stocks.values()
                .stream()
                .map(Stock::getMarketValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Calculates the trades required to achieve the target allocation.

     * This method does NOT execute trades or modify stock quantities.
     * It only returns the transactions that should be performed.
     * @throws IllegalStateException if the total value of this portfolio is not
     * positive.
     * @see #getTotalValue()
     */
    public Map<String, BigDecimal> rebalance() {

        validateAllocations();

        Map<String, BigDecimal> transactions = new HashMap<>();

        BigDecimal totalValue = getTotalValue();

        if (totalValue.signum() <= 0) {
            throw new IllegalStateException(
                    "Portfolio must have a positive total value"
            );
        }

        for (Stock stock : stocks.values()) {

            String symbol = stock.getSymbol();

            // Stocks without an allocation should be completely sold.
            BigDecimal allocation = allocations.getOrDefault(
                    symbol, BigDecimal.ZERO
            );

            // Calculate the target market value.
            BigDecimal targetValue = totalValue.multiply(allocation);

            // Calculate the difference between target and current value.
            BigDecimal difference = targetValue.subtract(
                    stock.getMarketValue()
            );

            if (difference.signum() == 0) {
                continue;
            }

            // Convert the monetary difference into shares.
            BigDecimal quantity = difference.divide(
                    stock.getCurrentPrice(),
                    QUANTITY_SCALE,
                    RoundingMode.HALF_UP
            );

            // Positive = BUY, negative = SELL.
            transactions.put(symbol, quantity);
        }

        return transactions;
    }
}


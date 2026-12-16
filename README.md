# STOCK PORTFOLIO

This application was made with the help of an LLM provider. In this particular case, ChatGPT was used.
The following is the conversation between the application's creator, Marco Araneda, and ChatGPT that lead to the result:

**Marco:**
1. You’re building a portfolio management module, part of a personal investments and trading app
2. Construct a simple Portfolio class that has a collection of Stocks. Assume each Stock has a “Current Price” method that receives the last available price. Also, the Portfolio class has a collection of “allocated” Stocks that represents the distribution of the Stocks the Portfolio is aiming (i.e. 40% META, 60% APPL)
3. Provide a portfolio rebalance method to know which Stocks should be sold and which ones should be bought to have a balanced Portfolio based on the portfolio’s allocation
4. Add documentation/comments to understand your thinking process and solution
5. Important: If you use LLMs that’s ok, but you must share the conversations

**ChatGPT:**
Below is a Java implementation of a simple portfolio management module, designed for a personal investment and trading application.

I'll use Java 17+, BigDecimal for financial calculations (avoiding floating-point precision issues), and an object-oriented approach.

The solution will calculate the required buy and sell operations without actually executing trades. This separation allows the trading module to execute the resulting orders later.
## 1. Design and assumptions
The portfolio has two main collections (*See below for an example*):
- Stocks: The stocks currently held in the portfolio, including their quantities and latest available prices.
- Allocations: The target distribution of the portfolio, expressed as percentages. 

  <img width="838" height="205" alt="imagen" src="https://github.com/user-attachments/assets/b8bb4ea7-36af-4062-855e-6a140f824c7e" />

The rebalancing algorithm will:
1. Calculate the current market value of the portfolio.
2. Calculate the target monetary value for each allocated stock.
3. Compare the current value against the target value.
4. Determine how many shares must be bought or sold.
5. Return a list of proposed transactions.

*Assumptions*:
- Fractional shares are supported.
- All stock prices are positive.
- Allocations must add up to exactly 100%.
- Allocated stocks must exist in the portfolio, even if their current quantity is zero.
- Transaction fees, taxes and market slippage are outside the scope of this implementation.

## 2. Java Implementation

### Stock.java
Represents an individual stock position.
```java

import java.math.BigDecimal;
import java.util.Objects;

public class Stock {

    private final String symbol;
    private BigDecimal quantity;
    private BigDecimal currentPrice;

    public Stock(String symbol, BigDecimal quantity) {
        this.symbol = Objects.requireNonNull(symbol);
        this.quantity = Objects.requireNonNull(quantity);
        this.currentPrice = BigDecimal.ZERO;

        if (quantity.signum() < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative");
        }
    }

    public String getSymbol() {
        return symbol;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public BigDecimal getCurrentPrice() {
        return currentPrice;
    }

    // Updates the stock's price using the latest available market price.
    public void updateCurrentPrice(BigDecimal lastAvailablePrice) {
        if (lastAvailablePrice == null || lastAvailablePrice.signum() <= 0) {
            throw new IllegalArgumentException("Price must be positive");
        }

        this.currentPrice = lastAvailablePrice;
    }

    // Calculates the total market value of this position.
    public BigDecimal getMarketValue() {
        return quantity.multiply(currentPrice);
    }

    public void updateQuantity(BigDecimal quantity) {
        if (quantity == null || quantity.signum() < 0) {
            throw new IllegalArgumentException("Invalid quantity");
        }

        this.quantity = quantity;
    }
}
```

### Trade.java
Represents a proposed transaction resulting from portfolio rebalancing.

```java

import java.math.BigDecimal;

public class Trade {

    public enum Action {
        BUY,
        SELL
    }

    private final String symbol;
    private final Action action;
    private final BigDecimal quantity;
    private final BigDecimal price;
    private final BigDecimal totalValue;

    public Trade(String symbol, Action action,
                 BigDecimal quantity, BigDecimal price) {

        this.symbol = symbol;
        this.action = action;
        this.quantity = quantity;
        this.price = price;
        this.totalValue = quantity.multiply(price);
    }

    public String getSymbol() {
        return symbol;
    }

    public Action getAction() {
        return action;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public BigDecimal getTotalValue() {
        return totalValue;
    }

    @Override
    public String toString() {
        return action + " " + quantity + " shares of " + symbol
                + " @ " + price + " = " + totalValue;
    }
}
```

### 2.3 Portfolio.java

This is the main class containing the portfolio management and rebalancing logic.

```java
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

public class Portfolio {

    private static final int QUANTITY_SCALE = 8;

    // Stocks currently held by the portfolio.
    private final Map<String, Stock> stocks = new HashMap<>();

    // Target allocation expressed as percentages.
    // Example: META -> 0.40, AAPL -> 0.60.
    private final Map<String, BigDecimal> allocations = new HashMap<>();

    public void addStock(Stock stock) {
        stocks.put(stock.getSymbol(), stock);
    }

    public void setAllocation(String symbol, BigDecimal percentage) {

        if (percentage == null || percentage.signum() < 0) {
            throw new IllegalArgumentException("Invalid allocation");
        }

        allocations.put(symbol, percentage);
    }

    // Validates that all allocations add up to exactly 100%.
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

    // Calculates the total current market value of the portfolio.
    public BigDecimal getTotalValue() {

        return stocks.values()
                .stream()
                .map(Stock::getMarketValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Calculates the trades required to achieve the target allocation.
     *
     * This method does NOT execute trades or modify stock quantities.
     * It only returns the transactions that should be performed.
     */
    public List<Trade> rebalance() {

        validateAllocations();

        List<Trade> trades = new ArrayList<>();

        // Total portfolio value before rebalancing.
        BigDecimal totalValue = getTotalValue();

        if (totalValue.signum() <= 0) {
            throw new IllegalStateException(
                    "Portfolio must have a positive total value"
            );
        }

        // Iterate through every stock currently held.
        // Also consider allocated stocks with zero current holdings.
        for (Stock stock : stocks.values()) {

            String symbol = stock.getSymbol();

            // Stocks without an allocation have a target allocation of 0%.
            BigDecimal allocation = allocations.getOrDefault(
                    symbol, BigDecimal.ZERO
            );

            // Calculate the desired monetary value of this stock.
            BigDecimal targetValue = totalValue.multiply(allocation);

            // Calculate the actual monetary value of this stock.
            BigDecimal currentValue = stock.getMarketValue();

            // Positive difference means BUY.
            // Negative difference means SELL.
            BigDecimal difference = targetValue.subtract(currentValue);

            if (difference.signum() == 0) {
                continue;
            }

            // Convert the monetary difference into shares.
            BigDecimal quantity = difference.abs()
                    .divide(
                            stock.getCurrentPrice(),
                            QUANTITY_SCALE,
                            RoundingMode.HALF_UP
                    );

            Trade.Action action = difference.signum() > 0
                    ? Trade.Action.BUY
                    : Trade.Action.SELL;

            trades.add(new Trade(
                    symbol,
                    action,
                    quantity,
                    stock.getCurrentPrice()
            ));
        }

        return trades;
    }
}
```

### Example usage:

<img width="847" height="391" alt="imagen" src="https://github.com/user-attachments/assets/dd29275a-13cc-4b1f-8a6d-cc93907a9107" />

The expected result is:
- Sell $1,400 worth of META (2.8 shares).
- Buy $1,400 worth of AAPL (7 shares).
Here is the executable example:

```java

import java.math.BigDecimal;
import java.util.List;

public class Main {

    public static void main(String[] args) {

        Portfolio portfolio = new Portfolio();

        // Define current holdings.
        Stock meta = new Stock("META", new BigDecimal("10"));
        Stock apple = new Stock("AAPL", new BigDecimal("20"));

        // Update prices with the latest available market prices.
        meta.updateCurrentPrice(new BigDecimal("500"));
        apple.updateCurrentPrice(new BigDecimal("200"));

        portfolio.addStock(meta);
        portfolio.addStock(apple);

        // Define target allocation.
        portfolio.setAllocation("META", new BigDecimal("0.40"));
        portfolio.setAllocation("AAPL", new BigDecimal("0.60"));

        // Calculate required transactions.
        List<Trade> trades = portfolio.rebalance();

        System.out.println("Portfolio value: "
                + portfolio.getTotalValue());

        System.out.println("\nRequired transactions:");

        for (Trade trade : trades) {
            System.out.println(trade);
        }
    }
}
```

### 4. Design decisions and considerations
A few implementation decisions are worth highlighting, particularly if this is intended to be evaluated as a software engineering exercise.

<img width="829" height="291" alt="imagen" src="https://github.com/user-attachments/assets/697e6ec7-dde6-418e-90a7-97db4fa5d141" />

### 5. Potential improvements for a production application
The example intentionally keeps the implementation simple. For a real trading application, I would consider adding:
1. *Cash management*: Track available cash and prevent BUY orders exceeding available funds.
2. *Transaction costs*: Account for brokerage commissions, exchange fees and taxes.
3. *Minimum trade thresholds*: Avoid unnecessary transactions caused by tiny differences.
4. *Rebalancing tolerance*: For example, only rebalance when an allocation deviates by more than 2 percentage points.
5. *Market data integration*: Obtain prices from a real-time or delayed market data provider.
6. *Trade execution*: Integrate with a brokerage API, keeping order execution separate from portfolio calculations.
7. *Concurrency control*: Ensure portfolio quantities and prices remain consistent while calculating trades.

One particularly important consideration is that the example calculates trades using the portfolio's current total value. It does not include cash as a portfolio asset. A production implementation should account for cash and the impact of execution prices before submitting orders.

### 6. Conversation disclosure
LLM usage: OpenAI ChatGPT (GPT-6).

The implementation and design explanation above were generated with LLM assistance in response to your original requirements.

For the requested conversation disclosure, this chat contains the original prompt and the complete response. You can use ChatGPT's conversation-sharing feature to share the conversation with the reviewer.

I have also documented the assumptions and design decisions explicitly so that the reviewer can distinguish the implementation choices from the requirements.

## Marco:

What if we assume we cannot use a Trade class, as this is not mentioned in the problem's description?

## ChatGPT:

If we cannot introduce a ```Trade``` class, I would keep the solution within the ```Portfolio``` class and use a ```Map<String, BigDecimal>``` to represent the required transactions.

The map would contain:

- *Positive values*: Shares to BUY.
- *Negative values*: Shares to SELL.
- *Zero*: No transaction required.
  
This avoids introducing an additional domain class that wasn't specified in the problem.

### 1. Modified rebalance() method
We can replace the previous method with:

```java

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
```

### 2. Example output
Using the previous example:

<img width="855" height="126" alt="imagen" src="https://github.com/user-attachments/assets/5299b171-2f85-43f5-99b6-3bb878ec793b" />

The method returns:

```json
{
    "META" = -2.80000000,
    "AAPL" =  7.00000000
}
```

### 3. Why I would choose this approach

There are two important advantages:

1. *No additional classes*: We respect the problem's stated domain model.
2. *Simple contract*: The caller can determine the operation using the sign of the returned quantity.

For example:

```java
transactions.forEach((symbol, quantity) -> {

    if (quantity.signum() > 0) {
        System.out.println("BUY " + quantity + " " + symbol);
    } else {
        System.out.println("SELL " + quantity.abs() + " " + symbol);
    }
});
```

*One important caveat*: This implementation assumes fractional shares are allowed. If only whole shares can be traded, we need a different rounding strategy, and the portfolio might not reach exactly its target allocation.

My recommendation for a coding interview would be this approach: a ```Map<String, BigDecimal>``` is sufficient to communicate the rebalancing instructions without expanding the domain model beyond what the problem specifies.

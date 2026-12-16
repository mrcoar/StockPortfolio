package cl.maraneda.portfolio;


import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Example of implementation of portfolio
 * 
 */
public class Main {

    public static void main(String[] args) {

        Portfolio portfolio = getPortfolio();

        // Calculate required transactions.
        Map<String, BigDecimal> transactions = portfolio.rebalance();

        System.out.println("Portfolio value: "
                + portfolio.getTotalValue());

        System.out.println("\nRequired transactions:");

        transactions.forEach((symbol, quantity) -> {

            if (quantity.signum() > 0) {
                System.out.println(
                        "BUY " + quantity + " shares of " + symbol
                );
            } else {
                System.out.println(
                        "SELL " + quantity.abs() + " shares of " + symbol
                );
            }
        });
    }

    private static Portfolio getPortfolio() {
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
        return portfolio;
    }
}


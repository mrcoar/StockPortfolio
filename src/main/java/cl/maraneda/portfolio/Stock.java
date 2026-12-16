package cl.maraneda.portfolio;


import java.math.BigDecimal;
import java.util.Objects;

/** Class representing a product's stock.
 *  All stocks contain a symbol, the product's quantity (non-negative)
 *  and it's current price, that can contain decimals as most countries
 *  support currency with decimals.
 *  NOTE: Although this class does not contain setters for its attributes,
 *  it does contain methods to update some of them. Thus, it's not possible to
 *  define this class as a record.
 * @author Marco Araneda
 */
public class Stock {

    private final String symbol;
    private BigDecimal quantity;
    private BigDecimal currentPrice;

    /** Creates a {@code Stock} object from a {@code symbol} and {@code quantity}
     *  and sets a current prize of zero.
     *
     * @param symbol The currency symbol. Cannot be null
     * @param quantity The stock's quantity. Can be neither null nor negative.
     * @throws NullPointerException if at least one of the arguments is null
     * @throws IllegalArgumentException if the quantity is negative.
     * @see Objects#requireNonNull(Object)
     * @see BigDecimal
     */
    public Stock(String symbol, BigDecimal quantity) {
        this.symbol = Objects.requireNonNull(symbol);
        this.quantity = Objects.requireNonNull(quantity);
        this.currentPrice = BigDecimal.ZERO;

        if (quantity.signum() < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative");
        }
    }

    /** Obtains the symbol
     *
     * @return this stock's symbol
     */
    public String getSymbol() {
        return symbol;
    }

    /** Obtains the quantity
     *
     * @return this stock's quantity
     */
    public BigDecimal getQuantity() {
        return quantity;
    }

    /** Obtains the current price
     *
     * @return this stock's current price
     */
    public BigDecimal getCurrentPrice() {
        return currentPrice;
    }

    /** Updates the stock's price using the latest available market price.
     *
     * @param lastAvailablePrice The latest available marked price
     * @throws IllegalArgumentException if {@code lastAvailablePrice} is null or negative.
     */
    public void updateCurrentPrice(BigDecimal lastAvailablePrice) {
        if (lastAvailablePrice == null || lastAvailablePrice.signum() <= 0) {
            throw new IllegalArgumentException("Price must be positive");
        }

        this.currentPrice = lastAvailablePrice;
    }

    /** Calculates the total market value of this stock.
     *
     * @return The product between this stock's quantity and it's current price
     */
    public BigDecimal getMarketValue() {
        return quantity.multiply(currentPrice);
    }

    /** Updates the stock's quantity.
     *
     * @param quantity This stock's quantity
     * @throws IllegalArgumentException if {@code quantity} is null or negative.
     */
    public void updateQuantity(BigDecimal quantity) {
        if (quantity == null || quantity.signum() < 0) {
            throw new IllegalArgumentException("Invalid quantity");
        }

        this.quantity = quantity;
    }
}


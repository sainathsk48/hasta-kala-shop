package com.hastakala.ledger.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Dao
public abstract class ShopDao {
    @Query("SELECT * FROM products ORDER BY name COLLATE NOCASE, id")
    public abstract List<Product> products();

    @Query("SELECT * FROM products WHERE id = :id")
    public abstract Product product(long id);

    @Insert
    protected abstract long insertProduct(Product product);

    public long addProduct(String name, String category, long pricePaise, int stock) {
        return insertProduct(validProduct(name, category, pricePaise, stock));
    }

    // Include the values originally displayed to the merchant. A sale or another edit
    // made while the editor was open must not be overwritten by a stale stock count.
    @Query("UPDATE products SET name = :name, category = :category, pricePaise = :price, stock = :stock "
            + "WHERE id = :id AND name = :oldName AND category = :oldCategory AND pricePaise = :oldPrice AND stock = :oldStock")
    protected abstract int replaceProduct(long id, String oldName, String oldCategory, long oldPrice,
            int oldStock, String name, String category, long price, int stock);

    public void updateProduct(Product original, String name, String category, long pricePaise, int stock) {
        Product value = validProduct(name, category, pricePaise, stock);
        int changed = replaceProduct(original.id, original.name, original.category, original.pricePaise,
                original.stock, value.name, value.category, value.pricePaise, value.stock);
        checkCurrent(changed);
    }

    @Query("DELETE FROM products WHERE id = :id AND name = :name AND category = :category AND pricePaise = :price AND stock = :stock")
    protected abstract int removeProduct(long id, String name, String category, long price, int stock);

    public void deleteProduct(Product original) {
        checkCurrent(removeProduct(original.id, original.name, original.category, original.pricePaise, original.stock));
    }

    private static Product validProduct(String name, String category, long pricePaise, int stock) {
        if (name == null || name.trim().isEmpty()) throw new IllegalArgumentException("Enter a product name.");
        if (category == null || category.trim().isEmpty()) throw new IllegalArgumentException("Enter a category.");
        if (pricePaise <= 0) throw new IllegalArgumentException("Enter a price greater than zero.");
        if (stock < 0) throw new IllegalArgumentException("Stock cannot be negative.");
        Product product = new Product();
        product.name = name.trim();
        product.category = category.trim();
        product.pricePaise = pricePaise;
        product.stock = stock;
        return product;
    }

    private static void checkCurrent(int changed) {
        if (changed != 1) throw new IllegalStateException("This item changed. Reopen it to see the latest stock.");
    }

    @Query("SELECT * FROM sales ORDER BY soldAt DESC, id DESC")
    public abstract List<Sale> receipts();

    @Query("SELECT * FROM sales WHERE id = :id")
    public abstract Sale receipt(long id);

    @Query("SELECT * FROM sale_lines WHERE saleId = :saleId ORDER BY productName COLLATE NOCASE, productId")
    public abstract List<SaleLine> lines(long saleId);

    @Query("SELECT * FROM sales WHERE soldAt >= :startInclusive AND soldAt < :endExclusive ORDER BY soldAt, id")
    public abstract List<Sale> salesBetween(long startInclusive, long endExclusive);

    @Query("SELECT MIN(l.category) AS category, SUM(l.lineTotalPaise) AS totalPaise "
            + "FROM sales s JOIN sale_lines l ON s.id = l.saleId WHERE s.soldAt >= :startInclusive AND s.soldAt < :endExclusive "
            + "GROUP BY l.category COLLATE NOCASE ORDER BY totalPaise DESC, category COLLATE NOCASE")
    public abstract List<CategoryTotal> categoriesBetween(long startInclusive, long endExclusive);

    @Transaction
    public SalesReport salesReport(long startInclusive, long endExclusive) {
        return new SalesReport(salesBetween(startInclusive, endExclusive), categoriesBetween(startInclusive, endExclusive));
    }

    @Query("SELECT * FROM sales WHERE requestId = :requestId")
    public abstract Sale receiptForRequest(String requestId);

    @Query("UPDATE products SET stock = stock - :quantity WHERE id = :id AND stock >= :quantity")
    protected abstract int decrementStock(long id, int quantity);

    @Insert
    protected abstract long insertSale(Sale sale);

    @Insert
    protected abstract void insertLines(List<SaleLine> lines);

    public long checkout(String requestId, Map<Long, Integer> quantities, long soldAt) {
        return checkoutAtPrices(requestId, quantities, null, soldAt);
    }

    @Transaction
    public long checkoutAtPrices(String requestId, Map<Long, Integer> quantities,
            Map<Long, Long> displayedPrices, long soldAt) {
        if (requestId == null || requestId.trim().isEmpty()) throw new IllegalArgumentException("Bill reference is missing.");
        if (quantities == null || quantities.isEmpty()) throw new IllegalArgumentException("Add an item to the bill.");
        Sale previous = receiptForRequest(requestId);
        if (previous != null) {
            if (sameCart(lines(previous.id), quantities)) return previous.id;
            throw new IllegalStateException("This bill reference has already been used.");
        }

        Sale sale = new Sale();
        sale.soldAt = soldAt;
        sale.requestId = requestId;
        List<SaleLine> lines = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null || entry.getValue() <= 0) {
                throw new IllegalArgumentException("Enter a positive quantity for each item.");
            }
            Product product = product(entry.getKey());
            if (product == null) throw new IllegalStateException("An item in this bill is no longer in inventory.");
            if (displayedPrices != null && !Long.valueOf(product.pricePaise).equals(displayedPrices.get(product.id))) {
                throw new IllegalStateException("The price of " + product.name + " changed. Review the updated bill.");
            }
            int quantity = entry.getValue();
            if (decrementStock(product.id, quantity) != 1) {
                throw new IllegalStateException("Only " + product.stock + " available for " + product.name + ".");
            }
            SaleLine line = new SaleLine();
            line.productId = product.id;
            line.productName = product.name;
            line.category = product.category;
            line.unitPricePaise = product.pricePaise;
            line.quantity = quantity;
            try {
                line.lineTotalPaise = Math.multiplyExact(product.pricePaise, (long) quantity);
                sale.totalPaise = Math.addExact(sale.totalPaise, line.lineTotalPaise);
                sale.itemCount = Math.addExact(sale.itemCount, quantity);
            } catch (ArithmeticException overflow) {
                throw new IllegalArgumentException("This bill total is too large.", overflow);
            }
            lines.add(line);
        }
        long id = insertSale(sale);
        for (SaleLine line : lines) line.saleId = id;
        insertLines(lines);
        return id;
    }

    private static boolean sameCart(List<SaleLine> lines, Map<Long, Integer> quantities) {
        if (lines.size() != quantities.size()) return false;
        for (SaleLine line : lines) {
            Integer quantity = quantities.get(line.productId);
            if (quantity == null || quantity != line.quantity) return false;
        }
        return true;
    }
}

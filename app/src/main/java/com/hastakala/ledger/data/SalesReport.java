package com.hastakala.ledger.data;

import java.util.Collections;
import java.util.List;

public final class SalesReport {
    public final List<Sale> sales;
    public final List<CategoryTotal> categories;

    SalesReport(List<Sale> sales, List<CategoryTotal> categories) {
        this.sales = Collections.unmodifiableList(sales);
        this.categories = Collections.unmodifiableList(categories);
    }
}

package com.hastakala.ledger.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;

// Product details are snapshots. A merchant may remove an item after selling it.
@Entity(tableName = "sale_lines", primaryKeys = {"saleId", "productId"},
        foreignKeys = @ForeignKey(entity = Sale.class, parentColumns = "id",
                childColumns = "saleId", onDelete = ForeignKey.CASCADE))
public class SaleLine {
    public long saleId;
    public long productId;
    @NonNull public String productName = "";
    @NonNull public String category = "";
    public long unitPricePaise;
    public int quantity;
    public long lineTotalPaise;
}

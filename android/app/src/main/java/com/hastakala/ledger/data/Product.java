package com.hastakala.ledger.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "products")
public class Product {
    @PrimaryKey(autoGenerate = true)
    public long id;
    @NonNull public String name = "";
    @NonNull public String category = "";
    public long pricePaise;
    public int stock;
}

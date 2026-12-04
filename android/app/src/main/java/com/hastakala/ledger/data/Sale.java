package com.hastakala.ledger.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "sales", indices = {
        @Index(value = "requestId", unique = true),
        @Index(value = "soldAt")
})
public class Sale {
    @PrimaryKey(autoGenerate = true)
    public long id;
    @NonNull public String requestId = "";
    public long soldAt;
    public long totalPaise;
    public long itemCount;
}

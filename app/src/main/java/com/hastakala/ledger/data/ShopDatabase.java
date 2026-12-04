package com.hastakala.ledger.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

/** Room database storing shop products, sales, and itemized receipt lines. */
@Database(entities = {Product.class, Sale.class, SaleLine.class}, version = 1, exportSchema = true)
public abstract class ShopDatabase extends RoomDatabase {
    private static volatile ShopDatabase instance;

    public abstract ShopDao dao();

    public static ShopDatabase get(Context context) {
        ShopDatabase current = instance;
        if (current == null) {
            synchronized (ShopDatabase.class) {
                current = instance;
                if (current == null) {
                    current = Room.databaseBuilder(context.getApplicationContext(),
                            ShopDatabase.class, "hasta-kala.db").build();
                    instance = current;
                }
            }
        }
        return current;
    }
}

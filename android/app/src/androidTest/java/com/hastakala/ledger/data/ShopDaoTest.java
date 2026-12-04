package com.hastakala.ledger.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

@RunWith(AndroidJUnit4.class)
public class ShopDaoTest {
    private ShopDatabase database;
    private ShopDao dao;

    @Before public void open() {
        Context app = ApplicationProvider.getApplicationContext();
        database = Room.inMemoryDatabaseBuilder(app, ShopDatabase.class).build();
        dao = database.dao();
    }

    @After public void close() {
        database.close();
    }

    @Test public void changedPriceRequiresReviewBeforeCharging() {
        long id = dao.addProduct("Handwoven tote", "Textiles", 45000, 3);
        Map<Long, Long> displayed = Collections.singletonMap(id, 45000L);
        Map<Long, Integer> quantities = Collections.singletonMap(id, 1);
        dao.updateProduct(dao.product(id), "Handwoven tote", "Textiles", 50000, 3);
        assertThrows(IllegalStateException.class, () -> dao.checkoutAtPrices("cart", quantities, displayed, 100));
        assertTrue(dao.receipts().isEmpty());
        assertEquals(3, dao.product(id).stock);
        long bill = dao.checkoutAtPrices("cart", quantities, Collections.singletonMap(id, 50000L), 101);
        assertEquals(50000, dao.receipt(bill).totalPaise);
    }

    @Test public void insufficientStockOnSecondLineRollsBackEntireBill() {
        long cup = dao.addProduct("Tea cup", "Pottery", 2_450, 4);
        long mat = dao.addProduct("Place mat", "Textiles", 5_700, 1);
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        quantities.put(cup, 2);
        quantities.put(mat, 2);

        assertThrows(IllegalStateException.class, () -> dao.checkout("draft", quantities, 100));
        assertEquals(4, dao.product(cup).stock);
        assertEquals(1, dao.product(mat).stock);
        assertTrue(dao.receipts().isEmpty());

        quantities.put(mat, 1);
        long id = dao.checkout("draft", quantities, 101);
        assertEquals(10_600, dao.receipt(id).totalPaise);
        assertEquals(3, dao.receipt(id).itemCount);
        assertEquals(2, dao.lines(id).size());
        assertEquals(2, dao.product(cup).stock);
        assertEquals(0, dao.product(mat).stock);
    }

    @Test public void retryReturnsOriginalBillAndDetectsReuseWithChangedCart() {
        long bowl = dao.addProduct("Bowl", "Clay", 4_500, 8);
        Map<Long, Integer> cart = Collections.singletonMap(bowl, 2);
        long first = dao.checkout("same-draft", cart, 100);
        assertEquals(first, dao.checkout("same-draft", cart, 130));
        assertThrows(IllegalStateException.class, () ->
                dao.checkout("same-draft", Collections.singletonMap(bowl, 3), 140));
        assertEquals(6, dao.product(bowl).stock);
        assertEquals(100, dao.receipt(first).soldAt);
        assertEquals(1, dao.receipts().size());
        assertEquals(1, dao.lines(first).size());
    }

    @Test public void saleInvalidatesOlderInventoryEdit() {
        long item = dao.addProduct("Shawl", "Textiles", 54_035, 3);
        Product old = dao.product(item);
        dao.checkout("shawl", Collections.singletonMap(item, 1), 100);
        assertThrows(IllegalStateException.class, () ->
                dao.updateProduct(old, "Shawl", "Textiles", 54_035, 10));
        assertThrows(IllegalStateException.class, () -> dao.deleteProduct(old));
        assertEquals(2, dao.product(item).stock);
        dao.updateProduct(dao.product(item), "Woven shawl", "Textiles", 56_000, 5);
        assertEquals(5, dao.product(item).stock);
    }

    @Test public void receiptSnapshotsSurviveProductChangesAndRemoval() {
        long item = dao.addProduct("Mini vase", "Ceramics", 1_259, 4);
        long id = dao.checkout("vase", Collections.singletonMap(item, 3), 102);
        dao.updateProduct(dao.product(item), "Tall vase", "Home", 9_999, 5);
        dao.deleteProduct(dao.product(item));

        assertNull(dao.product(item));
        SaleLine receipt = dao.lines(id).get(0);
        assertEquals("Mini vase", receipt.productName);
        assertEquals("Ceramics", receipt.category);
        assertEquals(1_259, receipt.unitPricePaise);
        assertEquals(3_777, receipt.lineTotalPaise);
        assertEquals(3_777, dao.receipt(id).totalPaise);
        assertEquals("Ceramics", dao.salesReport(102, 103).categories.get(0).category);
    }

    @Test public void reportUsesExclusiveEndAndCombinesCategoryCaseVariants() {
        long cup = dao.addProduct("Cup", "Pottery", 1_505, 10);
        long vase = dao.addProduct("Vase", "pottery", 2_000, 10);
        long bag = dao.addProduct("Bag", "Textiles", 3_000, 10);
        dao.checkout("before", Collections.singletonMap(cup, 3), 199);
        long first = dao.checkout("at-start", Collections.singletonMap(cup, 2), 200);
        Map<Long, Integer> mixed = new LinkedHashMap<>();
        mixed.put(vase, 1);
        mixed.put(bag, 1);
        long last = dao.checkout("near-end", mixed, 299);
        dao.checkout("at-end", Collections.singletonMap(bag, 2), 300);

        SalesReport report = dao.salesReport(200, 300);
        assertEquals(2, report.sales.size());
        assertEquals(first, report.sales.get(0).id);
        assertEquals(last, report.sales.get(1).id);
        assertEquals(2, report.categories.size());
        assertTrue("Pottery".equalsIgnoreCase(report.categories.get(0).category));
        assertEquals(5_010, report.categories.get(0).totalPaise);
        assertEquals("Textiles", report.categories.get(1).category);
        assertEquals(3_000, report.categories.get(1).totalPaise);
        assertTrue(dao.salesReport(100, 199).sales.isEmpty());
    }
}

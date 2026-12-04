package com.hastakala.ledger;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertEquals;

import android.view.View;

import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.espresso.NoMatchingViewException;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.hastakala.ledger.data.Product;
import com.hastakala.ledger.data.ShopDatabase;

import org.hamcrest.Matcher;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.UUID;

@RunWith(AndroidJUnit4.class)
public class BillingFlowTest {
    @Test public void createProductBillItAndReopenReceipt() throws Exception {
        String name = "Test bowl " + UUID.randomUUID().toString().substring(0, 8);
        ShopDatabase db = ShopDatabase.get(ApplicationProvider.getApplicationContext());
        try (ActivityScenario<MainActivity> activity = ActivityScenario.launch(MainActivity.class)) {
            onView(withContentDescription("Inventory")).perform(click());
            onView(withText("Add product")).perform(click());
            fill("Product name", name);
            fill("Category", "Ceramics");
            fill("Unit price in rupees", "125.50");
            fill("Stock quantity", "4");
            onView(withText("Save product")).perform(click());
            await(withText(name));
            onView(withContentDescription("Billing")).perform(click());
            Matcher<View> plus = withContentDescription("Add one " + name);
            await(plus);
            onView(plus).perform(scrollTo(), click());
            onView(plus).perform(scrollTo(), click());
            activity.recreate();
            await(withText("Create receipt"));
            onView(withText("Create receipt")).perform(scrollTo(), click());
            await(withText("Total"));
            assertEquals(2, db.dao().products().stream().filter(p -> name.equals(p.name)).findFirst().get().stock);
            long receiptId = db.dao().receipts().stream()
                    .filter(r -> db.dao().lines(r.id).stream().anyMatch(line -> name.equals(line.productName)))
                    .findFirst().get().id;
            assertEquals(25100, db.dao().receipt(receiptId).totalPaise);
            onView(withText("All receipts")).perform(click());
            await(withText("Receipt #" + receiptId));
            onView(withText("Receipt #" + receiptId)).perform(scrollTo(), click());
            await(withText(name));
            onView(withContentDescription("Overview")).perform(click());
            await(withText("Sales trend"));
            onView(withText("This month")).perform(click());
            await(withText("Income by category"));
        } finally {
            for (Product product : db.dao().products()) {
                if (name.equals(product.name)) {
                    db.runInTransaction(() -> {
                        SupportSQLiteDatabase sql = db.getOpenHelper().getWritableDatabase();
                        sql.execSQL("DELETE FROM sales WHERE id IN (SELECT saleId FROM sale_lines WHERE productId = ?)",
                                new Object[]{product.id});
                        db.dao().deleteProduct(product);
                    });
                }
            }
        }
    }

    private static void fill(String field, String value) {
        onView(withContentDescription(field)).perform(scrollTo(), replaceText(value), closeSoftKeyboard());
    }

    // Room reads and writes run on the activity's executor. Wait for their visible result.
    private static void await(Matcher<View> view) throws InterruptedException {
        long deadline = android.os.SystemClock.elapsedRealtime() + 8000;
        while (true) {
            try {
                onView(view).check(matches(view));
                return;
            } catch (NoMatchingViewException missing) {
                if (android.os.SystemClock.elapsedRealtime() >= deadline) throw missing;
                Thread.sleep(50);
            }
        }
    }
}

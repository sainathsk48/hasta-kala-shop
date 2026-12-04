# Hasta Kala

**Java · Room Database · MPAndroidChart**

Project brief for February–May 2026

Hasta Kala is an offline Android billing and inventory app for small-scale entrepreneurs. An artisan can record a sale at a market, see how much stock is left, and check how much the shop earned this week or month. All sales figures are gross revenue in Indian rupees.

## Features

- **Billing and sales tracking.** Build a bill with multiple products and quantities. Completing it creates an itemized receipt and deducts stock in one Room transaction. Receipts retain the names and prices used at checkout.
- **Inventory.** Add products by name and category, set a selling price, and update stock. Checkout checks availability and asks the seller to review a bill if a price has changed.
- **Micro-sales analytics.** Switch between **This week** and **This month** to see income, bill count, and units sold. MPAndroidChart displays a bar chart of revenue over time and a pie chart of revenue by product category. Weeks begin on Monday, and monthly bars group days 1–7, 8–14, and the remaining date ranges.

<p>
  <img src="images/overview.png" width="205" alt="Weekly sales income and daily revenue bar chart">
  <img src="images/category-income.png" width="205" alt="Pie chart of revenue from textiles, pottery, and homeware">
  <img src="images/billing.png" width="205" alt="Draft bill for a block-print tote">
</p>

Screenshots show sample sales. A fresh installation starts with an empty inventory.

## Run the Android app

1. Clone this repository and open its root folder in Android Studio.
2. Use JDK 17 or 21, Android SDK Platform 36, and Android SDK Build Tools 35.0.0. Sync the Gradle project.
3. Run the **app** configuration on an Android 8.0 (API 26) or newer device or emulator.
4. In **Inventory**, add a product. In **Billing**, select a quantity and tap **Create receipt**. Open **Receipts** for the itemized sale or **Overview** for the updated charts.

This command builds the debug APK and runs the unit tests from the repository root.

```sh
./gradlew assembleDebug testDebugUnitTest
```

On Windows, use `.\gradlew.bat assembleDebug testDebugUnitTest`. The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. With a device or emulator connected, run `./gradlew connectedDebugAndroidTest` or `.\gradlew.bat connectedDebugAndroidTest`.

## Source and tests

- [Room database and checkout transactions](app/src/main/java/com/hastakala/ledger/data/ShopDao.java)
- [Weekly and monthly sales dashboard](app/src/main/java/com/hastakala/ledger/Dashboard.java)
- [Calendar-period unit tests](app/src/test/java/com/hastakala/ledger/SalesPeriodTest.java)
- [On-device billing and database tests](app/src/androidTest/java/com/hastakala/ledger/)

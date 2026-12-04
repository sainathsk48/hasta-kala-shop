# Hasta Kala for Android

Hasta Kala is an offline billing and inventory app for artisans who sell at markets or from a small shop. A completed bill updates stock, creates a receipt, and contributes to the sales dashboard. The Android app stores its own ledger on the device.

## Record a sale

1. Open **Inventory** and add a product with its category, selling price in rupees, and opening stock.
2. Open **Billing**, add products to the bill, review the quantities and total, and complete the sale.
3. Open **Receipts** to review the original items and prices. Open **Overview** to see how the sale contributes to revenue for the week or month.

<p>
  <img src="images/billing.png" width="210" alt="An open bill for a block-print tote">
  <img src="images/receipt.png" width="210" alt="The saved receipt for the tote">
</p>

Screenshots use sample inventory and sales.

## Reports and storage

- The weekly view starts on Monday and shows daily revenue. The monthly view groups days 1–7, 8–14, and subsequent days within the selected calendar month. Periods follow the device’s time zone.
- A bar chart shows revenue over time. A pie chart breaks down revenue by product category. Income is gross sales revenue in Indian rupees.
- Room records the receipt and stock deductions in one transaction. If a product has insufficient stock, the entire bill stays open. Receipt lines retain their original names, categories, and prices after catalogue edits.
- A fresh installation starts with an empty inventory. Android and the Streamlit edition maintain separate sales records.

## Build and run

Open this `android/` directory in Android Studio. Use JDK 17 or 21, install Android SDK Platform 36 and Build Tools 35.0.0, then run the `app` configuration on an Android 8.0 (API 26) or newer device or emulator. Gradle downloads Room and the Android build tools from Google Maven, and MPAndroidChart from JitPack.

From this directory on macOS or Linux:

```sh
./gradlew assembleDebug testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

On Windows:

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
.\gradlew.bat connectedDebugAndroidTest
```

The connected tests require a running emulator or attached device. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

The tests cover calendar boundaries, stock rollback, duplicate checkout retries, price changes, historical receipts, and category totals. The end-to-end test creates a product through the UI, restores a draft bill after the activity is recreated, checks out, and reopens the receipt.

## Implementation

The app uses Java, native Android views, AndroidX Room with SQLite, and MPAndroidChart. The [Room data layer](app/src/main/java/com/hastakala/ledger/data/) holds products, sales, and line items. The [dashboard](app/src/main/java/com/hastakala/ledger/Dashboard.java) reads sale totals and category breakdowns from the same ledger as receipts.

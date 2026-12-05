# Hasta Kala

**Java · Room Database · MPAndroidChart**

Project brief for February–May 2026

Hasta Kala is an offline Android billing and inventory app for small-scale entrepreneurs. An artisan can record a sale at a market, see how much stock is left, and check how much the shop earned this week or month. All sales figures are gross revenue in Indian rupees.

## Features

- **Billing and sales tracking.** Build a bill with multiple products and quantities. Completing it creates an itemized receipt and deducts stock in one Room transaction. Receipts retain the names and prices used at checkout.
- **Inventory.** Add products by name and category, set a selling price, and update stock. Checkout checks availability and asks the seller to review a bill if a price has changed.
- **Micro-sales analytics.** Switch between **This week** and **This month** to see income, bill count, and units sold. MPAndroidChart displays a bar chart of revenue over time and a pie chart of revenue by product category. Weeks begin on Monday, and monthly bars group days 1–7, 8–14, and the remaining date ranges.

<img width="359" height="806" alt="Screenshot 2026-12-05 114817" src="https://github.com/user-attachments/assets/4730bd80-d167-448c-9537-88bd24b01720" />
<img width="359" height="806" alt="Screenshot 2026-12-05 114829" src="https://github.com/user-attachments/assets/1b4e5ba6-3eee-44bd-9c3e-2011d384d51a" />
<img width="360" height="808" alt="Screenshot 2026-12-05 114837" src="https://github.com/user-attachments/assets/42df697a-3557-4a09-a1e7-75da83789f1e" />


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

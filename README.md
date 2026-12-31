# Café Connect (Android, Java + XML)

A café menu and ordering app, extended over three assignments. It works offline and syncs with a cloud database when the internet is available.

## New in Assignment 4

| Requirement | Implementation | Files |
|---|---|---|
| Internal content provider | One `ContentProvider` over SQLite (`/menu_items`) and SharedPreferences (`/settings`) | `CafeProvider`, `MenuRepository`, `AppSettings` |
| Offline support and cloud sync | SQLite is always used first. Changes are uploaded to Firebase Realtime Database when the phone is online | `CloudSync`, `SyncManager`, `CloudSyncActivity` |
| Web services | REST calls with `HttpURLConnection` and JSON parsing: TheMealDB and the Firebase REST API | `HttpClient`, `RecipesActivity` |
| Postman API testing | Collection with 7 requests and automatic tests | `postman/CafeConnect.postman_collection.json` |
| WebView mini browser | Address bar, search, back, forward, refresh, home. The home page is a website stored in the app | `BrowserActivity`, `assets/www` |
| Map (optional) | OpenStreetMap embedded in a WebView, plus an intent to open a maps app | `MapActivity` |
| Notifications and broadcast (optional) | A notification when an order is placed, and a scheduled broadcast that says it is ready | `NotificationHelper`, `OrderReadyReceiver` |
| AI (optional) | Google ML Kit text recognition reads item names and prices from a menu photo, on the device | `ScanMenuActivity`, `MenuTextParser` |

All new screens open from the navigation drawer.

## How sync works

1. Every change is saved in SQLite first and marked `synced = 0`.
2. A sync starts after a change, when the dashboard opens, or when the phone reconnects.
3. The menu is downloaded, then local changes are uploaded. If the same item changed on two phones, the newest change wins.
4. Orders are uploaded only, as a backup. The account, cart and favourites stay on the phone.

## Set up the cloud database

1. In the [Firebase console](https://console.firebase.google.com), create a project, then a **Realtime Database**.
2. In its **Rules** tab, publish these rules. They are for a class demo only, because anyone with the URL can read and change this data:
   ```json
   { "rules": { "cafe": { ".read": true, ".write": true } } }
   ```
3. Copy the database URL into **Cloud Sync** in the app, then tap **Save and sync now**.

The rest of the app works without this step.

## Test the APIs in Postman

1. Import `postman/CafeConnect.postman_collection.json`.
2. In the collection's **Variables**, set `cloudUrl` to your database URL, with no slash at the end.
3. Run the requests from top to bottom, or run the whole collection.

## Navigation flow

```
Splash -> Login -> Dashboard
            |        |-- Tabs:   Home | Menu | Cart | Orders
            |        |-- Drawer: Home, Menu, My Cart, My Orders (open a tab)
            |        |           Offers, Favourites
            |        |           Cloud Sync, Recipe Ideas, Mini Browser, Café Location, Scan Menu (AI)
            |        |           Profile, Logout
            |-> Register -> Login
            `-> Forgot Password -> Reset Password -> Login
```

## Earlier features

- **Assignment 3:** custom and default adapters, SQLite, options, context and popup menus, tabs and navigation drawer.
- **Assignment 2:** splash, login, registration, forgot and reset password, dashboard and profile, with validation and light/dark colors. Authentication is simulated locally.

## Demo account

Email: `demo@cafe.com`  Password: `Cafe@123`

## Run

1. Open the project folder in Android Studio and let Gradle sync.
2. Run on an emulator or device (minSdk 24).

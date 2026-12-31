# Café Connect (Android, Java + XML)

A café menu and ordering app. Assignment 2 added the authentication screens and dashboard. Assignment 3 adds adapters, a SQLite data source, menus, tabs and a navigation drawer to the same app.

## New in Assignment 3

| Requirement | Implementation | Files |
|---|---|---|
| Custom adapters | `RecyclerView` for the menu and cart, custom `ArrayAdapter` with a `ListView` for orders | `MenuAdapter`, `CartAdapter`, `OrderAdapter` |
| Default adapter | `ArrayAdapter` with built-in Android layouts, for the offers list and the category spinner | `OffersActivity`, `ItemFormDialog` |
| Data source | Local SQLite database through `SQLiteOpenHelper` | `CafeDbHelper` |
| Options menu | Search, sort, add menu item, clear cart, about, logout | `DashboardActivity`, `menu/options_dashboard.xml` |
| Context menu | Long press a menu item: edit or delete. Long press an order: mark as completed or delete | `MenuFragment`, `OrdersFragment` |
| Popup menu | Three-dot button on a menu item: add to cart, add/remove favourite, share | `MenuFragment`, `menu/popup_item.xml` |
| Tabs | `TabLayout` + `ViewPager2`: Home, Menu, Cart, Orders | `DashboardActivity`, `SectionsPagerAdapter` |
| Navigation drawer | `DrawerLayout` + `NavigationView` | `DashboardActivity`, `menu/drawer_dashboard.xml` |

The dashboard cards from Assignment 2 are now the Home tab, and every card opens a working section.

## Data source

SQLite database `cafe.db`, filled with 12 menu items on first use:

- `menu_items`: name, category, description, price, favourite
- `cart`: item id and quantity
- `orders`: date, items, total, completed

Offers and categories are arrays in `strings.xml`. The account, login state and selected offer use `SharedPreferences`. No backend or internet is needed.

## Navigation flow

```
Splash -> Login -> Dashboard
            |        |-- Tabs:   Home | Menu | Cart | Orders
            |        |-- Drawer: Home, Menu, My Cart, My Orders (open a tab)
            |        |           Offers, Favourites, Profile (open a screen), Logout
            |        `-- Logout -> Login
            |-> Register -> Login
            `-> Forgot Password -> Reset Password -> Login
```

Order flow: Menu -> add to cart -> (optional) choose an offer -> Cart -> Place order -> Orders.

## Assignment 2 features (still working)

Splash, Login, Registration, Forgot Password, Reset Password, Dashboard cards and Profile, with input validation and light/dark colors. Authentication is simulated locally.

## Demo account

Email: `demo@cafe.com`  Password: `Cafe@123`

## Run

1. Open the project folder in Android Studio and let Gradle sync.
2. Run on an emulator or device (minSdk 24).

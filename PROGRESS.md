# PROGRESS.md — Current Project State
*(Rule: Keep < 40 lines. Overwrite after each verified step; do not append history.)*

## Phase 1 & Phase 2 Checklist (Completed)
- [x] P1: Offline-first DummyJSON full catalog sync (`limit=0`, 194 API + 12 seeded = 206; query limit `500`)
- [x] P2: CSKH Chatbox — Level 2 Hybrid Vector RAG (`gemini-embedding-001` + SQLite v6 cache + `gemini-3.5-flash-lite` + 100% offline fallback)

## UI, Theme & Branding Enhancements (Completed)
- [x] Full Dark Theme support (`ThemePreferences`, `ThemeViewModel`, `MainActivity` edge-to-edge bars, `ui/theme/{Color,Theme}.kt`, `res/values-night/themes.xml`) + TopAppBar toggle + semantic `MaterialTheme.colorScheme` across all screens
- [x] App Launcher Icon updated to **#1 Dark Sunset Emblem** (geometric bison Adaptive Icon vector + monochrome + all `mipmap-*` WebP densities)
- [x] Verified `./gradlew app:assembleDebug` (0 errors)

## Active Decisions & Constraints
- Theme: `ThemeMode` (`SYSTEM` default / `LIGHT` / `DARK`) persisted in `SharedPreferences` (`ecommerce_theme_prefs`); `dynamicColor = false`.
- Launcher Icon: Option #1 (`ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`, `mipmap-anydpi-v26/`, `mipmap-{mdpi..xxxhdpi}/*.webp`).
- Phase 1/2: Raw SQLite v6 (`ChatboxMessages`, `RagEmbeddingCache`); secrets via `local.properties` -> `BuildConfig` (never logged).
- Approved `ui/` & `res/` files touched:
  - P1/P2: `ui/utils/ProductDisplayUtils.kt`, `ui/support/SupportChatboxScreen.kt`, `ui/components/NavController.kt`, `ui/home/HomeScreen.kt`
  - Dark Theme: `ui/theme/{Color,Theme}.kt`, `ui/components/{NavController,TopAppBar,NavigationBar,CategoryItem,ProductComponents,ProductDetailSheet,DashboardComponents}.kt`, `ui/{home/HomeScreen,features/LazMall,cart/CartScreen,wishlist/WishlistScreen,buyer/BuyerOrdersScreen,LoginScreen,support/SupportChatboxScreen,vendor/VendorScreen,AdminScreen}.kt`
  - App Icon: `res/drawable/ic_launcher_{background,foreground,monochrome}.xml`, `res/mipmap-anydpi-v26/ic_launcher{,_round}.xml`, `res/mipmap-{mdpi..xxxhdpi}/ic_launcher{,_round}.webp`

## Known Issues / Blockers
- None.

## Next Step
- Run app on emulator to visually verify the new Dark Sunset Bison launcher icon and Dark/Light theme switching.

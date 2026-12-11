# SPEC_PHASE_1.md — Offline-First DummyJSON Products

## Goal
Sync products from `https://dummyjson.com/products` into Raw SQLite as Single Source of Truth while preserving offline behavior and existing schema.

## Steps
1. Manifest & Gradle:
    - Ensure `<uses-permission android:name="android.permission.INTERNET" />` in `AndroidManifest.xml`.
    - Add Retrofit 2, Gson converter, and Coil (`coil-compose`) in `app/build.gradle.kts` (and `libs.versions.toml` if used).
2. Remote Layer (`data/remote/`):
    - Add `DummyProductDto.kt`, `DummyJsonApi.kt` (`GET /products?limit=50`), `RetrofitClient.kt`, and `ProductMapper.kt`.
    - Mapping rules to `Products`:
        - `Price = (price * 25000).toInt()`
        - Map DummyJSON `category` to existing `categoryId` in `DatabaseSeeder.kt` (with a safe default fallback if unmapped).
        - `imageKey = thumbnail` (no schema change / no `DATABASE_VERSION` bump).
        - Append `brand` and `rating` to `description` in Vietnamese-friendly format.
        - `isLazMall = rating >= 4.5`.
3. Offline-First Sync (`ProductDao`, `ProductRepository`, `ProductViewModel`):
    - Make sync idempotent (avoid duplicate rows on repeated launches).
    - Batch insert/update inside a SQLite transaction on `Dispatchers.IO`.
    - `ProductViewModel`: emit local SQLite data first -> trigger background `syncProductsFromApi()` -> refresh from SQLite if synced.
    - Swallow network/parse errors gracefully so offline SQLite data remains intact.
4. Minimal UI Image Helper (requires Plan approval for `ui/`):
    - Update `ProductDisplayUtils.kt` (or add a small helper composable) to render `imageKey` via Coil `AsyncImage` when starting with `"http"`, else fall back to `painterResource(imageResource)`.
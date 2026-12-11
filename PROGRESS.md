# PROGRESS.md — Current Project State
*(Rule: Keep < 40 lines. Overwrite after each verified step; do not append history.)*

## Phase 1 Checklist
- [x] Step 1: Add `INTERNET` permission + Retrofit 2, Gson, Coil (`coil-compose`) dependencies
- [x] Step 2: Create `data/remote/` (`DummyProductDto`, `DummyJsonApi`, `RetrofitClient`, `ProductMapper`)
- [x] Step 3: Offline-first sync (`ProductDao`, `ProductRepository`, `ProductViewModel`)
- [x] Step 4: Minimal UI image helper (`ui/utils/ProductDisplayUtils.kt`)

## Active Decisions & Constraints
- Step 1: `retrofit = 2.11.0`, `converter-gson = 2.11.0`, `io.coil-kt:coil-compose = 2.7.0`; `INTERNET` permission added.
- Step 2: Unmapped DummyJSON category falls back to `cat_electronics` (ID `1`); `Price = (price * 25000).toInt()`, `imageKey = thumbnail`, `isLazMall = rating >= 4.5`.
- Step 3: Idempotent sync via `nameResKey = "dummyjson_<id>"` (`upsertProducts`) + `assignCollectionsForSyncedProducts` (populates `ProductCollections` with `CONFLICT_IGNORE` for `LAZMALL`, `EVERYDAY`, `GROCERY`, `FREE_SHIPPING`, `DAILY`, `TAOBAO`); no schema change; runs on `Dispatchers.IO`.
- Step 4: `ProductThumbnail` uses Coil `AsyncImage` when `imageKey` starts with `"http"`, else `painterResource(imageResource)`.
- Approved `ui/` files touched so far: `ui/utils/ProductDisplayUtils.kt`.

## Known Issues / Blockers
- None.

## Next Step
- Phase 1 complete (including collection linking): Verify LazMall, Taobao, Free Shipping, Daily, Everyday, Grocery on device/emulator; proceed to Phase 2 when ready.

# PROGRESS.md — Current Project State
*(Rule: Keep < 40 lines. Overwrite after each verified step; do not append history.)*

## Phase 1 Checklist (Completed)
- [x] Offline-first DummyJSON sync (`data/remote/`, `ProductDao`, `ProductRepository`, `ProductViewModel`, `ui/utils/ProductDisplayUtils.kt`)
- [x] Full catalog sync: `DummyJsonApi` / `ProductRepository.syncProductsFromApi` now fetch `limit=0` (all 194 DummyJSON items + 12 seeded = 206); raised query limits to `500` in `ProductDao`, `ProductRepository`, `SupportContextBuilder`

## Phase 2 Checklist — CSKH Chatbox (Completed)
*(Spec: `docs/ROADMAP_SPEC_P2.md`)*
- [x] Step 1: `BuildConfig` (`GEMINI_API_KEY`, `GEMINI_MODEL=gemini-3.5-flash-lite`, `GEMINI_EMBEDDING_MODEL=gemini-embedding-001` from `local.properties`) + `app/src/main/assets/support_kb.json`
- [x] Step 2: Raw SQLite v6 (`ChatboxMessages`, `RagEmbeddingCache`), `ChatboxModels`, `ChatboxMessageDao`, `RagEmbeddingCacheDao`
- [x] Step 3: `GeminiApi` + `VectorMath` + `KnowledgeBaseLoader` + `SupportContextBuilder` + `HybridRagRetriever` + `LocalSupportBotEngine` + `SupportChatboxRepository`
- [x] Step 4: `viewModel/SupportChatboxViewModel.kt`
- [x] Step 5: Approved UI (`SupportChatboxScreen`, minimal edits in `NavController`, `HomeScreen`) + safe Logcat diagnostics + `./gradlew app:testDebugUnitTest app:assembleDebug` (22 passed, 0 failed)

## Active Decisions & Constraints
- Phase 1 Catalog: `GET products?limit=0` fetches all 194 DummyJSON items into SQLite inside a transaction; storefront/vendor/admin/chatbox query limits raised to `500`.
- Phase 2 RAG: Level 2 Hybrid Vector RAG (`gemini-embedding-001` + SQLite cache + live SQLite reads + `gemini-3.5-flash-lite` + 100% offline fallback).
- Schema (Approved): Option B — `DATABASE_VERSION = 6` (`ChatboxMessages`, `RagEmbeddingCache`); `SupportMessages` untouched.
- Secrets: `GEMINI_API_KEY` from `local.properties` -> `BuildConfig` (default `""`), sent via `x-goog-api-key` header (never logged).
- Localization: UI text/chips/errors = English; product names/descriptions = Vietnamese; bot replies match user language.
- Approved `ui/` files touched: `ui/utils/ProductDisplayUtils.kt` (P1), `ui/support/SupportChatboxScreen.kt` (new, P2), `ui/components/NavController.kt` (P2), `ui/home/HomeScreen.kt` (P2).

## Known Issues / Blockers
- None.

## Next Step
- Run app on emulator to sync all 194 DummyJSON items (206 total) and verify browsing/search/chatbox.

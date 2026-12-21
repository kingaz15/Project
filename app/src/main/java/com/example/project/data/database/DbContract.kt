//DbContract
package com.example.project.data.database

/**
 * Central SQLite schema definition (version 6), table/column constants, indexes, and DDL scripts
 * covering accounts, vendor profiles, catalog moderation, product variants in cart/orders,
 * wishlists, orders/escrow, vouchers, payouts, disputes, support chat, platform-wide settings,
 * and automated CSKH chatbox + RAG embedding cache.
 */
object DbContract {

    const val DATABASE_NAME = "EcommerceDB.db"
    const val DATABASE_VERSION = 6

    object AccountsTable {
        const val TABLE = "Accounts"
        const val COL_ID = "id"
        const val COL_USERNAME = "username"
        const val COL_EMAIL = "email"
        const val COL_PASSWORD_HASH = "passwordHash"
        const val COL_PASSWORD_SALT = "passwordSalt"
        const val COL_FULL_NAME = "fullName"
        const val COL_PHONE = "phone"
        const val COL_DEFAULT_ADDRESS = "defaultAddress"
        const val COL_ROLE = "role"
        const val COL_IS_ACTIVE = "isActive"
        const val COL_CREATED_AT = "createdAt"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_USERNAME TEXT NOT NULL COLLATE NOCASE UNIQUE,
                $COL_EMAIL TEXT NOT NULL COLLATE NOCASE UNIQUE,
                $COL_PASSWORD_HASH TEXT NOT NULL,
                $COL_PASSWORD_SALT TEXT NOT NULL,
                $COL_FULL_NAME TEXT NOT NULL,
                $COL_PHONE TEXT NOT NULL DEFAULT '',
                $COL_DEFAULT_ADDRESS TEXT NOT NULL DEFAULT '',
                $COL_ROLE TEXT NOT NULL DEFAULT 'USER',
                $COL_IS_ACTIVE INTEGER NOT NULL DEFAULT 1,
                $COL_CREATED_AT INTEGER NOT NULL DEFAULT 0
            )
        """.trimIndent()
    }

    /** Stores shop metadata, approval status, bank payout info, and optional custom commission rate per vendor. */
    object VendorProfilesTable {
        const val TABLE = "VendorProfiles"
        const val COL_ID = "id"
        const val COL_ACCOUNT_ID = "accountId"
        const val COL_SHOP_NAME = "shopName"
        const val COL_DESCRIPTION = "description"
        const val COL_ADDRESS = "address"
        const val COL_PHONE = "phone"
        const val COL_BANK_ACCOUNT_INFO = "bankAccountInfo"
        const val COL_APPROVAL_STATUS = "approvalStatus"
        const val COL_REJECTION_REASON = "rejectionReason"
        const val COL_COMMISSION_RATE = "commissionRate"
        const val COL_CREATED_AT = "createdAt"
        const val COL_UPDATED_AT = "updatedAt"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_ACCOUNT_ID INTEGER NOT NULL UNIQUE,
                $COL_SHOP_NAME TEXT NOT NULL,
                $COL_DESCRIPTION TEXT NOT NULL DEFAULT '',
                $COL_ADDRESS TEXT NOT NULL DEFAULT '',
                $COL_PHONE TEXT NOT NULL DEFAULT '',
                $COL_BANK_ACCOUNT_INFO TEXT NOT NULL DEFAULT '',
                $COL_APPROVAL_STATUS TEXT NOT NULL DEFAULT 'PENDING',
                $COL_REJECTION_REASON TEXT NOT NULL DEFAULT '',
                $COL_COMMISSION_RATE REAL NULL,
                $COL_CREATED_AT INTEGER NOT NULL DEFAULT 0,
                $COL_UPDATED_AT INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY ($COL_ACCOUNT_ID)
                    REFERENCES ${AccountsTable.TABLE}(${AccountsTable.COL_ID})
                    ON DELETE CASCADE
            )
        """.trimIndent()
    }

    object CategoriesTable {
        const val TABLE = "Categories"
        const val COL_ID = "id"
        const val COL_NAME = "name"
        const val COL_NAME_RES_KEY = "nameResKey"
        const val COL_ICON_KEY = "iconKey"
        const val COL_SORT_ORDER = "sortOrder"
        const val COL_IS_ACTIVE = "isActive"
        const val COL_CREATED_AT = "createdAt"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_NAME TEXT NOT NULL,
                $COL_NAME_RES_KEY TEXT NOT NULL DEFAULT '',
                $COL_ICON_KEY TEXT NOT NULL DEFAULT '',
                $COL_SORT_ORDER INTEGER NOT NULL DEFAULT 0,
                $COL_IS_ACTIVE INTEGER NOT NULL DEFAULT 1,
                $COL_CREATED_AT INTEGER NOT NULL DEFAULT 0
            )
        """.trimIndent()
    }

    /** Stores catalog listings owned by vendors, including admin moderation state and review notes. */
    object ProductsTable {
        const val TABLE = "Products"
        const val COL_ID = "id"
        const val COL_CATEGORY_ID = "categoryId"
        const val COL_VENDOR_ID = "vendorId"
        const val COL_NAME = "name"
        const val COL_NAME_RES_KEY = "nameResKey"
        const val COL_NAME_RESOURCE = "nameResource"
        const val COL_IMAGE_KEY = "imageKey"
        const val COL_IMAGE_RESOURCE = "imageResource"
        const val COL_PRICE = "price"
        const val COL_STOCK_QUANTITY = "stockQuantity"
        const val COL_DESCRIPTION = "description"
        const val COL_IS_LAZMALL = "isLazMall"
        const val COL_IS_ACTIVE = "isActive"
        const val COL_MODERATION_STATUS = "moderationStatus"
        const val COL_MODERATION_NOTE = "moderationNote"
        const val COL_CREATED_AT = "createdAt"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_CATEGORY_ID INTEGER NULL,
                $COL_VENDOR_ID INTEGER NULL,
                $COL_NAME TEXT NOT NULL DEFAULT '',
                $COL_NAME_RES_KEY TEXT NOT NULL DEFAULT '',
                $COL_NAME_RESOURCE INTEGER NOT NULL DEFAULT 0,
                $COL_IMAGE_KEY TEXT NOT NULL DEFAULT '',
                $COL_IMAGE_RESOURCE INTEGER NOT NULL DEFAULT 0,
                $COL_PRICE INTEGER NOT NULL CHECK ($COL_PRICE >= 0),
                $COL_STOCK_QUANTITY INTEGER NOT NULL DEFAULT 0 CHECK ($COL_STOCK_QUANTITY >= 0),
                $COL_DESCRIPTION TEXT NOT NULL DEFAULT '',
                $COL_IS_LAZMALL INTEGER NOT NULL DEFAULT 0,
                $COL_IS_ACTIVE INTEGER NOT NULL DEFAULT 1,
                $COL_MODERATION_STATUS TEXT NOT NULL DEFAULT 'APPROVED',
                $COL_MODERATION_NOTE TEXT NOT NULL DEFAULT '',
                $COL_CREATED_AT INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY ($COL_CATEGORY_ID)
                    REFERENCES ${CategoriesTable.TABLE}(${CategoriesTable.COL_ID})
                    ON DELETE SET NULL,
                FOREIGN KEY ($COL_VENDOR_ID)
                    REFERENCES ${AccountsTable.TABLE}(${AccountsTable.COL_ID})
                    ON DELETE SET NULL
            )
        """.trimIndent()
    }

    /** Stores per-account cart lines keyed uniquely by (accountId, productId, variant_label). */
    object CartItemsTable {
        const val TABLE = "CartItems"
        const val COL_ID = "id"
        const val COL_ACCOUNT_ID = "accountId"
        const val COL_PRODUCT_ID = "productId"
        const val COL_QUANTITY = "quantity"
        const val COL_IS_SELECTED = "isSelected"
        const val COL_UPDATED_AT = "updatedAt"
        const val COL_VARIANT_LABEL = "variant_label"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_ACCOUNT_ID INTEGER NOT NULL,
                $COL_PRODUCT_ID INTEGER NOT NULL,
                $COL_QUANTITY INTEGER NOT NULL DEFAULT 1 CHECK ($COL_QUANTITY > 0),
                $COL_IS_SELECTED INTEGER NOT NULL DEFAULT 1,
                $COL_UPDATED_AT INTEGER NOT NULL DEFAULT 0,
                $COL_VARIANT_LABEL TEXT NOT NULL DEFAULT '',
                UNIQUE($COL_ACCOUNT_ID, $COL_PRODUCT_ID, $COL_VARIANT_LABEL),
                FOREIGN KEY ($COL_ACCOUNT_ID)
                    REFERENCES ${AccountsTable.TABLE}(${AccountsTable.COL_ID})
                    ON DELETE CASCADE,
                FOREIGN KEY ($COL_PRODUCT_ID)
                    REFERENCES ${ProductsTable.TABLE}(${ProductsTable.COL_ID})
                    ON DELETE CASCADE
            )
        """.trimIndent()
    }

    object WishlistItemsTable {
        const val TABLE = "WishlistItems"
        const val COL_ID = "id"
        const val COL_ACCOUNT_ID = "accountId"
        const val COL_PRODUCT_ID = "productId"
        const val COL_CREATED_AT = "createdAt"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_ACCOUNT_ID INTEGER NOT NULL,
                $COL_PRODUCT_ID INTEGER NOT NULL,
                $COL_CREATED_AT INTEGER NOT NULL DEFAULT 0,
                UNIQUE($COL_ACCOUNT_ID, $COL_PRODUCT_ID),
                FOREIGN KEY ($COL_ACCOUNT_ID)
                    REFERENCES ${AccountsTable.TABLE}(${AccountsTable.COL_ID})
                    ON DELETE CASCADE,
                FOREIGN KEY ($COL_PRODUCT_ID)
                    REFERENCES ${ProductsTable.TABLE}(${ProductsTable.COL_ID})
                    ON DELETE CASCADE
            )
        """.trimIndent()
    }

    /** Stores per-vendor orders with voucher discount, locked platform commission, and escrow settlement fields. */
    object OrdersTable {
        const val TABLE = "Orders"
        const val COL_ID = "id"
        const val COL_ACCOUNT_ID = "accountId"
        const val COL_VENDOR_ID = "vendorId"
        const val COL_ORDER_CODE = "orderCode"
        const val COL_SUBTOTAL_AMOUNT = "subtotalAmount"
        const val COL_DISCOUNT_AMOUNT = "discountAmount"
        const val COL_TOTAL_AMOUNT = "totalAmount"
        const val COL_VOUCHER_CODE = "voucherCode"
        const val COL_PLATFORM_COMMISSION_RATE = "platformCommissionRate"
        const val COL_PLATFORM_COMMISSION_AMOUNT = "platformCommissionAmount"
        const val COL_VENDOR_NET_AMOUNT = "vendorNetAmount"
        const val COL_SETTLEMENT_STATUS = "settlementStatus"
        const val COL_SHIPPING_ADDRESS = "shippingAddress"
        const val COL_RECEIVER_NAME = "receiverName"
        const val COL_RECEIVER_PHONE = "receiverPhone"
        const val COL_PAYMENT_METHOD = "paymentMethod"
        const val COL_STATUS = "status"
        const val COL_NOTE = "note"
        const val COL_CREATED_AT = "createdAt"
        const val COL_UPDATED_AT = "updatedAt"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_ACCOUNT_ID INTEGER NOT NULL,
                $COL_VENDOR_ID INTEGER NULL,
                $COL_ORDER_CODE TEXT NOT NULL UNIQUE,
                $COL_SUBTOTAL_AMOUNT INTEGER NOT NULL DEFAULT 0 CHECK ($COL_SUBTOTAL_AMOUNT >= 0),
                $COL_DISCOUNT_AMOUNT INTEGER NOT NULL DEFAULT 0 CHECK ($COL_DISCOUNT_AMOUNT >= 0),
                $COL_TOTAL_AMOUNT INTEGER NOT NULL CHECK ($COL_TOTAL_AMOUNT >= 0),
                $COL_VOUCHER_CODE TEXT NOT NULL DEFAULT '',
                $COL_PLATFORM_COMMISSION_RATE REAL NOT NULL DEFAULT 0.10,
                $COL_PLATFORM_COMMISSION_AMOUNT INTEGER NOT NULL DEFAULT 0 CHECK ($COL_PLATFORM_COMMISSION_AMOUNT >= 0),
                $COL_VENDOR_NET_AMOUNT INTEGER NOT NULL DEFAULT 0 CHECK ($COL_VENDOR_NET_AMOUNT >= 0),
                $COL_SETTLEMENT_STATUS TEXT NOT NULL DEFAULT 'HELD',
                $COL_SHIPPING_ADDRESS TEXT NOT NULL,
                $COL_RECEIVER_NAME TEXT NOT NULL,
                $COL_RECEIVER_PHONE TEXT NOT NULL,
                $COL_PAYMENT_METHOD TEXT NOT NULL DEFAULT 'COD',
                $COL_STATUS TEXT NOT NULL DEFAULT 'PENDING',
                $COL_NOTE TEXT NOT NULL DEFAULT '',
                $COL_CREATED_AT INTEGER NOT NULL DEFAULT 0,
                $COL_UPDATED_AT INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY ($COL_ACCOUNT_ID)
                    REFERENCES ${AccountsTable.TABLE}(${AccountsTable.COL_ID})
                    ON DELETE RESTRICT,
                FOREIGN KEY ($COL_VENDOR_ID)
                    REFERENCES ${AccountsTable.TABLE}(${AccountsTable.COL_ID})
                    ON DELETE SET NULL
            )
        """.trimIndent()
    }

    /** Stores immutable line-item snapshots (including selected variant label) for each order. */
    object OrderItemsTable {
        const val TABLE = "OrderItems"
        const val COL_ID = "id"
        const val COL_ORDER_ID = "orderId"
        const val COL_PRODUCT_ID = "productId"
        const val COL_PRODUCT_NAME_SNAPSHOT = "productNameSnapshot"
        const val COL_IMAGE_KEY_SNAPSHOT = "imageKeySnapshot"
        const val COL_UNIT_PRICE_SNAPSHOT = "unitPriceSnapshot"
        const val COL_QUANTITY = "quantity"
        const val COL_VARIANT_LABEL = "variant_label"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_ORDER_ID INTEGER NOT NULL,
                $COL_PRODUCT_ID INTEGER NULL,
                $COL_PRODUCT_NAME_SNAPSHOT TEXT NOT NULL,
                $COL_IMAGE_KEY_SNAPSHOT TEXT NOT NULL DEFAULT '',
                $COL_UNIT_PRICE_SNAPSHOT INTEGER NOT NULL CHECK ($COL_UNIT_PRICE_SNAPSHOT >= 0),
                $COL_QUANTITY INTEGER NOT NULL CHECK ($COL_QUANTITY > 0),
                $COL_VARIANT_LABEL TEXT NOT NULL DEFAULT '',
                FOREIGN KEY ($COL_ORDER_ID)
                    REFERENCES ${OrdersTable.TABLE}(${OrdersTable.COL_ID})
                    ON DELETE CASCADE,
                FOREIGN KEY ($COL_PRODUCT_ID)
                    REFERENCES ${ProductsTable.TABLE}(${ProductsTable.COL_ID})
                    ON DELETE SET NULL
            )
        """.trimIndent()
    }

    object CollectionsTable {
        const val TABLE = "Collections"
        const val COL_ID = "id"
        const val COL_CODE = "code"
        const val COL_TITLE = "title"
        const val COL_TITLE_RES_KEY = "titleResKey"
        const val COL_ICON_KEY = "iconKey"
        const val COL_SORT_ORDER = "sortOrder"
        const val COL_IS_ACTIVE = "isActive"
        const val COL_CREATED_AT = "createdAt"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_CODE TEXT NOT NULL COLLATE NOCASE UNIQUE,
                $COL_TITLE TEXT NOT NULL,
                $COL_TITLE_RES_KEY TEXT NOT NULL DEFAULT '',
                $COL_ICON_KEY TEXT NOT NULL DEFAULT '',
                $COL_SORT_ORDER INTEGER NOT NULL DEFAULT 0,
                $COL_IS_ACTIVE INTEGER NOT NULL DEFAULT 1,
                $COL_CREATED_AT INTEGER NOT NULL DEFAULT 0
            )
        """.trimIndent()
    }

    object ProductCollectionsTable {
        const val TABLE = "ProductCollections"
        const val COL_ID = "id"
        const val COL_PRODUCT_ID = "productId"
        const val COL_COLLECTION_ID = "collectionId"
        const val COL_SORT_ORDER = "sortOrder"
        const val COL_CREATED_AT = "createdAt"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_PRODUCT_ID INTEGER NOT NULL,
                $COL_COLLECTION_ID INTEGER NOT NULL,
                $COL_SORT_ORDER INTEGER NOT NULL DEFAULT 0,
                $COL_CREATED_AT INTEGER NOT NULL DEFAULT 0,
                UNIQUE($COL_PRODUCT_ID, $COL_COLLECTION_ID),
                FOREIGN KEY ($COL_PRODUCT_ID)
                    REFERENCES ${ProductsTable.TABLE}(${ProductsTable.COL_ID})
                    ON DELETE CASCADE,
                FOREIGN KEY ($COL_COLLECTION_ID)
                    REFERENCES ${CollectionsTable.TABLE}(${CollectionsTable.COL_ID})
                    ON DELETE CASCADE
            )
        """.trimIndent()
    }

    /** Stores both platform-wide (Admin) and shop-specific (Vendor) promotional vouchers. */
    object VouchersTable {
        const val TABLE = "Vouchers"
        const val COL_ID = "id"
        const val COL_CODE = "code"
        const val COL_TITLE = "title"
        const val COL_SCOPE = "scope"
        const val COL_VENDOR_ID = "vendorId"
        const val COL_DISCOUNT_TYPE = "discountType"
        const val COL_DISCOUNT_VALUE = "discountValue"
        const val COL_MIN_ORDER_AMOUNT = "minOrderAmount"
        const val COL_MAX_DISCOUNT_AMOUNT = "maxDiscountAmount"
        const val COL_USAGE_LIMIT = "usageLimit"
        const val COL_USED_COUNT = "usedCount"
        const val COL_IS_ACTIVE = "isActive"
        const val COL_CREATED_AT = "createdAt"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_CODE TEXT NOT NULL COLLATE NOCASE UNIQUE,
                $COL_TITLE TEXT NOT NULL,
                $COL_SCOPE TEXT NOT NULL DEFAULT 'VENDOR',
                $COL_VENDOR_ID INTEGER NULL,
                $COL_DISCOUNT_TYPE TEXT NOT NULL DEFAULT 'FIXED',
                $COL_DISCOUNT_VALUE INTEGER NOT NULL CHECK ($COL_DISCOUNT_VALUE > 0),
                $COL_MIN_ORDER_AMOUNT INTEGER NOT NULL DEFAULT 0 CHECK ($COL_MIN_ORDER_AMOUNT >= 0),
                $COL_MAX_DISCOUNT_AMOUNT INTEGER NOT NULL DEFAULT 0 CHECK ($COL_MAX_DISCOUNT_AMOUNT >= 0),
                $COL_USAGE_LIMIT INTEGER NOT NULL DEFAULT 100 CHECK ($COL_USAGE_LIMIT >= 0),
                $COL_USED_COUNT INTEGER NOT NULL DEFAULT 0 CHECK ($COL_USED_COUNT >= 0),
                $COL_IS_ACTIVE INTEGER NOT NULL DEFAULT 1,
                $COL_CREATED_AT INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY ($COL_VENDOR_ID)
                    REFERENCES ${AccountsTable.TABLE}(${AccountsTable.COL_ID})
                    ON DELETE CASCADE
            )
        """.trimIndent()
    }

    /** Stores vendor withdrawal requests processed by platform admins. */
    object WithdrawalsTable {
        const val TABLE = "Withdrawals"
        const val COL_ID = "id"
        const val COL_VENDOR_ID = "vendorId"
        const val COL_AMOUNT = "amount"
        const val COL_BANK_INFO = "bankInfo"
        const val COL_STATUS = "status"
        const val COL_ADMIN_NOTE = "adminNote"
        const val COL_CREATED_AT = "createdAt"
        const val COL_PROCESSED_AT = "processedAt"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_VENDOR_ID INTEGER NOT NULL,
                $COL_AMOUNT INTEGER NOT NULL CHECK ($COL_AMOUNT > 0),
                $COL_BANK_INFO TEXT NOT NULL,
                $COL_STATUS TEXT NOT NULL DEFAULT 'PENDING',
                $COL_ADMIN_NOTE TEXT NOT NULL DEFAULT '',
                $COL_CREATED_AT INTEGER NOT NULL DEFAULT 0,
                $COL_PROCESSED_AT INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY ($COL_VENDOR_ID)
                    REFERENCES ${AccountsTable.TABLE}(${AccountsTable.COL_ID})
                    ON DELETE CASCADE
            )
        """.trimIndent()
    }

    /** Stores buyer-vendor order disputes arbitrated by platform admins (one dispute per order). */
    object DisputesTable {
        const val TABLE = "Disputes"
        const val COL_ID = "id"
        const val COL_ORDER_ID = "orderId"
        const val COL_BUYER_ID = "buyerId"
        const val COL_VENDOR_ID = "vendorId"
        const val COL_REASON = "reason"
        const val COL_DESCRIPTION = "description"
        const val COL_STATUS = "status"
        const val COL_ADMIN_DECISION_NOTE = "adminDecisionNote"
        const val COL_CREATED_AT = "createdAt"
        const val COL_RESOLVED_AT = "resolvedAt"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_ORDER_ID INTEGER NOT NULL UNIQUE,
                $COL_BUYER_ID INTEGER NOT NULL,
                $COL_VENDOR_ID INTEGER NULL,
                $COL_REASON TEXT NOT NULL,
                $COL_DESCRIPTION TEXT NOT NULL DEFAULT '',
                $COL_STATUS TEXT NOT NULL DEFAULT 'OPEN',
                $COL_ADMIN_DECISION_NOTE TEXT NOT NULL DEFAULT '',
                $COL_CREATED_AT INTEGER NOT NULL DEFAULT 0,
                $COL_RESOLVED_AT INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY ($COL_ORDER_ID)
                    REFERENCES ${OrdersTable.TABLE}(${OrdersTable.COL_ID})
                    ON DELETE CASCADE,
                FOREIGN KEY ($COL_BUYER_ID)
                    REFERENCES ${AccountsTable.TABLE}(${AccountsTable.COL_ID})
                    ON DELETE CASCADE,
                FOREIGN KEY ($COL_VENDOR_ID)
                    REFERENCES ${AccountsTable.TABLE}(${AccountsTable.COL_ID})
                    ON DELETE SET NULL
            )
        """.trimIndent()
    }

    /** Stores 1-to-1 buyer-vendor customer support messages, optionally linked to an order. */
    object SupportMessagesTable {
        const val TABLE = "SupportMessages"
        const val COL_ID = "id"
        const val COL_VENDOR_ID = "vendorId"
        const val COL_BUYER_ID = "buyerId"
        const val COL_ORDER_ID = "orderId"
        const val COL_SENDER_ID = "senderId"
        const val COL_SENDER_ROLE = "senderRole"
        const val COL_CONTENT = "content"
        const val COL_IS_READ = "isRead"
        const val COL_CREATED_AT = "createdAt"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_VENDOR_ID INTEGER NOT NULL,
                $COL_BUYER_ID INTEGER NOT NULL,
                $COL_ORDER_ID INTEGER NULL,
                $COL_SENDER_ID INTEGER NOT NULL,
                $COL_SENDER_ROLE TEXT NOT NULL,
                $COL_CONTENT TEXT NOT NULL,
                $COL_IS_READ INTEGER NOT NULL DEFAULT 0,
                $COL_CREATED_AT INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY ($COL_VENDOR_ID)
                    REFERENCES ${AccountsTable.TABLE}(${AccountsTable.COL_ID})
                    ON DELETE CASCADE,
                FOREIGN KEY ($COL_BUYER_ID)
                    REFERENCES ${AccountsTable.TABLE}(${AccountsTable.COL_ID})
                    ON DELETE CASCADE,
                FOREIGN KEY ($COL_ORDER_ID)
                    REFERENCES ${OrdersTable.TABLE}(${OrdersTable.COL_ID})
                    ON DELETE SET NULL
            )
        """.trimIndent()
    }

    /** Stores mutable key-value platform configuration such as the global default commission rate. */
    object PlatformSettingsTable {
        const val TABLE = "PlatformSettings"
        const val COL_KEY = "settingKey"
        const val COL_VALUE = "settingValue"
        const val COL_UPDATED_AT = "updatedAt"

        const val KEY_DEFAULT_COMMISSION_RATE = "default_commission_rate"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $COL_KEY TEXT PRIMARY KEY,
                $COL_VALUE TEXT NOT NULL,
                $COL_UPDATED_AT INTEGER NOT NULL DEFAULT 0
            )
        """.trimIndent()
    }

    /** Stores 24/7 automated CSKH chatbox messages per account (or guest when accountId is NULL). */
    object ChatboxMessagesTable {
        const val TABLE = "ChatboxMessages"
        const val COL_ID = "id"
        const val COL_ACCOUNT_ID = "accountId"
        const val COL_SENDER = "sender"
        const val COL_CONTENT = "content"
        const val COL_ACTION_TYPE = "actionType"
        const val COL_ACTION_PAYLOAD = "actionPayload"
        const val COL_SOURCE_TYPE = "sourceType"
        const val COL_CREATED_AT = "createdAt"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_ACCOUNT_ID INTEGER NULL,
                $COL_SENDER TEXT NOT NULL,
                $COL_CONTENT TEXT NOT NULL,
                $COL_ACTION_TYPE TEXT NOT NULL DEFAULT 'NONE',
                $COL_ACTION_PAYLOAD TEXT NOT NULL DEFAULT '',
                $COL_SOURCE_TYPE TEXT NOT NULL DEFAULT 'LOCAL_FALLBACK',
                $COL_CREATED_AT INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY ($COL_ACCOUNT_ID)
                    REFERENCES ${AccountsTable.TABLE}(${AccountsTable.COL_ID})
                    ON DELETE CASCADE
            )
        """.trimIndent()
    }

    /** Caches vector embeddings for RAG knowledge chunks keyed by chunkId and contentHash. */
    object RagEmbeddingCacheTable {
        const val TABLE = "RagEmbeddingCache"
        const val COL_CHUNK_ID = "chunkId"
        const val COL_CONTENT_HASH = "contentHash"
        const val COL_EMBEDDING_JSON = "embeddingJson"
        const val COL_UPDATED_AT = "updatedAt"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $COL_CHUNK_ID TEXT PRIMARY KEY,
                $COL_CONTENT_HASH TEXT NOT NULL,
                $COL_EMBEDDING_JSON TEXT NOT NULL,
                $COL_UPDATED_AT INTEGER NOT NULL DEFAULT 0
            )
        """.trimIndent()
    }

    /** Secondary indexes optimizing storefront queries, vendor dashboards, moderation queues, and chat threads. */
    val INDEX_STATEMENTS = listOf(
        "CREATE INDEX IF NOT EXISTS idx_categories_order ON ${CategoriesTable.TABLE}(${CategoriesTable.COL_SORT_ORDER})",
        "CREATE INDEX IF NOT EXISTS idx_collections_order ON ${CollectionsTable.TABLE}(${CollectionsTable.COL_SORT_ORDER})",
        "CREATE INDEX IF NOT EXISTS idx_products_category ON ${ProductsTable.TABLE}(${ProductsTable.COL_CATEGORY_ID})",
        "CREATE INDEX IF NOT EXISTS idx_products_active ON ${ProductsTable.TABLE}(${ProductsTable.COL_IS_ACTIVE})",
        "CREATE INDEX IF NOT EXISTS idx_products_vendor ON ${ProductsTable.TABLE}(${ProductsTable.COL_VENDOR_ID})",
        "CREATE INDEX IF NOT EXISTS idx_products_moderation ON ${ProductsTable.TABLE}(${ProductsTable.COL_MODERATION_STATUS})",
        "CREATE INDEX IF NOT EXISTS idx_product_collections_collection ON ${ProductCollectionsTable.TABLE}(${ProductCollectionsTable.COL_COLLECTION_ID}, ${ProductCollectionsTable.COL_SORT_ORDER})",
        "CREATE INDEX IF NOT EXISTS idx_product_collections_product ON ${ProductCollectionsTable.TABLE}(${ProductCollectionsTable.COL_PRODUCT_ID})",
        "CREATE INDEX IF NOT EXISTS idx_cart_account ON ${CartItemsTable.TABLE}(${CartItemsTable.COL_ACCOUNT_ID})",
        "CREATE INDEX IF NOT EXISTS idx_wishlist_account ON ${WishlistItemsTable.TABLE}(${WishlistItemsTable.COL_ACCOUNT_ID})",
        "CREATE INDEX IF NOT EXISTS idx_orders_account_created ON ${OrdersTable.TABLE}(${OrdersTable.COL_ACCOUNT_ID}, ${OrdersTable.COL_CREATED_AT} DESC)",
        "CREATE INDEX IF NOT EXISTS idx_orders_vendor_created ON ${OrdersTable.TABLE}(${OrdersTable.COL_VENDOR_ID}, ${OrdersTable.COL_CREATED_AT} DESC)",
        "CREATE INDEX IF NOT EXISTS idx_order_items_order ON ${OrderItemsTable.TABLE}(${OrderItemsTable.COL_ORDER_ID})",
        "CREATE INDEX IF NOT EXISTS idx_vendor_profiles_status ON ${VendorProfilesTable.TABLE}(${VendorProfilesTable.COL_APPROVAL_STATUS})",
        "CREATE INDEX IF NOT EXISTS idx_vouchers_scope_vendor ON ${VouchersTable.TABLE}(${VouchersTable.COL_SCOPE}, ${VouchersTable.COL_VENDOR_ID})",
        "CREATE INDEX IF NOT EXISTS idx_withdrawals_vendor_status ON ${WithdrawalsTable.TABLE}(${WithdrawalsTable.COL_VENDOR_ID}, ${WithdrawalsTable.COL_STATUS})",
        "CREATE INDEX IF NOT EXISTS idx_disputes_status ON ${DisputesTable.TABLE}(${DisputesTable.COL_STATUS})",
        "CREATE INDEX IF NOT EXISTS idx_support_thread ON ${SupportMessagesTable.TABLE}(${SupportMessagesTable.COL_VENDOR_ID}, ${SupportMessagesTable.COL_BUYER_ID}, ${SupportMessagesTable.COL_CREATED_AT} ASC)",
        "CREATE INDEX IF NOT EXISTS idx_chatbox_account_created ON ${ChatboxMessagesTable.TABLE}(${ChatboxMessagesTable.COL_ACCOUNT_ID}, ${ChatboxMessagesTable.COL_CREATED_AT} ASC)"
    )

    val DROP_STATEMENTS = listOf(
        "DROP TABLE IF EXISTS ${RagEmbeddingCacheTable.TABLE}",
        "DROP TABLE IF EXISTS ${ChatboxMessagesTable.TABLE}",
        "DROP TABLE IF EXISTS ${SupportMessagesTable.TABLE}",
        "DROP TABLE IF EXISTS ${DisputesTable.TABLE}",
        "DROP TABLE IF EXISTS ${WithdrawalsTable.TABLE}",
        "DROP TABLE IF EXISTS ${VouchersTable.TABLE}",
        "DROP TABLE IF EXISTS ${OrderItemsTable.TABLE}",
        "DROP TABLE IF EXISTS ${OrdersTable.TABLE}",
        "DROP TABLE IF EXISTS ${WishlistItemsTable.TABLE}",
        "DROP TABLE IF EXISTS ${CartItemsTable.TABLE}",
        "DROP TABLE IF EXISTS ${ProductCollectionsTable.TABLE}",
        "DROP TABLE IF EXISTS ${CollectionsTable.TABLE}",
        "DROP TABLE IF EXISTS ${ProductsTable.TABLE}",
        "DROP TABLE IF EXISTS ${CategoriesTable.TABLE}",
        "DROP TABLE IF EXISTS ${VendorProfilesTable.TABLE}",
        "DROP TABLE IF EXISTS ${PlatformSettingsTable.TABLE}",
        "DROP TABLE IF EXISTS ${AccountsTable.TABLE}"
    )
}

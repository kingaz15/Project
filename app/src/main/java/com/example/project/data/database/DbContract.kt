package com.example.project.data.database

object DbContract {

    const val DATABASE_NAME = "EcommerceDB.db"
    const val DATABASE_VERSION = 4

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

    object ProductsTable {
        const val TABLE = "Products"
        const val COL_ID = "id"
        const val COL_CATEGORY_ID = "categoryId"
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
        const val COL_CREATED_AT = "createdAt"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_CATEGORY_ID INTEGER NULL,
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
                $COL_CREATED_AT INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY ($COL_CATEGORY_ID)
                    REFERENCES ${CategoriesTable.TABLE}(${CategoriesTable.COL_ID})
                    ON DELETE SET NULL
            )
        """.trimIndent()
    }

    object CartItemsTable {
        const val TABLE = "CartItems"
        const val COL_ID = "id"
        const val COL_ACCOUNT_ID = "accountId"
        const val COL_PRODUCT_ID = "productId"
        const val COL_QUANTITY = "quantity"
        const val COL_IS_SELECTED = "isSelected"
        const val COL_UPDATED_AT = "updatedAt"
        const val COL_VARIANT_LABEL = "variant_label"

        // Cùng (account, product) nhưng khác variant_label => các dòng riêng biệt.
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

    object OrdersTable {
        const val TABLE = "Orders"
        const val COL_ID = "id"
        const val COL_ACCOUNT_ID = "accountId"
        const val COL_ORDER_CODE = "orderCode"
        const val COL_TOTAL_AMOUNT = "totalAmount"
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
                $COL_ORDER_CODE TEXT NOT NULL UNIQUE,
                $COL_TOTAL_AMOUNT INTEGER NOT NULL CHECK ($COL_TOTAL_AMOUNT >= 0),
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
                    ON DELETE RESTRICT
            )
        """.trimIndent()
    }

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

    val INDEX_STATEMENTS = listOf(
        "CREATE INDEX IF NOT EXISTS idx_categories_order ON ${CategoriesTable.TABLE}(${CategoriesTable.COL_SORT_ORDER})",
        "CREATE INDEX IF NOT EXISTS idx_collections_order ON ${CollectionsTable.TABLE}(${CollectionsTable.COL_SORT_ORDER})",
        "CREATE INDEX IF NOT EXISTS idx_products_category ON ${ProductsTable.TABLE}(${ProductsTable.COL_CATEGORY_ID})",
        "CREATE INDEX IF NOT EXISTS idx_products_active ON ${ProductsTable.TABLE}(${ProductsTable.COL_IS_ACTIVE})",
        "CREATE INDEX IF NOT EXISTS idx_product_collections_collection ON ${ProductCollectionsTable.TABLE}(${ProductCollectionsTable.COL_COLLECTION_ID}, ${ProductCollectionsTable.COL_SORT_ORDER})",
        "CREATE INDEX IF NOT EXISTS idx_product_collections_product ON ${ProductCollectionsTable.TABLE}(${ProductCollectionsTable.COL_PRODUCT_ID})",
        "CREATE INDEX IF NOT EXISTS idx_cart_account ON ${CartItemsTable.TABLE}(${CartItemsTable.COL_ACCOUNT_ID})",
        "CREATE INDEX IF NOT EXISTS idx_wishlist_account ON ${WishlistItemsTable.TABLE}(${WishlistItemsTable.COL_ACCOUNT_ID})",
        "CREATE INDEX IF NOT EXISTS idx_orders_account_created ON ${OrdersTable.TABLE}(${OrdersTable.COL_ACCOUNT_ID}, ${OrdersTable.COL_CREATED_AT} DESC)",
        "CREATE INDEX IF NOT EXISTS idx_order_items_order ON ${OrderItemsTable.TABLE}(${OrderItemsTable.COL_ORDER_ID})"
    )

    val DROP_STATEMENTS = listOf(
        "DROP TABLE IF EXISTS ${OrderItemsTable.TABLE}",
        "DROP TABLE IF EXISTS ${OrdersTable.TABLE}",
        "DROP TABLE IF EXISTS ${WishlistItemsTable.TABLE}",
        "DROP TABLE IF EXISTS ${CartItemsTable.TABLE}",
        "DROP TABLE IF EXISTS ${ProductCollectionsTable.TABLE}",
        "DROP TABLE IF EXISTS ${CollectionsTable.TABLE}",
        "DROP TABLE IF EXISTS ${ProductsTable.TABLE}",
        "DROP TABLE IF EXISTS ${CategoriesTable.TABLE}",
        "DROP TABLE IF EXISTS ${AccountsTable.TABLE}"
    )
}
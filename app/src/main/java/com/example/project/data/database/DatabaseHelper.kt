package com.example.project.data.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.project.data.database.DbContract.AccountsTable
import com.example.project.data.database.DbContract.CartItemsTable
import com.example.project.data.database.DbContract.CategoriesTable
import com.example.project.data.database.DbContract.ChatboxMessagesTable
import com.example.project.data.database.DbContract.CollectionsTable
import com.example.project.data.database.DbContract.DisputesTable
import com.example.project.data.database.DbContract.OrderItemsTable
import com.example.project.data.database.DbContract.OrdersTable
import com.example.project.data.database.DbContract.PlatformSettingsTable
import com.example.project.data.database.DbContract.ProductCollectionsTable
import com.example.project.data.database.DbContract.ProductsTable
import com.example.project.data.database.DbContract.RagEmbeddingCacheTable
import com.example.project.data.database.DbContract.SupportMessagesTable
import com.example.project.data.database.DbContract.VendorProfilesTable
import com.example.project.data.database.DbContract.VouchersTable
import com.example.project.data.database.DbContract.WishlistItemsTable
import com.example.project.data.database.DbContract.WithdrawalsTable
import com.example.project.data.database.dao.AccountDao
import com.example.project.data.database.dao.CartDao
import com.example.project.data.database.dao.CategoryDao
import com.example.project.data.database.dao.ChatboxMessageDao
import com.example.project.data.database.dao.CollectionDao
import com.example.project.data.database.dao.DisputeDao
import com.example.project.data.database.dao.OrderDao
import com.example.project.data.database.dao.PlatformSettingsDao
import com.example.project.data.database.dao.ProductDao
import com.example.project.data.database.dao.RagEmbeddingCacheDao
import com.example.project.data.database.dao.SupportMessageDao
import com.example.project.data.database.dao.VendorDao
import com.example.project.data.database.dao.VoucherDao
import com.example.project.data.database.dao.WishlistDao
import com.example.project.data.database.dao.WithdrawalDao
import com.example.project.model.Account
import com.example.project.model.Products

/**
 * Singleton [SQLiteOpenHelper] managing schema creation, incremental migrations (v1 -> v6),
 * WAL concurrency, foreign-key enforcement, and lazy access to all feature DAOs.
 */
class DatabaseHelper(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DbContract.DATABASE_NAME,
    null,
    DbContract.DATABASE_VERSION
) {

    private val appContext: Context = context.applicationContext

    val accountDao: AccountDao by lazy { AccountDao(this) }
    val vendorDao: VendorDao by lazy { VendorDao(this) }
    val categoryDao: CategoryDao by lazy { CategoryDao(this) }
    val collectionDao: CollectionDao by lazy { CollectionDao(this) }
    val productDao: ProductDao by lazy { ProductDao(appContext, this) }
    val cartDao: CartDao by lazy { CartDao(appContext, this) }
    val wishlistDao: WishlistDao by lazy { WishlistDao(appContext, this) }
    val orderDao: OrderDao by lazy { OrderDao(this) }
    val voucherDao: VoucherDao by lazy { VoucherDao(this) }
    val withdrawalDao: WithdrawalDao by lazy { WithdrawalDao(this) }
    val disputeDao: DisputeDao by lazy { DisputeDao(this) }
    val supportMessageDao: SupportMessageDao by lazy { SupportMessageDao(this) }
    val platformSettingsDao: PlatformSettingsDao by lazy { PlatformSettingsDao(this) }
    val chatboxMessageDao: ChatboxMessageDao by lazy { ChatboxMessageDao(this) }
    val ragEmbeddingCacheDao: RagEmbeddingCacheDao by lazy { RagEmbeddingCacheDao(this) }

    companion object {
        @Volatile
        private var instance: DatabaseHelper? = null

        fun getInstance(context: Context): DatabaseHelper {
            return instance ?: synchronized(this) {
                instance ?: DatabaseHelper(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        // Enforce referential integrity and enable WAL for smoother concurrent reads/writes
        db.setForeignKeyConstraintsEnabled(true)
        db.enableWriteAheadLogging()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.inTransaction { database ->
            createAllTables(database)
            DbContract.INDEX_STATEMENTS.forEach { sql ->
                database.execSQL(sql)
            }
        }
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        db.inTransaction { database ->
            if (oldVersion < 2) {
                createAllTables(database)

                ensureColumnExists(database, AccountsTable.TABLE, AccountsTable.COL_PHONE, "TEXT NOT NULL DEFAULT ''")
                ensureColumnExists(database, AccountsTable.TABLE, AccountsTable.COL_DEFAULT_ADDRESS, "TEXT NOT NULL DEFAULT ''")
                ensureColumnExists(database, AccountsTable.TABLE, AccountsTable.COL_ROLE, "TEXT NOT NULL DEFAULT 'USER'")
                ensureColumnExists(database, AccountsTable.TABLE, AccountsTable.COL_IS_ACTIVE, "INTEGER NOT NULL DEFAULT 1")
                ensureColumnExists(database, AccountsTable.TABLE, AccountsTable.COL_CREATED_AT, "INTEGER NOT NULL DEFAULT 0")

                ensureColumnExists(database, ProductsTable.TABLE, ProductsTable.COL_CATEGORY_ID, "INTEGER NULL")
                ensureColumnExists(database, ProductsTable.TABLE, ProductsTable.COL_NAME, "TEXT NOT NULL DEFAULT ''")
                ensureColumnExists(database, ProductsTable.TABLE, ProductsTable.COL_NAME_RES_KEY, "TEXT NOT NULL DEFAULT ''")
                ensureColumnExists(database, ProductsTable.TABLE, ProductsTable.COL_NAME_RESOURCE, "INTEGER NOT NULL DEFAULT 0")
                ensureColumnExists(database, ProductsTable.TABLE, ProductsTable.COL_IMAGE_KEY, "TEXT NOT NULL DEFAULT ''")
                ensureColumnExists(database, ProductsTable.TABLE, ProductsTable.COL_IMAGE_RESOURCE, "INTEGER NOT NULL DEFAULT 0")
                ensureColumnExists(database, ProductsTable.TABLE, ProductsTable.COL_DESCRIPTION, "TEXT NOT NULL DEFAULT ''")
                ensureColumnExists(database, ProductsTable.TABLE, ProductsTable.COL_IS_LAZMALL, "INTEGER NOT NULL DEFAULT 0")
                ensureColumnExists(database, ProductsTable.TABLE, ProductsTable.COL_IS_ACTIVE, "INTEGER NOT NULL DEFAULT 1")
                ensureColumnExists(database, ProductsTable.TABLE, ProductsTable.COL_CREATED_AT, "INTEGER NOT NULL DEFAULT 0")
            }

            // v2 -> v3: introduce marketplace tables (vendors, vouchers, withdrawals, disputes, support, settings)
            // and extend Products/Orders with ownership, moderation, commission, and escrow columns
            if (oldVersion < 3) {
                database.execSQL(VendorProfilesTable.CREATE_SQL)
                database.execSQL(VouchersTable.CREATE_SQL)
                database.execSQL(WithdrawalsTable.CREATE_SQL)
                database.execSQL(DisputesTable.CREATE_SQL)
                database.execSQL(SupportMessagesTable.CREATE_SQL)
                database.execSQL(PlatformSettingsTable.CREATE_SQL)

                ensureColumnExists(database, ProductsTable.TABLE, ProductsTable.COL_VENDOR_ID, "INTEGER NULL")
                ensureColumnExists(database, ProductsTable.TABLE, ProductsTable.COL_MODERATION_STATUS, "TEXT NOT NULL DEFAULT 'APPROVED'")
                ensureColumnExists(database, ProductsTable.TABLE, ProductsTable.COL_MODERATION_NOTE, "TEXT NOT NULL DEFAULT ''")

                ensureColumnExists(database, OrdersTable.TABLE, OrdersTable.COL_VENDOR_ID, "INTEGER NULL")
                ensureColumnExists(database, OrdersTable.TABLE, OrdersTable.COL_SUBTOTAL_AMOUNT, "INTEGER NOT NULL DEFAULT 0")
                ensureColumnExists(database, OrdersTable.TABLE, OrdersTable.COL_DISCOUNT_AMOUNT, "INTEGER NOT NULL DEFAULT 0")
                ensureColumnExists(database, OrdersTable.TABLE, OrdersTable.COL_VOUCHER_CODE, "TEXT NOT NULL DEFAULT ''")
                ensureColumnExists(database, OrdersTable.TABLE, OrdersTable.COL_PLATFORM_COMMISSION_RATE, "REAL NOT NULL DEFAULT 0.10")
                ensureColumnExists(database, OrdersTable.TABLE, OrdersTable.COL_PLATFORM_COMMISSION_AMOUNT, "INTEGER NOT NULL DEFAULT 0")
                ensureColumnExists(database, OrdersTable.TABLE, OrdersTable.COL_VENDOR_NET_AMOUNT, "INTEGER NOT NULL DEFAULT 0")
                ensureColumnExists(database, OrdersTable.TABLE, OrdersTable.COL_SETTLEMENT_STATUS, "TEXT NOT NULL DEFAULT 'HELD'")

                // Backfill financial fields on legacy v2 orders
                database.execSQL(
                    """
                    UPDATE ${OrdersTable.TABLE}
                    SET ${OrdersTable.COL_SUBTOTAL_AMOUNT} = ${OrdersTable.COL_TOTAL_AMOUNT},
                        ${OrdersTable.COL_PLATFORM_COMMISSION_AMOUNT} = CAST(${OrdersTable.COL_TOTAL_AMOUNT} * 0.10 AS INTEGER),
                        ${OrdersTable.COL_VENDOR_NET_AMOUNT} = ${OrdersTable.COL_TOTAL_AMOUNT} - CAST(${OrdersTable.COL_TOTAL_AMOUNT} * 0.10 AS INTEGER),
                        ${OrdersTable.COL_SETTLEMENT_STATUS} = CASE
                            WHEN ${OrdersTable.COL_STATUS} = 'DELIVERED' THEN 'RELEASED'
                            WHEN ${OrdersTable.COL_STATUS} = 'CANCELLED' THEN 'REFUNDED'
                            ELSE 'HELD'
                        END
                    WHERE ${OrdersTable.COL_SUBTOTAL_AMOUNT} = 0 AND ${OrdersTable.COL_TOTAL_AMOUNT} > 0
                    """.trimIndent()
                )
            }

            if (oldVersion < 6) {
                database.execSQL(ChatboxMessagesTable.CREATE_SQL)
                database.execSQL(RagEmbeddingCacheTable.CREATE_SQL)
            }

            DbContract.INDEX_STATEMENTS.forEach { sql ->
                database.execSQL(sql)
            }
        }

        if (oldVersion < 3) {
            migrateCartItemsToV3(db)
        }

        if (oldVersion < 4) {
            migrateOrderItemsToV4(db)
        }
    }

    /**
     * v3: CartItems có thêm cột variant_label và UNIQUE(accountId, productId, variant_label).
     * SQLite không sửa được ràng buộc UNIQUE bằng ALTER TABLE nên phải dựng lại bảng,
     * dữ liệu giỏ hàng cũ được chép sang với variant_label = ''.
     */
    private fun migrateCartItemsToV3(db: SQLiteDatabase) {
        db.inTransaction { database ->
            if (!database.hasColumn(CartItemsTable.TABLE, CartItemsTable.COL_VARIANT_LABEL)) {
                val oldTable = "${CartItemsTable.TABLE}_old"

                database.execSQL("ALTER TABLE ${CartItemsTable.TABLE} RENAME TO $oldTable")
                database.execSQL(CartItemsTable.CREATE_SQL)
                database.execSQL(
                    """
                    INSERT INTO ${CartItemsTable.TABLE} (
                        ${CartItemsTable.COL_ID},
                        ${CartItemsTable.COL_ACCOUNT_ID},
                        ${CartItemsTable.COL_PRODUCT_ID},
                        ${CartItemsTable.COL_QUANTITY},
                        ${CartItemsTable.COL_IS_SELECTED},
                        ${CartItemsTable.COL_UPDATED_AT},
                        ${CartItemsTable.COL_VARIANT_LABEL}
                    )
                    SELECT
                        ${CartItemsTable.COL_ID},
                        ${CartItemsTable.COL_ACCOUNT_ID},
                        ${CartItemsTable.COL_PRODUCT_ID},
                        ${CartItemsTable.COL_QUANTITY},
                        ${CartItemsTable.COL_IS_SELECTED},
                        ${CartItemsTable.COL_UPDATED_AT},
                        ''
                    FROM $oldTable
                    """.trimIndent()
                )
                database.execSQL("DROP TABLE $oldTable")
            }

            // Bảng cũ bị xóa kéo theo index cũ, tạo lại (IF NOT EXISTS nên an toàn).
            DbContract.INDEX_STATEMENTS.forEach { sql ->
                database.execSQL(sql)
            }
        }
    }

    /**
     * v4: OrderItems có thêm cột variant_label (TEXT NOT NULL DEFAULT '').
     * Không có ràng buộc UNIQUE nào thay đổi nên chỉ cần ALTER TABLE ADD COLUMN,
     * các đơn hàng cũ giữ nguyên với variant_label = ''.
     */
    private fun migrateOrderItemsToV4(db: SQLiteDatabase) {
        db.inTransaction { database ->
            // Phòng trường hợp bảng chưa tồn tại trên DB rất cũ
            database.execSQL(OrdersTable.CREATE_SQL)
            database.execSQL(OrderItemsTable.CREATE_SQL)

            ensureColumnExists(
                database,
                OrderItemsTable.TABLE,
                OrderItemsTable.COL_VARIANT_LABEL,
                "TEXT NOT NULL DEFAULT ''"
            )

            DbContract.INDEX_STATEMENTS.forEach { sql ->
                database.execSQL(sql)
            }
        }
    }

    private fun createAllTables(database: SQLiteDatabase) {
        database.execSQL(AccountsTable.CREATE_SQL)
        database.execSQL(VendorProfilesTable.CREATE_SQL)
        database.execSQL(CategoriesTable.CREATE_SQL)
        database.execSQL(CollectionsTable.CREATE_SQL)
        database.execSQL(ProductsTable.CREATE_SQL)
        database.execSQL(ProductCollectionsTable.CREATE_SQL)
        database.execSQL(CartItemsTable.CREATE_SQL)
        database.execSQL(WishlistItemsTable.CREATE_SQL)
        database.execSQL(OrdersTable.CREATE_SQL)
        database.execSQL(OrderItemsTable.CREATE_SQL)
        database.execSQL(VouchersTable.CREATE_SQL)
        database.execSQL(WithdrawalsTable.CREATE_SQL)
        database.execSQL(DisputesTable.CREATE_SQL)
        database.execSQL(SupportMessagesTable.CREATE_SQL)
        database.execSQL(PlatformSettingsTable.CREATE_SQL)
        database.execSQL(ChatboxMessagesTable.CREATE_SQL)
        database.execSQL(RagEmbeddingCacheTable.CREATE_SQL)
    }

    /**
     * Safely adds a column to an existing table only if it does not already exist,
     * keeping repeated or partial migrations idempotent.
     */
    private fun ensureColumnExists(
        db: SQLiteDatabase,
        tableName: String,
        columnName: String,
        columnDefinition: String
    ) {
        if (!db.hasColumn(tableName, columnName)) {
            db.execSQL("ALTER TABLE $tableName ADD COLUMN $columnName $columnDefinition")
        }
    }

    override fun onDowngrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        db.inTransaction { database ->
            DbContract.DROP_STATEMENTS.forEach { sql ->
                database.execSQL(sql)
            }
            onCreate(database)
        }
    }

    fun <T> runInTransaction(block: (SQLiteDatabase) -> T): T {
        return writableDatabase.inTransaction(block)
    }

    // ==========================================
    // BACKWARD-COMPATIBLE FACADE DELEGATES
    // ==========================================

    fun registerAccount(
        username: String,
        email: String,
        password: String,
        fullName: String
    ): Long = accountDao.registerAccount(username, email, password, fullName)

    fun loginAccount(
        usernameOrEmail: String,
        password: String
    ): Account? = accountDao.loginAccount(usernameOrEmail, password)

    fun getAccountById(id: Int): Account? = accountDao.getAccountById(id)

    fun getAllAccounts(): List<Account> = accountDao.getAllAccounts()

    fun updateAccount(account: Account): Int = accountDao.updateAccount(account)

    fun changePassword(
        accountId: Int,
        oldPassword: String,
        newPassword: String
    ): Boolean = accountDao.changePassword(accountId, oldPassword, newPassword)

    fun deleteAccount(id: Int): Int = accountDao.deleteAccount(id)

    fun createFirstAdmin(
        username: String,
        email: String,
        password: String,
        fullName: String
    ): Long = accountDao.createFirstAdmin(username, email, password, fullName)

    fun createAccountByAdmin(
        adminId: Int,
        username: String,
        email: String,
        password: String,
        fullName: String
    ): Long = accountDao.createAccountByAdmin(adminId, username, email, password, fullName)

    fun insertProduct(product: Products): Long = productDao.insertProduct(product)

    fun getAllProducts(): List<Products> = productDao.getAllProducts()

    fun updateProduct(product: Products): Int = productDao.updateProduct(product)

    fun deleteProduct(id: Int): Int = productDao.deleteProduct(id)
}
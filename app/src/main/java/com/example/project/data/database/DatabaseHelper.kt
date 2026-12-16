package com.example.project.data.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.project.data.database.DbContract.AccountsTable
import com.example.project.data.database.DbContract.CartItemsTable
import com.example.project.data.database.DbContract.CategoriesTable
import com.example.project.data.database.DbContract.CollectionsTable
import com.example.project.data.database.DbContract.OrderItemsTable
import com.example.project.data.database.DbContract.OrdersTable
import com.example.project.data.database.DbContract.ProductCollectionsTable
import com.example.project.data.database.DbContract.ProductsTable
import com.example.project.data.database.DbContract.WishlistItemsTable
import com.example.project.data.database.dao.AccountDao
import com.example.project.data.database.dao.CartDao
import com.example.project.data.database.dao.CategoryDao
import com.example.project.data.database.dao.CollectionDao
import com.example.project.data.database.dao.OrderDao
import com.example.project.data.database.dao.ProductDao
import com.example.project.data.database.dao.WishlistDao
import com.example.project.model.Account
import com.example.project.model.Products

class DatabaseHelper(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DbContract.DATABASE_NAME,
    null,
    DbContract.DATABASE_VERSION
) {

    private val appContext: Context = context.applicationContext

    val accountDao: AccountDao by lazy { AccountDao(this) }
    val categoryDao: CategoryDao by lazy { CategoryDao(this) }
    val collectionDao: CollectionDao by lazy { CollectionDao(this) }
    val productDao: ProductDao by lazy { ProductDao(appContext, this) }
    val cartDao: CartDao by lazy { CartDao(appContext, this) }
    val wishlistDao: WishlistDao by lazy { WishlistDao(appContext, this) }
    val orderDao: OrderDao by lazy { OrderDao(this) }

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
        db.setForeignKeyConstraintsEnabled(true)
        db.enableWriteAheadLogging()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.inTransaction { database ->
            database.execSQL(AccountsTable.CREATE_SQL)
            database.execSQL(CategoriesTable.CREATE_SQL)
            database.execSQL(CollectionsTable.CREATE_SQL)
            database.execSQL(ProductsTable.CREATE_SQL)
            database.execSQL(ProductCollectionsTable.CREATE_SQL)
            database.execSQL(CartItemsTable.CREATE_SQL)
            database.execSQL(WishlistItemsTable.CREATE_SQL)
            database.execSQL(OrdersTable.CREATE_SQL)
            database.execSQL(OrderItemsTable.CREATE_SQL)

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
        if (oldVersion < 2) {
            db.inTransaction { database ->
                // Create any tables missing from earlier v1 local databases
                database.execSQL(AccountsTable.CREATE_SQL)
                database.execSQL(CategoriesTable.CREATE_SQL)
                database.execSQL(CollectionsTable.CREATE_SQL)
                database.execSQL(ProductsTable.CREATE_SQL)
                database.execSQL(ProductCollectionsTable.CREATE_SQL)
                database.execSQL(CartItemsTable.CREATE_SQL)
                database.execSQL(WishlistItemsTable.CREATE_SQL)
                database.execSQL(OrdersTable.CREATE_SQL)
                database.execSQL(OrderItemsTable.CREATE_SQL)

                // Ensure newer columns exist on pre-existing v1 tables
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

                DbContract.INDEX_STATEMENTS.forEach { sql ->
                    database.execSQL(sql)
                }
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
        // Dev convenience: cleanly reset if an older local build had a higher DB version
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
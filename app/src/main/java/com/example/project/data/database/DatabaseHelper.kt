package com.example.project.data.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Patterns
import com.example.project.data.account.PasswordHasher
import com.example.project.model.Products
import com.example.project.model.Account

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "EcommerceDB.db", null, 2) {

    companion object {
        private const val DATABASE_VERSION = 2
    }

    // ==========================================
    // CREATE TABLE
    // ==========================================

    override fun onCreate(db: SQLiteDatabase) {

        // PRODUCTS TABLE
        val productsSQL = """
            CREATE TABLE Products (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nameResource INTEGER NOT NULL,
                imageResource INTEGER NOT NULL,
                price INTEGER NOT NULL,
                stockQuantity INTEGER NOT NULL DEFAULT 0,
                description TEXT
            )
        """

        db.execSQL(productsSQL)

        // ACCOUNTS TABLE
        createAccountsTable(db)
    }

    private fun createAccountsTable(db: SQLiteDatabase) {

        val sql = """
            CREATE TABLE IF NOT EXISTS Accounts (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT NOT NULL COLLATE NOCASE UNIQUE,
                email TEXT NOT NULL COLLATE NOCASE UNIQUE,
                passwordHash TEXT NOT NULL,
                passwordSalt TEXT NOT NULL,
                fullName TEXT NOT NULL,
                role TEXT NOT NULL DEFAULT 'USER'
            )
        """

        db.execSQL(sql)
    }

    // ==========================================
    // DATABASE UPGRADE
    // ==========================================

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {

        if (oldVersion < 2) {
            createAccountsTable(db)
        }
    }

    // ==========================================
    // ACCOUNT - REGISTER
    // ==========================================

    fun registerAccount(
        username: String,
        email: String,
        password: String,
        fullName: String
    ): Long {

        if (
            username.isBlank() ||
            email.isBlank() ||
            password.isBlank() ||
            fullName.isBlank()
        ) {
            return -1
        }

        if (!Patterns.EMAIL_ADDRESS
                .matcher(email.trim()).matches()
        ) {
            return -1
        }

        if (password.length < 8) {
            return -1
        }

        val db = writableDatabase

        val salt = PasswordHasher.generateSalt()

        val hashedPassword = PasswordHasher.hashPassword(
            password,
            salt
        )

        val values = ContentValues().apply {
            put("username", username.trim())
            put("email", email.trim())
            put("passwordHash", hashedPassword)
            put("passwordSalt", salt)
            put("fullName", fullName.trim())
            put("role", "USER")
        }

        return try {
            db.insert("Accounts", null, values)
        } catch (e: SQLiteConstraintException) {
            -1
        }
    }

    // ==========================================
    // ACCOUNT - LOGIN
    // ==========================================

    fun loginAccount(
        usernameOrEmail: String,
        password: String
    ): Account? {

        if (usernameOrEmail.isBlank() || password.isEmpty()) {
            return null
        }

        val db = readableDatabase

        val cursor = db.rawQuery(
            """
            SELECT *
            FROM Accounts
            WHERE username = ? COLLATE NOCASE
               OR email = ? COLLATE NOCASE
            """,
            arrayOf(
                usernameOrEmail.trim(),
                usernameOrEmail.trim()
            )
        )

        cursor.use {

            if (!it.moveToFirst()) {
                return null
            }

            val id = it.getInt(
                it.getColumnIndexOrThrow("id")
            )

            val username = it.getString(
                it.getColumnIndexOrThrow("username")
            )

            val email = it.getString(
                it.getColumnIndexOrThrow("email")
            )

            val fullName = it.getString(
                it.getColumnIndexOrThrow("fullName")
            )

            val role = it.getString(
                it.getColumnIndexOrThrow("role")
            )

            val passwordHash = it.getString(
                it.getColumnIndexOrThrow("passwordHash")
            )

            val passwordSalt = it.getString(
                it.getColumnIndexOrThrow("passwordSalt")
            )

            val isValid = PasswordHasher.verifyPassword(
                password,
                passwordSalt,
                passwordHash
            )

            if (!isValid) {
                return null
            }

            return Account(
                id = id,
                username = username,
                email = email,
                fullName = fullName,
                role = role
            )
        }
    }

    // ==========================================
    // ACCOUNT - GET BY ID
    // ==========================================

    fun getAccountById(id: Int): Account? {

        val db = readableDatabase

        val cursor = db.rawQuery(
            "SELECT id, username, email, fullName, role FROM Accounts WHERE id = ?",
            arrayOf(id.toString())
        )

        cursor.use {

            if (!it.moveToFirst()) {
                return null
            }

            return Account(
                id = it.getInt(
                    it.getColumnIndexOrThrow("id")
                ),
                username = it.getString(
                    it.getColumnIndexOrThrow("username")
                ),
                email = it.getString(
                    it.getColumnIndexOrThrow("email")
                ),
                fullName = it.getString(
                    it.getColumnIndexOrThrow("fullName")
                ),
                role = it.getString(
                    it.getColumnIndexOrThrow("role")
                )
            )
        }
    }

    // ==========================================
    // ACCOUNT - GET ALL
    // ==========================================

    fun getAllAccounts(): List<Account> {

        val accountList = mutableListOf<Account>()

        val db = readableDatabase

        val cursor = db.rawQuery(
            """
            SELECT id, username, email, fullName, role
            FROM Accounts
            ORDER BY id DESC
            """,
            null
        )

        cursor.use {

            while (it.moveToNext()) {

                accountList.add(
                    Account(
                        id = it.getInt(
                            it.getColumnIndexOrThrow("id")
                        ),
                        username = it.getString(
                            it.getColumnIndexOrThrow("username")
                        ),
                        email = it.getString(
                            it.getColumnIndexOrThrow("email")
                        ),
                        fullName = it.getString(
                            it.getColumnIndexOrThrow("fullName")
                        ),
                        role = it.getString(
                            it.getColumnIndexOrThrow("role")
                        )
                    )
                )
            }
        }

        return accountList
    }

    // ==========================================
    // ACCOUNT - UPDATE PROFILE
    // ==========================================

    fun updateAccount(account: Account): Int {

        val db = writableDatabase

        val values = ContentValues().apply {
            put("username", account.username.trim())
            put("email", account.email.trim())
            put("fullName", account.fullName.trim())
        }

        return try {

            db.update(
                "Accounts",
                values,
                "id = ?",
                arrayOf(account.id.toString())
            )

        } catch (e: SQLiteConstraintException) {
            -1
        }
    }

    // ==========================================
    // ACCOUNT - CHANGE PASSWORD
    // ==========================================

    fun changePassword(
        accountId: Int,
        oldPassword: String,
        newPassword: String
    ): Boolean {

        if (newPassword.length < 8) {
            return false
        }

        val db = writableDatabase

        val cursor = db.rawQuery(
            """
            SELECT passwordHash, passwordSalt
            FROM Accounts
            WHERE id = ?
            """,
            arrayOf(accountId.toString())
        )

        val valid = cursor.use {

            if (!it.moveToFirst()) {
                return false
            }

            PasswordHasher.verifyPassword(
                oldPassword,
                it.getString(1),
                it.getString(0)
            )
        }

        if (!valid) {
            return false
        }

        val newSalt = PasswordHasher.generateSalt()

        val newHash = PasswordHasher.hashPassword(
            newPassword,
            newSalt
        )

        val values = ContentValues().apply {
            put("passwordHash", newHash)
            put("passwordSalt", newSalt)
        }

        return db.update(
            "Accounts",
            values,
            "id = ?",
            arrayOf(accountId.toString())
        ) > 0
    }

    // ==========================================
    // ACCOUNT - DELETE
    // ==========================================

    fun deleteAccount(id: Int): Int {

        val db = writableDatabase

        return db.delete(
            "Accounts",
            "id = ?",
            arrayOf(id.toString())
        )
    }

    // ==========================================
    // ACCOUNT - CREATE FIRST ADMIN
    // ==========================================

    fun createFirstAdmin(
        username: String,
        email: String,
        password: String,
        fullName: String
    ): Long {

        val db = writableDatabase

        val adminCount = db.rawQuery(
            "SELECT COUNT(*) FROM Accounts WHERE role = 'ADMIN'",
            null
        ).use {
            it.moveToFirst()
            it.getInt(0)
        }

        if (adminCount > 0) {
            return -1
        }

        if (
            username.isBlank() ||
            email.isBlank() ||
            password.length < 8 ||
            fullName.isBlank()
        ) {
            return -1
        }

        if (!Patterns.EMAIL_ADDRESS
                .matcher(email.trim()).matches()
        ) {
            return -1
        }

        val salt = PasswordHasher.generateSalt()

        val values = ContentValues().apply {
            put("username", username.trim())
            put("email", email.trim())
            put(
                "passwordHash",
                PasswordHasher.hashPassword(password, salt)
            )
            put("passwordSalt", salt)
            put("fullName", fullName.trim())
            put("role", "ADMIN")
        }

        return try {
            db.insert("Accounts", null, values)
        } catch (e: SQLiteConstraintException) {
            -1
        }
    }

    // ==========================================
    // ACCOUNT - ADMIN CREATES USER
    // ==========================================

    fun createAccountByAdmin(
        adminId: Int,
        username: String,
        email: String,
        password: String,
        fullName: String
    ): Long {

        val admin = getAccountById(adminId)

        if (admin?.role != "ADMIN") {
            return -1
        }

        return registerAccount(
            username,
            email,
            password,
            fullName
        )
    }

    // ==========================================
    // PRODUCTS - INSERT
    // ==========================================

    fun insertProduct(product: Products): Long {

        val db = writableDatabase

        val values = ContentValues().apply {
            put("nameResource", product.nameResource)
            put("imageResource", product.imageResource)
            put("price", product.Price)
            put("stockQuantity", product.stockQuantity)
            put("description", product.description)
        }

        return db.insert("Products", null, values)
    }

    // ==========================================
    // PRODUCTS - SELECT
    // ==========================================

    fun getAllProducts(): List<Products> {

        val productList = mutableListOf<Products>()

        val db = readableDatabase

        val cursor = db.rawQuery(
            "SELECT * FROM Products",
            null
        )

        cursor.use {

            while (it.moveToNext()) {

                productList.add(
                    Products(
                        id = it.getInt(
                            it.getColumnIndexOrThrow("id")
                        ),
                        nameResource = it.getInt(
                            it.getColumnIndexOrThrow("nameResource")
                        ),
                        imageResource = it.getInt(
                            it.getColumnIndexOrThrow("imageResource")
                        ),
                        Price = it.getInt(
                            it.getColumnIndexOrThrow("price")
                        ),
                        stockQuantity = it.getInt(
                            it.getColumnIndexOrThrow("stockQuantity")
                        ),
                        description = it.getString(
                            it.getColumnIndexOrThrow("description")
                        ) ?: ""
                    )
                )
            }
        }

        return productList
    }

    // ==========================================
    // PRODUCTS - UPDATE
    // ==========================================

    fun updateProduct(product: Products): Int {

        val db = writableDatabase

        val values = ContentValues().apply {
            put("nameResource", product.nameResource)
            put("imageResource", product.imageResource)
            put("price", product.Price)
            put("stockQuantity", product.stockQuantity)
            put("description", product.description)
        }

        return db.update(
            "Products",
            values,
            "id = ?",
            arrayOf(product.id.toString())
        )
    }

    // ==========================================
    // PRODUCTS - DELETE
    // ==========================================

    fun deleteProduct(id: Int): Int {

        val db = writableDatabase

        return db.delete(
            "Products",
            "id = ?",
            arrayOf(id.toString())
        )
    }
}

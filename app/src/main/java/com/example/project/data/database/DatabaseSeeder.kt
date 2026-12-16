//DatabaseSeeder
package com.example.project.data.database

import android.content.Context
import com.example.project.R
import com.example.project.model.AccountRole
import com.example.project.model.Category
import com.example.project.model.CollectionCode
import com.example.project.model.DiscountType
import com.example.project.model.Order
import com.example.project.model.OrderItem
import com.example.project.model.OrderStatus
import com.example.project.model.PaymentMethod
import com.example.project.model.ProductCollection
import com.example.project.model.ProductModerationStatus
import com.example.project.model.Products
import com.example.project.model.SettlementStatus
import com.example.project.model.VendorApprovalStatus
import com.example.project.model.Voucher
import com.example.project.model.VoucherScope

/**
 * Idempotent database seeder invoked at app startup to populate demo accounts
 * (admin, buyer, approved vendors, pending vendor), categories, collections, catalog items,
 * platform/shop vouchers, sample orders, and an initial support chat thread.
 */
object DatabaseSeeder {

    @Volatile
    private var isSeeded: Boolean = false

    /** Runs seeding once per process lifetime in a thread-safe block. */
    fun seedIfNeeded(context: Context) {
        if (isSeeded) return
        synchronized(this) {
            if (isSeeded) return
            val appContext = context.applicationContext
            val dbHelper = DatabaseHelper.getInstance(appContext)

            val seededAccounts = seedAccountsAndVendors(dbHelper)
            val categoryIdsByKey = seedCategories(dbHelper)
            seedCollections(dbHelper)
            seedProductsAndCollections(
                context = appContext,
                dbHelper = dbHelper,
                categoryIdsByKey = categoryIdsByKey,
                primaryVendorId = seededAccounts.primaryVendorId,
                secondaryVendorId = seededAccounts.secondaryVendorId
            )
            seedVouchers(dbHelper, seededAccounts.primaryVendorId, seededAccounts.secondaryVendorId)
            seedSampleOrdersAndSupport(
                dbHelper = dbHelper,
                buyerId = seededAccounts.buyerId,
                primaryVendorId = seededAccounts.primaryVendorId
            )

            isSeeded = true
        }
    }

    private data class SeededAccounts(
        val buyerId: Int?,
        val primaryVendorId: Int?,
        val secondaryVendorId: Int?
    )

    /** Creates default Admin, Buyer, two approved Vendors, and one pending Vendor if missing. */
    private fun seedAccountsAndVendors(dbHelper: DatabaseHelper): SeededAccounts {
        val accountDao = dbHelper.accountDao
        val vendorDao = dbHelper.vendorDao

        if (accountDao.getAccountByUsername("admin") == null) {
            accountDao.createFirstAdmin(
                username = "admin",
                email = "admin@example.com",
                password = "admin123",
                fullName = "Platform Administrator"
            )
        }

        if (accountDao.getAccountByUsername("user") == null) {
            accountDao.registerAccount(
                username = "user",
                email = "user@example.com",
                password = "user1234",
                fullName = "Nguyen Van Khach",
                phone = "0901234567",
                defaultAddress = "123 Le Loi, District 1, Ho Chi Minh City"
            )
        }

        if (accountDao.getAccountByUsername("vendor") == null) {
            vendorDao.registerVendorAccount(
                username = "vendor",
                email = "vendor@example.com",
                password = "vendor123",
                fullName = "Tran Minh Tech",
                shopName = "Lazada Tech & Home Official",
                phone = "0908881122",
                address = "45 Nguyen Hue, District 1, Ho Chi Minh City",
                description = "Authorized electronics, appliances, and daily essentials retailer.",
                bankAccountInfo = "Vietcombank - 0071001234567 - TRAN MINH TECH",
                initialApprovalStatus = VendorApprovalStatus.APPROVED
            )
        }

        if (accountDao.getAccountByUsername("vendor2") == null) {
            vendorDao.registerVendorAccount(
                username = "vendor2",
                email = "vendor2@example.com",
                password = "vendor123",
                fullName = "Le Thu Style",
                shopName = "Beauty & Fashion Hub",
                phone = "0909993344",
                address = "88 Hai Ba Trung, District 3, Ho Chi Minh City",
                description = "Authentic skincare, fashion, and lifestyle accessories.",
                bankAccountInfo = "Techcombank - 1903456789012 - LE THU STYLE",
                initialApprovalStatus = VendorApprovalStatus.APPROVED
            )
        }

        if (accountDao.getAccountByUsername("vendor_pending") == null) {
            vendorDao.registerVendorAccount(
                username = "vendor_pending",
                email = "pending.vendor@example.com",
                password = "vendor123",
                fullName = "Pham Gia Huy",
                shopName = "New Horizon Gadgets",
                phone = "0912345678",
                address = "210 Cach Mang Thang 8, District 10, Ho Chi Minh City",
                description = "Smart home accessories and mobile peripherals awaiting store verification.",
                bankAccountInfo = "ACB - 987654321 - PHAM GIA HUY",
                initialApprovalStatus = VendorApprovalStatus.PENDING
            )
        }

        return SeededAccounts(
            buyerId = accountDao.getAccountByUsername("user")?.id,
            primaryVendorId = accountDao.getAccountByUsername("vendor")?.id,
            secondaryVendorId = accountDao.getAccountByUsername("vendor2")?.id
        )
    }

    private fun seedCategories(dbHelper: DatabaseHelper): Map<String, Int> {
        val categoryDao = dbHelper.categoryDao
        if (categoryDao.getAllCategories(activeOnly = false).isEmpty()) {
            categoryDao.insertCategories(
                listOf(
                    Category(
                        name = "Electronics",
                        nameResKey = "cat_electronics",
                        iconKey = "electronics",
                        sortOrder = 1
                    ),
                    Category(
                        name = "Home Appliances",
                        nameResKey = "cat_home_appliances",
                        iconKey = "home_appliances",
                        sortOrder = 2
                    ),
                    Category(
                        name = "Beauty",
                        nameResKey = "cat_beauty",
                        iconKey = "beauty",
                        sortOrder = 3
                    ),
                    Category(
                        name = "Fashion & Accessories",
                        nameResKey = "cat_fashion",
                        iconKey = "fashion",
                        sortOrder = 4
                    ),
                    Category(
                        name = "Grocery",
                        nameResKey = "cat_grocery",
                        iconKey = "grocery",
                        sortOrder = 5
                    )
                )
            )
        }

        return categoryDao.getAllCategories(activeOnly = false)
            .associate { it.nameResKey to it.id }
    }

    private fun seedCollections(dbHelper: DatabaseHelper) {
        dbHelper.collectionDao.insertCollections(
            listOf(
                ProductCollection(
                    code = CollectionCode.LAZMALL,
                    title = "LazMall",
                    titleResKey = "category_lazmall",
                    iconKey = "storefront",
                    sortOrder = 1
                ),
                ProductCollection(
                    code = CollectionCode.EVERYDAY,
                    title = "Everyday",
                    titleResKey = "category_everyday",
                    iconKey = "local_offer",
                    sortOrder = 2
                ),
                ProductCollection(
                    code = CollectionCode.GROCERY,
                    title = "Grocery",
                    titleResKey = "category_grocery",
                    iconKey = "shopping_cart",
                    sortOrder = 3
                ),
                ProductCollection(
                    code = CollectionCode.FREE_SHIPPING,
                    title = "Free Shipping",
                    titleResKey = "category_free_shipping",
                    iconKey = "local_shipping",
                    sortOrder = 4
                ),
                ProductCollection(
                    code = CollectionCode.DAILY,
                    title = "Daily",
                    titleResKey = "category_daily",
                    iconKey = "calendar_today",
                    sortOrder = 5
                ),
                ProductCollection(
                    code = CollectionCode.TAOBAO,
                    title = "Taobao",
                    titleResKey = "category_taobao",
                    iconKey = "store",
                    sortOrder = 6
                )
            )
        )
    }

    private fun seedProductsAndCollections(
        context: Context,
        dbHelper: DatabaseHelper,
        categoryIdsByKey: Map<String, Int>,
        primaryVendorId: Int?,
        secondaryVendorId: Int?
    ) {
        val productDao = dbHelper.productDao
        val collectionDao = dbHelper.collectionDao

        val electronicsId = categoryIdsByKey["cat_electronics"]
        val appliancesId = categoryIdsByKey["cat_home_appliances"]
        val beautyId = categoryIdsByKey["cat_beauty"]
        val fashionId = categoryIdsByKey["cat_fashion"]
        val groceryId = categoryIdsByKey["cat_grocery"]

        val beautyFashionVendor = secondaryVendorId ?: primaryVendorId

        if (productDao.getProductCount(activeOnly = false) == 0) {
            val initialProducts = listOf(
                Products(
                    nameResource = R.string.product_samsung_galaxy_a56,
                    imageResource = R.drawable.dien_thoai,
                    Price = 9490000,
                    stockQuantity = 20,
                    description = "Samsung Galaxy A56 smartphone",
                    categoryId = electronicsId,
                    name = context.getString(R.string.product_samsung_galaxy_a56),
                    isLazMall = true,
                    vendorId = primaryVendorId,
                    moderationStatus = ProductModerationStatus.APPROVED
                ),
                Products(
                    nameResource = R.string.product_sony_wh_ch520,
                    imageResource = R.drawable.tai_nghe,
                    Price = 1190000,
                    stockQuantity = 35,
                    description = "Sony WH-CH520 wireless headphones",
                    categoryId = electronicsId,
                    name = context.getString(R.string.product_sony_wh_ch520),
                    isLazMall = true,
                    vendorId = primaryVendorId,
                    moderationStatus = ProductModerationStatus.APPROVED
                ),
                Products(
                    nameResource = R.string.product_xiaomi_robot_vacuum,
                    imageResource = R.drawable.may_hut_bui,
                    Price = 4290000,
                    stockQuantity = 12,
                    description = "Xiaomi robot vacuum cleaner",
                    categoryId = appliancesId,
                    name = context.getString(R.string.product_xiaomi_robot_vacuum),
                    isLazMall = true,
                    vendorId = primaryVendorId,
                    moderationStatus = ProductModerationStatus.APPROVED
                ),
                Products(
                    nameResource = R.string.product_anessa_sunscreen,
                    imageResource = R.drawable.kem_chong_nang,
                    Price = 389000,
                    stockQuantity = 50,
                    description = "Anessa sunscreen protection",
                    categoryId = beautyId,
                    name = context.getString(R.string.product_anessa_sunscreen),
                    isLazMall = true,
                    vendorId = beautyFashionVendor,
                    moderationStatus = ProductModerationStatus.APPROVED
                ),
                Products(
                    nameResource = R.string.product_bioderma_micellar,
                    imageResource = R.drawable.nuoc_tay_trang,
                    Price = 489000,
                    stockQuantity = 40,
                    description = "Bioderma micellar cleansing water",
                    categoryId = beautyId,
                    name = context.getString(R.string.product_bioderma_micellar),
                    isLazMall = true,
                    vendorId = beautyFashionVendor,
                    moderationStatus = ProductModerationStatus.APPROVED
                ),
                Products(
                    nameResource = R.string.product_adidas_basic_tshirt,
                    imageResource = R.drawable.ao_thun,
                    Price = 599000,
                    stockQuantity = 25,
                    description = "Adidas basic T-shirt",
                    categoryId = fashionId,
                    name = context.getString(R.string.product_adidas_basic_tshirt),
                    isLazMall = true,
                    vendorId = beautyFashionVendor,
                    moderationStatus = ProductModerationStatus.APPROVED
                ),
                Products(
                    nameResource = R.string.product_xiaomi_backpack,
                    imageResource = R.drawable.ba_lo,
                    Price = 549000,
                    stockQuantity = 18,
                    description = "Xiaomi everyday backpack",
                    categoryId = fashionId,
                    name = context.getString(R.string.product_xiaomi_backpack),
                    isLazMall = true,
                    vendorId = beautyFashionVendor,
                    moderationStatus = ProductModerationStatus.APPROVED
                ),
                Products(
                    nameResource = R.string.product_huawei_watch_fit,
                    imageResource = R.drawable.dong_ho,
                    Price = 1890000,
                    stockQuantity = 15,
                    description = "Huawei Watch Fit smartwatch",
                    categoryId = electronicsId,
                    name = context.getString(R.string.product_huawei_watch_fit),
                    isLazMall = true,
                    vendorId = primaryVendorId,
                    moderationStatus = ProductModerationStatus.APPROVED
                ),
                Products(
                    nameResource = R.string.product_bluestone_blender,
                    imageResource = R.drawable.may_xay,
                    Price = 799000,
                    stockQuantity = 22,
                    description = "Bluestone electric blender",
                    categoryId = appliancesId,
                    name = context.getString(R.string.product_bluestone_blender),
                    isLazMall = true,
                    vendorId = primaryVendorId,
                    moderationStatus = ProductModerationStatus.APPROVED
                ),
                Products(
                    nameResource = R.string.product_trung_nguyen_coffee,
                    imageResource = R.drawable.ca_phe,
                    Price = 159000,
                    stockQuantity = 60,
                    description = "Trung Nguyen coffee",
                    categoryId = groceryId,
                    name = context.getString(R.string.product_trung_nguyen_coffee),
                    isLazMall = true,
                    vendorId = primaryVendorId,
                    moderationStatus = ProductModerationStatus.APPROVED
                ),
                Products(
                    nameResource = R.string.product_vinamilk_milk,
                    imageResource = R.drawable.sua_tiet_trung,
                    Price = 39000,
                    stockQuantity = 100,
                    description = "Vinamilk fresh milk",
                    categoryId = groceryId,
                    name = context.getString(R.string.product_vinamilk_milk),
                    isLazMall = true,
                    vendorId = primaryVendorId,
                    moderationStatus = ProductModerationStatus.APPROVED
                ),
                Products(
                    nameResource = R.string.product_panasonic_hair_dryer,
                    imageResource = R.drawable.may_say_toc,
                    Price = 699000,
                    stockQuantity = 16,
                    description = "Panasonic hair dryer",
                    categoryId = appliancesId,
                    name = context.getString(R.string.product_panasonic_hair_dryer),
                    isLazMall = true,
                    vendorId = primaryVendorId,
                    moderationStatus = ProductModerationStatus.APPROVED
                )
            )
            productDao.insertProducts(initialProducts)
        }

        // Backfill vendorId on any pre-existing v2 or unowned products
        if (primaryVendorId != null) {
            productDao.assignUnownedProductsToVendor(primaryVendorId)
        }

        val hasLazMallLinks = productDao.getAllProducts(
            collectionCode = CollectionCode.LAZMALL,
            activeOnly = false,
            moderationStatus = null,
            approvedVendorsOnly = false,
            limit = 1
        ).isNotEmpty()

        if (!hasLazMallLinks) {
            val allProducts = productDao.getAllProducts(
                activeOnly = false,
                moderationStatus = null,
                approvedVendorsOnly = false,
                limit = 200
            )
            allProducts.forEachIndexed { index, product ->
                collectionDao.addProductToCollectionByCode(
                    productId = product.id,
                    collectionCode = CollectionCode.LAZMALL,
                    sortOrder = index
                )

                val key = product.nameResKey.ifBlank { product.description.lowercase() }
                if (product.Price <= 700_000) {
                    collectionDao.addProductToCollectionByCode(product.id, CollectionCode.EVERYDAY, index)
                }
                if (product.categoryId == groceryId || key.contains("coffee") || key.contains("milk")) {
                    collectionDao.addProductToCollectionByCode(product.id, CollectionCode.GROCERY, index)
                }
                if (product.Price >= 300_000) {
                    collectionDao.addProductToCollectionByCode(product.id, CollectionCode.FREE_SHIPPING, index)
                }
                if (index % 2 == 0) {
                    collectionDao.addProductToCollectionByCode(product.id, CollectionCode.DAILY, index)
                }
                if (product.categoryId == fashionId || product.categoryId == beautyId || key.contains("xiaomi") || key.contains("adidas")) {
                    collectionDao.addProductToCollectionByCode(product.id, CollectionCode.TAOBAO, index)
                }
            }
        }
    }

    /** Inserts sample platform-wide (Admin) and shop-specific (Vendor) vouchers for checkout testing. */
    private fun seedVouchers(
        dbHelper: DatabaseHelper,
        primaryVendorId: Int?,
        secondaryVendorId: Int?
    ) {
        val voucherDao = dbHelper.voucherDao
        if (voucherDao.getVoucherByCode("LAZADA10") == null) {
            voucherDao.createVoucher(
                Voucher(
                    code = "LAZADA10",
                    title = "Platform 10% Off (up to 200k)",
                    scope = VoucherScope.PLATFORM,
                    vendorId = null,
                    discountType = DiscountType.PERCENT,
                    discountValue = 10,
                    minOrderAmount = 200_000,
                    maxDiscountAmount = 200_000,
                    usageLimit = 500
                )
            )
        }
        if (voucherDao.getVoucherByCode("FREESHIP50K") == null) {
            voucherDao.createVoucher(
                Voucher(
                    code = "FREESHIP50K",
                    title = "Platform 50,000đ Off Orders >= 300k",
                    scope = VoucherScope.PLATFORM,
                    vendorId = null,
                    discountType = DiscountType.FIXED,
                    discountValue = 50_000,
                    minOrderAmount = 300_000,
                    maxDiscountAmount = 50_000,
                    usageLimit = 300
                )
            )
        }
        if (primaryVendorId != null && voucherDao.getVoucherByCode("TECH50K") == null) {
            voucherDao.createVoucher(
                Voucher(
                    code = "TECH50K",
                    title = "Tech Shop 50,000đ Off",
                    scope = VoucherScope.VENDOR,
                    vendorId = primaryVendorId,
                    discountType = DiscountType.FIXED,
                    discountValue = 50_000,
                    minOrderAmount = 500_000,
                    maxDiscountAmount = 50_000,
                    usageLimit = 100
                )
            )
        }
        if (secondaryVendorId != null && voucherDao.getVoucherByCode("BEAUTY15") == null) {
            voucherDao.createVoucher(
                Voucher(
                    code = "BEAUTY15",
                    title = "Beauty Hub 15% Off (max 100k)",
                    scope = VoucherScope.VENDOR,
                    vendorId = secondaryVendorId,
                    discountType = DiscountType.PERCENT,
                    discountValue = 15,
                    minOrderAmount = 300_000,
                    maxDiscountAmount = 100_000,
                    usageLimit = 100
                )
            )
        }
    }

    /**
     * Seeds two realistic orders (one DELIVERED/RELEASED for payout testing and one SHIPPING/HELD
     * for dispute/support testing) plus an opening buyer–vendor chat message.
     */
    private fun seedSampleOrdersAndSupport(
        dbHelper: DatabaseHelper,
        buyerId: Int?,
        primaryVendorId: Int?
    ) {
        if (buyerId == null || primaryVendorId == null) return
        val orderDao = dbHelper.orderDao
        if (orderDao.getAllOrders(limit = 1).isNotEmpty()) return

        val vendorProducts = dbHelper.productDao.getAllProducts(
            vendorId = primaryVendorId,
            activeOnly = false,
            moderationStatus = null,
            approvedVendorsOnly = false,
            limit = 5
        )
        val firstProduct = vendorProducts.firstOrNull() ?: return
        val secondProduct = vendorProducts.getOrNull(1) ?: firstProduct
        val now = System.currentTimeMillis()

        // Delivered & released order so vendor has initial earnings ready for withdrawal testing
        val deliveredTotal = firstProduct.Price
        val deliveredCommission = (deliveredTotal * 0.10).toInt()
        orderDao.insertSeedOrder(
            order = Order(
                accountId = buyerId,
                vendorId = primaryVendorId,
                orderCode = "ORD-SEED-DELIVERED-01",
                subtotalAmount = deliveredTotal,
                discountAmount = 0,
                totalAmount = deliveredTotal,
                platformCommissionRate = 0.10,
                platformCommissionAmount = deliveredCommission,
                vendorNetAmount = deliveredTotal - deliveredCommission,
                settlementStatus = SettlementStatus.RELEASED,
                shippingAddress = "123 Le Loi, District 1, Ho Chi Minh City",
                receiverName = "Nguyen Van Khach",
                receiverPhone = "0901234567",
                paymentMethod = PaymentMethod.E_WALLET,
                status = OrderStatus.DELIVERED,
                note = "Delivered in good condition",
                createdAt = now - 86_400_000L * 2,
                updatedAt = now - 86_400_000L
            ),
            items = listOf(
                OrderItem(
                    orderId = 0,
                    productId = firstProduct.id,
                    productNameSnapshot = firstProduct.name,
                    imageKeySnapshot = firstProduct.imageKey,
                    unitPriceSnapshot = firstProduct.Price,
                    quantity = 1
                )
            )
        )

        // Shipping & held order for testing tracking, disputes, and support chat
        val shippingTotal = secondProduct.Price
        val shippingCommission = (shippingTotal * 0.10).toInt()
        val shippingOrderId = orderDao.insertSeedOrder(
            order = Order(
                accountId = buyerId,
                vendorId = primaryVendorId,
                orderCode = "ORD-SEED-SHIPPING-02",
                subtotalAmount = shippingTotal,
                discountAmount = 0,
                totalAmount = shippingTotal,
                platformCommissionRate = 0.10,
                platformCommissionAmount = shippingCommission,
                vendorNetAmount = shippingTotal - shippingCommission,
                settlementStatus = SettlementStatus.HELD,
                shippingAddress = "123 Le Loi, District 1, Ho Chi Minh City",
                receiverName = "Nguyen Van Khach",
                receiverPhone = "0901234567",
                paymentMethod = PaymentMethod.BANK_TRANSFER,
                status = OrderStatus.SHIPPING,
                note = "Call before delivery",
                createdAt = now - 3_600_000L * 5,
                updatedAt = now - 3_600_000L * 2
            ),
            items = listOf(
                OrderItem(
                    orderId = 0,
                    productId = secondProduct.id,
                    productNameSnapshot = secondProduct.name,
                    imageKeySnapshot = secondProduct.imageKey,
                    unitPriceSnapshot = secondProduct.Price,
                    quantity = 1
                )
            )
        )

        if (shippingOrderId > 0L) {
            dbHelper.supportMessageDao.sendMessage(
                vendorId = primaryVendorId,
                buyerId = buyerId,
                orderId = shippingOrderId.toInt(),
                senderId = buyerId,
                senderRole = AccountRole.USER,
                content = "Hello shop, when will my order ORD-SEED-SHIPPING-02 arrive?"
            )
        }
    }
}

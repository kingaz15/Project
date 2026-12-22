package com.example.project.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Storefront
import com.example.project.R
import com.example.project.model.BottomNavItem
import com.example.project.model.Categories
import com.example.project.model.Products

/**
 * Chỉ còn dữ liệu cấu hình UI (danh mục trang chủ, thanh điều hướng dưới).
 * Sản phẩm thật nằm trong SQLite (DatabaseSeeder / đồng bộ API), không hardcode ở đây nữa.
 */
object LocalDataAppProvider {

    val defaultCategory = getCategoriesData()[0]

    /**
     * Id được giữ nguyên để NavController ánh xạ đúng collection:
     * 1 LazMall, 2 Everyday, 6 Free Shipping, 7 Daily (hiển thị "Today's Picks"), 8 Taobao.
     * Id 9 (Voucher) được HomeScreen tự xử lý bằng bottom sheet.
     */
    fun getCategoriesData(): List<Categories> {
        return listOf(
            Categories(
                id = 1,
                categoriesNameResource = R.string.category_lazmall,
                icon = Icons.Default.Storefront
            ),
            Categories(
                id = 2,
                categoriesNameResource = R.string.category_everyday,
                icon = Icons.Default.LocalOffer
            ),
            Categories(
                id = 7,
                categoriesNameResource = R.string.category_daily,
                icon = Icons.Default.Star
            ),
            Categories(
                id = 6,
                categoriesNameResource = R.string.category_free_shipping,
                icon = Icons.Default.LocalShipping
            ),
            Categories(
                id = 8,
                categoriesNameResource = R.string.category_taobao,
                icon = Icons.Default.Store
            ),
            Categories(
                id = 9,
                categoriesNameResource = R.string.category_voucher,
                icon = Icons.Default.ConfirmationNumber
            )
        )
    }

    fun getBottomNavData(): List<BottomNavItem> {
        return listOf(
            BottomNavItem(
                title = R.string.nav_home,
                icon = Icons.Default.Home
            ),
            BottomNavItem(
                title = R.string.nav_categories,
                icon = Icons.Default.GridView
            ),
            BottomNavItem(
                title = R.string.nav_cart,
                icon = Icons.Default.ShoppingCart
            ),
            BottomNavItem(
                title = R.string.nav_wishlist,
                icon = Icons.Default.FavoriteBorder
            ),
            BottomNavItem(
                title = R.string.nav_account,
                icon = Icons.Default.Person
            )
        )
    }

    /**
     * Đã gỡ danh sách sản phẩm mẫu. Giữ hàm (trả về rỗng) để code cũ còn gọi
     * (preview, ViewModel...) không bị lỗi unresolved reference.
     */
    fun getProductData(): List<Products> = emptyList()
}
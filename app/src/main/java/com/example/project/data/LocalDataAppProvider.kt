package com.example.project.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Storefront
import com.example.project.R
import com.example.project.model.BottomNavItem
import com.example.project.model.Categories
import com.example.project.model.Products

object LocalDataAppProvider {

    val defaultCategory = getCategoriesData()[0]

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
                id = 3,
                categoriesNameResource = R.string.category_coins,
                icon = Icons.Default.MonetizationOn
            ),
            Categories(
                id = 4,
                categoriesNameResource = R.string.category_grocery,
                icon = Icons.Default.ShoppingCart
            ),
            Categories(
                id = 5,
                categoriesNameResource = R.string.category_topup_bill,
                icon = Icons.Default.AccountBalanceWallet
            ),
            Categories(
                id = 6,
                categoriesNameResource = R.string.category_free_shipping,
                icon = Icons.Default.LocalShipping
            ),
            Categories(
                id = 7,
                categoriesNameResource = R.string.category_daily,
                icon = Icons.Default.CalendarToday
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
            ),
            Categories(
                id = 10,
                categoriesNameResource = R.string.category_durian_hunt,
                Icons.Default.EmojiEvents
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


    fun getProductData(): List<Products> {
        return listOf(
            Products(
                id = 1,
                nameResource = R.string.product_samsung_galaxy_a56,
                imageResource = R.drawable.dien_thoai,
                Price = 9490000,
                stockQuantity = 20,
                description = "Samsung Galaxy A56 smartphone"
            ),
            Products(
                id = 2,
                nameResource = R.string.product_sony_wh_ch520,
                imageResource = R.drawable.tai_nghe,
                Price = 1190000,
                stockQuantity = 35,
                description = "Sony WH-CH520 wireless headphones"
            ),
            Products(
                id = 3,
                nameResource = R.string.product_xiaomi_robot_vacuum,
                imageResource = R.drawable.may_hut_bui,
                Price = 4290000,
                stockQuantity = 12,
                description = "Xiaomi robot vacuum cleaner"
            ),
            Products(
                id = 4,
                nameResource = R.string.product_anessa_sunscreen,
                imageResource = R.drawable.kem_chong_nang,
                Price = 389000,
                stockQuantity = 50,
                description = "Anessa sunscreen protection"
            ),
            Products(
                id = 5,
                nameResource = R.string.product_bioderma_micellar,
                imageResource = R.drawable.nuoc_tay_trang,
                Price = 489000,
                stockQuantity = 40,
                description = "Bioderma micellar cleansing water"
            ),
            Products(
                id = 6,
                nameResource = R.string.product_adidas_basic_tshirt,
                imageResource = R.drawable.ao_thun,
                Price = 599000,
                stockQuantity = 25,
                description = "Adidas basic T-shirt"
            ),
            Products(
                id = 7,
                nameResource = R.string.product_xiaomi_backpack,
                imageResource = R.drawable.ba_lo,
                Price = 549000,
                stockQuantity = 18,
                description = "Xiaomi everyday backpack"
            ),
            Products(
                id = 8,
                nameResource = R.string.product_huawei_watch_fit,
                imageResource = R.drawable.dong_ho,
                Price = 1890000,
                stockQuantity = 15,
                description = "Huawei Watch Fit smartwatch"
            ),
            Products(
                id = 9,
                nameResource = R.string.product_bluestone_blender,
                imageResource = R.drawable.may_xay,
                Price = 799000,
                stockQuantity = 22,
                description = "Bluestone electric blender"
            ),
            Products(
                id = 10,
                nameResource = R.string.product_trung_nguyen_coffee,
                imageResource = R.drawable.ca_phe,
                Price = 159000,
                stockQuantity = 60,
                description = "Trung Nguyen coffee"
            ),
            Products(
                id = 11,
                nameResource = R.string.product_vinamilk_milk,
                imageResource = R.drawable.sua_tiet_trung,
                Price = 39000,
                stockQuantity = 100,
                description = "Vinamilk fresh milk"
            ),
            Products(
                id = 12,
                nameResource = R.string.product_panasonic_hair_dryer,
                imageResource = R.drawable.may_say_toc,
                Price = 699000,
                stockQuantity = 16,
                description = "Panasonic hair dryer"
            )
        )
    }

}


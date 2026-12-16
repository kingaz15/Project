package com.example.project.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.project.data.LocalDataAppProvider
import com.example.project.model.Categories
import com.example.project.model.Products
import com.example.project.ui.components.CategorySection
import com.example.project.ui.components.EcomOrange
import com.example.project.ui.components.EcomOrangeLight
import com.example.project.ui.components.NavigationAppBar
import com.example.project.ui.components.ProjectTopAppBar
import com.example.project.ui.utils.ProductThumbnail
import com.example.project.ui.utils.displayName
import com.example.project.ui.utils.formatVnd
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

private val ScreenBackground = Color(0xFFF5F5F5)
private val StarYellow = Color(0xFFFFC107)

/**
 * Main storefront screen displaying promotional banners, categories, flash sales, and
 * moderated product listings, while forwarding Vendor, Admin, and My Orders actions from the top bar.
 */
@Composable
fun HomeScreen(
    onCategoryClick: (Categories) -> Unit,
    navController: NavController,
    products: List<Products> = emptyList(),
    searchText: String = "",
    onSearchTextChange: (String) -> Unit = {},
    onAddToCart: (Products) -> Unit = {},
    currentUserName: String? = null,
    isAdmin: Boolean = false,
    isVendor: Boolean = false,
    cartCount: Int = 0,
    snackbarMessage: String? = null,
    onSnackbarShown: () -> Unit = {},
    onLoginClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {},
    onAdminClick: () -> Unit = {},
    onVendorClick: () -> Unit = {},
    onOrdersClick: () -> Unit = {},
    onCartClick: () -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(snackbarMessage) {
        if (!snackbarMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackbarMessage)
            onSnackbarShown()
        }
    }

    val flashSaleProducts = remember(products) {
        products
            .filter { it.stockQuantity > 0 }
            .sortedByDescending { it.displayDiscountPercent() }
            .take(10)
    }

    Scaffold(
        containerColor = ScreenBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            ProjectTopAppBar(
                onBackButtonClick = {},
                currentUserName = currentUserName,
                isAdmin = isAdmin,
                isVendor = isVendor,
                searchText = searchText,
                onSearchTextChange = onSearchTextChange,
                onLoginClick = onLoginClick,
                onLogoutClick = onLogoutClick,
                onAdminClick = onAdminClick,
                onVendorClick = onVendorClick,
                onOrdersClick = onOrdersClick,
                cartCount = cartCount,
                onCartClick = onCartClick
            )
        },
        bottomBar = {
            NavigationAppBar(
                navController = navController,
                cartCount = cartCount,
                isLoggedIn = currentUserName != null,
                isAdmin = isAdmin,
                onUnsupportedTabClick = { info ->
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(info)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (searchText.isBlank()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    PromoBannerCarousel()
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(vertical = 8.dp)) {
                            SectionTitle(
                                title = "Categories",
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                            CategorySection(
                                categories = LocalDataAppProvider.getCategoriesData(),
                                onCategoryClick = onCategoryClick
                            )
                        }
                    }
                }

                if (flashSaleProducts.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        FlashSaleSection(
                            products = flashSaleProducts,
                            onAddToCart = onAddToCart
                        )
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(18.dp)
                            .background(EcomOrange, RoundedCornerShape(2.dp))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (searchText.isBlank()) "Recommended For You"
                        else "Search Results (${products.size})",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF222222)
                    )
                }
            }

            if (products.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyProductsState(isSearching = searchText.isNotBlank())
                }
            } else {
                items(products, key = { it.id }) { product ->
                    ProductGridCard(
                        product = product,
                        onAddToCart = onAddToCart
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Banner
// ---------------------------------------------------------------------------

private data class PromoBanner(
    val tag: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val colors: List<Color>
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PromoBannerCarousel() {
    val banners = remember {
        listOf(
            PromoBanner(
                tag = "MEGA SALE",
                title = "Up to 50% OFF",
                subtitle = "Thousands of deals every day",
                icon = Icons.Default.LocalOffer,
                colors = listOf(Color(0xFFEE4D2D), Color(0xFFFF8A50))
            ),
            PromoBanner(
                tag = "FREESHIP",
                title = "Free Shipping",
                subtitle = "On orders from 0đ nationwide",
                icon = Icons.Default.LocalShipping,
                colors = listOf(Color(0xFF00897B), Color(0xFF4DB6AC))
            ),
            PromoBanner(
                tag = "FLASH SALE",
                title = "Deals Every Hour",
                subtitle = "Grab them before they're gone",
                icon = Icons.Default.FlashOn,
                colors = listOf(Color(0xFF5E35B1), Color(0xFF9575CD))
            )
        )
    }
    val pagerState = rememberPagerState(pageCount = { banners.size })

    LaunchedEffect(pagerState) {
        while (true) {
            delay(3500.milliseconds)
            val next = (pagerState.currentPage + 1) % banners.size
            pagerState.animateScrollToPage(next)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) { page ->
            val banner = banners[page]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(banner.colors))
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.align(Alignment.CenterStart)) {
                    Surface(
                        color = Color.White.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = banner.tag,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = banner.title,
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = banner.subtitle,
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 13.sp
                    )
                }
                Icon(
                    imageVector = banner.icon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.35f),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(84.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            repeat(banners.size) { index ->
                val selected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .height(6.dp)
                        .width(if (selected) 18.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (selected) EcomOrange else Color(0xFFD0D0D0))
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Flash Sale
// ---------------------------------------------------------------------------

@Composable
private fun FlashSaleSection(
    products: List<Products>,
    onAddToCart: (Products) -> Unit
) {
    var remainingMillis by remember { mutableStateOf(millisUntilEndOfDay()) }

    LaunchedEffect(Unit) {
        while (true) {
            remainingMillis = millisUntilEndOfDay()
            delay(1000.milliseconds)
        }
    }

    val totalSeconds = remainingMillis / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    Surface(
        color = Color.White,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(vertical = 12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.FlashOn,
                    contentDescription = null,
                    tint = EcomOrange
                )
                Text(
                    text = "FLASH SALE",
                    color = EcomOrange,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                )
                Spacer(modifier = Modifier.width(10.dp))
                TimeBox(String.format(Locale.US, "%02d", hours))
                TimeSeparator()
                TimeBox(String.format(Locale.US, "%02d", minutes))
                TimeSeparator()
                TimeBox(String.format(Locale.US, "%02d", seconds))
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(products, key = { "flash_${it.id}" }) { product ->
                    FlashSaleItem(product = product, onAddToCart = onAddToCart)
                }
            }
        }
    }
}

@Composable
private fun TimeBox(value: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF222222))
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Text(
            text = value,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun TimeSeparator() {
    Text(
        text = ":",
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 3.dp)
    )
}

@Composable
private fun FlashSaleItem(
    product: Products,
    onAddToCart: (Products) -> Unit
) {
    val sold = product.displaySoldCount()
    val fraction = (sold.toFloat() / (sold + product.stockQuantity).coerceAtLeast(1))
        .coerceIn(0.08f, 1f)

    Column(modifier = Modifier.width(116.dp)) {
        Box {
            ProductThumbnail(
                product = product,
                modifier = Modifier
                    .size(116.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            DiscountTag(
                percent = product.displayDiscountPercent(),
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = formatVnd(product.Price),
            color = EcomOrange,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFFFD6CC))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction)
                    .background(Brush.horizontalGradient(listOf(EcomOrange, EcomOrangeLight)))
            )
            Text(
                text = "SOLD ${formatSoldCount(sold)}",
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Button(
            onClick = { onAddToCart(product) },
            colors = ButtonDefaults.buttonColors(containerColor = EcomOrange),
            contentPadding = PaddingValues(0.dp),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
        ) {
            Text(text = "Buy now", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

// ---------------------------------------------------------------------------
// Product grid card
// ---------------------------------------------------------------------------

@Composable
private fun ProductGridCard(
    product: Products,
    onAddToCart: (Products) -> Unit
) {
    val inStock = product.stockQuantity > 0

    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box {
                ProductThumbnail(
                    product = product,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )

                DiscountTag(
                    percent = product.displayDiscountPercent(),
                    modifier = Modifier.align(Alignment.TopEnd)
                )

                if (product.isLazMall) {
                    Surface(
                        color = Color(0xFFD0011B),
                        shape = RoundedCornerShape(bottomEnd = 6.dp),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = "LazMall",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                if (!inStock) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(color = Color.Black.copy(alpha = 0.6f), shape = CircleShape) {
                            Text(
                                text = "SOLD OUT",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = product.displayName(),
                    fontSize = 13.sp,
                    color = Color(0xFF222222),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.heightIn(min = 36.dp)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = formatVnd(product.Price),
                    color = EcomOrange,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = formatVnd(product.displayOriginalPrice()),
                    color = Color.Gray,
                    fontSize = 11.sp,
                    textDecoration = TextDecoration.LineThrough,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = StarYellow,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f", product.displayRating()),
                        fontSize = 11.sp,
                        color = Color(0xFF555555)
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "Sold ${formatSoldCount(product.displaySoldCount())}",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { onAddToCart(product) },
                    enabled = inStock,
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = EcomOrange),
                    border = ButtonDefaults.outlinedButtonBorder.copy(
                        brush = androidx.compose.ui.graphics.SolidColor(
                            if (inStock) EcomOrange else Color(0xFFE0E0E0)
                        )
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AddShoppingCart,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (inStock) "Add to Cart" else "Out of stock",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun DiscountTag(percent: Int, modifier: Modifier = Modifier) {
    Surface(
        color = Color(0xFFFFE97A),
        shape = RoundedCornerShape(bottomStart = 6.dp),
        modifier = modifier
    ) {
        Text(
            text = "-$percent%",
            color = EcomOrange,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun SectionTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF222222),
        modifier = modifier.padding(vertical = 4.dp)
    )
}

@Composable
private fun EmptyProductsState(isSearching: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isSearching) {
            Icon(
                imageVector = Icons.Default.SearchOff,
                contentDescription = null,
                tint = Color.LightGray,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "No matching products found", color = Color.Gray)
        } else {
            CircularProgressIndicator(color = EcomOrange)
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = "Loading products...", color = Color.Gray)
        }
    }
}

// ---------------------------------------------------------------------------
// Giá trị hiển thị DEMO.
// Model Products chưa có cột giảm giá / đánh giá / đã bán, nên các giá trị dưới
// đây được tính cố định theo id. Khi database có cột thật, chỉ cần sửa 4 hàm này.
// ---------------------------------------------------------------------------

internal fun Products.displayDiscountPercent(): Int =
    10 + Math.floorMod(id * 37, 41) // 10% .. 50%

internal fun Products.displayOriginalPrice(): Int {
    val percent = displayDiscountPercent()
    val raw = Price.toLong() * 100L / (100 - percent)
    return (((raw + 999) / 1000) * 1000).toInt() // làm tròn lên hàng nghìn
}

internal fun Products.displayRating(): Float =
    4.0f + Math.floorMod(id * 7, 10) / 10f // 4.0 .. 4.9

internal fun Products.displaySoldCount(): Int =
    50 + Math.floorMod(id * 211, 9950)

internal fun formatSoldCount(count: Int): String =
    if (count >= 1000) String.format(Locale.US, "%.1fk", count / 1000f) else count.toString()

private fun millisUntilEndOfDay(): Long {
    val now = Calendar.getInstance()
    val end = (now.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }
    return (end.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
}

@Preview
@Composable
fun HomeScreenPreview() {
    val navController = rememberNavController()
    HomeScreen(
        onCategoryClick = {},
        navController = navController,
        products = LocalDataAppProvider.getProductData().take(6),
        cartCount = 2
    )
}
package com.example.project.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.project.R
import com.example.project.data.LocalDataAppProvider
import com.example.project.data.voucher.VoucherRepository
import com.example.project.model.Categories
import com.example.project.model.DiscountType
import com.example.project.model.Products
import com.example.project.model.Voucher
import com.example.project.model.VoucherScope
import com.example.project.ui.components.CategorySection
import com.example.project.ui.components.DiscountTag
import com.example.project.ui.components.EcomOrange
import com.example.project.ui.components.EcomOrangeLight
import com.example.project.ui.components.NavigationAppBar
import com.example.project.ui.components.ProductCard
import com.example.project.ui.components.ProductDetailSheet
import com.example.project.ui.components.ProjectTopAppBar
import com.example.project.ui.utils.ProductThumbnail
import com.example.project.ui.utils.formatVnd
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

/** Id danh mục "Voucher" trong LocalDataAppProvider: HomeScreen tự mở sheet, không điều hướng. */
private const val VOUCHER_CATEGORY_ID = 9

/** Nhãn hiển thị thay cho string resource (Daily -> Today's Picks để khác với Everyday). */
private val CategoryLabelOverrides = mapOf(7 to "Today's Picks")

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
    onAddToCart: (Products, Int, String) -> Unit = { _, _, _ -> },
    onBuyNow: (Products, Int, String) -> Unit = { _, _, _ -> },
    wishlistIds: Set<Int> = emptySet(),
    onToggleWishlist: (Products) -> Unit = {},
    currentUserName: String? = null,
    isAdmin: Boolean = false,
    isVendor: Boolean = false,
    isDarkTheme: Boolean = false,
    onToggleDarkMode: (() -> Unit)? = null,
    cartCount: Int = 0,
    snackbarMessage: String? = null,
    onSnackbarShown: () -> Unit = {},
    onLoginClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {},
    onAdminClick: () -> Unit = {},
    onVendorClick: () -> Unit = {},
    onOrdersClick: () -> Unit = {},
    onCartClick: () -> Unit = {},
    onSupportClick: () -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    var selectedProduct by remember { mutableStateOf<Products?>(null) }

    val gridState = rememberLazyGridState()
    val showBackToTop by remember {
        derivedStateOf { gridState.firstVisibleItemIndex > 2 }
    }

    var showVoucherSheet by remember { mutableStateOf(false) }
    var vouchers by remember { mutableStateOf<List<Voucher>>(emptyList()) }
    var vouchersLoading by remember { mutableStateOf(false) }
    val vendorIds = remember(products) { products.mapNotNull { it.vendorId }.toSet() }

    LaunchedEffect(snackbarMessage) {
        if (!snackbarMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackbarMessage)
            onSnackbarShown()
        }
    }

    // Tải voucher đang có mỗi lần mở sheet (platform + voucher của các shop đang hiển thị)
    LaunchedEffect(showVoucherSheet) {
        if (showVoucherSheet) {
            vouchersLoading = true
            vouchers = try {
                withContext(Dispatchers.IO) {
                    VoucherRepository(context).getAvailableVouchersForVendors(vendorIds)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyList()
            }
            vouchersLoading = false
        }
    }

    val flashSaleProducts = remember(products) {
        products
            .filter { it.stockQuantity > 0 }
            .sortedByDescending { it.displayDiscountPercent() }
            .take(10)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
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
                isDarkTheme = isDarkTheme,
                onToggleDarkMode = onToggleDarkMode,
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
        },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnimatedVisibility(
                    visible = showBackToTop,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut()
                ) {
                    SmallFloatingActionButton(
                        onClick = {
                            coroutineScope.launch { gridState.animateScrollToItem(0) }
                        },
                        containerColor = EcomOrange,
                        contentColor = Color.White
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Back to top"
                        )
                    }
                }
                FloatingActionButton(
                    onClick = onSupportClick,
                    containerColor = EcomOrange,
                    contentColor = Color.White
                ) {
                    Icon(
                        imageVector = Icons.Default.SupportAgent,
                        contentDescription = "Customer Support"
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = gridState,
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
                        color = MaterialTheme.colorScheme.surface,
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
                                labelOverrides = CategoryLabelOverrides,
                                onCategoryClick = { category ->
                                    if (category.id == VOUCHER_CATEGORY_ID) {
                                        showVoucherSheet = true
                                    } else {
                                        onCategoryClick(category)
                                    }
                                }
                            )
                        }
                    }
                }

                if (flashSaleProducts.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        FlashSaleSection(
                            products = flashSaleProducts,
                            onProductClick = { selectedProduct = it }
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
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            if (products.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyProductsState(isSearching = searchText.isNotBlank())
                }
            } else {
                items(products, key = { it.id }) { product ->
                    ProductCard(
                        product = product,
                        isFavorite = product.id in wishlistIds,
                        onToggleFavorite = { onToggleWishlist(product) },
                        onClick = { selectedProduct = product }
                    )
                }
            }
        }
    }

    if (showVoucherSheet) {
        VoucherSheet(
            vouchers = vouchers,
            isLoading = vouchersLoading,
            onDismiss = { showVoucherSheet = false }
        )
    }

    selectedProduct?.let { product ->
        ProductDetailSheet(
            product = product,
            isFavorite = product.id in wishlistIds,
            onToggleFavorite = { onToggleWishlist(product) },
            onDismiss = { selectedProduct = null },
            onAddToCart = { quantity, variant ->
                onAddToCart(product, quantity, variant)
                selectedProduct = null
            },
            onBuyNow = { quantity, variant ->
                onBuyNow(product, quantity, variant)
                selectedProduct = null
            }
        )
    }
}

// ---------------------------------------------------------------------------
// Voucher sheet
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VoucherSheet(
    vouchers: List<Voucher>,
    isLoading: Boolean,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
        ) {
            Text(
                text = "Vouchers",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Enter the code at checkout",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = EcomOrange)
                    }
                }

                vouchers.isEmpty() -> {
                    Text(
                        text = "No vouchers available right now",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        textAlign = TextAlign.Center
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(vouchers, key = { it.id }) { voucher ->
                            VoucherCard(voucher)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun VoucherCard(voucher: Voucher) {
    val discountText = if (voucher.discountType == DiscountType.PERCENT) {
        "${voucher.discountValue}%"
    } else {
        formatVnd(voucher.discountValue)
    }
    val scopeLabel = if (voucher.scope == VoucherScope.PLATFORM) "All shops" else "Shop voucher"

    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(92.dp)
                    .heightIn(min = 76.dp)
                    .background(
                        Brush.verticalGradient(listOf(EcomOrange, EcomOrangeLight)),
                        RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.ConfirmationNumber,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = discountText,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Text(text = "OFF", color = Color.White, fontSize = 10.sp)
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = voucher.code,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = EcomOrange
                )
                Text(
                    text = voucher.title,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$scopeLabel · Min. ${formatVnd(voucher.minOrderAmount)}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                        .background(if (selected) EcomOrange else MaterialTheme.colorScheme.outline)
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
    onProductClick: (Products) -> Unit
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
        color = MaterialTheme.colorScheme.surface,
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
                    fontStyle = FontStyle.Italic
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
                    FlashSaleItem(product = product, onClick = { onProductClick(product) })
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
            .background(Color(0xFF2E2E2E))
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
    onClick: () -> Unit
) {
    val sold = product.displaySoldCount()
    val fraction = (sold.toFloat() / (sold + product.stockQuantity).coerceAtLeast(1))
        .coerceIn(0.08f, 1f)

    Column(
        modifier = Modifier
            .width(116.dp)
            .clickable(onClick = onClick)
    ) {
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
        SoldProgressPill(
            fraction = fraction,
            label = "SOLD ${formatSoldCount(sold)}"
        )
    }
}

/**
 * Thanh "SOLD ..." có chữ nằm chính giữa cả hai chiều.
 * Chữ nằm ở lớp riêng phủ lên thanh tiến độ, bỏ font padding và cắt lineHeight
 * đối xứng nên không bị xệ xuống dưới.
 */
@OptIn(ExperimentalTextApi::class)
@Composable
private fun SoldProgressPill(fraction: Float, label: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(16.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(EcomOrange.copy(alpha = 0.28f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction)
                .background(Brush.horizontalGradient(listOf(EcomOrange, EcomOrangeLight)))
        )
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                style = TextStyle(
                    fontSize = 9.sp,
                    lineHeight = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(
                        alignment = LineHeightStyle.Alignment.Center,
                        trim = LineHeightStyle.Trim.Both
                    )
                )
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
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
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "No matching products found", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            CircularProgressIndicator(color = EcomOrange)
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = "Loading products...", color = MaterialTheme.colorScheme.onSurfaceVariant)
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
        products = listOf(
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
            )
        ),
        cartCount = 2
    )
}
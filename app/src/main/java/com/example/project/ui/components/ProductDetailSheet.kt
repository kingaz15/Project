package com.example.project.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.project.model.Products
import com.example.project.ui.home.displayDiscountPercent
import com.example.project.ui.home.displayOriginalPrice
import com.example.project.ui.home.displayRating
import com.example.project.ui.home.displaySoldCount
import com.example.project.ui.home.formatSoldCount
import com.example.project.ui.utils.ProductThumbnail
import com.example.project.ui.utils.buildVariantLabel
import com.example.project.ui.utils.displayName
import com.example.project.ui.utils.effectiveUnitPrice
import com.example.project.ui.utils.formatVnd
import com.example.project.ui.utils.shortDescription
import com.example.project.ui.utils.variantGroups
import java.util.Locale

private val StarYellow = Color(0xFFFFC107)

/**
 * Bottom sheet chi tiết sản phẩm + chọn phân loại + số lượng.
 * Giá hiển thị cập nhật ngay theo phân loại và số lượng (cùng công thức với giỏ hàng và đặt hàng).
 * onAddToCart / onBuyNow nhận (quantity, variantLabel). variantLabel rỗng nếu sản phẩm không có phân loại.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductDetailSheet(
    product: Products,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
    onAddToCart: (quantity: Int, variantLabel: String) -> Unit,
    onBuyNow: (quantity: Int, variantLabel: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val resolvedName = product.displayName()
    val groups = remember(product.id, resolvedName, product.description) {
        product.variantGroups(resolvedName)
    }

    var selections by remember(product.id) { mutableStateOf<Map<String, String>>(emptyMap()) }
    var quantity by remember(product.id) { mutableIntStateOf(1) }
    var error by remember(product.id) { mutableStateOf<String?>(null) }

    val inStock = product.stockQuantity > 0
    val description = product.shortDescription()

    // Giá theo lựa chọn hiện tại (nhóm chưa chọn thì chưa ảnh hưởng giá)
    val currentLabel = buildVariantLabel(groups, selections)
    val unitPrice = product.effectiveUnitPrice(currentLabel, resolvedName)
    val totalPrice = unitPrice.toLong() * quantity
    val originalPrice = product.copy(Price = unitPrice).displayOriginalPrice()
    val priceDependsOnVariant = groups.any { it.hasPriceEffect }
    val selectionIncomplete = groups.any { !selections.containsKey(it.name) }

    fun validatedLabel(): String? {
        val missing = groups.filter { !selections.containsKey(it.name) }
        if (missing.isNotEmpty()) {
            error = "Please select: " + missing.joinToString(", ") { it.name }
            return null
        }
        error = null
        return buildVariantLabel(groups, selections)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                // Header: ảnh + giá + tim
                Row(verticalAlignment = Alignment.Top) {
                    ProductThumbnail(
                        product = product,
                        modifier = Modifier
                            .size(104.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = formatVnd(unitPrice),
                                color = EcomOrange,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.weight(1f)
                            )
                            FavoriteButton(
                                isFavorite = isFavorite,
                                onClick = onToggleFavorite,
                                size = 36.dp
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = formatVnd(originalPrice),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                textDecoration = TextDecoration.LineThrough
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            DiscountTag(
                                percent = product.displayDiscountPercent(),
                                shape = RoundedCornerShape(4.dp)
                            )
                        }
                        if (priceDependsOnVariant && selectionIncomplete) {
                            Text(
                                text = "Price depends on the selected option",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = StarYellow,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = String.format(Locale.US, "%.1f", product.displayRating()),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "  ·  Sold ${formatSoldCount(product.displaySoldCount())}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = if (inStock) "In stock: ${product.stockQuantity}" else "Out of stock",
                            fontSize = 12.sp,
                            color = if (inStock) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = resolvedName,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                if (description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = description,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp))

                // Các nhóm phân loại động
                groups.forEach { group ->
                    Text(
                        text = group.name,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        group.options.forEach { option ->
                            val selected = selections[group.name] == option.label

                            // Nhóm có ảnh hưởng giá: hiện giá sản phẩm nếu chọn lựa chọn này
                            val optionPrice = if (group.hasPriceEffect) {
                                val hypothetical = buildVariantLabel(
                                    groups,
                                    selections + (group.name to option.label)
                                )
                                product.effectiveUnitPrice(hypothetical, resolvedName)
                            } else {
                                null
                            }

                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selections = if (selected) {
                                        selections - group.name
                                    } else {
                                        selections + (group.name to option.label)
                                    }
                                    error = null
                                },
                                label = {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(option.label, fontSize = 13.sp)
                                        if (optionPrice != null) {
                                            Text(
                                                text = formatVnd(optionPrice),
                                                fontSize = 10.sp,
                                                color = if (selected) EcomOrange else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EcomOrange.copy(alpha = 0.12f),
                                    selectedLabelColor = EcomOrange
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Số lượng
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Quantity",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (quantity > 1) quantity-- },
                                enabled = inStock && quantity > 1
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease")
                            }
                            Text(
                                text = quantity.toString(),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.widthIn(min = 28.dp),
                                textAlign = TextAlign.Center
                            )
                            IconButton(
                                onClick = { if (quantity < product.stockQuantity) quantity++ },
                                enabled = inStock && quantity < product.stockQuantity
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Increase")
                            }
                        }
                    }
                }

                error?.let {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            HorizontalDivider()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (quantity > 1) "Total ($quantity items)" else "Total",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatVnd(totalPrice),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = EcomOrange
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { validatedLabel()?.let { onAddToCart(quantity, it) } },
                        enabled = inStock,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (inStock) EcomOrange else MaterialTheme.colorScheme.outline),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = EcomOrange),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Text("Add to cart", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    Button(
                        onClick = { validatedLabel()?.let { onBuyNow(quantity, it) } },
                        enabled = inStock,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EcomOrange),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Text("Buy now", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
}
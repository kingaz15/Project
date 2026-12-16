//ProductDisplayUtils.kt
package com.example.project.ui.utils

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.project.model.Products
import java.util.Locale

@Composable
fun Products.displayName(): String {
    return when {
        name.isNotBlank() -> name
        nameResource != 0 -> stringResource(nameResource)
        else -> "Product #$id"
    }
}

@Composable
fun ProductThumbnail(
    product: Products,
    modifier: Modifier = Modifier
) {
    val imageUrl = product.imageKey.trim()
    when {
        imageUrl.startsWith("http", ignoreCase = true) -> {
            val fallbackPainter = if (product.imageResource != 0) {
                painterResource(product.imageResource)
            } else {
                null
            }
            AsyncImage(
                model = imageUrl,
                contentDescription = product.displayName(),
                contentScale = ContentScale.Crop,
                error = fallbackPainter,
                modifier = modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }
        product.imageResource != 0 -> {
            Image(
                painter = painterResource(product.imageResource),
                contentDescription = product.displayName(),
                contentScale = ContentScale.Crop,
                modifier = modifier.clip(RoundedCornerShape(8.dp))
            )
        }
        else -> {
            Box(
                modifier = modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ShoppingBag,
                    contentDescription = product.displayName(),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

fun formatVnd(amount: Long): String {
    return "${String.format(Locale.US, "%,d", amount).replace(",", ".")}đ"
}

fun formatVnd(amount: Int): String = formatVnd(amount.toLong())

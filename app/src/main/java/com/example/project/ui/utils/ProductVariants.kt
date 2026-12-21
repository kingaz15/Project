package com.example.project.ui.utils

import com.example.project.model.Products
import kotlin.math.roundToLong

/**
 * Một lựa chọn trong nhóm phân loại, kèm ảnh hưởng giá (không cần cột nào trong bảng Products).
 * - [priceMultiplier]: nhân với giá gốc (ví dụ Pack of 6 = 5.5).
 * - [priceDelta]: cộng/trừ thêm số tiền cố định (VND) sau khi nhân.
 * Giá gốc Products.Price là giá của lựa chọn "chuẩn" (hệ số 1.0, phụ phí 0).
 */
data class VariantOption(
    val label: String,
    val priceDelta: Int = 0,
    val priceMultiplier: Double = 1.0
) {
    val hasPriceEffect: Boolean
        get() = priceDelta != 0 || priceMultiplier != 1.0

    /** Dạng chuẩn trong dòng "variants:", ví dụ "256GB@x1.15" hoặc "Large@+20000". */
    fun toToken(): String = buildString {
        append(label)
        if (priceMultiplier != 1.0) {
            append("@x").append(formatMultiplier(priceMultiplier))
        } else if (priceDelta != 0) {
            append("@")
            if (priceDelta > 0) append("+")
            append(priceDelta)
        }
    }
}

/** Một nhóm phân loại, ví dụ "Size" -> [S, M, L, XL]. */
data class VariantGroup(
    val name: String,
    val options: List<VariantOption>
) {
    val hasPriceEffect: Boolean
        get() = options.any { it.hasPriceEffect }
}

private const val VARIANT_TAG = "variants:"
private const val PRICE_MARK = '@'
private const val PRICE_ROUND_STEP = 500L

private fun formatMultiplier(m: Double): String =
    if (m == m.toLong().toDouble()) m.toLong().toString() else m.toString()

// ---------------------------------------------------------------------------
// ID danh mục trong bảng Categories, theo thứ tự DatabaseSeeder.seedCategories()
// chèn trên DB mới (AUTOINCREMENT từ 1). Nếu DB của bạn seed khác, sửa 5 hằng số này.
// ---------------------------------------------------------------------------
private const val CAT_ELECTRONICS = 1
private const val CAT_HOME_APPLIANCES = 2
private const val CAT_BEAUTY = 3
private const val CAT_FASHION = 4
private const val CAT_GROCERY = 5

private fun plain(vararg labels: String): List<VariantOption> = labels.map { VariantOption(it) }

private val colorsBasic = VariantGroup("Color", plain("Black", "White", "Blue", "Red"))
private val colorsTech = VariantGroup("Color", plain("Black", "Silver", "Blue"))
private val colorsAppliance = VariantGroup("Color", plain("Black", "White"))
private val sizeClothes = VariantGroup("Size", plain("S", "M", "L", "XL"))
private val sizeShoes = VariantGroup("Size", plain("38", "39", "40", "41", "42", "43"))

/** Giá gốc = bản 128GB. */
private val storageGroup = VariantGroup(
    "Storage",
    listOf(
        VariantOption("64GB", priceMultiplier = 0.9),
        VariantOption("128GB"),
        VariantOption("256GB", priceMultiplier = 1.15),
        VariantOption("512GB", priceMultiplier = 1.35)
    )
)

/** Giá gốc = 1 sản phẩm lẻ; lốc có chiết khấu nhẹ (6 x 0.92, 12 x 0.875). */
private val packGroup = VariantGroup(
    "Pack",
    listOf(
        VariantOption("Single"),
        VariantOption("Pack of 6", priceMultiplier = 5.5),
        VariantOption("Pack of 12", priceMultiplier = 10.5)
    )
)

/** Mỹ phẩm: giá gốc = 50ml. */
private val volumeCosmetic = VariantGroup(
    "Volume",
    listOf(
        VariantOption("30ml", priceMultiplier = 0.6),
        VariantOption("50ml"),
        VariantOption("100ml", priceMultiplier = 1.8)
    )
)

/** Chất lỏng thực phẩm (sữa...): giá gốc = 1L. */
private val volumeLiquid = VariantGroup(
    "Volume",
    listOf(
        VariantOption("500ml", priceMultiplier = 0.55),
        VariantOption("1L"),
        VariantOption("2L", priceMultiplier = 1.9)
    )
)

/**
 * Lớp dự phòng theo categoryId, chỉ dùng khi sản phẩm không có dòng "variants:"
 * và tên sản phẩm không khớp quy tắc từ khóa nào bên dưới.
 */
private val categoryVariantPresets: Map<Int, List<VariantGroup>> = mapOf(
    CAT_ELECTRONICS to listOf(colorsTech),
    CAT_HOME_APPLIANCES to listOf(colorsAppliance),
    CAT_BEAUTY to listOf(volumeCosmetic),
    CAT_FASHION to listOf(sizeClothes, colorsBasic),
    CAT_GROCERY to listOf(packGroup)
)

private data class VariantRule(
    val keywords: List<String>,
    val groups: List<VariantGroup>
)

// Thứ tự quan trọng: quy tắc đứng trước được ưu tiên (ví dụ "headphone" phải đứng trước "phone").
private val variantRules: List<VariantRule> = listOf(
    VariantRule(
        keywords = listOf("tai nghe", "headphone", "earbud", "airpods", "đồng hồ", "watch", "loa ", "speaker"),
        groups = listOf(colorsTech)
    ),
    VariantRule(
        keywords = listOf("backpack", "balo", "ba lô", "túi xách", "handbag"),
        groups = listOf(colorsBasic)
    ),
    VariantRule(
        keywords = listOf("giày", "dép", "sneaker", "sandal", "shoe", "boot"),
        groups = listOf(sizeShoes, colorsBasic)
    ),
    VariantRule(
        keywords = listOf(" áo ", " quần ", " váy ", " đầm ", "shirt", "jeans", "dress", "hoodie", "jacket", "polo"),
        groups = listOf(sizeClothes, colorsBasic)
    ),
    VariantRule(
        keywords = listOf(
            "điện thoại", "smartphone", "iphone", "galaxy", "redmi", "poco",
            "phone", "laptop", "macbook", "máy tính bảng", "tablet", "ipad"
        ),
        groups = listOf(colorsTech, storageGroup)
    ),
    VariantRule(
        keywords = listOf("fresh milk", "sữa tươi", "sữa tiệt trùng"),
        groups = listOf(volumeLiquid, packGroup)
    )
)

/**
 * Nhóm phân loại của một sản phẩm, tính từ dữ liệu thô để DAO (không có Compose) cũng gọi được.
 * Thứ tự ưu tiên: dòng "variants:" trong description -> suy diễn theo tên -> preset theo categoryId.
 */
fun variantGroupsFor(name: String, description: String, categoryId: Int?): List<VariantGroup> {
    parseVariantTag(description)?.let { parsed ->
        if (parsed.isNotEmpty()) return parsed
    }

    val text = " ${name.lowercase()} ${description.lowercase()} "
    variantRules
        .firstOrNull { rule -> rule.keywords.any { text.contains(it) } }
        ?.let { return it.groups }

    categoryId?.let { id ->
        categoryVariantPresets[id]?.let { return it }
    }

    return emptyList()
}

/** [resolvedName] là tên đã resolve (xem Products.displayName()). */
fun Products.variantGroups(resolvedName: String = name): List<VariantGroup> =
    variantGroupsFor(resolvedName, description, categoryId)

/** Mô tả ngắn, đã bỏ dòng "variants:" để không hiện ra cho người dùng. */
fun Products.shortDescription(): String =
    description
        .lines()
        .filterNot { it.trim().startsWith(VARIANT_TAG, ignoreCase = true) }
        .joinToString("\n")
        .trim()

/**
 * Chuỗi phân loại thô (phần sau "variants:") để đưa vào ô nhập khi Admin sửa sản phẩm,
 * ví dụ "Size=S,M,L;Storage=128GB,256GB@x1.15". Rỗng nếu sản phẩm không có dòng "variants:".
 */
fun variantsInputOf(description: String): String {
    val line = description.lines()
        .firstOrNull { it.trim().startsWith(VARIANT_TAG, ignoreCase = true) }
        ?: return ""
    return line.trim().substring(VARIANT_TAG.length).trim()
}

/**
 * Chuẩn hóa chuỗi Admin nhập, ví dụ "Size: S, M, L; Storage = 128GB, 256GB@+2000000"
 * thành "Size=S,M,L;Storage=128GB,256GB@+2000000". Trả về null nếu không có nhóm hợp lệ nào
 * HOẶC có phụ phí sai cú pháp (để không bỏ qua giá một cách im lặng).
 * Chấp nhận "=" hoặc ":" giữa tên nhóm và các lựa chọn, ";" hoặc xuống dòng giữa các nhóm.
 * Cú pháp giá cho từng lựa chọn: "@+N" / "@-N" (VND, chỉ chữ số) hoặc "@xF" (hệ số nhân).
 */
fun normalizeVariantsInput(raw: String): String? {
    var invalid = false
    val groups = raw.split(';', '\n').mapNotNull { part ->
        val sepIndex = part.indexOfFirst { it == '=' || it == ':' }
        if (sepIndex <= 0) return@mapNotNull null
        val groupName = part.substring(0, sepIndex).trim()
        val options = part.substring(sepIndex + 1)
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { token ->
                val option = parseOptionToken(token)
                if (option == null) invalid = true
                option
            }
            .distinctBy { it.label.lowercase() }
        if (groupName.isEmpty() || options.isEmpty()) null else groupName to options
    }
    if (invalid || groups.isEmpty()) return null
    return groups.joinToString(";") { (groupName, options) ->
        "$groupName=${options.joinToString(",") { it.toToken() }}"
    }
}

/**
 * Ghép dòng "variants: ..." vào cuối description. [normalizedVariants] lấy từ [normalizeVariantsInput];
 * rỗng thì chỉ trả về description đã trim.
 */
fun descriptionWithVariants(description: String, normalizedVariants: String): String {
    val base = description.trim()
    if (normalizedVariants.isBlank()) return base
    val line = "$VARIANT_TAG $normalizedVariants"
    return if (base.isEmpty()) line else "$base\n$line"
}

/** Parse "variants: Size=S,M,L;Storage=128GB,256GB@x1.15" */
private fun parseVariantTag(description: String): List<VariantGroup>? {
    val line = description.lines()
        .firstOrNull { it.trim().startsWith(VARIANT_TAG, ignoreCase = true) }
        ?: return null

    val body = line.trim().substring(VARIANT_TAG.length)
    return body.split(';')
        .mapNotNull { part ->
            val pieces = part.split('=', limit = 2)
            if (pieces.size != 2) return@mapNotNull null
            val groupName = pieces[0].trim()
            val options = pieces[1].split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .mapNotNull { token ->
                    // Phụ phí sai cú pháp khi đọc: giữ lại nhãn, bỏ phần giá (không crash).
                    parseOptionToken(token)
                        ?: token.substringBefore(PRICE_MARK).trim()
                            .takeIf { it.isNotEmpty() }
                            ?.let { VariantOption(it) }
                }
            if (groupName.isEmpty() || options.isEmpty()) null else VariantGroup(groupName, options)
        }
}

/** "256GB" | "256GB@x1.15" | "Large@+20000" | "Small@-10000". Null nếu phần giá sai cú pháp. */
private fun parseOptionToken(raw: String): VariantOption? {
    val token = raw.trim()
    if (token.isEmpty()) return null
    val at = token.lastIndexOf(PRICE_MARK)
    if (at < 0) return VariantOption(token)

    val label = token.substring(0, at).trim()
    val spec = token.substring(at + 1).trim()
    if (label.isEmpty()) return null

    return when {
        spec.startsWith("x", ignoreCase = true) -> {
            val m = spec.substring(1).trim().toDoubleOrNull()
            if (m == null || m.isNaN() || m.isInfinite() || m <= 0.0) null
            else VariantOption(label, priceMultiplier = m)
        }
        spec.startsWith("+") || spec.startsWith("-") -> {
            val delta = spec.toIntOrNull()
            if (delta == null) null else VariantOption(label, priceDelta = delta)
        }
        else -> null
    }
}

// ---------------------------------------------------------------------------
// Giá theo phân loại. DÙNG CHUNG cho ProductDetailSheet, CartItemWithProduct và OrderDao.
// ---------------------------------------------------------------------------

/** "Size: M, Color: Black" -> [(Size, M), (Color, Black)] (giữ thứ tự). */
fun parseVariantLabel(label: String): List<Pair<String, String>> =
    label.split(", ").mapNotNull { part ->
        val i = part.indexOf(": ")
        if (i <= 0) null else part.substring(0, i).trim() to part.substring(i + 2).trim()
    }

/** Ghép nhãn theo đúng thứ tự nhóm; chỉ gồm các nhóm đã chọn. Rỗng nếu chưa chọn gì. */
fun buildVariantLabel(groups: List<VariantGroup>, selections: Map<String, String>): String =
    groups
        .filter { selections.containsKey(it.name) }
        .joinToString(", ") { "${it.name}: ${selections[it.name]}" }

/**
 * Đơn giá hiệu lực của một dòng: giá gốc x (tích hệ số) làm tròn 500đ, rồi cộng tổng phụ phí.
 * Lựa chọn không khớp định nghĩa hiện tại (ví dụ Admin đã sửa variants) thì không có ảnh hưởng giá.
 */
fun computeVariantUnitPrice(
    basePrice: Int,
    name: String,
    description: String,
    categoryId: Int?,
    variantLabel: String
): Int {
    if (variantLabel.isBlank()) return basePrice
    val selections = parseVariantLabel(variantLabel)
    if (selections.isEmpty()) return basePrice

    val groups = variantGroupsFor(name, description, categoryId)
    var multiplier = 1.0
    var delta = 0L
    for ((groupName, optionLabel) in selections) {
        val option = groups
            .firstOrNull { it.name.equals(groupName, ignoreCase = true) }
            ?.options
            ?.firstOrNull { it.label.equals(optionLabel, ignoreCase = true) }
            ?: continue
        multiplier *= option.priceMultiplier
        delta += option.priceDelta
    }
    if (multiplier == 1.0 && delta == 0L) return basePrice

    val scaled = if (multiplier == 1.0) {
        basePrice.toLong()
    } else {
        ((basePrice * multiplier) / PRICE_ROUND_STEP).roundToLong() * PRICE_ROUND_STEP
    }
    return (scaled + delta).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
}

/** [resolvedName] mặc định là Products.name (đã được toProduct() resolve sẵn từ DB). */
fun Products.effectiveUnitPrice(variantLabel: String, resolvedName: String = name): Int =
    computeVariantUnitPrice(Price, resolvedName, description, categoryId, variantLabel)
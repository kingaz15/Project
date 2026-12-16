package com.example.project.ui.utils

import com.example.project.model.Products

/** Một nhóm phân loại, ví dụ "Size" -> [S, M, L, XL]. */
data class VariantGroup(
    val name: String,
    val options: List<String>
)

private const val VARIANT_TAG = "variants:"

// ---------------------------------------------------------------------------
// ID danh mục trong bảng Categories, theo thứ tự DatabaseSeeder.seedCategories()
// chèn trên DB mới (AUTOINCREMENT từ 1). Nếu DB của bạn seed khác, sửa 5 hằng số này.
// ---------------------------------------------------------------------------
private const val CAT_ELECTRONICS = 1
private const val CAT_HOME_APPLIANCES = 2
private const val CAT_BEAUTY = 3
private const val CAT_FASHION = 4
private const val CAT_GROCERY = 5

private val colorsBasic = VariantGroup("Color", listOf("Black", "White", "Blue", "Red"))
private val colorsTech = VariantGroup("Color", listOf("Black", "Silver", "Blue"))
private val colorsAppliance = VariantGroup("Color", listOf("Black", "White"))

/**
 * Lớp dự phòng theo categoryId, chỉ dùng khi sản phẩm không có dòng "variants:"
 * và tên sản phẩm không khớp quy tắc từ khóa nào bên dưới.
 */
private val categoryVariantPresets: Map<Int, List<VariantGroup>> = mapOf(
    CAT_ELECTRONICS to listOf(colorsTech),
    CAT_HOME_APPLIANCES to listOf(colorsAppliance),
    CAT_BEAUTY to listOf(VariantGroup("Volume", listOf("30ml", "50ml", "100ml"))),
    CAT_FASHION to listOf(
        VariantGroup("Size", listOf("S", "M", "L", "XL")),
        colorsBasic
    ),
    CAT_GROCERY to listOf(VariantGroup("Pack", listOf("Single", "Pack of 6", "Pack of 12")))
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
        groups = listOf(
            VariantGroup("Size", listOf("38", "39", "40", "41", "42", "43")),
            colorsBasic
        )
    ),
    VariantRule(
        keywords = listOf(" áo ", " quần ", " váy ", " đầm ", "shirt", "jeans", "dress", "hoodie", "jacket", "polo"),
        groups = listOf(
            VariantGroup("Size", listOf("S", "M", "L", "XL")),
            colorsBasic
        )
    ),
    VariantRule(
        keywords = listOf(
            "điện thoại", "smartphone", "iphone", "galaxy", "redmi", "poco",
            "phone", "laptop", "macbook", "máy tính bảng", "tablet", "ipad"
        ),
        groups = listOf(
            colorsTech,
            VariantGroup("Storage", listOf("64GB", "128GB", "256GB", "512GB"))
        )
    )
)

/**
 * Lấy danh sách nhóm phân loại cho sản phẩm.
 * Thứ tự ưu tiên: dòng "variants:" trong description -> suy diễn theo tên -> preset theo categoryId.
 * [resolvedName] là tên đã resolve (xem Products.displayName()).
 */
fun Products.variantGroups(resolvedName: String = name): List<VariantGroup> {
    parseVariantTag(description)?.let { parsed ->
        if (parsed.isNotEmpty()) return parsed
    }

    val text = " ${resolvedName.lowercase()} ${description.lowercase()} "
    variantRules
        .firstOrNull { rule -> rule.keywords.any { text.contains(it) } }
        ?.let { return it.groups }

    categoryId?.let { id ->
        categoryVariantPresets[id]?.let { return it }
    }

    return emptyList()
}

/** Mô tả ngắn, đã bỏ dòng "variants:" để không hiện ra cho người dùng. */
fun Products.shortDescription(): String =
    description
        .lines()
        .filterNot { it.trim().startsWith(VARIANT_TAG, ignoreCase = true) }
        .joinToString("\n")
        .trim()

/**
 * Chuỗi phân loại thô (phần sau "variants:") để đưa vào ô nhập khi Admin sửa sản phẩm,
 * ví dụ "Size=S,M,L;Color=Black,White". Rỗng nếu sản phẩm không có dòng "variants:".
 */
fun variantsInputOf(description: String): String {
    val line = description.lines()
        .firstOrNull { it.trim().startsWith(VARIANT_TAG, ignoreCase = true) }
        ?: return ""
    return line.trim().substring(VARIANT_TAG.length).trim()
}

/**
 * Chuẩn hóa chuỗi Admin nhập, ví dụ "Size: S, M, L; Màu = Đen, Trắng"
 * thành "Size=S,M,L;Màu=Đen,Trắng". Trả về null nếu không có nhóm hợp lệ nào.
 * Chấp nhận "=" hoặc ":" giữa tên nhóm và các lựa chọn, ";" hoặc xuống dòng giữa các nhóm.
 */
fun normalizeVariantsInput(raw: String): String? {
    val groups = raw.split(';', '\n').mapNotNull { part ->
        val sepIndex = part.indexOfFirst { it == '=' || it == ':' }
        if (sepIndex <= 0) return@mapNotNull null
        val groupName = part.substring(0, sepIndex).trim()
        val options = part.substring(sepIndex + 1)
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        if (groupName.isEmpty() || options.isEmpty()) null else groupName to options
    }
    if (groups.isEmpty()) return null
    return groups.joinToString(";") { (groupName, options) ->
        "$groupName=${options.joinToString(",")}"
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

/** Parse "variants: Size=S,M,L;Color=Black,White" */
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
            val options = pieces[1].split(',').map { it.trim() }.filter { it.isNotEmpty() }
            if (groupName.isEmpty() || options.isEmpty()) null else VariantGroup(groupName, options)
        }
}
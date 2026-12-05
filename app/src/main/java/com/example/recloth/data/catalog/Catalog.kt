package com.example.recloth.data.catalog

import android.content.res.AssetManager
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.recloth.R
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap

enum class Category(
    val assetFile: String,
    @StringRes val label: Int,
    @DrawableRes val image: Int,
) {
    Shirts("shirts.json", R.string.category_shirts, R.drawable.category_shirts),
    TShirts("tshirts.json", R.string.category_tshirts, R.drawable.category_tshirts),
    Jackets("jackets.json", R.string.category_jackets, R.drawable.category_jackets),
    Jeans("jeans.json", R.string.category_jeans, R.drawable.category_jeans),
    Pants("pants.json", R.string.category_pants, R.drawable.category_pants),
    Shoes("shoes.json", R.string.category_shoes, R.drawable.category_shoes),
    Sarees("sarees.json", R.string.category_sarees, R.drawable.category_sarees),
    Salwaar("salwaar.json", R.string.category_salwaar, R.drawable.category_salwaar);

    companion object {
        val Default = Shirts
        fun fromName(name: String?): Category? = entries.firstOrNull { it.name == name }
    }
}

/** A store item, priced in Green Points. */
data class Product(
    val id: String,
    val brand: String,
    val imageUrl: String,
    val points: Int,
)

/** Raw shape of the bundled JSON files. Every field is optional because the data is scraped. */
@Serializable
internal data class ProductDto(
    @SerialName("names") val brand: String? = null,
    @SerialName("images") val imageUrl: String? = null,
    @SerialName("prices") val price: String? = null,
)

object CatalogParser {
    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Parses a category file, dropping entries that can't be shown (no brand, image or price)
     * and duplicates, so every [Product.id] in the result is unique and safe as a list key.
     */
    fun parse(text: String): List<Product> =
        json.decodeFromString<List<ProductDto>>(text)
            .mapNotNull { it.toProductOrNull() }
            .distinctBy { it.id }

    /** "Rs. 1,299" -> 1299. Returns null when there is no usable number. */
    fun parsePoints(price: String?): Int? =
        price?.filter(Char::isDigit)?.takeIf { it.isNotEmpty() && it.length <= 9 }?.toInt()

    private fun ProductDto.toProductOrNull(): Product? {
        val brand = brand?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val imageUrl = imageUrl?.trim()?.takeIf { it.startsWith("https://") } ?: return null
        val points = parsePoints(price) ?: return null
        return Product(id = "$brand|$imageUrl", brand = brand, imageUrl = imageUrl, points = points)
    }
}

fun interface ProductSource {
    suspend fun products(category: Category): List<Product>
}

/** Loads products from the bundled assets off the main thread and keeps them in memory. */
class AssetCatalogRepository(
    private val assets: AssetManager,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ProductSource {
    private val cache = ConcurrentHashMap<Category, List<Product>>()

    override suspend fun products(category: Category): List<Product> =
        cache[category] ?: withContext(ioDispatcher) {
            assets.open(category.assetFile).bufferedReader().use { CatalogParser.parse(it.readText()) }
        }.also { cache[category] = it }
}

package com.example.data.remote

import com.example.data.local.FoodItemEntity
import com.example.data.local.FoodSource
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface OpenFoodFactsService {
    @GET("api/v2/product/{barcode}")
    suspend fun getProductByBarcode(
        @Path("barcode") barcode: String,
        @Query("fields") fields: String = "code,product_name,brands,serving_size,serving_quantity,nutriments"
    ): ResponseBody

    @GET("api/v2/search")
    suspend fun searchProducts(
        @Query("search_terms") query: String,
        @Query("page_size") pageSize: Int = 20,
        @Query("fields") fields: String = "code,product_name,brands,serving_size,serving_quantity,nutriments"
    ): ResponseBody
}

object OpenFoodFactsClient {
    private const val BASE_URL = "https://world.openfoodfacts.org/"

    val service: OpenFoodFactsService by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "FloorGain155-Android/1.0 (fitness-nutrition-tracker)")
                    .build()
                chain.proceed(req)
            }
            .build()

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .build()
            .create(OpenFoodFactsService::class.java)
    }

    fun parseProductJson(rawJson: String, fallbackBarcode: String? = null): FoodItemEntity? {
        val root = JSONObject(rawJson)
        if (root.optInt("status", 0) != 1) return null
        val product = root.optJSONObject("product") ?: return null
        return mapProductObject(product, fallbackBarcode)
    }

    fun parseSearchJson(rawJson: String): List<FoodItemEntity> {
        val root = JSONObject(rawJson)
        val products = root.optJSONArray("products") ?: return emptyList()
        val list = mutableListOf<FoodItemEntity>()
        for (i in 0 until products.length()) {
            val obj = products.optJSONObject(i) ?: continue
            mapProductObject(obj)?.let { list.add(it) }
        }
        return list
    }

    private fun mapProductObject(product: JSONObject, fallbackBarcode: String? = null): FoodItemEntity? {
        val name = product.optString("product_name", "").trim()
        if (name.isBlank()) return null
        val code = product.optString("code", fallbackBarcode.orEmpty()).trim().ifBlank { null }
        val brand = product.optString("brands", "").trim()
        val nutriments = product.optJSONObject("nutriments") ?: return null

        val hasServing = nutriments.has("energy-kcal_serving") && safeDouble(nutriments, "energy-kcal_serving") > 0
        val suffix = if (hasServing) "_serving" else "_100g"
        val servingLabel = if (hasServing) {
            product.optString("serving_size", "").trim().ifBlank { "1 serving" }
        } else {
            "100g"
        }
        val servingSizeG = product.optDouble("serving_quantity", 100.0).takeIf { !it.isNaN() && it > 0 } ?: 100.0

        val calories = safeDouble(nutriments, "energy-kcal$suffix").let {
            if (it > 0) it else safeDouble(nutriments, "energy-kcal_100g")
        }
        // Convert sodium/salt safely: Open Food Facts stores sodium in g per 100g/serving
        val sodiumMg = safeDouble(nutriments, "sodium$suffix").let { sodG ->
            if (sodG > 0) sodG * 1000.0 else safeDouble(nutriments, "salt$suffix") * 400.0
        }
        val calciumMg = safeDouble(nutriments, "calcium$suffix") * 1000.0
        val ironMg = safeDouble(nutriments, "iron$suffix") * 1000.0
        val vitCMg = safeDouble(nutriments, "vitamin-c$suffix") * 1000.0
        val vitDMcg = safeDouble(nutriments, "vitamin-d$suffix") * 1_000_000.0
        val potassiumMg = safeDouble(nutriments, "potassium$suffix") * 1000.0
        val magnesiumMg = safeDouble(nutriments, "magnesium$suffix") * 1000.0

        val id = code?.let { "off_$it" } ?: "off_${name.lowercase().hashCode()}"
        return FoodItemEntity(
            id = id,
            barcode = code,
            name = name,
            brand = brand,
            source = FoodSource.OPEN_FOOD_FACTS.name,
            servingLabel = servingLabel,
            servingSizeG = servingSizeG,
            calories = calories,
            proteinG = safeDouble(nutriments, "proteins$suffix"),
            carbsG = safeDouble(nutriments, "carbohydrates$suffix"),
            fatG = safeDouble(nutriments, "fat$suffix"),
            fiberG = safeDouble(nutriments, "fiber$suffix"),
            sugarG = safeDouble(nutriments, "sugars$suffix"),
            sodiumMg = sodiumMg.coerceAtLeast(0.0),
            calciumMg = calciumMg.coerceAtLeast(0.0),
            ironMg = ironMg.coerceAtLeast(0.0),
            vitaminCMg = vitCMg.coerceAtLeast(0.0),
            vitaminDMcg = vitDMcg.coerceAtLeast(0.0),
            potassiumMg = potassiumMg.coerceAtLeast(0.0),
            magnesiumMg = magnesiumMg.coerceAtLeast(0.0)
        )
    }

    private fun safeDouble(obj: JSONObject, key: String): Double {
        if (!obj.has(key) || obj.isNull(key)) return 0.0
        val raw = obj.opt(key)
        return when (raw) {
            is Number -> raw.toDouble().takeIf { it.isFinite() && it >= 0 } ?: 0.0
            is String -> raw.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 } ?: 0.0
            else -> 0.0
        }
    }
}

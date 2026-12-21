package com.buildose.android.data

import com.apollographql.apollo.ApolloClient
import com.apollographql.apollo.api.Optional
import com.buildose.android.graphql.AddProjectSkuMutation
import com.buildose.android.graphql.GetCatalogFiltersQuery
import com.buildose.android.graphql.GetFavoriteProductsQuery
import com.buildose.android.graphql.GetProductDetailQuery
import com.buildose.android.graphql.GetProductsByIdsQuery
import com.buildose.android.graphql.GetProductsQuery
import com.buildose.android.graphql.GetProductsSearchQuery
import com.buildose.android.graphql.ToggleFavoriteProductMutation
import com.buildose.android.graphql.type.AddProjectSkuInput
import com.buildose.android.graphql.type.BrandStatusEnum
import com.buildose.android.graphql.type.DealerStatusEnum
import com.buildose.android.graphql.type.ProductSortEnum
import com.buildose.android.graphql.type.ToggleFavoriteProductInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import java.util.concurrent.ConcurrentHashMap

data class CatalogFiltersData(
  val categories: List<CatalogCategory>,
  val brands: List<BrandSummary>,
  val dealers: List<ProductDealerItem> = emptyList(),
)

data class CatalogSearchResult(
  val products: List<ProductItem>,
  val totalCount: Int,
  val hasNextPage: Boolean,
  val endCursor: String?,
)

private data class SearchCacheKey(
  val categoryId: String?,
  val brandId: String?,
  val search: String?,
  val sortBy: ProductSortOption,
  val after: String?,
)

class CatalogRepository(
  private val apolloClient: ApolloClient,
) {
  @Volatile
  private var cachedFilters: CatalogFiltersData? = null
  private val searchCache = ConcurrentHashMap<SearchCacheKey, CatalogSearchResult>()
  private val productSummaryCache = ConcurrentHashMap<String, ProductItem>()

  fun getCachedFilters(): CatalogFiltersData? = cachedFilters

  fun getCachedProduct(productId: String): ProductItem? = productSummaryCache[productId]

  fun getCachedSearch(
    categoryId: String? = null,
    brandId: String? = null,
    search: String? = null,
    sortBy: ProductSortOption = ProductSortOption.RELEVANCE,
    after: String? = null,
  ): CatalogSearchResult? {
    val key = SearchCacheKey(
      categoryId = categoryId,
      brandId = brandId,
      search = search?.trim()?.takeIf { it.isNotBlank() },
      sortBy = sortBy,
      after = after,
    )
    return searchCache[key]
  }

  suspend fun getCatalogFilters(forceRefresh: Boolean = false): Result<CatalogFiltersData> {
    if (!forceRefresh) {
      cachedFilters?.let { return Result.Success(it) }
    }
    return try {
      val response = apolloClient.query(GetCatalogFiltersQuery()).execute()
      if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val data = response.data
        val categories = data?.categories?.map { root ->
          CatalogCategory(
            id = root.id,
            name = root.name,
            slug = root.slug,
            isRoot = true,
            description = null,
            imageUrl = root.imageUrl,
            children = root.childCategories.map { child ->
              CatalogCategory(
                id = child.id,
                name = child.name,
                slug = child.slug,
                isRoot = false,
                description = null,
                imageUrl = child.imageUrl,
              )
            },
          )
        } ?: emptyList()

        val brands = data?.brands?.map {
          BrandSummary(
            id = it.id,
            name = it.name,
            slug = it.slug,
            tagline = it.description?.takeIf { d -> d.isNotBlank() } ?: "Verified manufacturer",
            isVerified = it.status == BrandStatusEnum.APPROVED,
            logoUrl = it.logoUrl ?: it.coverImageUrl,
          )
        } ?: emptyList()

        val dealers = data?.dealers
          ?.filter { it.status == DealerStatusEnum.APPROVED }
          ?.map {
            ProductDealerItem(
              id = it.id,
              name = it.name,
              city = it.city.orEmpty(),
              state = it.state.orEmpty(),
              brandNames = it.brands.map { b -> b.name },
            )
          } ?: emptyList()

        val result = CatalogFiltersData(categories = categories, brands = brands, dealers = dealers)
        cachedFilters = result
        Result.Success(result)
      }
    } catch (e: Exception) {
      cachedFilters?.let { Result.Success(it) } ?: Result.Failure(e)
    }
  }

  suspend fun searchProducts(
    categoryId: String? = null,
    brandId: String? = null,
    search: String? = null,
    sortBy: ProductSortOption = ProductSortOption.RELEVANCE,
    featuredOnly: Boolean = false,
    first: Int = 30,
    after: String? = null,
  ): Result<CatalogSearchResult> {
    val cleanSearch = search?.trim()?.takeIf { it.isNotBlank() }
    val gqlSort = when (sortBy) {
      ProductSortOption.RELEVANCE -> ProductSortEnum.RELEVANCE
      ProductSortOption.FEATURED -> ProductSortEnum.FEATURED
      ProductSortOption.NEWEST -> ProductSortEnum.NEWEST
      ProductSortOption.PRICE_ASC -> ProductSortEnum.PRICE_ASC
      ProductSortOption.PRICE_DESC -> ProductSortEnum.PRICE_DESC
    }
    return try {
      val query = GetProductsSearchQuery(
        categoryId = Optional.presentIfNotNull(categoryId),
        brandId = Optional.presentIfNotNull(brandId),
        search = Optional.presentIfNotNull(cleanSearch),
        featured = Optional.presentIfNotNull(if (featuredOnly) true else null),
        sortBy = Optional.present(gqlSort),
        first = Optional.present(first),
        after = Optional.presentIfNotNull(after),
      )
      val response = apolloClient.query(query).execute()
      if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val conn = response.data?.productsSearch
        val items = withContext(Dispatchers.Default) {
          conn?.nodes?.map { it.toProductItem() } ?: emptyList()
        }
        items.forEach { productSummaryCache[it.id] = it }
        val result = CatalogSearchResult(
          products = items,
          totalCount = items.size,
          hasNextPage = conn?.pageInfo?.hasNextPage ?: false,
          endCursor = conn?.pageInfo?.endCursor,
        )
        if (!featuredOnly) {
          searchCache[SearchCacheKey(categoryId, brandId, cleanSearch, sortBy, after)] = result
        }
        Result.Success(result)
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }

  suspend fun getProducts(
    categoryId: String? = null,
    brandId: String? = null,
    search: String? = null,
  ): Result<List<ProductItem>> {
    val searchRes = searchProducts(
      categoryId = categoryId,
      brandId = brandId,
      search = search,
    )
    if (searchRes is Result.Success) {
      return Result.Success(searchRes.data.products)
    }
    return try {
      val query = GetProductsQuery(
        categoryId = Optional.presentIfNotNull(categoryId),
        brandId = Optional.presentIfNotNull(brandId),
        search = Optional.presentIfNotNull(search?.takeIf { it.isNotBlank() }),
        first = Optional.present(30),
      )
      val response = apolloClient.query(query).execute()
      if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val items = withContext(Dispatchers.Default) {
          response.data?.products?.nodes?.map { it.toProductItem() } ?: emptyList()
        }
        items.forEach { productSummaryCache[it.id] = it }
        Result.Success(items)
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }

  suspend fun getProductDetail(productId: String): Result<ProductItem> {
    return try {
      val response = apolloClient.query(GetProductDetailQuery(id = productId)).execute()
      if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val product = response.data?.product
          ?: return Result.Failure(Exception("Product not found"))
        val item = product.toProductItem()
        productSummaryCache[item.id] = item
        Result.Success(item)
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }

  suspend fun getProductsByIds(ids: List<String>): Result<List<ProductItem>> {
    if (ids.isEmpty()) return Result.Success(emptyList())
    return try {
      val all = mutableListOf<ProductItem>()
      var after: String? = null
      do {
        val query = GetProductsByIdsQuery(
          ids = ids,
          first = Optional.present(100),
          after = Optional.presentIfNotNull(after),
        )
        val response = apolloClient.query(query).execute()
        if (response.hasErrors()) {
          return Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
        }
        val conn = response.data?.productsByIds ?: break
        val page = conn.nodes.map { it.toProductItem() }
        all += page
        page.forEach { productSummaryCache[it.id] = it }
        after = conn.pageInfo.endCursor?.takeIf { conn.pageInfo.hasNextPage }
      } while (after != null)
      Result.Success(all)
    } catch (e: Exception) {
      val cached = ids.mapNotNull { productSummaryCache[it] }
      if (cached.isNotEmpty()) Result.Success(cached) else Result.Failure(e)
    }
  }

  suspend fun getFavoriteProductIds(): Result<Set<String>> {
    return try {
      val ids = mutableSetOf<String>()
      var after: String? = null
      do {
        val query = GetFavoriteProductsQuery(
          first = Optional.present(100),
          after = Optional.presentIfNotNull(after),
        )
        val response = apolloClient.query(query).execute()
        if (response.hasErrors()) {
          return Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
        }
        val conn = response.data?.favoriteProducts ?: break
        ids += conn.nodes.map { it.id }
        after = conn.pageInfo.endCursor?.takeIf { conn.pageInfo.hasNextPage }
      } while (after != null)
      Result.Success(ids)
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }

  suspend fun toggleFavoriteProduct(productId: String): Result<Boolean> {
    return try {
      val response = apolloClient.mutation(
        ToggleFavoriteProductMutation(input = ToggleFavoriteProductInput(productId = productId)),
      ).execute()
      if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val payload = response.data?.toggleFavoriteProduct
        val errors = payload?.errors.orEmpty()
        if (errors.isNotEmpty()) {
          Result.Failure(Exception(errors.joinToString(", ")))
        } else {
          Result.Success(payload?.favorited ?: false)
        }
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }

  suspend fun addProjectSku(
    projectId: String,
    productSkuId: String,
    quantity: String,
    @Suppress("UNUSED_PARAMETER") unit: String,
    notes: String? = null,
  ): Result<String> {
    return try {
      val qtyInt = quantity.toDoubleOrNull()?.toInt()?.coerceAtLeast(1) ?: 1
      val input = AddProjectSkuInput(
        projectId = projectId,
        productSkuId = productSkuId,
        quantity = qtyInt,
        note = Optional.presentIfNotNull(notes?.takeIf { it.isNotBlank() }),
      )
      val response = apolloClient.mutation(AddProjectSkuMutation(input = input)).execute()
      if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val payload = response.data?.addProjectSku
        val errors = payload?.errors.orEmpty()
        if (errors.isNotEmpty()) {
          Result.Failure(Exception(errors.joinToString(", ")))
        } else {
          Result.Success(payload?.projectSku?.id.orEmpty())
        }
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }
}

private fun formatSkuPrice(effectivePrice: String?, basePrice: String?, currency: String = "INR"): String {
  val raw = effectivePrice?.toDoubleOrNull()?.takeIf { it > 0.0 }
    ?: basePrice?.toDoubleOrNull()?.takeIf { it > 0.0 }
    ?: return "Quote on request"
  val clean = if (raw % 1.0 == 0.0) raw.toLong().toString() else raw.toString()
  return formatCurrencyAmount(currency, clean)
}

private fun GetProductsQuery.Node.toProductItem(): ProductItem {
  val primaryCategory = categories.firstOrNull()
  val skuOptions = skus.map { sku ->
    ProductSkuOption(
      id = sku.id,
      skuCode = sku.skuCode,
      name = sku.skuCode,
      variantLabel = sku.skuCode,
      pricePerUnit = formatSkuPrice(sku.effectivePrice, sku.basePrice, sku.currency),
      unit = sku.unitOfMeasure,
      isAvailable = sku.available,
      swatchColorHex = sku.swatchColorHex,
    )
  }
  val primarySku = skuOptions.firstOrNull()
  return ProductItem(
    id = id,
    name = name,
    brandName = brand.name,
    categoryId = primaryCategory?.id,
    categoryName = primaryCategory?.name ?: "Materials",
    shortDescription = shortDescription?.takeIf { it.isNotBlank() }
      ?: tagline?.takeIf { it.isNotBlank() }
      ?: description?.takeIf { it.isNotBlank() }
      ?: brand.name,
    startingPrice = primarySku?.pricePerUnit ?: "Quote on request",
    unit = primarySku?.unit ?: "unit",
    isAvailable = isAvailable,
    isFeatured = skuOptions.size > 1,
    skus = skuOptions,
    specifications = specifications.take(4).map { spec ->
      ProductSpecItem(
        name = spec.specAttribute.label?.takeIf { it.isNotBlank() } ?: spec.specAttribute.name,
        value = spec.value,
        unit = spec.unit,
      )
    },
    imageUrls = images.mapNotNull { it.thumbnailUrl?.takeIf { u -> u.isNotBlank() } },
    isFavorited = isFavorited,
    tagline = tagline,
  )
}

private fun GetProductsSearchQuery.Node.toProductItem(): ProductItem {
  val primaryCategory = categories.firstOrNull()
  val skuOptions = skus.map { sku ->
    ProductSkuOption(
      id = sku.id,
      skuCode = sku.skuCode,
      name = sku.skuCode,
      variantLabel = sku.skuCode,
      pricePerUnit = formatSkuPrice(sku.effectivePrice, sku.basePrice, sku.currency),
      unit = sku.unitOfMeasure,
      isAvailable = sku.available,
      swatchColorHex = sku.swatchColorHex,
    )
  }
  val primarySku = skuOptions.firstOrNull()
  return ProductItem(
    id = id,
    name = name,
    brandName = brand.name,
    categoryId = primaryCategory?.id,
    categoryName = primaryCategory?.name ?: "Materials",
    shortDescription = shortDescription?.takeIf { it.isNotBlank() }
      ?: tagline?.takeIf { it.isNotBlank() }
      ?: description?.takeIf { it.isNotBlank() }
      ?: brand.name,
    startingPrice = primarySku?.pricePerUnit ?: "Quote on request",
    unit = primarySku?.unit ?: "unit",
    isAvailable = isAvailable,
    isFeatured = skuOptions.size > 1,
    skus = skuOptions,
    specifications = specifications.take(4).map { spec ->
      ProductSpecItem(
        name = spec.specAttribute.label?.takeIf { it.isNotBlank() } ?: spec.specAttribute.name,
        value = spec.value,
        unit = spec.unit,
      )
    },
    imageUrls = images.mapNotNull { it.thumbnailUrl?.takeIf { u -> u.isNotBlank() } },
    isFavorited = isFavorited,
    tagline = tagline,
  )
}

private fun GetProductsByIdsQuery.Node.toProductItem(): ProductItem {
  val primaryCategory = categories.firstOrNull()
  val skuOptions = skus.map { sku ->
    ProductSkuOption(
      id = sku.id,
      skuCode = sku.skuCode,
      name = sku.skuCode,
      variantLabel = sku.skuCode,
      pricePerUnit = formatSkuPrice(sku.effectivePrice, sku.basePrice, sku.currency),
      unit = sku.unitOfMeasure,
      isAvailable = sku.available,
      swatchColorHex = sku.swatchColorHex,
    )
  }
  val primarySku = skuOptions.firstOrNull()
  return ProductItem(
    id = id,
    name = name,
    brandName = brand.name,
    categoryId = primaryCategory?.id,
    categoryName = primaryCategory?.name ?: "Materials",
    shortDescription = shortDescription?.takeIf { it.isNotBlank() }
      ?: tagline?.takeIf { it.isNotBlank() }
      ?: description?.takeIf { it.isNotBlank() }
      ?: brand.name,
    startingPrice = primarySku?.pricePerUnit ?: "Quote on request",
    unit = primarySku?.unit ?: "unit",
    isAvailable = isAvailable,
    isFeatured = skuOptions.size > 1,
    skus = skuOptions,
    specifications = specifications.take(4).map { spec ->
      ProductSpecItem(
        name = spec.specAttribute.label?.takeIf { it.isNotBlank() } ?: spec.specAttribute.name,
        value = spec.value,
        unit = spec.unit,
      )
    },
    imageUrls = images.mapNotNull { it.thumbnailUrl?.takeIf { u -> u.isNotBlank() } },
    isFavorited = isFavorited,
    tagline = tagline,
  )
}

private fun formatJsonScalarValue(element: JsonElement): String {
  val primitive = element as? JsonPrimitive ?: return element.toString()
  if (!primitive.isString) {
    primitive.doubleOrNull?.let { d ->
      return if (d % 1.0 == 0.0) d.toLong().toString() else primitive.content
    }
  }
  return primitive.content
}

private fun parseSpecOverrides(rawJson: String?): Map<String, String> {
  if (rawJson.isNullOrBlank()) return emptyMap()
  return runCatching {
    val obj = Json.parseToJsonElement(rawJson) as? JsonObject ?: return emptyMap()
    buildMap {
      for ((key, value) in obj) {
        if (value !is JsonNull) {
          val text = formatJsonScalarValue(value).trim()
          if (text.isNotEmpty()) put(key, text)
        }
      }
    }
  }.getOrDefault(emptyMap())
}

private fun GetProductDetailQuery.Product.toProductItem(): ProductItem {
  val primaryCategory = categories.firstOrNull()
  val skuOptions = skus.map { sku ->
    val variantLabel = sku.variants
      .mapNotNull { variant ->
        variant.displayValue.takeIf { it.isNotBlank() } ?: variant.variantValue.takeIf { it.isNotBlank() }
      }
      .distinct()
      .joinToString(" · ")
      .ifBlank { sku.skuCode }
    val variantName = sku.variants
      .mapNotNull { it.displayName.takeIf { n -> n.isNotBlank() } }
      .distinct()
      .joinToString(" · ")
      .ifBlank { variantLabel }
    val variantSpecs = sku.variants.mapNotNull { variant ->
      val attrName = variant.specAttribute?.label?.takeIf { it.isNotBlank() }
        ?: variant.specAttribute?.name?.takeIf { it.isNotBlank() }
        ?: variant.variantType.takeIf { it.isNotBlank() }
        ?: return@mapNotNull null
      val attrValue = variant.specValue?.takeIf { it.isNotBlank() }
        ?: variant.displayValue.takeIf { it.isNotBlank() }
        ?: variant.variantValue.takeIf { it.isNotBlank() }
        ?: return@mapNotNull null
      ProductSpecItem(
        name = attrName,
        value = attrValue,
        key = variant.specAttribute?.key,
      )
    }
    val skuImages = sku.images
      .mapNotNull { img -> img.url?.takeIf { it.isNotBlank() } ?: img.thumbnailUrl?.takeIf { it.isNotBlank() } }
      .distinct()

    ProductSkuOption(
      id = sku.id,
      skuCode = sku.skuCode,
      name = variantName,
      variantLabel = variantLabel,
      pricePerUnit = formatSkuPrice(sku.effectivePrice ?: sku.salePrice, sku.basePrice, sku.currency),
      unit = sku.unitOfMeasure,
      isAvailable = sku.available,
      swatchColorHex = sku.swatchColorHex,
      imageUrls = skuImages,
      specOverrides = parseSpecOverrides(sku.specOverrides),
      variantSpecs = variantSpecs,
    )
  }
  val primarySku = skuOptions.firstOrNull()
  val productImages = images
    .mapNotNull { it.url?.takeIf { u -> u.isNotBlank() } ?: it.thumbnailUrl?.takeIf { u -> u.isNotBlank() } }
    .distinct()
  return ProductItem(
    id = id,
    name = name,
    brandName = brand.name,
    categoryId = primaryCategory?.id,
    categoryName = primaryCategory?.name ?: "Materials",
    shortDescription = shortDescription?.takeIf { it.isNotBlank() }
      ?: tagline?.takeIf { it.isNotBlank() }
      ?: description?.takeIf { it.isNotBlank() }
      ?: brand.name,
    startingPrice = primarySku?.pricePerUnit ?: "Quote on request",
    unit = primarySku?.unit ?: "unit",
    isAvailable = isAvailable,
    isFeatured = skuOptions.size > 1,
    skus = skuOptions,
    specifications = specifications.map { spec ->
      ProductSpecItem(
        name = spec.specAttribute.label?.takeIf { it.isNotBlank() } ?: spec.specAttribute.name,
        value = spec.value,
        unit = spec.unit,
        key = spec.specAttribute.key,
      )
    },
    dealers = brand.dealers.map { dealer ->
      ProductDealerItem(
        id = dealer.id,
        name = dealer.name,
        city = dealer.city.orEmpty(),
        state = dealer.state.orEmpty(),
      )
    },
    imageUrls = productImages,
    documents = documents.mapNotNull { doc ->
      val url = doc.url ?: return@mapNotNull null
      ProductAttachment(
        id = doc.id,
        name = doc.name,
        contentType = doc.contentType,
        byteSize = doc.byteSize,
        url = url,
        previewUrl = doc.thumbnailUrl,
      )
    },
    isFavorited = isFavorited,
    tagline = tagline,
  )
}

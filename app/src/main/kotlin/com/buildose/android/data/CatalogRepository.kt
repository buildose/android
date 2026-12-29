package com.buildose.android.data

import com.apollographql.apollo.ApolloClient
import com.apollographql.apollo.api.Optional
import com.buildose.android.graphql.AddProductToBoardMutation
import com.buildose.android.graphql.AddProjectSkuMutation
import com.buildose.android.graphql.CreateIdeaBoardMutation
import com.buildose.android.graphql.DeleteIdeaBoardMutation
import com.buildose.android.graphql.GetBrandDetailQuery
import com.buildose.android.graphql.GetCatalogFacetsQuery
import com.buildose.android.graphql.GetCatalogFiltersQuery
import com.buildose.android.graphql.GetFavoriteProductsQuery
import com.buildose.android.graphql.GetForYouQuery
import com.buildose.android.graphql.GetHomeDiscoveryQuery
import com.buildose.android.graphql.GetIdeaBoardsQuery
import com.buildose.android.graphql.GetProductDetailQuery
import com.buildose.android.graphql.GetProductsByIdsQuery
import com.buildose.android.graphql.GetProductsQuery
import com.buildose.android.graphql.GetProductsSearchQuery
import com.buildose.android.graphql.GetRelatedProductsQuery
import com.buildose.android.graphql.RemoveProductFromBoardMutation
import com.buildose.android.graphql.RenameIdeaBoardMutation
import com.buildose.android.graphql.ToggleFavoriteProductMutation
import com.buildose.android.graphql.type.AddProductToBoardInput
import com.buildose.android.graphql.type.AddProjectSkuInput
import com.buildose.android.graphql.type.BrandStatusEnum
import com.buildose.android.graphql.type.CreateIdeaBoardInput
import com.buildose.android.graphql.type.DealerStatusEnum
import com.buildose.android.graphql.type.DeleteIdeaBoardInput
import com.buildose.android.graphql.type.ProductSortEnum
import com.buildose.android.graphql.type.RelatedProductModeEnum
import com.buildose.android.graphql.type.RemoveProductFromBoardInput
import com.buildose.android.graphql.type.RenameIdeaBoardInput
import com.buildose.android.graphql.type.SpecFilterInput
import com.buildose.android.graphql.type.ToggleFavoriteProductInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import android.util.LruCache
import kotlinx.serialization.json.doubleOrNull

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
  val specFilters: Map<String, List<String>>,
  val swatchColors: List<String>,
  val after: String?,
)

class CatalogRepository(
  private val apolloClient: ApolloClient,
) {
  @Volatile
  private var cachedFilters: CatalogFiltersData? = null
  private val searchCache = LruCache<SearchCacheKey, CatalogSearchResult>(MAX_SEARCH_CACHE_ENTRIES)
  private val productSummaryCache = LruCache<String, ProductItem>(MAX_PRODUCT_CACHE_ENTRIES)

  fun trimCaches() {
    searchCache.trimToSize(MAX_SEARCH_CACHE_ENTRIES / 2)
    productSummaryCache.trimToSize(MAX_PRODUCT_CACHE_ENTRIES / 2)
  }

  fun clearCaches() {
    cachedFilters = null
    searchCache.evictAll()
    productSummaryCache.evictAll()
  }

  companion object {
    private const val MAX_SEARCH_CACHE_ENTRIES = 20
    private const val MAX_PRODUCT_CACHE_ENTRIES = 150
  }

  fun getCachedFilters(): CatalogFiltersData? = cachedFilters

  fun getCachedProduct(productId: String): ProductItem? = productSummaryCache[productId]

  fun getCachedBrandSummary(brandId: String): BrandSummary? =
    cachedFilters?.brands?.firstOrNull { it.id == brandId }

  suspend fun getBrandDetail(
    brandId: String,
    first: Int = 30,
    after: String? = null,
  ): Result<BrandDetailData> {
    return try {
      val response = apolloClient.query(
        GetBrandDetailQuery(
          id = brandId,
          first = Optional.present(first),
          after = Optional.presentIfNotNull(after),
        ),
      ).execute()
      if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val brand = response.data?.brand
          ?: return Result.Failure(Exception("Brand not found"))
        val items = withContext(Dispatchers.Default) {
          brand.products.nodes.map { it.toProductItem() }
        }
        items.forEach { productSummaryCache.put(it.id, it) }
        Result.Success(
          BrandDetailData(
            id = brand.id,
            name = brand.name,
            slug = brand.slug,
            description = brand.description?.takeIf { it.isNotBlank() },
            isVerified = brand.status == BrandStatusEnum.APPROVED,
            logoUrl = brand.logoUrl?.takeIf { it.isNotBlank() },
            coverImageUrl = brand.coverImageUrl?.takeIf { it.isNotBlank() },
            website = brand.website?.takeIf { it.isNotBlank() },
            dealers = brand.dealers
              .filter { it.status == DealerStatusEnum.APPROVED }
              .map { d ->
                ProductDealerItem(
                  id = d.id,
                  name = d.name,
                  city = d.city.orEmpty(),
                  state = d.state.orEmpty(),
                )
              },
            products = items,
            hasNextPage = brand.products.pageInfo.hasNextPage,
            endCursor = brand.products.pageInfo.endCursor,
          ),
        )
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }

  fun getCachedSearch(
    categoryId: String? = null,
    brandId: String? = null,
    search: String? = null,
    sortBy: ProductSortOption = ProductSortOption.RELEVANCE,
    specFilters: Map<String, List<String>> = emptyMap(),
    swatchColors: List<String> = emptyList(),
    after: String? = null,
  ): CatalogSearchResult? {
    val key = SearchCacheKey(
      categoryId = categoryId,
      brandId = brandId,
      search = search?.trim()?.takeIf { it.isNotBlank() },
      sortBy = sortBy,
      specFilters = specFilters.filterValues { it.isNotEmpty() },
      swatchColors = swatchColors.sorted(),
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

  suspend fun getHomeDiscovery(): Result<HomeDiscoveryData> {
    return try {
      val response = apolloClient.query(GetHomeDiscoveryQuery()).execute()
      if (response.exception != null) {
        Result.Failure(response.exception!!)
      } else if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val data = response.data
        val collections = data?.styleCollections.orEmpty().map { raw ->
          StyleCollectionItem(
            id = raw.id,
            name = raw.name,
            description = raw.description,
            coverImageUrl = raw.coverImageUrl,
            brandName = raw.brand.name,
            brandId = raw.brand.id,
          )
        }
        val topics = data?.topics.orEmpty().map { raw ->
          TopicItem(
            id = raw.id,
            title = raw.title,
            slug = raw.slug,
            axis = raw.axis,
            coverImageUrl = raw.coverImageUrl,
          )
        }
        val videos = data?.brandVideos.orEmpty().map { raw ->
          BrandVideoItem(
            id = raw.id,
            title = raw.title,
            videoType = raw.videoType,
            youtubeUrl = raw.youtubeUrl,
            brandName = raw.brand.name,
          )
        }
        val events = data?.upcomingEvents.orEmpty().map { raw ->
          EventItem(
            id = raw.id,
            title = raw.title,
            slug = raw.slug,
            description = raw.description,
            location = raw.location,
            eventUrl = raw.eventUrl,
            coverImageUrl = raw.coverImageUrl,
            startsAtLabel = raw.startsAt.toString().substringBefore("T"),
          )
        }
        val competitions = data?.activeCompetitions.orEmpty().map { raw ->
          CompetitionItem(
            id = raw.id,
            title = raw.title,
            slug = raw.slug,
            description = raw.description,
            kind = raw.kind,
            prize = raw.prize,
            entryUrl = raw.entryUrl,
            coverImageUrl = raw.coverImageUrl,
            closesAtLabel = raw.submissionsCloseAt.toString().substringBefore("T"),
          )
        }
        Result.Success(
          HomeDiscoveryData(
            styleCollections = collections,
            topics = topics,
            brandVideos = videos,
            upcomingEvents = events,
            activeCompetitions = competitions,
          ),
        )
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }

  suspend fun getCatalogFacets(
    categoryId: String? = null,
    brandId: String? = null,
    search: String? = null,
  ): Result<List<CatalogFacet>> {
    return try {
      val response = apolloClient.query(
        GetCatalogFacetsQuery(
          categoryId = Optional.presentIfNotNull(categoryId),
          brandId = Optional.presentIfNotNull(brandId),
          search = Optional.presentIfNotNull(search?.trim()?.takeIf { it.isNotBlank() }),
        ),
      ).execute()
      if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val facets = response.data?.catalogFacets
          ?.filter { it.isFilterable }
          ?.mapNotNull { attr ->
            val buckets = attr.facetBuckets
              .filter { it.value.isNotBlank() && it.count > 0 }
              .map { FacetBucket(value = it.value, count = it.count) }
              .sortedByDescending { it.count }
            val values = if (buckets.isNotEmpty()) {
              buckets.map { it.value }
            } else {
              attr.values.filter { it.isNotBlank() }
            }
            if (values.isEmpty()) return@mapNotNull null
            CatalogFacet(
              key = attr.key,
              label = attr.label?.takeIf { it.isNotBlank() } ?: attr.name,
              unit = attr.unit,
              isFilterable = attr.isFilterable,
              values = values,
              buckets = buckets,
            )
          }
          ?: emptyList()
        Result.Success(facets)
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }

  suspend fun searchProducts(
    categoryId: String? = null,
    brandId: String? = null,
    search: String? = null,
    sortBy: ProductSortOption = ProductSortOption.RELEVANCE,
    specFilters: Map<String, List<String>> = emptyMap(),
    swatchColors: List<String> = emptyList(),
    featuredOnly: Boolean = false,
    first: Int = 30,
    after: String? = null,
  ): Result<CatalogSearchResult> {
    val cleanSearch = search?.trim()?.takeIf { it.isNotBlank() }
    val normalizedSpecs = specFilters.filterValues { it.isNotEmpty() }
    val normalizedColors = swatchColors.map { it.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    val gqlSpecFilters = normalizedSpecs.entries.map { (slug, values) ->
      SpecFilterInput(attributeSlug = slug, values = values)
    }.takeIf { it.isNotEmpty() }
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
        specFilters = Optional.presentIfNotNull(gqlSpecFilters),
        swatchColors = Optional.presentIfNotNull(normalizedColors.takeIf { it.isNotEmpty() }),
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
        items.forEach { productSummaryCache.put(it.id, it) }
        val result = CatalogSearchResult(
          products = items,
          totalCount = items.size,
          hasNextPage = conn?.pageInfo?.hasNextPage ?: false,
          endCursor = conn?.pageInfo?.endCursor,
        )
        if (!featuredOnly) {
          searchCache.put(
            SearchCacheKey(categoryId, brandId, cleanSearch, sortBy, normalizedSpecs, normalizedColors, after),
            result,
          )
        }
        Result.Success(result)
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }

  /**
   * Server-side related product discovery via `relatedProducts(productId, mode)`.
   */
  suspend fun getRelatedProducts(
    productId: String,
    mode: RelatedFilterMode = RelatedFilterMode.SIMILAR,
    first: Int = 20,
    after: String? = null,
  ): Result<CatalogSearchResult> {
    val gqlMode = when (mode) {
      RelatedFilterMode.SIMILAR -> RelatedProductModeEnum.SIMILAR
      RelatedFilterMode.COMPLEMENTARY -> RelatedProductModeEnum.COMPLEMENTARY
      RelatedFilterMode.BRAND -> RelatedProductModeEnum.BRAND
    }
    return try {
      val response = apolloClient.query(
        GetRelatedProductsQuery(
          productId = productId,
          mode = Optional.present(gqlMode),
          first = Optional.present(first),
          after = Optional.presentIfNotNull(after),
        ),
      ).execute()
      if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val conn = response.data?.relatedProducts
        val items = withContext(Dispatchers.Default) {
          conn?.nodes?.map { it.toProductItem() } ?: emptyList()
        }
        items.forEach { productSummaryCache.put(it.id, it) }
        Result.Success(
          CatalogSearchResult(
            products = items,
            totalCount = items.size,
            hasNextPage = conn?.pageInfo?.hasNextPage ?: false,
            endCursor = conn?.pageInfo?.endCursor,
          ),
        )
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }

  /**
   * Personalized discovery feed powered by saved boards and active project categories.
   */
  suspend fun getForYou(first: Int = 16, after: String? = null): Result<CatalogSearchResult> {
    return try {
      val response = apolloClient.query(
        GetForYouQuery(
          first = Optional.present(first),
          after = Optional.presentIfNotNull(after),
        ),
      ).execute()
      if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val conn = response.data?.forYou
        val items = withContext(Dispatchers.Default) {
          conn?.nodes?.map { it.toProductItem() } ?: emptyList()
        }
        items.forEach { productSummaryCache.put(it.id, it) }
        Result.Success(
          CatalogSearchResult(
            products = items,
            totalCount = items.size,
            hasNextPage = conn?.pageInfo?.hasNextPage ?: false,
            endCursor = conn?.pageInfo?.endCursor,
          ),
        )
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }

  suspend fun getIdeaBoards(projectId: String? = null): Result<List<IdeaBoard>> {
    return try {
      val response = apolloClient.query(
        GetIdeaBoardsQuery(projectId = Optional.presentIfNotNull(projectId)),
      ).execute()
      if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val boards = response.data?.ideaBoards?.map { b ->
          IdeaBoard(
            id = b.id,
            name = b.name,
            productIds = b.products.map { it.id },
            projectId = b.projectId,
          )
        } ?: emptyList()
        Result.Success(boards)
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }

  suspend fun createIdeaBoard(name: String, projectId: String? = null): Result<IdeaBoard> {
    return try {
      val response = apolloClient.mutation(
        CreateIdeaBoardMutation(
          input = CreateIdeaBoardInput(
            name = name,
            projectId = Optional.presentIfNotNull(projectId),
          ),
        ),
      ).execute()
      if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val payload = response.data?.createIdeaBoard
        val errors = payload?.errors.orEmpty()
        val board = payload?.ideaBoard
        if (errors.isNotEmpty() || board == null) {
          Result.Failure(Exception(errors.joinToString(", ").ifBlank { "Unable to create board" }))
        } else {
          Result.Success(
            IdeaBoard(
              id = board.id,
              name = board.name,
              productIds = board.products.map { it.id },
              projectId = board.projectId,
            ),
          )
        }
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }

  suspend fun addProductToBoard(boardId: String, productId: String): Result<IdeaBoard> {
    return try {
      val response = apolloClient.mutation(
        AddProductToBoardMutation(
          input = AddProductToBoardInput(boardId = boardId, productId = productId),
        ),
      ).execute()
      if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val payload = response.data?.addProductToBoard
        val errors = payload?.errors.orEmpty()
        val board = payload?.ideaBoard
        if (errors.isNotEmpty() || board == null) {
          Result.Failure(Exception(errors.joinToString(", ").ifBlank { "Unable to update board" }))
        } else {
          Result.Success(
            IdeaBoard(
              id = board.id,
              name = board.name,
              productIds = board.products.map { it.id },
              projectId = board.projectId,
            ),
          )
        }
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }

  suspend fun removeProductFromBoard(boardId: String, productId: String): Result<IdeaBoard> {
    return try {
      val response = apolloClient.mutation(
        RemoveProductFromBoardMutation(
          input = RemoveProductFromBoardInput(boardId = boardId, productId = productId),
        ),
      ).execute()
      if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val payload = response.data?.removeProductFromBoard
        val errors = payload?.errors.orEmpty()
        val board = payload?.ideaBoard
        if (errors.isNotEmpty() || board == null) {
          Result.Failure(Exception(errors.joinToString(", ").ifBlank { "Unable to update board" }))
        } else {
          Result.Success(
            IdeaBoard(
              id = board.id,
              name = board.name,
              productIds = board.products.map { it.id },
              projectId = board.projectId,
            ),
          )
        }
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }

  suspend fun renameIdeaBoard(boardId: String, name: String): Result<IdeaBoard> {
    return try {
      val response = apolloClient.mutation(
        RenameIdeaBoardMutation(
          input = RenameIdeaBoardInput(id = boardId, name = name),
        ),
      ).execute()
      if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val payload = response.data?.renameIdeaBoard
        val errors = payload?.errors.orEmpty()
        val board = payload?.ideaBoard
        if (errors.isNotEmpty() || board == null) {
          Result.Failure(Exception(errors.joinToString(", ").ifBlank { "Unable to rename board" }))
        } else {
          Result.Success(
            IdeaBoard(
              id = board.id,
              name = board.name,
              productIds = board.products.map { it.id },
              projectId = board.projectId,
            ),
          )
        }
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }

  suspend fun deleteIdeaBoard(boardId: String): Result<Unit> {
    return try {
      val response = apolloClient.mutation(
        DeleteIdeaBoardMutation(input = DeleteIdeaBoardInput(id = boardId)),
      ).execute()
      if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val errors = response.data?.deleteIdeaBoard?.errors.orEmpty()
        if (errors.isNotEmpty()) Result.Failure(Exception(errors.joinToString(", ")))
        else Result.Success(Unit)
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
        items.forEach { productSummaryCache.put(it.id, it) }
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
        productSummaryCache.put(item.id, item)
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
        page.forEach { productSummaryCache.put(it.id, it) }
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

private fun GetRelatedProductsQuery.Node.toProductItem(): ProductItem {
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
  val thumbs = images.mapNotNull { it.thumbnailUrl?.takeIf { u -> u.isNotBlank() } }
  return ProductItem(
    id = id,
    slug = slug,
    name = name,
    brandId = brand.id,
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
        key = spec.specAttribute.key,
      )
    },
    imageUrls = thumbs,
    thumbnailUrls = thumbs,
    primaryAspectRatio = images.firstOrNull()?.aspectRatio?.toFloat(),
    isFavorited = isFavorited,
    tagline = tagline,
  )
}

private fun GetForYouQuery.Node.toProductItem(): ProductItem {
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
  val thumbs = images.mapNotNull { it.thumbnailUrl?.takeIf { u -> u.isNotBlank() } }
  return ProductItem(
    id = id,
    slug = slug,
    name = name,
    brandId = brand.id,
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
        key = spec.specAttribute.key,
      )
    },
    imageUrls = thumbs,
    thumbnailUrls = thumbs,
    primaryAspectRatio = images.firstOrNull()?.aspectRatio?.toFloat(),
    isFavorited = isFavorited,
    tagline = tagline,
  )
}

private fun formatSkuPrice(effectivePrice: String?, basePrice: String?, currency: String = "INR"): String {
  val raw = effectivePrice?.toDoubleOrNull()?.takeIf { it > 0.0 }
    ?: basePrice?.toDoubleOrNull()?.takeIf { it > 0.0 }
    ?: return "Quote on request"
  val clean = if (raw % 1.0 == 0.0) raw.toLong().toString() else raw.toString()
  return formatCurrencyAmount(currency, clean)
}

private fun GetBrandDetailQuery.Node.toProductItem(): ProductItem {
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
  val thumbs = images.mapNotNull { it.thumbnailUrl?.takeIf { u -> u.isNotBlank() } }
  return ProductItem(
    id = id,
    slug = slug,
    name = name,
    brandId = brand.id,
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
        key = spec.specAttribute.key,
      )
    },
    imageUrls = thumbs,
    thumbnailUrls = thumbs,
    primaryAspectRatio = images.firstOrNull()?.aspectRatio?.toFloat(),
    isFavorited = isFavorited,
    tagline = tagline,
  )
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
    slug = slug,
    name = name,
    brandId = brand.id,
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
        key = spec.specAttribute.key,
      )
    },
    imageUrls = images.mapNotNull { it.thumbnailUrl?.takeIf { u -> u.isNotBlank() } },
    thumbnailUrls = images.mapNotNull { it.thumbnailUrl?.takeIf { u -> u.isNotBlank() } },
    primaryAspectRatio = images.firstOrNull()?.aspectRatio?.toFloat(),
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
    slug = slug,
    name = name,
    brandId = brand.id,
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
        key = spec.specAttribute.key,
      )
    },
    imageUrls = images.mapNotNull { it.thumbnailUrl?.takeIf { u -> u.isNotBlank() } },
    thumbnailUrls = images.mapNotNull { it.thumbnailUrl?.takeIf { u -> u.isNotBlank() } },
    primaryAspectRatio = images.firstOrNull()?.aspectRatio?.toFloat(),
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
    slug = slug,
    name = name,
    brandId = brand.id,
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
        key = spec.specAttribute.key,
      )
    },
    imageUrls = images.mapNotNull { it.thumbnailUrl?.takeIf { u -> u.isNotBlank() } },
    thumbnailUrls = images.mapNotNull { it.thumbnailUrl?.takeIf { u -> u.isNotBlank() } },
    primaryAspectRatio = images.firstOrNull()?.aspectRatio?.toFloat(),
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
  val productThumbnails = images
    .mapNotNull { it.thumbnailUrl?.takeIf { u -> u.isNotBlank() } }
    .distinct()
  val productImages = images
    .mapNotNull { it.url?.takeIf { u -> u.isNotBlank() } ?: it.thumbnailUrl?.takeIf { u -> u.isNotBlank() } }
    .distinct()
  return ProductItem(
    id = id,
    slug = slug,
    name = name,
    brandId = brand.id,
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
    thumbnailUrls = productThumbnails,
    primaryAspectRatio = images.firstOrNull()?.aspectRatio?.toFloat(),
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

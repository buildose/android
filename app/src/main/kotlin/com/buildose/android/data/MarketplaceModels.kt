package com.buildose.android.data

enum class ProductSortOption(val label: String) {
  RELEVANCE("Relevance"),
  FEATURED("Featured"),
  NEWEST("Newest"),
  PRICE_ASC("Price: Low to High"),
  PRICE_DESC("Price: High to Low"),
}

data class CatalogCategory(
  val id: String,
  val name: String,
  val slug: String,
  val isRoot: Boolean,
  val description: String? = null,
  val imageUrl: String? = null,
  val children: List<CatalogCategory> = emptyList(),
)

data class BrandSummary(
  val id: String,
  val name: String,
  val slug: String,
  val tagline: String,
  val isVerified: Boolean,
  val logoUrl: String? = null,
)

data class BrandDetailData(
  val id: String,
  val name: String,
  val slug: String,
  val description: String?,
  val isVerified: Boolean,
  val logoUrl: String? = null,
  val coverImageUrl: String? = null,
  val website: String? = null,
  val dealers: List<ProductDealerItem> = emptyList(),
  val products: List<ProductItem> = emptyList(),
  val hasNextPage: Boolean = false,
  val endCursor: String? = null,
)

data class ProductAttachment(
  val id: String,
  val name: String,
  val contentType: String,
  val byteSize: Int,
  val url: String,
  val previewUrl: String? = null,
)

data class ProductSpecItem(
  val name: String,
  val value: String,
  val unit: String? = null,
  val key: String? = null,
)

data class ProductSkuOption(
  val id: String,
  val skuCode: String,
  val name: String,
  val variantLabel: String,
  val pricePerUnit: String,
  val unit: String,
  val isAvailable: Boolean,
  val swatchColorHex: String? = null,
  val imageUrls: List<String> = emptyList(),
  val specOverrides: Map<String, String> = emptyMap(),
  val variantSpecs: List<ProductSpecItem> = emptyList(),
)

data class ProductDealerItem(
  val id: String,
  val name: String,
  val city: String,
  val state: String,
  val brandNames: List<String> = emptyList(),
)

data class ProductItem(
  val id: String,
  val name: String,
  val brandName: String,
  val categoryId: String?,
  val categoryName: String,
  val shortDescription: String,
  val startingPrice: String,
  val unit: String,
  val isAvailable: Boolean,
  val isFeatured: Boolean,
  val skus: List<ProductSkuOption>,
  val specifications: List<ProductSpecItem>,
  val dealers: List<ProductDealerItem> = emptyList(),
  val imageUrls: List<String> = emptyList(),
  val thumbnailUrls: List<String> = emptyList(),
  val primaryAspectRatio: Float? = null,
  val documents: List<ProductAttachment> = emptyList(),
  val isFavorited: Boolean = false,
  val tagline: String? = null,
  val brandId: String? = null,
  val slug: String? = null,
)

data class FacetBucket(
  val value: String,
  val count: Int,
)

data class CatalogFacet(
  val key: String,
  val label: String,
  val unit: String? = null,
  val isFilterable: Boolean = true,
  val values: List<String> = emptyList(),
  val buckets: List<FacetBucket> = emptyList(),
)

enum class RelatedFilterMode(val label: String) {
  SIMILAR("Similar"),
  COMPLEMENTARY("Pairs With"),
  BRAND("Same Brand"),
}

data class IdeaBoard(
  val id: String,
  val name: String,
  val productIds: List<String> = emptyList(),
  val projectId: String? = null,
)

data class ProjectSpaceItem(
  val id: String,
  val name: String,
  val floor: String,
  val area: String,
  val documents: List<ProductAttachment> = emptyList(),
)

data class ProjectBoqSku(
  val id: String,
  val productName: String,
  val skuCode: String,
  val brandName: String,
  val quantity: String,
  val unit: String,
  val status: String,
  val productSkuId: String = "",
  val unitPrice: Double? = null,
  val currency: String = "INR",
  val imageUrl: String? = null,
  val notes: String? = null,
)

data class RfqLineSummary(
  val id: String,
  val productName: String,
  val skuCode: String,
  val quantity: String,
  val unit: String,
  val notes: String?,
)

data class DealerQuoteSummary(
  val id: String,
  val dealerName: String,
  val city: String,
  val totalAmount: String,
  val deliveryDays: Int?,
  val freightType: String?,
  val paymentTerms: String?,
  val deliveryTerms: String?,
  val status: String,
  val validUntil: String,
)

data class RfqSummary(
  val id: String,
  val title: String,
  val description: String?,
  val projectId: String,
  val projectName: String,
  val status: String,
  val lineCount: Int,
  val quotedDealers: Int,
  val invitedDealers: Int,
  val closesAtLabel: String,
  val bestQuoteAmount: String?,
  val awardedDealerName: String? = null,
  val lines: List<RfqLineSummary> = emptyList(),
  val quotes: List<DealerQuoteSummary> = emptyList(),
  val thumbnailUrls: List<String> = emptyList(),
)

data class OrderItemSummary(
  val id: String,
  val productName: String,
  val skuCode: String,
  val quantity: String,
  val unit: String,
  val unitPrice: String,
  val totalPrice: String,
  val deliveryTerms: String,
)

data class OrderFulfillmentSummary(
  val id: String,
  val dealerName: String,
  val status: String,
  val vehicleType: String?,
  val vehicleNumber: String?,
  val driverName: String?,
  val trackingNumber: String?,
  val notes: String?,
)

data class OrderSummary(
  val id: String,
  val orderNumber: String,
  val projectId: String,
  val projectName: String,
  val dealerName: String,
  val status: String,
  val paymentStatus: String,
  val paymentMethod: String,
  val totalAmount: String,
  val expectedDelivery: String,
  val shippingCity: String,
  val shippingAddressDetail: String? = null,
  val itemCount: Int = 0,
  val items: List<OrderItemSummary> = emptyList(),
  val fulfillments: List<OrderFulfillmentSummary> = emptyList(),
  val thumbnailUrls: List<String> = emptyList(),
)

data class ProjectDetailData(
  val summary: ProjectSummary,
  val spaces: List<ProjectSpaceItem>,
  val skus: List<ProjectBoqSku>,
  val rfqs: List<RfqSummary>,
  val orders: List<OrderSummary>,
)

data class AccountProfile(
  val id: String,
  val displayName: String,
  val email: String,
  val phone: String?,
  val roles: List<String>,
  val companyName: String?,
  val designation: String?,
  val location: String?,
  val verificationStatus: String?,
)

fun formatCurrencyAmount(currency: String, amount: String): String {
  val symbol = when (currency.uppercase()) {
    "INR" -> "₹"
    "USD" -> "$"
    "EUR" -> "€"
    else -> "$currency "
  }
  return "$symbol$amount"
}

fun formatIsoDateLabel(iso: String?): String {
  if (iso.isNullOrBlank()) return "Not scheduled"
  return iso.substringBefore('T')
}

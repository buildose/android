package com.buildose.android.data

import com.apollographql.apollo.ApolloClient
import com.apollographql.apollo.api.Optional
import com.buildose.android.graphql.GetProjectDetailQuery
import com.buildose.android.graphql.GetProjectsQuery
import com.buildose.android.graphql.UpdateProjectSkuMutation
import com.buildose.android.graphql.type.RfqStatusEnum
import com.buildose.android.graphql.type.UpdateProjectSkuInput
import java.text.NumberFormat
import java.util.Locale

class ProjectsRepository(
  private val apolloClient: ApolloClient,
) {

  suspend fun getProjects(status: String? = null): Result<List<ProjectSummary>> {
    return try {
      val query = GetProjectsQuery(status = Optional.presentIfNotNull(status))
      val response = apolloClient.query(query).execute()

      if (response.exception != null) {
        Result.Failure(response.exception!!)
      } else if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val projects = response.data?.projects?.map { it.toProjectSummary() } ?: emptyList()
        Result.Success(projects)
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }

  suspend fun getProjectDetail(projectId: String): Result<ProjectDetailData> {
    return try {
      val response = apolloClient.query(GetProjectDetailQuery(id = projectId)).execute()
      if (response.exception != null) {
        Result.Failure(response.exception!!)
      } else if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val project = response.data?.project
          ?: return Result.Failure(Exception("Project not found"))
        Result.Success(project.toProjectDetailData())
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }

  suspend fun updateProjectSkuQuantity(projectSkuId: String, quantity: String): Result<String> {
    return try {
      val qtyInt = quantity.toDoubleOrNull()?.toInt()?.coerceAtLeast(1) ?: 1
      val response = apolloClient.mutation(
        UpdateProjectSkuMutation(
          input = UpdateProjectSkuInput(
            id = projectSkuId,
            quantity = Optional.present(qtyInt),
          ),
        ),
      ).execute()
      if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val payload = response.data?.updateProjectSku
        val errors = payload?.errors.orEmpty()
        if (errors.isNotEmpty()) {
          Result.Failure(Exception(errors.joinToString(", ")))
        } else {
          Result.Success((payload?.projectSku?.quantity ?: qtyInt).toString())
        }
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }
}

data class ProjectSummary(
  val id: String,
  val name: String,
  val slug: String,
  val description: String?,
  val status: String,
  val organizationName: String,
  val organizationSlug: String,
  val addressLine1: String?,
  val city: String?,
  val state: String?,
  val pincode: String?,
  val spaceCount: Int = 0,
  val skuCount: Int = 0,
  val activeRfqCount: Int = 0,
  val estimatedBudget: String? = null,
  val thumbnailUrls: List<String> = emptyList(),
)

private fun formatBudgetAmount(total: Double, currency: String = "INR"): String? {
  if (total <= 0.0) return null
  val symbol = when (currency.uppercase()) {
    "INR" -> "₹"
    "USD" -> "$"
    "EUR" -> "€"
    else -> "$currency "
  }
  val nf = NumberFormat.getNumberInstance(Locale.Builder().setLanguage("en").setRegion("IN").build())
  nf.maximumFractionDigits = 0
  return "$symbol${nf.format(total)}"
}

private fun GetProjectsQuery.Project.toProjectSummary(): ProjectSummary {
  val primaryAddress = projectAddresses.firstOrNull()
  val activeRfqs = rfqs.count { it.status == RfqStatusEnum.OPEN }
  val computedTotal = checkoutTotal.toDoubleOrNull()?.takeIf { it > 0.0 } ?: projectSkus.sumOf { sku ->
    sku.quantity * (sku.productSku.basePrice?.toDoubleOrNull() ?: 0.0)
  }
  val thumbs = (listOfNotNull(coverImageUrl) + projectSkus
    .flatMap { it.productSku.product.images }
    .mapNotNull { it.thumbnailUrl?.takeIf { u -> u.isNotBlank() } })
    .distinct()
    .take(3)

  return ProjectSummary(
    id = id,
    name = name,
    slug = id,
    description = description,
    status = status.name,
    organizationName = projectType ?: organization.name,
    organizationSlug = organization.slug,
    addressLine1 = primaryAddress?.line1,
    city = primaryAddress?.city,
    state = primaryAddress?.state,
    pincode = primaryAddress?.postalCode,
    spaceCount = projectSpaces.size,
    skuCount = projectSkus.size,
    activeRfqCount = activeRfqs,
    estimatedBudget = formatBudgetAmount(computedTotal),
    thumbnailUrls = thumbs,
  )
}

private fun GetProjectDetailQuery.Project.toProjectDetailData(): ProjectDetailData {
  val primaryAddress = projectAddresses.firstOrNull { it.isDefault } ?: projectAddresses.firstOrNull()
  val computedTotal = checkoutTotal.toDoubleOrNull()?.takeIf { it > 0.0 } ?: projectSkus.sumOf { sku ->
    val unit = sku.estimatedUnitCost?.toDoubleOrNull() ?: sku.productSku.basePrice?.toDoubleOrNull() ?: 0.0
    sku.quantity * unit
  }
  val summary = ProjectSummary(
    id = id,
    name = name,
    slug = id,
    description = description,
    status = status.name,
    organizationName = projectType ?: organization.name,
    organizationSlug = organization.slug,
    addressLine1 = primaryAddress?.line1,
    city = primaryAddress?.city,
    state = primaryAddress?.state,
    pincode = primaryAddress?.postalCode,
    spaceCount = projectSpaces.size,
    skuCount = projectSkus.size,
    activeRfqCount = rfqs.count { it.status == RfqStatusEnum.OPEN },
    estimatedBudget = formatBudgetAmount(computedTotal),
  )

  val spaceItems = projectSpaces.map { space ->
    val areaLabel = if (!space.area.isNullOrBlank()) {
      listOfNotNull(space.area, space.unit).joinToString(" ")
    } else if (space.documents.isNotEmpty()) {
      "${space.documents.size} docs"
    } else {
      "Area unspecified"
    }
    ProjectSpaceItem(
      id = space.id,
      name = space.name,
      floor = space.floor?.takeIf { it.isNotBlank() } ?: space.description?.takeIf { it.isNotBlank() } ?: "Space",
      area = areaLabel,
      documents = space.documents.mapNotNull { doc ->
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
    )
  }

  val boqSkus = projectSkus.map { sku ->
    val imgUrl = sku.productSku.product.images.firstOrNull()?.thumbnailUrl
    val unitCost = sku.estimatedUnitCost?.toDoubleOrNull() ?: sku.productSku.basePrice?.toDoubleOrNull()
    ProjectBoqSku(
      id = sku.id,
      productName = sku.productSku.product.name,
      skuCode = sku.productSku.skuCode,
      brandName = sku.productSku.product.brand.name,
      quantity = sku.quantity.toString(),
      unit = sku.productSku.unitOfMeasure,
      status = sku.status.name,
      productSkuId = sku.productSku.id,
      unitPrice = unitCost,
      currency = "INR",
      imageUrl = imgUrl,
      notes = sku.note,
    )
  }

  val rfqSummaries = rfqs.map { rfq ->
    val quotedCount = rfq.quoteRequests.count { it.quoteResponse != null }
    val bestAmount = rfq.quoteRequests
      .mapNotNull { it.quoteResponse }
      .mapNotNull { resp ->
        val lineSum = resp.quoteResponseLines.sumOf { line ->
          (line.unitPrice.toDoubleOrNull() ?: 0.0) * line.rfqLine.quantity
        }
        val total = lineSum + (resp.freightAmount.toDoubleOrNull() ?: 0.0)
        total.takeIf { it > 0.0 }
      }
      .minOrNull()
    RfqSummary(
      id = rfq.id,
      title = rfq.message?.takeIf { it.isNotBlank() } ?: "RFQ #${rfq.id}",
      description = rfq.message,
      projectId = id,
      projectName = name,
      status = rfq.status.name,
      lineCount = rfq.rfqLines.size,
      quotedDealers = quotedCount,
      invitedDealers = rfq.quoteRequests.size,
      closesAtLabel = rfq.requiredBy?.let { "Required ${formatIsoDateLabel(it)}" } ?: "Flexible date",
      bestQuoteAmount = bestAmount?.let { formatBudgetAmount(it) },
    )
  }

  val orderSummaries = orders.map { order ->
    val primaryFulfillment = order.orderFulfillments.firstOrNull()
    val primaryDealer = primaryFulfillment?.dealer?.name ?: "Assigned dealer"
    val shippingLoc = listOfNotNull(order.shippingAddress.city, order.shippingAddress.state)
      .filter { it.isNotBlank() }
      .joinToString(", ")
    OrderSummary(
      id = order.id,
      orderNumber = order.orderNumber.ifBlank { "ORD-${order.id}" },
      projectId = id,
      projectName = name,
      dealerName = primaryDealer,
      status = order.status.name,
      paymentStatus = order.paymentStatus.name,
      paymentMethod = order.paymentMethod.name,
      totalAmount = formatCurrencyAmount("INR", order.total),
      expectedDelivery = primaryFulfillment?.expectedDeliveryDate?.let { "ETA ${formatIsoDateLabel(it)}" }
        ?: "Created ${formatIsoDateLabel(order.createdAt)}",
      shippingCity = shippingLoc.ifBlank { "Site delivery" },
      itemCount = order.orderItems.size,
    )
  }

  return ProjectDetailData(
    summary = summary,
    spaces = spaceItems,
    skus = boqSkus,
    rfqs = rfqSummaries,
    orders = orderSummaries,
  )
}

sealed class Result<out T> {
  data class Success<T>(val data: T) : Result<T>()
  data class Failure(val exception: Exception) : Result<Nothing>()
}

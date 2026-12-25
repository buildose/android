package com.buildose.android.data

import com.apollographql.apollo.ApolloClient
import com.apollographql.apollo.api.Optional
import com.buildose.android.graphql.CreateRfqMutation
import com.buildose.android.graphql.GetProjectsQuery
import com.buildose.android.graphql.GetRfqDetailQuery
import com.buildose.android.graphql.GetRfqsQuery
import com.buildose.android.graphql.type.CreateRfqInput
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

class RfqsRepository(
  private val apolloClient: ApolloClient,
) {

  suspend fun getRfqs(status: String? = null): Result<List<RfqSummary>> {
    return try {
      val projectsResponse = apolloClient.query(GetProjectsQuery()).execute()
      if (projectsResponse.exception != null) {
        return Result.Failure(projectsResponse.exception!!)
      }
      if (projectsResponse.hasErrors()) {
        return Result.Failure(
          Exception(projectsResponse.errors?.firstOrNull()?.message ?: "GraphQL error"),
        )
      }
      val projects = projectsResponse.data?.projects.orEmpty()
      if (projects.isEmpty()) {
        return Result.Success(emptyList())
      }

      val allRfqs = withContext(Dispatchers.Default) {
        coroutineScope {
          projects.map { project ->
            async {
              val res = apolloClient.query(
                GetRfqsQuery(
                  projectId = project.id,
                  status = Optional.presentIfNotNull(status),
                ),
              ).execute()
              res.exception?.let { throw it }
              res.errors?.firstOrNull()?.let { error ->
                throw Exception(error.message)
              }
              res.data?.rfqs?.map { it.toRfqSummary() }.orEmpty()
            }
          }.awaitAll().flatten()
        }
      }

      Result.Success(allRfqs)
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }

  suspend fun getRfqDetail(rfqId: String): Result<RfqSummary> {
    return try {
      val response = apolloClient.query(GetRfqDetailQuery(id = rfqId)).execute()
      if (response.exception != null) {
        Result.Failure(response.exception!!)
      } else if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val rfq = response.data?.rfq
          ?: return Result.Failure(Exception("RFQ not found"))
        Result.Success(withContext(Dispatchers.Default) { rfq.toRfqSummary() })
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }

  suspend fun createRfq(
    projectId: String,
    message: String,
    projectSkuIds: List<String>,
  ): Result<String> {
    return try {
      val input = CreateRfqInput(
        projectId = projectId,
        projectSkuIds = projectSkuIds,
        message = Optional.presentIfNotNull(message.takeIf { it.isNotBlank() }),
      )
      val response = apolloClient.mutation(CreateRfqMutation(input = input)).execute()
      if (response.exception != null) {
        Result.Failure(response.exception!!)
      } else if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val payload = response.data?.createRfq
        val errors = payload?.errors.orEmpty()
        if (errors.isNotEmpty()) {
          Result.Failure(Exception(errors.joinToString(", ")))
        } else {
          Result.Success(payload?.rfq?.id ?: "")
        }
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }
}

private fun formatInr(amount: Double): String {
  val nf = NumberFormat.getNumberInstance(Locale.Builder().setLanguage("en").setRegion("IN").build())
  nf.maximumFractionDigits = 0
  return "₹${nf.format(amount)}"
}

private fun GetRfqsQuery.Rfq.toRfqSummary(): RfqSummary {
  val quotes = quoteRequests.mapNotNull { request ->
    val response = request.quoteResponse ?: return@mapNotNull null
    val primaryLine = response.quoteResponseLines.firstOrNull()
    val lineSum = response.quoteResponseLines.sumOf { line ->
      (line.unitPrice.toDoubleOrNull() ?: 0.0) * line.rfqLine.quantity
    }
    val total = lineSum + (response.freightAmount.toDoubleOrNull() ?: 0.0)
    DealerQuoteSummary(
      id = response.id,
      dealerName = request.dealer.name,
      city = request.dealer.city.orEmpty(),
      totalAmount = formatInr(total),
      deliveryDays = primaryLine?.deliveryDays,
      freightType = response.freightType.name,
      paymentTerms = response.payoutTerms.name,
      deliveryTerms = primaryLine?.deliveryTerms?.name,
      status = response.status.name,
      validUntil = formatIsoDateLabel(response.validUntil),
    ) to total
  }.sortedBy { it.second }.map { it.first }

  val thumbs = rfqLines
    .flatMap { it.productSku.product.images }
    .mapNotNull { it.thumbnailUrl?.takeIf { u -> u.isNotBlank() } }
    .distinct()
    .take(3)

  return RfqSummary(
    id = id,
    title = message?.takeIf { it.isNotBlank() } ?: "RFQ #${id} (Rev $revisionNumber)",
    description = message,
    projectId = project.id,
    projectName = project.name,
    status = status.name,
    lineCount = rfqLines.size,
    quotedDealers = quotes.size,
    invitedDealers = quoteRequests.size,
    closesAtLabel = requiredBy?.let { "Required ${formatIsoDateLabel(it)}" } ?: "Flexible date",
    bestQuoteAmount = quotes.firstOrNull()?.totalAmount,
    awardedDealerName = award?.awardLines?.firstOrNull()?.dealer?.name,
    lines = rfqLines.map { line ->
      RfqLineSummary(
        id = line.id,
        productName = line.productSku.product.name,
        skuCode = line.productSku.skuCode,
        quantity = line.quantity.toString(),
        unit = line.productSku.unitOfMeasure,
        notes = line.note,
      )
    },
    quotes = quotes,
    thumbnailUrls = thumbs,
  )
}

private fun GetRfqDetailQuery.Rfq.toRfqSummary(): RfqSummary {
  val quotes = quoteRequests.mapNotNull { request ->
    val response = request.quoteResponse ?: return@mapNotNull null
    val primaryLine = response.quoteResponseLines.firstOrNull()
    val lineSum = response.quoteResponseLines.sumOf { line ->
      (line.unitPrice.toDoubleOrNull() ?: 0.0) * line.rfqLine.quantity
    }
    val total = lineSum + (response.freightAmount.toDoubleOrNull() ?: 0.0)
    DealerQuoteSummary(
      id = response.id,
      dealerName = request.dealer.name,
      city = request.dealer.city.orEmpty(),
      totalAmount = formatInr(total),
      deliveryDays = primaryLine?.deliveryDays,
      freightType = response.freightType.name,
      paymentTerms = response.payoutTerms.name,
      deliveryTerms = primaryLine?.deliveryTerms?.name,
      status = response.status.name,
      validUntil = formatIsoDateLabel(response.validUntil),
    ) to total
  }.sortedBy { it.second }.map { it.first }

  val thumbs = rfqLines
    .flatMap { it.productSku.product.images }
    .mapNotNull { it.thumbnailUrl?.takeIf { u -> u.isNotBlank() } }
    .distinct()
    .take(3)

  return RfqSummary(
    id = id,
    title = message?.takeIf { it.isNotBlank() } ?: "RFQ #${id} (Rev $revisionNumber)",
    description = message,
    projectId = project.id,
    projectName = project.name,
    status = status.name,
    lineCount = rfqLines.size,
    quotedDealers = quotes.size,
    invitedDealers = quoteRequests.size,
    closesAtLabel = requiredBy?.let { "Required ${formatIsoDateLabel(it)}" } ?: "Flexible date",
    bestQuoteAmount = quotes.firstOrNull()?.totalAmount,
    awardedDealerName = award?.awardLines?.firstOrNull()?.dealer?.name,
    lines = rfqLines.map { line ->
      RfqLineSummary(
        id = line.id,
        productName = line.productSku.product.name,
        skuCode = line.productSku.skuCode,
        quantity = line.quantity.toString(),
        unit = line.productSku.unitOfMeasure,
        notes = line.note,
      )
    },
    quotes = quotes,
    thumbnailUrls = thumbs,
  )
}

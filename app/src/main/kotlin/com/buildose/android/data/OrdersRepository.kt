package com.buildose.android.data

import com.apollographql.apollo.ApolloClient
import com.apollographql.apollo.api.Optional
import com.buildose.android.graphql.ApproveOrderMutation
import com.buildose.android.graphql.CancelOrderMutation
import com.buildose.android.graphql.GetOrderDetailQuery
import com.buildose.android.graphql.GetOrdersQuery
import com.buildose.android.graphql.type.ApproveOrderInput
import com.buildose.android.graphql.type.CancelOrderInput

class OrdersRepository(
  private val apolloClient: ApolloClient,
) {

  suspend fun getOrders(projectId: String? = null, status: String? = null): Result<List<OrderSummary>> {
    return try {
      val query = GetOrdersQuery(
        projectId = Optional.presentIfNotNull(projectId),
        status = Optional.presentIfNotNull(status),
      )
      val response = apolloClient.query(query).execute()
      if (response.exception != null) {
        Result.Failure(response.exception!!)
      } else if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val orders = response.data?.orders?.map { it.toOrderSummary() } ?: emptyList()
        Result.Success(orders)
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }

  suspend fun getOrderDetail(orderId: String): Result<OrderSummary> {
    return try {
      val response = apolloClient.query(GetOrderDetailQuery(id = orderId)).execute()
      if (response.exception != null) {
        Result.Failure(response.exception!!)
      } else if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val order = response.data?.order
          ?: return Result.Failure(Exception("Order not found"))
        Result.Success(order.toOrderSummary())
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }

  suspend fun approveOrder(orderId: String): Result<String> {
    return try {
      val response = apolloClient.mutation(
        ApproveOrderMutation(input = ApproveOrderInput(id = orderId)),
      ).execute()
      if (response.exception != null) {
        Result.Failure(response.exception!!)
      } else if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val payload = response.data?.approveOrder
        val errors = payload?.errors.orEmpty()
        if (errors.isNotEmpty()) {
          Result.Failure(Exception(errors.joinToString(", ")))
        } else {
          Result.Success(payload?.order?.status?.name ?: "CONFIRMED")
        }
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }

  suspend fun cancelOrder(orderId: String): Result<String> {
    return try {
      val response = apolloClient.mutation(
        CancelOrderMutation(input = CancelOrderInput(id = orderId)),
      ).execute()
      if (response.exception != null) {
        Result.Failure(response.exception!!)
      } else if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val payload = response.data?.cancelOrder
        val errors = payload?.errors.orEmpty()
        if (errors.isNotEmpty()) {
          Result.Failure(Exception(errors.joinToString(", ")))
        } else {
          Result.Success(payload?.order?.status?.name ?: "CANCELLED")
        }
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }
}

private fun GetOrdersQuery.Order.toOrderSummary(): OrderSummary {
  val primaryFulfillment = orderFulfillments.firstOrNull()
  val dealerName = primaryFulfillment?.dealer?.name ?: "Assigned dealer"
  val shippingLoc = listOfNotNull(shippingAddress.city, shippingAddress.state)
    .filter { it.isNotBlank() }
    .joinToString(", ")
  val thumbs = orderItems
    .flatMap { it.productSku.product.images }
    .mapNotNull { it.thumbnailUrl?.takeIf { u -> u.isNotBlank() } }
    .distinct()
    .take(3)
  return OrderSummary(
    id = id,
    orderNumber = orderNumber.ifBlank { "ORD-${id}" },
    projectId = project.id,
    projectName = project.name,
    dealerName = dealerName,
    status = status.name,
    paymentStatus = paymentStatus.name,
    paymentMethod = paymentMethod.name,
    totalAmount = formatCurrencyAmount("INR", total),
    expectedDelivery = primaryFulfillment?.expectedDeliveryDate?.let { "ETA ${formatIsoDateLabel(it)}" }
      ?: "Created ${formatIsoDateLabel(createdAt)}",
    shippingCity = shippingLoc.ifBlank { "Site delivery" },
    itemCount = orderItems.size,
    fulfillments = orderFulfillments.map { f ->
      OrderFulfillmentSummary(
        id = f.id,
        dealerName = f.dealer.name,
        status = f.status.name,
        vehicleType = f.vehicleType,
        vehicleNumber = f.consignmentNumber ?: f.courierName,
        driverName = null,
        trackingNumber = trackingNumber.takeIf { it.isNotBlank() },
        notes = null,
      )
    },
    thumbnailUrls = thumbs,
  )
}

private fun GetOrderDetailQuery.Order.toOrderSummary(): OrderSummary {
  val primaryFulfillment = orderFulfillments.firstOrNull()
  val dealerName = primaryFulfillment?.dealer?.name ?: "Assigned dealer"
  val shippingLoc = listOfNotNull(shippingAddress.city, shippingAddress.state)
    .filter { it.isNotBlank() }
    .joinToString(", ")
  val addressDetail = listOfNotNull(
    shippingAddress.name,
    shippingAddress.line1,
    shippingLoc.ifBlank { null },
    shippingAddress.postalCode,
  ).joinToString(" · ")

  return OrderSummary(
    id = id,
    orderNumber = orderNumber.ifBlank { "ORD-${id}" },
    projectId = project.id,
    projectName = project.name,
    dealerName = dealerName,
    status = status.name,
    paymentStatus = paymentStatus.name,
    paymentMethod = paymentMethod.name,
    totalAmount = formatCurrencyAmount("INR", total),
    expectedDelivery = primaryFulfillment?.expectedDeliveryDate?.let { "ETA ${formatIsoDateLabel(it)}" }
      ?: clientApprovedAt?.let { "Approved ${formatIsoDateLabel(it)}" }
      ?: "Created ${formatIsoDateLabel(createdAt)}",
    shippingCity = shippingLoc.ifBlank { "Site delivery" },
    shippingAddressDetail = addressDetail,
    itemCount = orderItems.size,
    items = orderItems.map { item ->
      OrderItemSummary(
        id = item.id,
        productName = item.productSku.product.name,
        skuCode = item.productSku.skuCode,
        quantity = item.quantity.toString(),
        unit = item.productSku.unitOfMeasure,
        unitPrice = formatCurrencyAmount("INR", item.unitPrice),
        totalPrice = formatCurrencyAmount("INR", item.lineTotal),
        deliveryTerms = paymentTerms ?: "Standard",
      )
    },
    fulfillments = orderFulfillments.map { f ->
      OrderFulfillmentSummary(
        id = f.id,
        dealerName = f.dealer.name,
        status = f.status.name,
        vehicleType = f.vehicleType,
        vehicleNumber = f.consignmentNumber ?: f.courierName,
        driverName = null,
        trackingNumber = f.trackingNumber ?: trackingNumber.takeIf { it.isNotBlank() },
        notes = f.dispatchNote,
      )
    },
  )
}

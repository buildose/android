package com.buildose.android

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object Main : NavKey
@Serializable data object Login : NavKey

// Top-level tabs (5 primary destinations)
@Serializable data object Home : NavKey
@Serializable data object Catalog : NavKey
@Serializable data object Projects : NavKey
@Serializable data object Rfqs : NavKey
@Serializable data object Orders : NavKey

// Secondary & detail destinations
@Serializable data object Account : NavKey
@Serializable data class ProjectDetail(val projectId: String) : NavKey
@Serializable data class ProductDetail(val productId: String) : NavKey
@Serializable data class RfqDetail(val rfqId: String) : NavKey
@Serializable data class OrderDetail(val orderId: String) : NavKey

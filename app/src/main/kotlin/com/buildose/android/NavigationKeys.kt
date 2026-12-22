package com.buildose.android

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object Login : NavKey

// Top-level tabs (primary destinations)
@Serializable data object Home : NavKey
@Serializable data object Catalog : NavKey
@Serializable data object Projects : NavKey
@Serializable data object Orders : NavKey

// Secondary & detail destinations
@Serializable data object Account : NavKey
@Serializable data class ProjectDetail(val projectId: String) : NavKey
@Serializable data class ProductDetail(val productId: String) : NavKey
@Serializable data class BrandDetail(val brandId: String) : NavKey
@Serializable data object IdeaBoards : NavKey
@Serializable data class RfqDetail(val rfqId: String) : NavKey
@Serializable data class OrderDetail(val orderId: String) : NavKey

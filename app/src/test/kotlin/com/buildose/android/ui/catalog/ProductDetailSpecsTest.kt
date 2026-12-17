package com.buildose.android.ui.catalog

import com.buildose.android.data.ProductSkuOption
import com.buildose.android.data.ProductSpecItem
import org.junit.Assert.assertEquals
import org.junit.Test

class ProductDetailSpecsTest {

  @Test
  fun resolveEffectiveSpecs_appliesSpecOverridesAndVariantSpecs() {
    val base = listOf(
      ProductSpecItem(name = "Thickness", value = "9", unit = "mm", key = "thickness_mm"),
      ProductSpecItem(name = "Slip Rating", value = "R10", key = "slip_rating"),
    )
    val sku = ProductSkuOption(
      id = "s2",
      skuCode = "TILE-12MM-SOL",
      name = "Trim: Sol",
      variantLabel = "Sol",
      pricePerUnit = "₹190",
      unit = "Sq.Ft",
      moq = 1,
      stock = 40,
      isAvailable = true,
      specOverrides = mapOf("thickness_mm" to "12", "water_absorption" to "< 0.5%"),
      variantSpecs = listOf(ProductSpecItem(name = "Trim", value = "Sol")),
    )

    val merged = resolveEffectiveSpecs(base, sku)

    assertEquals(4, merged.size)
    assertEquals(ProductSpecItem("Thickness", "12", "mm", "thickness_mm"), merged[0])
    assertEquals(ProductSpecItem("Slip Rating", "R10", null, "slip_rating"), merged[1])
    assertEquals(ProductSpecItem("Trim", "Sol", null, null), merged[2])
    assertEquals(ProductSpecItem("Water Absorption", "< 0.5%", null, "water_absorption"), merged[3])
  }
}

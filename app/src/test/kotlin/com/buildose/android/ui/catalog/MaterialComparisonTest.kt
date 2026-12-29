package com.buildose.android.ui.catalog

import com.buildose.android.data.ProductItem
import com.buildose.android.data.ProductSkuOption
import com.buildose.android.data.ProductSpecItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MaterialComparisonTest {

  private fun sampleProduct(
    id: String,
    skus: List<ProductSkuOption>,
    baseSpecs: List<ProductSpecItem> = listOf(
      ProductSpecItem(name = "Thickness", value = "9", unit = "mm", key = "thickness_mm"),
    ),
  ) = ProductItem(
    id = id,
    name = "Architectural Tile $id",
    brandName = "Buildose Brand",
    categoryId = "c1",
    categoryName = "Tiles",
    shortDescription = "Sample tile",
    startingPrice = "₹120",
    unit = "Sq.Ft",
    isAvailable = true,
    isFeatured = false,
    skus = skus,
    specifications = baseSpecs,
  )

  @Test
  fun resolveCompareColumns_defaultsToFirstSkuAndUsesSelectedSkuWhenSet() {
    val skuA = ProductSkuOption(
      id = "s1",
      skuCode = "TILE-9MM",
      name = "9mm Matte",
      variantLabel = "9mm Matte",
      pricePerUnit = "₹120",
      unit = "Sq.Ft",
      isAvailable = true,
    )
    val skuB = ProductSkuOption(
      id = "s2",
      skuCode = "TILE-12MM",
      name = "12mm Gloss",
      variantLabel = "12mm Gloss",
      pricePerUnit = "₹180",
      unit = "Sq.Ft",
      isAvailable = false,
      specOverrides = mapOf("thickness_mm" to "12"),
      variantSpecs = listOf(ProductSpecItem(name = "Finish", value = "Gloss")),
    )
    val p1 = sampleProduct("p1", listOf(skuA, skuB))
    val p2 = sampleProduct("p2", emptyList())

    val defaultCols = resolveCompareColumns(listOf(p1, p2), emptyMap())
    assertEquals("s1", defaultCols[0].activeSku?.id)
    assertNull(defaultCols[1].activeSku)
    assertEquals("9", defaultCols[0].effectiveSpecs.first { it.name == "Thickness" }.value)

    val selectedCols = resolveCompareColumns(listOf(p1, p2), mapOf("p1" to "s2"))
    assertEquals("s2", selectedCols[0].activeSku?.id)
    assertEquals("12", selectedCols[0].effectiveSpecs.first { it.name == "Thickness" }.value)
    assertEquals("Gloss", selectedCols[0].effectiveSpecs.first { it.name == "Finish" }.value)

    val keys = resolveCompareSpecKeys(selectedCols)
    assertTrue("Thickness" in keys)
    assertTrue("Finish" in keys)
  }

  @Test
  fun resolveCompareColumns_fallsBackToFirstSkuWhenSelectionIsStale() {
    val skuA = ProductSkuOption(
      id = "s1",
      skuCode = "SKU-1",
      name = "Default",
      variantLabel = "Default",
      pricePerUnit = "₹100",
      unit = "Sq.Ft",
      isAvailable = true,
    )
    val p1 = sampleProduct("p1", listOf(skuA))

    val cols = resolveCompareColumns(listOf(p1), mapOf("p1" to "missing-sku"))
    assertEquals("s1", cols.single().activeSku?.id)
  }
}

package com.example.recloth.data.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Guards the bundled data: every category must ship a file that parses into a usable list. */
class BundledCatalogTest {

    // Gradle runs unit tests with the module directory as the working directory.
    private val assetsDir = File("src/main/assets")

    @Test
    fun `every category has a parseable asset with products`() {
        for (category in Category.entries) {
            val file = File(assetsDir, category.assetFile)
            assertTrue("Missing asset ${file.path}", file.exists())
            val products = CatalogParser.parse(file.readText())
            assertTrue("${category.name} has only ${products.size} products", products.size >= 20)
            assertEquals("${category.name} has duplicate ids", products.size, products.map { it.id }.toSet().size)
            assertTrue(products.all { it.points > 0 })
        }
    }

    @Test
    fun `default category exists`() {
        assertEquals(Category.Shirts, Category.Default)
        assertEquals(Category.Jeans, Category.fromName("Jeans"))
        assertEquals(null, Category.fromName("nope"))
    }
}

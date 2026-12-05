package com.example.recloth.data.catalog

import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogParserTest {

    @Test
    fun `parses valid entries into products`() {
        val products = CatalogParser.parse(
            """[{"names":"HAMPTONS","images":"https://img/1.jpg","prices":"Rs. 989"}]"""
        )
        assertEquals(listOf(Product("HAMPTONS|https://img/1.jpg", "HAMPTONS", "https://img/1.jpg", 989)), products)
    }

    @Test
    fun `drops entries missing a brand, image or price`() {
        val products = CatalogParser.parse(
            """
            [
              {"names":"A","images":null,"prices":"Rs. 1"},
              {"names":" ","images":"https://img/2.jpg","prices":"Rs. 2"},
              {"names":"C","images":"https://img/3.jpg","prices":null},
              {"names":"D","images":"https://img/4.jpg"},
              {"images":"https://img/5.jpg","prices":"Rs. 5"},
              {"names":"F","images":"https://img/6.jpg","prices":"Rs. 6"}
            ]
            """
        )
        assertEquals(listOf("F"), products.map { it.brand })
    }

    @Test
    fun `rejects non-https image urls`() {
        val products = CatalogParser.parse(
            """[{"names":"A","images":"http://img/1.jpg","prices":"Rs. 1"},{"names":"B","images":"data:x","prices":"Rs. 1"}]"""
        )
        assertTrue(products.isEmpty())
    }

    @Test
    fun `removes duplicates so ids are unique list keys`() {
        val products = CatalogParser.parse(
            """
            [
              {"names":"A","images":"https://img/1.jpg","prices":"Rs. 10"},
              {"names":"A","images":"https://img/1.jpg","prices":"Rs. 12"},
              {"names":"A","images":"https://img/2.jpg","prices":"Rs. 10"}
            ]
            """
        )
        assertEquals(2, products.size)
        assertEquals(products.size, products.map { it.id }.toSet().size)
    }

    @Test
    fun `ignores unknown fields`() {
        val products = CatalogParser.parse(
            """[{"names":"A","images":"https://img/1.jpg","prices":"Rs. 1","rating":4.5}]"""
        )
        assertEquals(1, products.size)
    }

    @Test(expected = SerializationException::class)
    fun `malformed json throws`() {
        CatalogParser.parse("""[{"names":""")
    }

    @Test
    fun `parses points from rupee prices`() {
        assertEquals(989, CatalogParser.parsePoints("Rs. 989"))
        assertEquals(1299, CatalogParser.parsePoints("Rs. 1,299"))
        assertEquals(42, CatalogParser.parsePoints("42"))
        assertNull(CatalogParser.parsePoints("Rs."))
        assertNull(CatalogParser.parsePoints(""))
        assertNull(CatalogParser.parsePoints(null))
        assertNull(CatalogParser.parsePoints("Rs. 99999999999")) // would overflow Int
    }
}

package com.example

import com.example.data.IndianCollegesCatalog
import com.example.data.SeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IndianCollegesCatalogTest {

    @Test
    fun `catalog provides at least 500 unique Indian campuses`() {
        val campuses = IndianCollegesCatalog.ALL_CAMPUSES
        assertTrue(
            "Expected >= 500 campuses, found ${campuses.size}",
            campuses.size >= 500
        )
        val distinctIds = campuses.map { it.id }.toSet()
        assertEquals(
            "All campus IDs must be unique",
            campuses.size,
            distinctIds.size
        )
        assertTrue(campuses.all { it.id.isNotBlank() && it.name.isNotBlank() && it.cityCluster.isNotBlank() })
        val firestoreIdRegex = Regex("^[a-zA-Z0-9_\\-]{1,128}$")
        assertTrue(
            "Every campus ID must be valid as a Firestore document ID",
            campuses.all { firestoreIdRegex.matches(it.id) }
        )
    }

    @Test
    fun `catalog covers major Indian city clusters and flagship institutions`() {
        val campuses = IndianCollegesCatalog.ALL_CAMPUSES
        val names = campuses.map { it.name.lowercase() }
        assertTrue(names.any { it.contains("iit delhi") })
        assertTrue(names.any { it.contains("iit bombay") })
        assertTrue(names.any { it.contains("nit tiruchirappalli") })
        assertTrue(names.any { it.contains("bits pilani") })
        assertTrue(names.any { it.contains("anna university") })
        assertTrue(names.any { it.contains("jadavpur") })

        val clusters = campuses.map { it.cityCluster }.toSet()
        listOf(
            "Delhi NCR",
            "Mumbai",
            "Bengaluru",
            "Pune",
            "Hyderabad",
            "Chennai",
            "Kolkata",
            "Jaipur & Pilani",
            "Patna & Ranchi",
            "Kochi & Kerala",
        ).forEach { expected ->
            assertTrue("Missing city cluster: $expected", expected in clusters)
        }
    }

    @Test
    fun `SeedData campusById resolves built-in and custom campuses safely`() {
        val custom = com.example.data.CampusInfo(
            id = "custom-raipur-1",
            name = "Govt Engg College Raipur",
            location = "Raipur, CG",
            domain = "",
            cityCluster = "Raipur & Bilaspur",
        )
        val resolvedCustom = SeedData.campusById("custom-raipur-1", listOf(custom))
        assertEquals("Govt Engg College Raipur", resolvedCustom.name)

        val fallback = SeedData.campusById("non-existent-id")
        assertFalse(fallback.id.isBlank())
    }
}

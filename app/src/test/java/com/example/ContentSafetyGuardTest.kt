package com.example

import com.example.data.CampusInfo
import com.example.data.ContentSafetyGuard
import com.example.data.SensitivityLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentSafetyGuardTest {

    @Test
    fun `blocks public Indian phone numbers, UPI IDs, Aadhaar, and external invites`() {
        assertFalse(ContentSafetyGuard.validateContentSafety("Ping me on 9876543210").allowed)
        assertFalse(ContentSafetyGuard.validateContentSafety("Call +91 98765 43210 after class").allowed)
        assertFalse(ContentSafetyGuard.validateContentSafety("Send chai money to aarav@okicici").allowed)
        assertFalse(ContentSafetyGuard.validateContentSafety("Pay via 9876543210@ybl").allowed)
        assertFalse(ContentSafetyGuard.validateContentSafety("My ID is 1234 5678 9012").allowed)
        assertFalse(ContentSafetyGuard.validateContentSafety("Join chat.whatsapp.com/ABC123").allowed)
        assertFalse(ContentSafetyGuard.validateContentSafety("Join t.me/+secretlink").allowed)
    }

    @Test
    fun `allows normal campus conversation without false positives`() {
        assertTrue(ContentSafetyGuard.validateContentSafety("Looking for two people for Smart India Hackathon at library 3rd floor.").allowed)
        assertTrue(ContentSafetyGuard.validateContentSafety("Chai meetup near North Gate at 6 PM today!").allowed)
        assertTrue(ContentSafetyGuard.validateContentSafety("Room 204 hostel chess tournament tonight").allowed)
    }

    @Test
    fun `validates Indian academic email domains including custom campuses`() {
        assertTrue(ContentSafetyGuard.isValidAcademicEmail("aarav@iitd.ac.in"))
        assertTrue(ContentSafetyGuard.isValidAcademicEmail("ananya@pilani.bits-pilani.ac.in"))
        assertTrue(ContentSafetyGuard.isValidAcademicEmail("student@nitt.edu"))
        assertTrue(ContentSafetyGuard.isValidAcademicEmail("student@college.edu.in"))
        assertFalse(ContentSafetyGuard.isValidAcademicEmail("student@gmail.com"))

        val customCampus = CampusInfo(
            id = "custom-1",
            name = "City Engineering Institute",
            location = "Indore, MP",
            domain = "cityengg.org",
            cityCluster = "Bhopal & Indore",
        )
        assertTrue(ContentSafetyGuard.isValidAcademicEmail("user@cityengg.org", listOf(customCampus)))
    }

    @Test
    fun `resolveSensitivity enforces 18+ blur automatically on After-Dark tag`() {
        assertEquals(
            SensitivityLevel.ADULT_18,
            ContentSafetyGuard.resolveSensitivity(SensitivityLevel.NONE, "After-Dark 🌙")
        )
        assertEquals(
            SensitivityLevel.DISTRESSING,
            ContentSafetyGuard.resolveSensitivity(SensitivityLevel.DISTRESSING, "Confessions")
        )
        assertEquals(
            SensitivityLevel.NONE,
            ContentSafetyGuard.resolveSensitivity(SensitivityLevel.NONE, "Campus life")
        )
    }
}

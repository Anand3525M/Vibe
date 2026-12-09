package com.example.data

enum class SensitivityLevel(
    val key: String,
    val badgeLabel: String,
    val overlayTitle: String,
    val overlaySubtitle: String,
) {
    NONE(
        key = "none",
        badgeLabel = "Standard",
        overlayTitle = "",
        overlaySubtitle = "",
    ),
    SENSITIVE(
        key = "sensitive",
        badgeLabel = "Sensitive media",
        overlayTitle = "The following media includes potentially sensitive content",
        overlaySubtitle = "Tap View to reveal for this session, or enable auto-reveal in Settings.",
    ),
    ADULT_18(
        key = "adult_18",
        badgeLabel = "18+ After-Dark",
        overlayTitle = "18+ Adult / After-Dark content warning",
        overlaySubtitle = "Consensual 18+ campus discussion. Blurred by default for your privacy.",
    ),
    DISTRESSING(
        key = "distressing",
        badgeLabel = "Mental health / heavy",
        overlayTitle = "May contain distressing or heavy personal topics",
        overlaySubtitle = "Take care before viewing. Campus support resources stay one tap away.",
    );

    val requiresBlur: Boolean get() = this != NONE

    companion object {
        fun fromKey(key: String?): SensitivityLevel =
            entries.firstOrNull { it.key == key } ?: NONE
    }
}

data class SafetyCheckResult(
    val allowed: Boolean,
    val violationMessage: String? = null,
)

object ContentSafetyGuard {
    // 10-digit Indian mobile numbers (e.g., 9876543210, +91 98765 43210)
    private val INDIAN_PHONE_REGEX = Regex("(?<!\\d)(?:\\+91[\\s\\-]?|0)?[6-9]\\d{4}[\\s\\-]?\\d{5}(?!\\d)")

    // Common Indian UPI handles (@ybl, @okaxis, @paytm, @ibl, etc.)
    private val UPI_ID_REGEX = Regex(
        "[a-zA-Z0-9._\\-]{2,}@(okaxis|okicici|okhdfcbank|oksbi|ybl|ibl|axl|paytm|upi|apl|fbl|icici|sbi|hdfcbank|kotak|pingpay|waicici|wahdfcbank|wasbi|jio|airtel)\\b",
        RegexOption.IGNORE_CASE,
    )

    // External unverified chat invite links (WhatsApp / Telegram / shorteners)
    private val EXTERNAL_INVITE_REGEX = Regex(
        "(chat\\.whatsapp\\.com|wa\\.me/|t\\.me/\\+|telegram\\.me/|bit\\.ly/|tinyurl\\.com/)",
        RegexOption.IGNORE_CASE,
    )

    // Aadhaar-like 12-digit grouped numbers
    private val AADHAAR_REGEX = Regex("\\b\\d{4}[\\s\\-]\\d{4}[\\s\\-]\\d{4}\\b")

    // Zero-tolerance CSAM / minor exploitation terms
    private val PROHIBITED_MINOR_REGEX = Regex(
        "\\b(csam|child\\s*porn|underage\\s*nudes?|minor\\s*sex)\\b",
        RegexOption.IGNORE_CASE,
    )

    // Academic email format supporting global .edu and Indian .ac.in / .edu.in / .co.in / .res.in / .ernet.in / .in
    private val ACADEMIC_EMAIL_REGEX = Regex(
        "^[^\\s@]+@[^\\s@]+\\.(edu|ac\\.in|edu\\.in|co\\.in|org\\.in|res\\.in|ernet\\.in|in)$",
        RegexOption.IGNORE_CASE,
    )

    private val GENERAL_EMAIL_REGEX = Regex(
        "^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$",
        RegexOption.IGNORE_CASE,
    )

    fun validateContentSafety(text: String): SafetyCheckResult {
        val clean = text.trim()
        if (clean.isEmpty()) return SafetyCheckResult(allowed = true)

        if (PROHIBITED_MINOR_REGEX.containsMatchIn(clean)) {
            return SafetyCheckResult(
                allowed = false,
                violationMessage = "Zero-tolerance policy: prohibited minor safety keywords detected."
            )
        }
        if (INDIAN_PHONE_REGEX.containsMatchIn(clean)) {
            return SafetyCheckResult(
                allowed = false,
                violationMessage = "Privacy guard: do not post mobile numbers publicly. Move to a Stage 3 mutual chat first."
            )
        }
        if (UPI_ID_REGEX.containsMatchIn(clean)) {
            return SafetyCheckResult(
                allowed = false,
                violationMessage = "Anti-scam guard: UPI IDs cannot be shared publicly on campus feeds."
            )
        }
        if (AADHAAR_REGEX.containsMatchIn(clean)) {
            return SafetyCheckResult(
                allowed = false,
                violationMessage = "Privacy guard: ID/Aadhaar numbers are blocked to protect against doxxing."
            )
        }
        if (EXTERNAL_INVITE_REGEX.containsMatchIn(clean)) {
            return SafetyCheckResult(
                allowed = false,
                violationMessage = "Anti-spam guard: external WhatsApp/Telegram invite links are blocked here."
            )
        }
        return SafetyCheckResult(allowed = true)
    }

    fun isValidAcademicEmail(email: String, customCampuses: List<CampusInfo> = emptyList()): Boolean {
        val clean = email.trim()
        if (clean.isBlank()) return false
        if (ACADEMIC_EMAIL_REGEX.matches(clean)) return true
        val domain = clean.substringAfter("@", "").lowercase()
        if (domain.isBlank()) return false
        return (customCampuses + IndianCollegesCatalog.ALL_CAMPUSES).any { campus ->
            campus.domain.isNotBlank() && domain.equals(campus.domain, ignoreCase = true)
        }
    }

    fun isValidGeneralEmail(email: String): Boolean {
        return GENERAL_EMAIL_REGEX.matches(email.trim())
    }

    fun resolveSensitivity(requestedLevel: SensitivityLevel, tag: String): SensitivityLevel {
        if (requestedLevel != SensitivityLevel.NONE) return requestedLevel
        return if (tag.contains("After-Dark", ignoreCase = true)) {
            SensitivityLevel.ADULT_18
        } else {
            SensitivityLevel.NONE
        }
    }
}

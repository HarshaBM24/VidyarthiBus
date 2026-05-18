package com.vidyarthibus.data.model

data class CrowdReport(
    val reportId: String = "",
    val routeId: String = "",
    val userId: String = "",
    val status: CrowdStatus = CrowdStatus.EMPTY,
    val timestamp: Long = System.currentTimeMillis(),
    val userLat: Double = 0.0,
    val userLng: Double = 0.0,
    val stopName: String = ""
)

enum class CrowdStatus(val label: String, val level: Int) {
    EMPTY("Empty - Seats Available", 0),
    SEATED("Seated - Few Seats Left", 1),
    FULL("Full - No Seats", 2);

    companion object {
        fun fromLevel(level: Int): CrowdStatus = values().find { it.level == level } ?: EMPTY
        fun fromString(value: String): CrowdStatus = values().find { it.name == value } ?: EMPTY
    }
}

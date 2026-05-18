package com.vidyarthibus.data.model

data class RouteStatus(
    val routeId: String = "",
    val crowdStatus: CrowdStatus = CrowdStatus.EMPTY,
    val lastUpdated: Long = 0L,
    val reportCount: Int = 0,
    val sharedAutoNumbers: List<String> = emptyList()
) {
    // Returns true if the last report is within 15 minutes (data is fresh)
    fun isDataFresh(): Boolean {
        val fifteenMinutes = 15 * 60 * 1000L
        return (System.currentTimeMillis() - lastUpdated) < fifteenMinutes
    }

    fun getCrowdPercentage(): Int = when (crowdStatus) {
        CrowdStatus.EMPTY -> 15
        CrowdStatus.SEATED -> 55
        CrowdStatus.FULL -> 100
    }
}

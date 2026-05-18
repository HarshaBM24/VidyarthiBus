package com.vidyarthibus.data.repository

import com.google.firebase.database.*
import com.vidyarthibus.data.model.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class BusRepository {

    private val db = FirebaseDatabase.getInstance()
    private val routesRef = db.getReference("routes")
    private val reportsRef = db.getReference("reports")
    private val statusRef = db.getReference("route_status")
    private val autoRef = db.getReference("shared_autos")

    // ── Seed default routes (called once on first launch) ──────────────────
    suspend fun seedRoutesIfEmpty() {
        val snapshot = routesRef.get().await()
        if (!snapshot.exists()) {
            val defaultRoutes = listOf(
                BusRoute("route_1", "Bus 1", "College Express", "City Center", "VTU Campus",
                    listOf("City Center", "Market Stop", "Bridge Stop", "VTU Gate", "VTU Campus")),
                BusRoute("route_2", "Bus 2", "Village Shuttle", "Outer Village", "VTU Campus",
                    listOf("Outer Village", "Highway Cross", "Town Hall", "VTU Gate", "VTU Campus")),
                BusRoute("route_3", "Bus 3", "North Line", "North Colony", "VTU Campus",
                    listOf("North Colony", "Railway Station", "Bus Stand", "VTU Gate", "VTU Campus")),
                BusRoute("route_4", "Bus 4", "South Link", "South Town", "VTU Campus",
                    listOf("South Town", "Industrial Area", "Hospital Road", "VTU Gate", "VTU Campus"))
            )
            defaultRoutes.forEach { route ->
                routesRef.child(route.routeId).setValue(route).await()
                // Seed default shared auto numbers per route
                val autos = listOf("+91-98765-43210", "+91-87654-32109")
                autoRef.child(route.routeId).setValue(autos).await()
            }
        }
    }

    // ── Fetch all routes once ───────────────────────────────────────────────
    suspend fun getRoutes(): List<BusRoute> {
        val snapshot = routesRef.get().await()
        return snapshot.children.mapNotNull { child ->
            child.getValue(BusRoute::class.java)
        }
    }

    // ── Live crowd status for a single route ───────────────────────────────
    fun observeRouteStatus(routeId: String): Flow<RouteStatus> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val status = buildRouteStatus(routeId, snapshot)
                trySend(status)
            }
            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        statusRef.child(routeId).addValueEventListener(listener)
        awaitClose { statusRef.child(routeId).removeEventListener(listener) }
    }

    // ── Live status for ALL routes (home screen) ────────────────────────────
    fun observeAllStatuses(): Flow<Map<String, RouteStatus>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val map = mutableMapOf<String, RouteStatus>()
                snapshot.children.forEach { child ->
                    val routeId = child.key ?: return@forEach
                    map[routeId] = buildRouteStatus(routeId, child)
                }
                trySend(map)
            }
            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        statusRef.addValueEventListener(listener)
        awaitClose { statusRef.removeEventListener(listener) }
    }

    private fun buildRouteStatus(routeId: String, snapshot: DataSnapshot): RouteStatus {
        val statusStr = snapshot.child("crowdStatus").getValue(String::class.java) ?: "EMPTY"
        val lastUpdated = snapshot.child("lastUpdated").getValue(Long::class.java) ?: 0L
        val reportCount = snapshot.child("reportCount").getValue(Int::class.java) ?: 0
        return RouteStatus(
            routeId = routeId,
            crowdStatus = CrowdStatus.fromString(statusStr),
            lastUpdated = lastUpdated,
            reportCount = reportCount
        )
    }

    // ── Submit a crowd report ───────────────────────────────────────────────
    suspend fun submitReport(report: CrowdReport): Result<Unit> {
        return try {
            val reportId = reportsRef.child(report.routeId).push().key
                ?: return Result.failure(Exception("Failed to generate report ID"))

            val reportWithId = report.copy(reportId = reportId)

            // Save full report for history
            reportsRef.child(report.routeId).child(reportId).setValue(reportWithId).await()

            // Update aggregated status (this is what the live meter reads)
            val statusUpdate = mapOf(
                "crowdStatus" to report.status.name,
                "lastUpdated" to report.timestamp,
                "reportCount" to ServerValue.increment(1)
            )
            statusRef.child(report.routeId).updateChildren(statusUpdate).await()

            // Auto-expire: schedule cleanup via a flag (actual expiry handled client-side via isDataFresh())
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ── Get shared auto numbers for a route ────────────────────────────────
    suspend fun getSharedAutos(routeId: String): List<String> {
        val snapshot = autoRef.child(routeId).get().await()
        return snapshot.children.mapNotNull { it.getValue(String::class.java) }
    }

    // ── Cleanup stale reports older than 15 min ────────────────────────────
    suspend fun cleanupStaleStatus(routeId: String) {
        val snapshot = statusRef.child(routeId).child("lastUpdated").get().await()
        val lastUpdated = snapshot.getValue(Long::class.java) ?: return
        val fifteenMin = 15 * 60 * 1000L
        if (System.currentTimeMillis() - lastUpdated > fifteenMin) {
            statusRef.child(routeId).child("crowdStatus").setValue(CrowdStatus.EMPTY.name).await()
        }
    }
}

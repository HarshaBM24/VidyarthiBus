package com.vidyarthibus.data.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class BusRoute(
    val routeId: String = "",
    val routeNumber: String = "",
    val routeName: String = "",
    val startPoint: String = "",
    val endPoint: String = "",
    val stops: List<String> = emptyList()
) : Parcelable

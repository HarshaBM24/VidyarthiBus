package com.vidyarthibus.ui.home

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.vidyarthibus.R
import com.vidyarthibus.data.model.BusRoute
import com.vidyarthibus.data.model.CrowdStatus
import com.vidyarthibus.data.model.RouteStatus
import com.vidyarthibus.databinding.ItemRouteBinding
import com.vidyarthibus.util.toRelativeTime

data class RouteItem(val route: BusRoute, val status: RouteStatus?)

class RouteAdapter(
    private val onItemClick: (BusRoute) -> Unit
) : ListAdapter<RouteItem, RouteAdapter.RouteViewHolder>(DIFF_CALLBACK) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RouteViewHolder {
        val binding = ItemRouteBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return RouteViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RouteViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class RouteViewHolder(private val binding: ItemRouteBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: RouteItem) {
            val (route, status) = item
            binding.apply {
                tvRouteNumber.text = route.routeNumber
                tvRouteName.text = route.routeName
                tvRouteEndpoints.text = "${route.startPoint} → ${route.endPoint}"

                val routeStatus = status ?: RouteStatus(routeId = route.routeId)
                val crowdStatus = if (routeStatus.isDataFresh()) routeStatus.crowdStatus
                                  else CrowdStatus.EMPTY

                // Crowd Meter progress bar
                progressCrowd.progress = routeStatus.getCrowdPercentage()

                // Color-code the status
                val (color, icon) = when (crowdStatus) {
                    CrowdStatus.EMPTY   -> Pair("#4CAF50", "🟢")
                    CrowdStatus.SEATED  -> Pair("#FF9800", "🟡")
                    CrowdStatus.FULL    -> Pair("#F44336", "🔴")
                }
                tvCrowdStatus.text = "$icon ${crowdStatus.label}"
                tvCrowdStatus.setTextColor(Color.parseColor(color))
                progressCrowd.progressTintList =
                    android.content.res.ColorStateList.valueOf(Color.parseColor(color))

                // Last updated
                if (routeStatus.lastUpdated > 0 && routeStatus.isDataFresh()) {
                    tvLastUpdated.text = "Updated ${routeStatus.lastUpdated.toRelativeTime()}"
                } else {
                    tvLastUpdated.text = "No recent reports"
                }

                tvReportCount.text = "${routeStatus.reportCount} reports today"

                root.setOnClickListener { onItemClick(route) }
            }
        }
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<RouteItem>() {
            override fun areItemsTheSame(old: RouteItem, new: RouteItem) =
                old.route.routeId == new.route.routeId
            override fun areContentsTheSame(old: RouteItem, new: RouteItem) = old == new
        }
    }
}

package com.vidyarthibus.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.vidyarthibus.databinding.ActivityMainBinding
import com.vidyarthibus.ui.report.ReportActivity
import com.vidyarthibus.util.EXTRA_ROUTE_ID
import com.vidyarthibus.util.EXTRA_ROUTE_NAME
import com.vidyarthibus.util.EXTRA_ROUTE_NUMBER
import com.vidyarthibus.util.toast
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()
    private lateinit var routeAdapter: RouteAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecyclerView()
        setupSwipeRefresh()
        observeState()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "Vidyarthi-Bus"
    }

    private fun setupRecyclerView() {
        routeAdapter = RouteAdapter { route ->
            // Navigate to report screen when a route card is tapped
            val intent = Intent(this, ReportActivity::class.java).apply {
                putExtra(EXTRA_ROUTE_ID, route.routeId)
                putExtra(EXTRA_ROUTE_NUMBER, route.routeNumber)
                putExtra(EXTRA_ROUTE_NAME, route.routeName)
            }
            startActivity(intent)
        }
        binding.rvRoutes.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = routeAdapter
        }
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.refreshRoutes()
        }
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.swipeRefresh.isRefreshing = state.isLoading

                    if (state.error != null) {
                        toast("Error: ${state.error}")
                    }

                    if (state.routes.isEmpty() && !state.isLoading) {
                        binding.tvEmpty.visibility = View.VISIBLE
                        binding.rvRoutes.visibility = View.GONE
                    } else {
                        binding.tvEmpty.visibility = View.GONE
                        binding.rvRoutes.visibility = View.VISIBLE
                    }

                    // Combine routes with their live statuses and update adapter
                    val items = state.routes.map { route ->
                        RouteItem(route, state.statuses[route.routeId])
                    }
                    routeAdapter.submitList(items)
                }
            }
        }
    }
}

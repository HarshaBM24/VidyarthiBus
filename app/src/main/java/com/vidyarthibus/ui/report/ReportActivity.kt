package com.vidyarthibus.ui.report

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.chip.Chip
import com.vidyarthibus.R
import com.vidyarthibus.data.model.CrowdStatus
import com.vidyarthibus.databinding.ActivityReportBinding
import com.vidyarthibus.util.*
import kotlinx.coroutines.launch

class ReportActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReportBinding
    private val viewModel: ReportViewModel by viewModels()

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions.values.any { it }
        if (granted) submitReportWithLocation()
        else toast("Location permission required to report bus status")
    }

    private var routeId = ""
    private var routeNumber = ""
    private var routeName = ""
    private var selectedStatus: CrowdStatus = CrowdStatus.EMPTY

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReportBinding.inflate(layoutInflater)
        setContentView(binding.root)

        routeId = intent.getStringExtra(EXTRA_ROUTE_ID) ?: ""
        routeNumber = intent.getStringExtra(EXTRA_ROUTE_NUMBER) ?: ""
        routeName = intent.getStringExtra(EXTRA_ROUTE_NAME) ?: ""

        setupToolbar()
        setupRouteInfo()
        setupStatusSelector()
        setupReportButton()
        setupAutoSection()
        observeState()

        viewModel.init(routeId)
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = "$routeNumber - $routeName"
            setDisplayHomeAsUpEnabled(true)
        }
        binding.toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }
    }

    private fun setupRouteInfo() {
        binding.tvRouteTitle.text = "$routeNumber • $routeName"
    }

    private fun setupStatusSelector() {
        // Default selection
        selectStatus(CrowdStatus.EMPTY)

        binding.btnEmpty.setOnClickListener { selectStatus(CrowdStatus.EMPTY) }
        binding.btnSeated.setOnClickListener { selectStatus(CrowdStatus.SEATED) }
        binding.btnFull.setOnClickListener { selectStatus(CrowdStatus.FULL) }
    }

    private fun selectStatus(status: CrowdStatus) {
        selectedStatus = status
        val (emptyAlpha, seatedAlpha, fullAlpha) = when (status) {
            CrowdStatus.EMPTY   -> Triple(1f, 0.4f, 0.4f)
            CrowdStatus.SEATED  -> Triple(0.4f, 1f, 0.4f)
            CrowdStatus.FULL    -> Triple(0.4f, 0.4f, 1f)
        }
        binding.btnEmpty.alpha = emptyAlpha
        binding.btnSeated.alpha = seatedAlpha
        binding.btnFull.alpha = fullAlpha
        binding.tvSelectedStatus.text = "Selected: ${status.label}"
    }

    private fun setupReportButton() {
        binding.btnReport.setOnClickListener {
            checkLocationAndSubmit()
        }
    }

    private fun checkLocationAndSubmit() {
        val fineGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {
            submitReportWithLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun submitReportWithLocation() {
        lifecycleScope.launch {
            binding.btnReport.isEnabled = false
            val location = LocationUtil.getCurrentLocation(this@ReportActivity)
            val selectedStop = binding.spinnerStop.selectedItem?.toString() ?: "Unknown Stop"
            viewModel.submitReport(selectedStatus, location, selectedStop)
        }
    }

    private fun setupAutoSection() {
        binding.tvAutoTitle.text = "🚗 Shared Auto Alternatives"
    }

    private fun populateAutoChips(numbers: List<String>) {
        binding.chipGroupAutos.removeAllViews()
        if (numbers.isEmpty()) {
            binding.tvNoAutos.visibility = View.VISIBLE
            return
        }
        binding.tvNoAutos.visibility = View.GONE
        numbers.forEach { number ->
            val chip = Chip(this).apply {
                text = number
                isClickable = true
                setOnClickListener { dialNumber(number) }
            }
            binding.chipGroupAutos.addView(chip)
        }
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->

                    // Live crowd meter
                    val routeStatus = state.routeStatus
                    val crowdStatus = if (routeStatus.isDataFresh()) routeStatus.crowdStatus
                                      else CrowdStatus.EMPTY
                    val percentage = routeStatus.getCrowdPercentage()

                    binding.progressCrowdMeter.progress = percentage
                    binding.tvCrowdLabel.text = crowdStatus.label
                    binding.tvLastUpdate.text = if (routeStatus.lastUpdated > 0 && routeStatus.isDataFresh())
                        "Last updated: ${routeStatus.lastUpdated.toRelativeTime()}"
                    else "No recent reports — be the first!"

                    val crowdColor = when (crowdStatus) {
                        CrowdStatus.EMPTY   -> "#4CAF50"
                        CrowdStatus.SEATED  -> "#FF9800"
                        CrowdStatus.FULL    -> "#F44336"
                    }
                    binding.progressCrowdMeter.progressTintList =
                        android.content.res.ColorStateList.valueOf(Color.parseColor(crowdColor))
                    binding.tvCrowdLabel.setTextColor(Color.parseColor(crowdColor))

                    // Shared autos
                    populateAutoChips(state.sharedAutos)

                    // Submission state
                    binding.btnReport.isEnabled = !state.isSubmitting
                    binding.progressSubmit.visibility = if (state.isSubmitting) View.VISIBLE else View.GONE

                    if (state.submitSuccess) {
                        toast("✅ Report submitted! Crowd status updated.")
                        viewModel.clearSubmitSuccess()
                    }

                    if (state.locationError) {
                        longToast("⚠️ Could not get your location. Make sure GPS is on and you are near the bus stop.")
                        viewModel.clearError()
                    }

                    state.error?.let { err ->
                        toast("Error: $err")
                        viewModel.clearError()
                    }
                }
            }
        }
    }
}

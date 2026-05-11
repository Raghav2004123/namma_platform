package com.namma.platform

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.namma.platform.adapters.TrainAdapter
import com.namma.platform.utils.DataRepository
import com.namma.platform.utils.KannadaTTSHelper
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var spinnerStation: Spinner
    private lateinit var rvTrains: RecyclerView
    private lateinit var tvNoTrains: View
    private lateinit var tvStationKannada: TextView
    private lateinit var tvCurrentTime: TextView
    private lateinit var tvUserGreeting: TextView
    private lateinit var tvLogout: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvLoadingMsg: TextView
    private lateinit var trainAdapter: TrainAdapter
    private lateinit var ttsHelper: KannadaTTSHelper
    private lateinit var auth: FirebaseAuth

    private var selectedStationId = "YPR"
    private val executor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()
        if (auth.currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        DataRepository.loadData(this)
        ttsHelper = KannadaTTSHelper(this)

        initViews()
        setupUserGreeting()
        setupStationSpinner()
        setupRecyclerView()
        updateCurrentTime()
    }

    private fun initViews() {
        spinnerStation   = findViewById(R.id.spinnerStation)
        rvTrains         = findViewById(R.id.rvTrains)
        tvNoTrains       = findViewById(R.id.tvNoTrains)
        tvStationKannada = findViewById(R.id.tvStationKannada)
        tvCurrentTime    = findViewById(R.id.tvCurrentTime)
        tvUserGreeting   = findViewById(R.id.tvUserGreeting)
        tvLogout         = findViewById(R.id.tvLogout)
        progressBar      = findViewById(R.id.progressBar)
        tvLoadingMsg     = findViewById(R.id.tvLoadingMsg)
        tvLogout.setOnClickListener { confirmLogout() }
    }

    private fun setupUserGreeting() {
        val user = auth.currentUser
        val name = user?.displayName?.split(" ")?.firstOrNull()
            ?: user?.email?.substringBefore("@")
            ?: "ಸ್ನೇಹಿತ"
        tvUserGreeting.text = "ನಮಸ್ಕಾರ, $name 👋"
    }

    private fun confirmLogout() {
        AlertDialog.Builder(this)
            .setTitle("ಲಾಗ್ ಔಟ್")
            .setMessage("ನೀವು ಖಂಡಿತವಾಗಿಯೂ ಲಾಗ್ ಔಟ್ ಮಾಡಲು ಬಯಸುತ್ತೀರಾ?")
            .setPositiveButton("ಹೌದು") { _, _ ->
                auth.signOut()
                startActivity(Intent(this, LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
                finish()
            }
            .setNegativeButton("ಇಲ್ಲ", null)
            .show()
    }

    private fun setupStationSpinner() {
        val stations = DataRepository.getStations()
        val stationNames = stations.map { it.name }
        val adapter = ArrayAdapter(this, R.layout.spinner_item, stationNames)
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item)
        spinnerStation.adapter = adapter
        spinnerStation.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedStationId = stations[position].id
                tvStationKannada.text = stations[position].kannadaName
                loadTrains()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun setupRecyclerView() {
        trainAdapter = TrainAdapter(
            trains = emptyList(),
            onTrainClick = { arrival ->
                startActivity(Intent(this, TrainDetailActivity::class.java).apply {
                    putExtra("TRAIN_NO", arrival.train.trainNo)
                    putExtra("STATION_ID", selectedStationId)
                })
            },
            onAnnounceClick = { arrival -> ttsHelper.speak(arrival.train.announcementKannada) }
        )
        rvTrains.layoutManager = LinearLayoutManager(this)
        rvTrains.adapter = trainAdapter
    }

    private fun loadTrains() {
        // Show loading state
        setLoading(true)
        rvTrains.visibility = View.GONE
        tvNoTrains.visibility = View.GONE

        val stationId = selectedStationId

        // Fetch on background thread — API call must not run on main thread
        executor.execute {
            val arrivals = DataRepository.getUpcomingTrains(stationId)

            // Update UI on main thread
            runOnUiThread {
                setLoading(false)
                if (arrivals.isEmpty()) {
                    tvNoTrains.visibility = View.VISIBLE
                    rvTrains.visibility = View.GONE
                } else {
                    tvNoTrains.visibility = View.GONE
                    rvTrains.visibility = View.VISIBLE
                    trainAdapter.updateTrains(arrivals)
                }
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        progressBar.visibility  = if (loading) View.VISIBLE else View.GONE
        tvLoadingMsg.visibility = if (loading) View.VISIBLE else View.GONE
    }

    private fun updateCurrentTime() {
        val cal = java.util.Calendar.getInstance()
        tvCurrentTime.text = String.format(
            "%02d:%02d",
            cal.get(java.util.Calendar.HOUR_OF_DAY),
            cal.get(java.util.Calendar.MINUTE)
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        ttsHelper.shutdown()
        executor.shutdown()
    }
}

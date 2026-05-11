package com.namma.platform

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.namma.platform.models.Coach
import com.namma.platform.models.Train
import com.namma.platform.utils.DataRepository
import com.namma.platform.utils.KannadaTTSHelper

class TrainDetailActivity : AppCompatActivity() {

    private lateinit var ttsHelper: KannadaTTSHelper
    private lateinit var tvTrainNameDetail: TextView
    private lateinit var tvTrainNameKnDetail: TextView
    private lateinit var tvTrainNoDetail: TextView
    private lateinit var tvPlatformDetail: TextView
    private lateinit var tvArrivalDetail: TextView
    private lateinit var tvDepartureDetail: TextView
    private lateinit var tvRouteDetail: TextView
    private lateinit var coachContainer: LinearLayout
    private lateinit var btnSpeakDetail: TextView
    private lateinit var tvAnnouncementText: TextView
    private lateinit var tvPlatformBig: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_train_detail)

        val trainNo = intent.getStringExtra("TRAIN_NO") ?: return
        val stationId = intent.getStringExtra("STATION_ID") ?: return

        DataRepository.loadData(this)
        ttsHelper = KannadaTTSHelper(this)

        initViews()

        val train = DataRepository.getTrainByNo(trainNo) ?: return
        val timing = train.stationTimings[stationId] ?: return

        populateDetails(train, stationId, timing.platform, timing.arrival, timing.departure)
        buildCoachLayout(train.coaches)

        btnSpeakDetail.setOnClickListener {
            ttsHelper.speak(train.announcementKannada)
            tvAnnouncementText.text = train.announcementKannada
            tvAnnouncementText.visibility = View.VISIBLE
        }

        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "ರೈಲು ವಿವರ"
        }
    }

    private fun initViews() {
        tvTrainNameDetail = findViewById(R.id.tvTrainNameDetail)
        tvTrainNameKnDetail = findViewById(R.id.tvTrainNameKnDetail)
        tvTrainNoDetail = findViewById(R.id.tvTrainNoDetail)
        tvPlatformDetail = findViewById(R.id.tvPlatformDetail)
        tvArrivalDetail = findViewById(R.id.tvArrivalDetail)
        tvDepartureDetail = findViewById(R.id.tvDepartureDetail)
        tvRouteDetail = findViewById(R.id.tvRouteDetail)
        coachContainer = findViewById(R.id.coachContainer)
        btnSpeakDetail = findViewById(R.id.btnSpeakDetail)
        tvAnnouncementText = findViewById(R.id.tvAnnouncementText)
        tvPlatformBig = findViewById(R.id.tvPlatformBig)
    }

    private fun populateDetails(train: Train, stationId: String, platform: Int, arrival: String, departure: String) {
        tvTrainNameDetail.text = train.trainName
        tvTrainNameKnDetail.text = train.kannadaName
        tvTrainNoDetail.text = "ರೈಲು ಸಂಖ್ಯೆ: ${train.trainNo}"
        tvPlatformDetail.text = "ನಿಲ್ದಾಣ $platform"
        tvPlatformBig.text = platform.toString()
        tvArrivalDetail.text = "ಆಗಮನ: $arrival"
        tvDepartureDetail.text = "ನಿರ್ಗಮನ: $departure"
        tvRouteDetail.text = "${train.from} → ${train.to}"
    }

    private fun buildCoachLayout(coaches: List<Coach>) {
        coachContainer.removeAllViews()

        // Build individual coach items, expanding count
        val coachItems = mutableListOf<Pair<String, String>>() // label, color
        for (coach in coaches) {
            if (coach.type == "ENGINE" || coach.type == "GUARD") {
                coachItems.add(Pair(coach.label, coach.color))
            } else {
                for (i in 1..coach.count) {
                    val label = if (coach.count > 1) "${coach.label}\n$i" else coach.label
                    coachItems.add(Pair(label, coach.color))
                }
            }
        }

        for ((label, colorHex) in coachItems) {
            val coachCard = createCoachCard(label, colorHex)
            coachContainer.addView(coachCard)

            // Add arrow between coaches (except last)
            if (coachItems.indexOf(Pair(label, colorHex)) < coachItems.size - 1) {
                val arrow = TextView(this).apply {
                    text = "→"
                    textSize = 16f
                    setTextColor(Color.parseColor("#FFFFFF"))
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(4, 0, 4, 0)
                }
                coachContainer.addView(arrow)
            }
        }
    }

    private fun createCoachCard(label: String, colorHex: String): CardView {
        val card = CardView(this).apply {
            radius = 12f
            cardElevation = 6f
            setCardBackgroundColor(Color.parseColor(colorHex))
            val params = LinearLayout.LayoutParams(
                dpToPx(72),
                dpToPx(90)
            ).apply {
                setMargins(4, 8, 4, 8)
            }
            layoutParams = params
        }

        val inner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(4, 8, 4, 8)
        }

        val tvLabel = TextView(this).apply {
            text = label
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setShadowLayer(2f, 1f, 1f, Color.BLACK)
        }

        inner.addView(tvLabel)
        card.addView(inner)
        return card
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }

    override fun onDestroy() {
        super.onDestroy()
        ttsHelper.shutdown()
    }
}

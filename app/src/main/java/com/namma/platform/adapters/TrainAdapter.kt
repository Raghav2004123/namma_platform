package com.namma.platform.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.namma.platform.R
import com.namma.platform.models.TrainArrival
import kotlin.math.abs

class TrainAdapter(
    private var trains: List<TrainArrival>,
    private val onTrainClick: (TrainArrival) -> Unit,
    private val onAnnounceClick: (TrainArrival) -> Unit
) : RecyclerView.Adapter<TrainAdapter.TrainViewHolder>() {

    inner class TrainViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val card: CardView = view.findViewById(R.id.cardTrain)
        val tvTrainName: TextView = view.findViewById(R.id.tvTrainName)
        val tvTrainNameKn: TextView = view.findViewById(R.id.tvTrainNameKn)
        val tvTrainNo: TextView = view.findViewById(R.id.tvTrainNo)
        val tvPlatform: TextView = view.findViewById(R.id.tvPlatform)
        val tvTime: TextView = view.findViewById(R.id.tvTime)
        val tvStatus: TextView = view.findViewById(R.id.tvStatus)
        val tvRoute: TextView = view.findViewById(R.id.tvRoute)
        val btnAnnounce: TextView = view.findViewById(R.id.btnAnnounce)
        val tvBadge: TextView = view.findViewById(R.id.tvBadge)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TrainViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_train, parent, false)
        return TrainViewHolder(view)
    }

    override fun onBindViewHolder(holder: TrainViewHolder, position: Int) {
        val arrival = trains[position]
        val train = arrival.train
        val timing = arrival.timing

        holder.tvTrainName.text = train.trainName
        holder.tvTrainNameKn.text = train.kannadaName
        holder.tvTrainNo.text = "#${train.trainNo}"
        holder.tvPlatform.text = timing.platform.toString()
        holder.tvTime.text = timing.arrival
        holder.tvRoute.text = "${train.from} → ${train.to}"

        // Status label
        when {
            arrival.minutesAway <= 0 -> {
                holder.tvStatus.text = "ಬರುತ್ತಿದೆ!"
                holder.tvStatus.setBackgroundColor(0xFFFF3B30.toInt())
            }
            arrival.minutesAway <= 10 -> {
                holder.tvStatus.text = "${arrival.minutesAway} ನಿಮಿಷ"
                holder.tvStatus.setBackgroundColor(0xFFFF9500.toInt())
            }
            else -> {
                val hours = arrival.minutesAway / 60
                val mins = arrival.minutesAway % 60
                holder.tvStatus.text = if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
                holder.tvStatus.setBackgroundColor(0xFF34C759.toInt())
            }
        }

        // Badge for first train
        if (position == 0) {
            holder.tvBadge.visibility = View.VISIBLE
            holder.tvBadge.text = "ಮುಂದಿನ ರೈಲು"
        } else {
            holder.tvBadge.visibility = View.GONE
        }

        holder.card.setOnClickListener { onTrainClick(arrival) }
        holder.btnAnnounce.setOnClickListener { onAnnounceClick(arrival) }
    }

    override fun getItemCount() = trains.size

    fun updateTrains(newTrains: List<TrainArrival>) {
        trains = newTrains
        notifyDataSetChanged()
    }
}

package com.example.mygarden

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.Calendar
class PlantAdapter(
    private val plantList: MutableList<Plant>,
    private val onEditClick: (Plant) -> Unit,
    private val onDeleteClick: (Plant) -> Unit,
    private val onWaterClick: (Plant) -> Unit
) : RecyclerView.Adapter<PlantAdapter.PlantViewHolder>() {

    class PlantViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvName)
        val tvWateringInfo: TextView = view.findViewById(R.id.tvWateringInfo)
        val tvLastWatering: TextView = view.findViewById(R.id.tvLastWatering)
        val btnEdit: ImageButton = view.findViewById(R.id.btnEdit)
        val btnDelete: ImageButton = view.findViewById(R.id.btnDelete)
        val btnWatered: ImageButton = view.findViewById(R.id.btnWatered)
    }
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlantViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_plant, parent, false)
        return PlantViewHolder(view)
    }
    override fun getItemCount(): Int {
        return plantList.size
    }
    override fun onBindViewHolder(holder: PlantViewHolder, position: Int) {
        val plant = plantList[position]

        holder.tvName.text = plant.name
        val sdf = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
        val lastWateringString = sdf.format(Date(plant.lastWateringDate))
        val frequencyInMillis = TimeUnit.DAYS.toMillis(plant.wateringFrequencyInDays.toLong())
        val nextWateringTime = plant.lastWateringDate + frequencyInMillis
        val nextWateringString = sdf.format(Date(nextWateringTime))
        val todayCalendar = Calendar.getInstance()
        todayCalendar.set(Calendar.HOUR_OF_DAY, 0)
        todayCalendar.set(Calendar.MINUTE, 0)
        todayCalendar.set(Calendar.SECOND, 0)
        todayCalendar.set(Calendar.MILLISECOND, 0)
        val today = todayCalendar.timeInMillis

        holder.tvWateringInfo.text = "Обсяг: ${plant.wateringAmount}, Кожні: ${plant.wateringFrequencyInDays} дн."

        if (nextWateringTime <= today) {
            holder.tvLastWatering.text = "🚨 ПОТРІБНО ПОЛИТИ! (Останній: $lastWateringString)"
        } else {
            holder.tvLastWatering.text = "Наступний полив: $nextWateringString"
        }

        holder.btnEdit.setOnClickListener {
            onEditClick(plant)
        }

        holder.btnDelete.setOnClickListener {
            onDeleteClick(plant)
        }

        holder.btnWatered.setOnClickListener {
            onWaterClick(plant)
        }
    }
}
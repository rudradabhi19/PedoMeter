package com.pedo.app

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.pedo.app.databinding.ItemHistoryBinding
import java.util.Locale

class HistoryAdapter(private val items: List<DayRecord>) : RecyclerView.Adapter<HistoryAdapter.VH>() {

    class VH(val binding: ItemHistoryBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.binding.dateText.text = item.date
        holder.binding.stepsText.text = "${item.steps} steps"
        holder.binding.detailText.text =
            String.format(Locale.US, "%.2f km  \u2022  %.0f kcal", item.distance, item.calories)
    }

    override fun getItemCount() = items.size
}

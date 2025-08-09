package com.scarrun.app

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.scarrun.app.databinding.ItemAchievementBinding

data class Achievement(val title: String, val subtitle: String)

class AchievementAdapter : RecyclerView.Adapter<AchievementAdapter.VH>() {
    private val items = ArrayList<Achievement>()

    fun addItem(a: Achievement) { items.add(0, a); notifyItemInserted(0) }

    class VH(val b: ItemAchievementBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val b = ItemAchievementBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(b)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val a = items[position]
        holder.b.title.text = a.title
        holder.b.subtitle.text = a.subtitle
    }

    override fun getItemCount(): Int = items.size
}

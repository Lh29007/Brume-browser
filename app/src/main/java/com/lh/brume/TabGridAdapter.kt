package com.lh.brume

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView

/** Grille de cartes pour la vue d'ensemble des onglets. */
class TabGridAdapter(
    private val onSelect: (Int) -> Unit,
    private val onClose: (Int) -> Unit
) : RecyclerView.Adapter<TabGridAdapter.TabViewHolder>() {

    private var tabs: List<BrumeTab> = emptyList()
    private var activeIndex = -1

    fun submit(newTabs: List<BrumeTab>, active: Int) {
        tabs = newTabs
        activeIndex = active
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = tabs.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TabViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_tab, parent, false)
        return TabViewHolder(view)
    }

    override fun onBindViewHolder(holder: TabViewHolder, position: Int) {
        val tab = tabs[position]
        val ctx = holder.itemView.context
        val density = ctx.resources.displayMetrics.density

        val label = tab.title.ifBlank { tab.url ?: ctx.getString(R.string.new_tab) }
        holder.title.text = if (tab.isPrivate) ctx.getString(R.string.private_tab_label) + label else label
        holder.thumb.setImageBitmap(tab.thumbnail)

        // L'onglet actif a un contour violet épais
        val active = position == activeIndex
        holder.card.strokeWidth = if (active) (3 * density).toInt() else 0
        holder.card.strokeColor = ContextCompat.getColor(ctx, R.color.brume_purple)

        holder.itemView.setOnClickListener {
            holder.bindingAdapterPosition.takeIf { it != RecyclerView.NO_POSITION }?.let(onSelect)
        }
        holder.close.setOnClickListener {
            holder.bindingAdapterPosition.takeIf { it != RecyclerView.NO_POSITION }?.let(onClose)
        }
    }

    class TabViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val card: MaterialCardView = view.findViewById(R.id.tabCard)
        val title: TextView = view.findViewById(R.id.tabTitle)
        val thumb: ImageView = view.findViewById(R.id.tabThumb)
        val close: ImageButton = view.findViewById(R.id.btnTabClose)
    }
}

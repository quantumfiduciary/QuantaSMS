package org.quanta.messages.adapters

import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.updateTextColors
import org.quanta.messages.databinding.ItemNearbyInboxChipBinding
import org.quanta.messages.nearby.db.NearbyPeerEntity

class NearbyInboxAdapter(
  private val activity: org.quanta.messages.activities.SimpleActivity,
  private val onClick: (NearbyPeerEntity) -> Unit,
) : RecyclerView.Adapter<NearbyInboxAdapter.ViewHolder>() {

  private var items = listOf<NearbyPeerEntity>()

  fun updateItems(peers: List<NearbyPeerEntity>) {
    items = peers
    notifyDataSetChanged()
  }

  override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
    val binding = ItemNearbyInboxChipBinding.inflate(activity.layoutInflater, parent, false)
    return ViewHolder(binding)
  }

  override fun getItemCount() = items.size

  override fun onBindViewHolder(holder: ViewHolder, position: Int) {
    holder.bind(items[position])
  }

  inner class ViewHolder(private val binding: ItemNearbyInboxChipBinding) :
    RecyclerView.ViewHolder(binding.root) {

    fun bind(peer: NearbyPeerEntity) {
      binding.nearbyInboxAlias.text = peer.alias
      binding.nearbyInboxPreview.text = peer.lastMessage.orEmpty()
      binding.nearbyInboxBadge.text = peer.unreadCount.toString()
      binding.nearbyInboxBadge.beVisibleIf(peer.unreadCount > 0)
      binding.root.setOnClickListener { onClick(peer) }
      activity.updateTextColors(binding.root)
    }
  }
}

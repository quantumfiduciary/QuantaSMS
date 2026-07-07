package org.quanta.messages.adapters

import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.updateTextColors
import org.quanta.messages.R
import org.quanta.messages.databinding.ItemNearbyPeerBinding
import org.quanta.messages.nearby.NearbyPeer

class NearbyDevicesAdapter(
    private val activity: org.quanta.messages.activities.SimpleActivity,
    private val onClick: (NearbyPeer) -> Unit,
) : RecyclerView.Adapter<NearbyDevicesAdapter.ViewHolder>() {

    private var items = listOf<NearbyPeer>()

    fun updateItems(peers: List<NearbyPeer>) {
        items = peers
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemNearbyPeerBinding.inflate(activity.layoutInflater, parent, false)
        return ViewHolder(binding)
    }

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    inner class ViewHolder(private val binding: ItemNearbyPeerBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(peer: NearbyPeer) {
            binding.nearbyPeerName.text = peer.alias
            binding.nearbyPeerSubtitle.text = "${peer.ipAddress} · ${peer.deviceModel.orEmpty()}"
            binding.root.setOnClickListener { onClick(peer) }
            activity.updateTextColors(binding.root)
        }
    }
}

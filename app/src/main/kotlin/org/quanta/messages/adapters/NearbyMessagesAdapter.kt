package org.quanta.messages.adapters

import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.updateTextColors
import org.quanta.messages.BuildConfig
import org.quanta.messages.databinding.ItemNearbyMessageBinding
import org.quanta.messages.nearby.db.NearbyMessageEntity
import org.quanta.messages.ui.theme.QuantaThemeBridge

class NearbyMessagesAdapter(
    private val activity: org.quanta.messages.activities.SimpleActivity,
    private val onFileClick: (NearbyMessageEntity) -> Unit,
) : RecyclerView.Adapter<NearbyMessagesAdapter.ViewHolder>() {

    private var items = listOf<NearbyMessageEntity>()

    fun updateItems(messages: List<NearbyMessageEntity>) {
        items = messages
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemNearbyMessageBinding.inflate(activity.layoutInflater, parent, false)
        return ViewHolder(binding)
    }

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    inner class ViewHolder(private val binding: ItemNearbyMessageBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(message: NearbyMessageEntity) {
            val gravity = if (message.isIncoming) android.view.Gravity.START else android.view.Gravity.END
            binding.root.gravity = gravity
            binding.nearbyMessageBody.text = message.body
            binding.nearbyMessageBody.beVisibleIf(!message.body.isNullOrBlank())
            binding.nearbyMessageFile.text = "📎 ${message.fileName}"
            val hasFile = !message.fileName.isNullOrBlank()
            binding.nearbyMessageFile.beVisibleIf(hasFile)
            if (hasFile) {
                binding.nearbyMessageFile.setOnClickListener { onFileClick(message) }
            } else {
                binding.nearbyMessageFile.setOnClickListener(null)
            }
            if (BuildConfig.DEBUG) {
                val sent = !message.isIncoming
                val bubbleText = QuantaThemeBridge.bubbleTextColor(activity, sent)
                binding.nearbyMessageBubble.background =
                    QuantaThemeBridge.bubbleBackground(activity, sent)
                binding.nearbyMessageBody.setTextColor(bubbleText)
                binding.nearbyMessageFile.setTextColor(bubbleText)
            } else {
                activity.updateTextColors(binding.root)
            }
        }
    }
}

package org.quanta.messages.activities

import android.os.Bundle
import org.fossify.commons.extensions.viewBinding
import org.quanta.messages.R
import org.quanta.messages.databinding.ActivityNearbyApprovalBinding
import org.quanta.messages.nearby.NearbyTransferApproval

class NearbyApprovalActivity : SimpleActivity() {

  private val binding by viewBinding(ActivityNearbyApprovalBinding::inflate)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(binding.root)

    val alias = intent.getStringExtra(EXTRA_SENDER_ALIAS).orEmpty()
    val fileCount = intent.getIntExtra(EXTRA_FILE_COUNT, 0)
    val summary = intent.getStringExtra(EXTRA_FILE_SUMMARY).orEmpty()

    binding.nearbyApprovalTitle.text = getString(R.string.nearby_transfer_request, alias)
    binding.nearbyApprovalDetails.text = getString(
      R.string.nearby_transfer_details,
      fileCount,
      summary,
    )

    binding.nearbyApprovalAccept.setOnClickListener { finishWith(true) }
    binding.nearbyApprovalReject.setOnClickListener { finishWith(false) }
  }

  override fun onBackPressedCompat(): Boolean {
    finishWith(false)
    return true
  }

  private fun finishWith(accept: Boolean) {
    NearbyTransferApproval.resolve(accept)
    finish()
  }

  companion object {
    const val EXTRA_SENDER_ALIAS = "sender_alias"
    const val EXTRA_FILE_COUNT = "file_count"
    const val EXTRA_FILE_SUMMARY = "file_summary"
  }
}

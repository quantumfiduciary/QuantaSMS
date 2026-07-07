package org.quanta.messages.nearby

import android.content.Context
import android.content.Intent
import org.quanta.messages.activities.NearbyApprovalActivity
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

object NearbyTransferApproval {

  private val lock = Any()
  private var latch: CountDownLatch? = null
  private var approved = AtomicBoolean(false)
  private var currentRequest: PendingTransferRequest? = null

  fun awaitApproval(context: Context, request: PendingTransferRequest): Boolean {
    synchronized(lock) {
      currentRequest = request
      approved.set(false)
      latch = CountDownLatch(1)
    }
    val intent = Intent(context.applicationContext, NearbyApprovalActivity::class.java).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      putExtra(NearbyApprovalActivity.EXTRA_SENDER_ALIAS, request.senderAlias)
      putExtra(NearbyApprovalActivity.EXTRA_FILE_COUNT, request.files.size)
      putExtra(
        NearbyApprovalActivity.EXTRA_FILE_SUMMARY,
        request.files.values.joinToString(", ") { it.fileName },
      )
    }
    context.applicationContext.startActivity(intent)
    val ok = latch?.await(90, TimeUnit.SECONDS) == true
    synchronized(lock) {
      currentRequest = null
      latch = null
    }
    return ok && approved.get()
  }

  fun getCurrentRequest(): PendingTransferRequest? = synchronized(lock) { currentRequest }

  fun resolve(accept: Boolean) {
    synchronized(lock) {
      approved.set(accept)
      latch?.countDown()
    }
  }
}

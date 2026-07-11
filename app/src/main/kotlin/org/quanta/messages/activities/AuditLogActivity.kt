package org.quanta.messages.activities

import android.content.Intent
import android.os.Bundle
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.extensions.shareTextIntent
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.quanta.messages.R
import org.quanta.messages.databinding.ActivityAuditLogBinding
import org.quanta.messages.helpers.AuditLogger
import org.quanta.messages.helpers.QuantaSettingsUi

class AuditLogActivity : SimpleActivity() {

    private val binding by viewBinding(ActivityAuditLogBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomSystem = listOf(binding.auditLogScroll))
        setupMaterialScrollListener(binding.auditLogScroll, binding.auditLogAppbar)

        binding.auditLogShare.setOnClickListener { shareLog() }
        binding.auditLogClear.setOnClickListener { confirmClear() }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.auditLogAppbar, NavigationIcon.Arrow)
        QuantaSettingsUi.applySettingsChrome(this, binding.auditLogHolder, binding.auditLogAppbar)
        refreshLog()
    }

    private fun refreshLog() {
        val text = AuditLogger.readAll(this).trim()
        binding.auditLogContent.text = text.ifBlank {
            getString(R.string.audit_log_empty)
        }
    }

    private fun shareLog() {
        val text = AuditLogger.readAll(this).trim()
        if (text.isBlank()) {
            toast(R.string.audit_log_empty)
            return
        }
        shareTextIntent(text)
    }

    private fun confirmClear() {
        ConfirmationDialog(
            activity = this,
            message = "",
            messageId = R.string.audit_log_clear_confirm,
            positive = org.fossify.commons.R.string.yes,
            negative = org.fossify.commons.R.string.no,
        ) {
            AuditLogger.clear(this)
            refreshLog()
            toast(R.string.audit_log_cleared)
        }
    }
}

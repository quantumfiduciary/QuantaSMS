package org.quanta.messages.activities

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlarmManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
import android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
import android.content.res.ColorStateList
import android.graphics.drawable.LayerDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.Telephony
import android.provider.Telephony.Sms.MESSAGE_TYPE_QUEUED
import android.provider.Telephony.Sms.STATUS_NONE
import android.telephony.SmsManager
import android.telephony.SmsMessage
import android.telephony.SubscriptionInfo
import android.text.TextUtils
import android.text.format.DateUtils
import android.text.format.DateUtils.FORMAT_NO_YEAR
import android.text.format.DateUtils.FORMAT_SHOW_DATE
import android.text.format.DateUtils.FORMAT_SHOW_TIME
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.MenuItem
import android.view.View
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.view.inputmethod.EditorInfo
import android.widget.LinearLayout
import android.widget.LinearLayout.LayoutParams
import android.widget.RelativeLayout
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.documentfile.provider.DocumentFile
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.dialogs.PermissionRequiredDialog
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.addBlockedNumber
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.copyToClipboard
import org.fossify.commons.extensions.darkenColor
import org.fossify.commons.extensions.formatDate
import org.fossify.commons.extensions.getBottomNavigationBackgroundColor
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getFilenameFromPath
import org.fossify.commons.extensions.getFilenameFromUri
import org.fossify.commons.extensions.getMyContactsCursor
import org.fossify.commons.extensions.getMyFileUri
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.getTextSize
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.extensions.insetsController
import org.fossify.commons.extensions.isDynamicTheme
import org.fossify.commons.extensions.isVisible
import org.fossify.commons.extensions.launchActivityIntent
import org.fossify.commons.extensions.maybeShowNumberPickerDialog
import org.fossify.commons.extensions.normalizeString
import org.fossify.commons.extensions.notificationManager
import org.fossify.commons.extensions.onTextChangeListener
import org.fossify.commons.extensions.openRequestExactAlarmSettings
import org.fossify.commons.extensions.realScreenSize
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.showKeyboard
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.value
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.ContactsHelper
import org.fossify.commons.helpers.ExportResult
import org.fossify.commons.helpers.KEY_PHONE
import org.fossify.commons.helpers.MyContactsContentProvider
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.helpers.PERMISSION_READ_CONTACTS
import org.fossify.commons.helpers.PERMISSION_READ_PHONE_STATE
import org.fossify.commons.helpers.SimpleContactsHelper
import org.fossify.commons.helpers.VcfExporter
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.helpers.isSPlus
import org.fossify.commons.models.PhoneNumber
import org.fossify.commons.models.RadioItem
import org.fossify.commons.models.SimpleContact
import org.quanta.messages.BuildConfig
import org.quanta.messages.R
import org.quanta.messages.adapters.AttachmentsAdapter
import org.quanta.messages.adapters.AutoCompleteTextViewAdapter
import org.quanta.messages.adapters.ThreadAdapter
import org.quanta.messages.databinding.ActivityThreadBinding
import org.quanta.messages.databinding.ItemSelectedContactBinding
import org.quanta.messages.dialogs.InvalidNumberDialog
import org.quanta.messages.dialogs.RenameConversationDialog
import org.quanta.messages.dialogs.ScheduleMessageDialog
import org.quanta.messages.extensions.clearExpiredScheduledMessages
import org.quanta.messages.extensions.config
import org.quanta.messages.extensions.conversationsDB
import org.quanta.messages.extensions.copyToUri
import org.quanta.messages.extensions.createTemporaryThread
import org.quanta.messages.extensions.deleteConversation
import org.quanta.messages.extensions.deleteMessage
import org.quanta.messages.extensions.deleteScheduledMessage
import org.quanta.messages.extensions.deleteSmsDraft
import org.quanta.messages.extensions.dialNumber
import org.quanta.messages.extensions.emptyMessagesRecycleBinForConversation
import org.quanta.messages.extensions.filterNotInByKey
import org.quanta.messages.extensions.getAddresses
import org.quanta.messages.extensions.getDefaultKeyboardHeight
import org.quanta.messages.extensions.getFileSizeFromUri
import org.quanta.messages.extensions.getMessages
import org.quanta.messages.extensions.getSmsDraft
import org.quanta.messages.extensions.getThreadId
import org.quanta.messages.extensions.getThreadParticipants
import org.quanta.messages.extensions.getThreadTitle
import org.quanta.messages.extensions.indexOfFirstOrNull
import org.quanta.messages.extensions.isGifMimeType
import org.quanta.messages.extensions.isImageMimeType
import org.quanta.messages.extensions.launchConversationDetails
import org.quanta.messages.extensions.markMessageRead
import org.quanta.messages.extensions.markThreadMessagesRead
import org.quanta.messages.extensions.markThreadMessagesUnread
import org.quanta.messages.extensions.messagesDB
import org.quanta.messages.extensions.moveMessageToRecycleBin
import org.quanta.messages.extensions.onScroll
import org.quanta.messages.extensions.removeDiacriticsIfNeeded
import org.quanta.messages.extensions.renameConversation
import org.quanta.messages.extensions.restoreAllMessagesFromRecycleBinForConversation
import org.quanta.messages.extensions.restoreMessageFromRecycleBin
import org.quanta.messages.extensions.saveSmsDraft
import org.quanta.messages.extensions.shouldUnarchive
import org.quanta.messages.extensions.showWithAnimation
import org.quanta.messages.extensions.subscriptionManagerCompat
import org.quanta.messages.extensions.toArrayList
import org.quanta.messages.extensions.updateConversationArchivedStatus
import org.quanta.messages.extensions.updateLastConversationMessage
import org.quanta.messages.extensions.updateScheduledMessagesThreadId
import org.quanta.messages.helpers.CAPTURE_AUDIO_INTENT
import org.quanta.messages.helpers.CAPTURE_PHOTO_INTENT
import org.quanta.messages.helpers.CAPTURE_VIDEO_INTENT
import org.quanta.messages.helpers.FILE_SIZE_NONE
import org.quanta.messages.helpers.IS_LAUNCHED_FROM_SHORTCUT
import org.quanta.messages.helpers.IS_RECYCLE_BIN
import org.quanta.messages.helpers.MESSAGES_LIMIT
import org.quanta.messages.helpers.PICK_CONTACT_INTENT
import org.quanta.messages.helpers.PICK_DOCUMENT_INTENT
import org.quanta.messages.helpers.PICK_PHOTO_INTENT
import org.quanta.messages.helpers.PICK_SAVE_DIR_INTENT
import org.quanta.messages.helpers.PICK_SAVE_FILE_INTENT
import org.quanta.messages.helpers.PICK_VIDEO_INTENT
import org.quanta.messages.helpers.SEARCHED_MESSAGE_ID
import org.quanta.messages.helpers.THREAD_ATTACHMENT_URI
import org.quanta.messages.helpers.THREAD_ATTACHMENT_URIS
import org.quanta.messages.helpers.THREAD_ID
import org.quanta.messages.helpers.THREAD_NUMBER
import org.quanta.messages.helpers.NEW_CONVERSATION
import org.quanta.messages.helpers.THREAD_TEXT
import org.quanta.messages.helpers.THREAD_TITLE
import org.quanta.messages.helpers.generateRandomId
import org.quanta.messages.helpers.refreshConversations
import org.quanta.messages.helpers.refreshMessages
import org.quanta.messages.messaging.cancelScheduleSendPendingIntent
import org.quanta.messages.messaging.isLongMmsMessage
import org.quanta.messages.messaging.isShortCodeWithLetters
import org.quanta.messages.messaging.scheduleMessage
import org.quanta.messages.messaging.sendMessageCompat
import org.quanta.messages.models.Attachment
import org.quanta.messages.models.AttachmentSelection
import org.quanta.messages.models.Conversation
import org.quanta.messages.models.Events
import org.quanta.messages.models.Message
import org.quanta.messages.models.MessageAttachment
import org.quanta.messages.models.SIMCard
import org.quanta.messages.models.ThreadItem
import org.quanta.messages.models.ThreadItem.ThreadDateTime
import org.quanta.messages.models.ThreadItem.ThreadError
import org.quanta.messages.models.ThreadItem.ThreadSending
import org.quanta.messages.models.ThreadItem.ThreadSent
import org.quanta.messages.voice.SpeechInputHelper
import org.quanta.messages.voice.TtsManager
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import org.joda.time.DateTime
import java.io.File

class ThreadActivity : SimpleActivity() {
    private var threadId = 0L
    private var currentSIMCardIndex = 0
    private var isActivityVisible = false
    private var refreshedSinceSent = false
    private var threadItems = ArrayList<ThreadItem>()
    private var bus: EventBus? = null
    private var conversation: Conversation? = null
    private var participants = ArrayList<SimpleContact>()
    private var privateContacts = ArrayList<SimpleContact>()
    private var messages = ArrayList<Message>()
    private val availableSIMCards = ArrayList<SIMCard>()
    private var pendingAttachmentsToSave: List<Attachment>? = null
    private var capturedImageUri: Uri? = null
    private var loadingOlderMessages = false
    private var allMessagesFetched = false
    private var isJumpingToMessage = false
    private var isRecycleBin = false
    private var isLaunchedFromShortcut = false
    private var isNewConversation = false

    private var isScheduledMessage: Boolean = false
    private var messageToResend: Long? = null
    private var scheduledMessage: Message? = null
    private lateinit var scheduledDateTime: DateTime

    private var isAttachmentPickerVisible = false
    private lateinit var speechInputHelper: SpeechInputHelper

    private val binding by viewBinding(ActivityThreadBinding::inflate)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        finish()
        startActivity(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        speechInputHelper = SpeechInputHelper(this)
        setupOptionsMenu()
        refreshMenuItems()
        setupEdgeToEdge(
            padBottomImeAndSystem = listOf(
                binding.messageHolder.root,
                binding.shortCodeHolder.root
            )
        )
        setupMessagingEdgeToEdge()
        setupMaterialScrollListener(null, binding.threadAppbar)

        val extras = intent.extras
        if (extras == null) {
            toast(org.fossify.commons.R.string.unknown_error_occurred)
            finish()
            return
        }

        threadId = intent.getLongExtra(THREAD_ID, 0L)
        intent.getStringExtra(THREAD_TITLE)?.let {
            binding.threadToolbar.title = it
        }
        isRecycleBin = intent.getBooleanExtra(IS_RECYCLE_BIN, false)
        isLaunchedFromShortcut = intent.getBooleanExtra(IS_LAUNCHED_FROM_SHORTCUT, false)
        isNewConversation = intent.getBooleanExtra(NEW_CONVERSATION, false)

        bus = EventBus.getDefault()
        bus!!.register(this)

        loadConversation()
        setupAttachmentPickerView()
        hideAttachmentPicker()
        maybeSetupRecycleBinView()
        binding.threadToolbar.setOnClickListener {
            if (isRecycleBin) {
                return@setOnClickListener
            }
            if (isNewConversation || participants.isEmpty()) {
                showNewConversationRecipients()
            } else {
                launchConversationDetails(threadId)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(
            topAppBar = binding.threadAppbar,
            navigationIcon = NavigationIcon.Arrow,
            topBarColor = org.quanta.messages.ui.theme.QuantaThemeBridge.toolbarColor(this)
        )
        org.quanta.messages.ui.theme.QuantaThemeBridge.applyTopToolbar(this, binding.threadAppbar)
        org.quanta.messages.ui.theme.QuantaThemeBridge.applyBackground(this, binding.threadHolder, chat = true)

        isActivityVisible = true

        notificationManager.cancel(threadId.hashCode())

        ensureBackgroundThread {
            val newConv = conversationsDB.getConversationWithThreadId(threadId)
            if (newConv != null) {
                conversation = newConv
                runOnUiThread {
                    setupThreadTitle()
                }
            }

            val smsDraft = getSmsDraft(threadId)
            if (smsDraft.isNotEmpty()) {
                runOnUiThread {
                    binding.messageHolder.threadTypeMessage.setText(smsDraft)
                    binding.messageHolder.threadTypeMessage.setSelection(smsDraft.length)
                }
            }

            markThreadMessagesRead(threadId)
        }

        val bottomBarColor = getBottomBarColor()
        binding.messageHolder.root.setBackgroundColor(bottomBarColor)
        binding.shortCodeHolder.root.setBackgroundColor(bottomBarColor)
        applyComposeBarTheme()
    }

    override fun onPause() {
        super.onPause()
        saveDraftMessage()
        bus?.post(Events.RefreshConversations())
        isActivityVisible = false
    }

    override fun onStop() {
        super.onStop()
        saveDraftMessage()
    }

    override fun onBackPressedCompat(): Boolean {
        isAttachmentPickerVisible = false
        return if (binding.messageHolder.attachmentPickerHolder.isVisible()) {
            hideAttachmentPicker()
            true
        } else {
            false
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        TtsManager.getInstance(this).stop()
        bus?.unregister(this)
    }

    private fun saveDraftMessage() {
        val draftMessage = binding.messageHolder.threadTypeMessage.value
        ensureBackgroundThread {
            if (draftMessage.isNotEmpty() && getAttachmentSelections().isEmpty()) {
                saveSmsDraft(draftMessage, threadId)
            } else {
                deleteSmsDraft(threadId)
            }
        }
    }

    private fun refreshMenuItems() {
        val firstPhoneNumber = participants.firstOrNull()?.phoneNumbers?.firstOrNull()?.value
        val archiveAvailable = config.isArchiveAvailable
        binding.threadToolbar.menu.apply {
            findItem(R.id.delete).isVisible = threadItems.isNotEmpty()
            findItem(R.id.restore).isVisible = threadItems.isNotEmpty() && isRecycleBin
            findItem(R.id.archive).isVisible =
                threadItems.isNotEmpty() && conversation?.isArchived == false && !isRecycleBin && archiveAvailable
            findItem(R.id.unarchive).isVisible =
                threadItems.isNotEmpty() && conversation?.isArchived == true && !isRecycleBin && archiveAvailable
            findItem(R.id.rename_conversation).isVisible =
                participants.size > 1 && conversation != null && !isRecycleBin
            findItem(R.id.conversation_details).isVisible = conversation != null && !isRecycleBin
            findItem(R.id.block_number).title = getString(org.fossify.commons.R.string.block_number)
            findItem(R.id.block_number).isVisible = !isRecycleBin
            findItem(R.id.dial_number).isVisible =
                participants.size == 1 && !isSpecialNumber() && !isRecycleBin
            findItem(R.id.manage_people).isVisible = !isSpecialNumber() && !isRecycleBin
            findItem(R.id.mark_as_unread).isVisible = threadItems.isNotEmpty() && !isRecycleBin

            // allow saving number in cases when we don't have it stored yet
            findItem(R.id.add_number_to_contact).isVisible =
                participants.size == 1 && participants.first().name == firstPhoneNumber && !isRecycleBin
            findItem(R.id.copy_number).isVisible =
                participants.size == 1 && !firstPhoneNumber.isNullOrEmpty() && !isRecycleBin
            findItem(R.id.toggle_group_mms).isVisible = participants.size > 1 && !isRecycleBin
            findItem(R.id.toggle_group_mms).title = if (config.sendGroupMessageMMS) {
                getString(R.string.group_mms)
            } else {
                getString(R.string.broadcast_sms)
            }
            findItem(R.id.toggle_incognito).isVisible = !isRecycleBin
            findItem(R.id.toggle_sms_encryption).isVisible =
                participants.size == 1 && !isRecycleBin && config.smsE2eEnabled
            findItem(R.id.exchange_sms_keys).isVisible =
                participants.size == 1 && !isRecycleBin && config.smsE2eEnabled
            findItem(R.id.search_in_thread).isVisible = threadItems.isNotEmpty() && !isRecycleBin
            findItem(R.id.read_thread_aloud).isVisible = threadItems.isNotEmpty() && !isRecycleBin
            val aiVisible = org.quanta.messages.ai.QuantaAiEngine.isAvailable(this@ThreadActivity) && !isRecycleBin
            findItem(R.id.ai_smart_reply).isVisible = aiVisible
            findItem(R.id.ai_rewrite_friendly).isVisible = aiVisible
            findItem(R.id.ai_summarize_thread).isVisible = aiVisible && threadItems.isNotEmpty()
        }
        updateEncryptionIndicator()
    }

    private fun setupOptionsMenu() {
        binding.threadToolbar.setOnMenuItemClickListener { menuItem ->
            if (participants.isEmpty()) return@setOnMenuItemClickListener true
            return@setOnMenuItemClickListener handleMenuItemAction(menuItem)
        }
    }

    private fun handleMenuItemAction(menuItem: MenuItem): Boolean {
        when (menuItem.itemId) {
            R.id.block_number -> tryBlocking()
            R.id.delete -> askConfirmDelete()
            R.id.restore -> askConfirmRestoreAll()
            R.id.archive -> archiveConversation()
            R.id.unarchive -> unarchiveConversation()
            R.id.rename_conversation -> renameConversation()
            R.id.conversation_details -> launchConversationDetails(threadId)
            R.id.add_number_to_contact -> addNumberToContact()
            R.id.copy_number -> copyNumberToClipboard()
            R.id.dial_number -> dialNumber()
            R.id.manage_people -> managePeople()
            R.id.mark_as_unread -> markAsUnread()
            R.id.search_in_thread -> launchInThreadSearch()
            R.id.read_thread_aloud -> readThreadAloud()
            R.id.toggle_group_mms -> {
                config.sendGroupMessageMMS = !config.sendGroupMessageMMS
                updateMessageType()
                refreshMenuItems()
            }
            R.id.toggle_incognito -> {
                config.setIncognitoThread(threadId, !config.isIncognitoThread(threadId))
                toast(R.string.incognito_thread)
            }
            R.id.toggle_sms_encryption -> {
                val enabled = !config.isSmsEncryptedThread(threadId)
                config.setSmsEncryptedThread(threadId, enabled)
                toast(if (enabled) R.string.sms_encryption_enabled else R.string.sms_encryption_disabled)
                refreshMenuItems()
                updateEncryptionIndicator()
            }
            R.id.exchange_sms_keys -> {
                val phone = participants.firstOrNull()?.phoneNumbers?.firstOrNull()?.value.orEmpty()
                if (phone.isBlank()) {
                    toast(R.string.sms_key_exchange_no_number)
                } else {
                    startActivity(
                        Intent(this, SmsKeyExchangeActivity::class.java).apply {
                            putExtra(SmsKeyExchangeActivity.EXTRA_PHONE, phone)
                        },
                    )
                }
            }
            R.id.ai_smart_reply -> launchAiSmartReply()
            R.id.ai_rewrite_friendly -> launchAiRewrite()
            R.id.ai_summarize_thread -> launchAiSummarize()
            else -> return false
        }

        return true
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, resultData: Intent?) {
        super.onActivityResult(requestCode, resultCode, resultData)
        if (resultCode != Activity.RESULT_OK) return
        val data = resultData?.data
        messageToResend = null

        if (requestCode == CAPTURE_PHOTO_INTENT && capturedImageUri != null) {
            addAttachment(capturedImageUri!!)
        } else if (data != null) {
            when (requestCode) {
                CAPTURE_VIDEO_INTENT,
                PICK_DOCUMENT_INTENT,
                CAPTURE_AUDIO_INTENT,
                PICK_PHOTO_INTENT,
                PICK_VIDEO_INTENT -> addAttachment(data)

                PICK_CONTACT_INTENT -> addContactAttachment(data)
                PICK_SAVE_FILE_INTENT -> saveAttachments(resultData)
                PICK_SAVE_DIR_INTENT -> saveAttachments(resultData)
            }
        }
    }

    private fun setupCachedMessages(callback: () -> Unit) {
        ensureBackgroundThread {
            messages = try {
                if (isRecycleBin) {
                    messagesDB.getThreadMessagesFromRecycleBin(threadId)
                } else {
                    if (config.useRecycleBin) {
                        messagesDB.getNonRecycledThreadMessages(threadId)
                    } else {
                        messagesDB.getThreadMessages(threadId)
                    }
                }.toMutableList() as ArrayList<Message>
            } catch (e: Exception) {
                ArrayList()
            }
            clearExpiredScheduledMessages(threadId, messages)
            messages.removeAll { it.isScheduled && it.millis() < System.currentTimeMillis() }

            messages.sortBy { it.date }
            if (messages.size > MESSAGES_LIMIT) {
                messages = ArrayList(messages.takeLast(MESSAGES_LIMIT))
            }

            setupParticipants()
            setupAdapter()

            runOnUiThread {
                if (messages.isEmpty() && !isSpecialNumber()) {
                    window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE)
                    binding.messageHolder.threadTypeMessage.requestFocus()
                }

                setupThreadTitle()
                setupSIMSelector()
                updateMessageType()
                callback()
            }
        }
    }

    private fun setupThread(callback: () -> Unit) {
        if (conversation == null && isLaunchedFromShortcut) {
            if (isTaskRoot) {
                Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    startActivity(this)
                }
            }
            finish()
            return
        }
        val privateCursor = getMyContactsCursor(favoritesOnly = false, withPhoneNumbersOnly = true)
        ensureBackgroundThread {
            privateContacts = MyContactsContentProvider.getSimpleContacts(this, privateCursor)

            val cachedMessagesCode = messages.clone().hashCode()
            if (!isRecycleBin) {
                messages = getMessages(threadId)
                if (config.useRecycleBin) {
                    val recycledMessages = messagesDB.getThreadMessagesFromRecycleBin(threadId)
                    messages = messages.filterNotInByKey(recycledMessages) { it.getStableId() }
                }
            }

            val hasParticipantWithoutName = participants.any { contact ->
                contact.phoneNumbers.map { it.normalizedNumber }.contains(contact.name)
            }

            try {
                if (participants.isNotEmpty() && messages.hashCode() == cachedMessagesCode && !hasParticipantWithoutName) {
                    setupAdapter()
                    runOnUiThread { callback() }
                    return@ensureBackgroundThread
                }
            } catch (ignored: Exception) {
            }

            setupParticipants()

            // check if no participant came from a privately stored contact in Simple Contacts
            if (privateContacts.isNotEmpty()) {
                val senderNumbersToReplace = HashMap<String, String>()
                participants.filter { it.doesHavePhoneNumber(it.name) }.forEach { participant ->
                    privateContacts.firstOrNull { it.doesHavePhoneNumber(participant.phoneNumbers.first().normalizedNumber) }
                        ?.apply {
                            senderNumbersToReplace[participant.phoneNumbers.first().normalizedNumber] =
                                name
                            participant.name = name
                            participant.photoUri = photoUri
                        }
                }

                messages.forEach { message ->
                    if (senderNumbersToReplace.keys.contains(message.senderName)) {
                        message.senderName = senderNumbersToReplace[message.senderName]!!
                    }
                }
            }

            if (participants.isEmpty()) {
                if (isNewConversation) {
                    // Recipient is chosen in the toolbar — stay on a blank compose screen.
                } else {
                    val name = intent.getStringExtra(THREAD_TITLE) ?: ""
                    val number = intent.getStringExtra(THREAD_NUMBER)
                    if (number == null) {
                        toast(org.fossify.commons.R.string.unknown_error_occurred)
                        finish()
                        return@ensureBackgroundThread
                    }

                    val phoneNumber = PhoneNumber(number, 0, "", number)
                    val contact = SimpleContact(
                        rawId = 0,
                        contactId = 0,
                        name = name,
                        photoUri = "",
                        phoneNumbers = arrayListOf(phoneNumber),
                        birthdays = ArrayList(),
                        anniversaries = ArrayList()
                    )
                    participants.add(contact)
                }
            }

            if (!isRecycleBin) {
                messages.chunked(30).forEach { currentMessages ->
                    messagesDB.insertMessages(*currentMessages.toTypedArray())
                }
            }

            setupAdapter()
            runOnUiThread {
                setupThreadTitle()
                setupSIMSelector()
                callback()
            }
        }
    }

    private fun getOrCreateThreadAdapter(): ThreadAdapter {
        var currAdapter = binding.threadMessagesList.adapter
        if (currAdapter == null) {
            currAdapter = ThreadAdapter(
                activity = this,
                recyclerView = binding.threadMessagesList,
                itemClick = { handleItemClick(it) },
                isRecycleBin = isRecycleBin,
                deleteMessages = { messages, toRecycleBin, fromRecycleBin ->
                    deleteMessages(
                        messages,
                        toRecycleBin,
                        fromRecycleBin
                    )
                }
            )

            binding.threadMessagesList.adapter = currAdapter
        }
        return currAdapter as ThreadAdapter
    }

    private fun setupAdapter() {
        threadItems = getThreadItems()

        runOnUiThread {
            refreshMenuItems()
            getOrCreateThreadAdapter().apply {
                val layoutManager = binding.threadMessagesList.layoutManager as LinearLayoutManager
                val lastPosition = itemCount - 1
                val lastVisiblePosition = layoutManager.findLastVisibleItemPosition()
                val shouldScrollToBottom =
                    currentList.lastOrNull() != threadItems.lastOrNull() && lastPosition - lastVisiblePosition == 1
                updateMessages(threadItems, if (shouldScrollToBottom) lastPosition else -1)
            }
        }

        SimpleContactsHelper(this).getAvailableContacts(false) { contacts ->
            contacts.addAll(privateContacts)
            runOnUiThread {
                val adapter = AutoCompleteTextViewAdapter(this, contacts)
                binding.addContactOrNumber.setAdapter(adapter)
                binding.addContactOrNumber.imeOptions = EditorInfo.IME_ACTION_NEXT
                binding.addContactOrNumber.setOnItemClickListener { _, _, position, _ ->
                    val currContacts =
                        (binding.addContactOrNumber.adapter as AutoCompleteTextViewAdapter).resultList
                    val selectedContact = currContacts[position]
                    maybeShowNumberPickerDialog(selectedContact.phoneNumbers) { phoneNumber ->
                        val contactWithSelectedNumber = selectedContact.copy(
                            phoneNumbers = arrayListOf(phoneNumber)
                        )
                        addSelectedContact(contactWithSelectedNumber)
                    }
                }

                binding.addContactOrNumber.onTextChangeListener {
                    binding.confirmInsertedNumber.beVisibleIf(it.isNotBlank())
                }
            }
        }

        runOnUiThread {
            binding.confirmInsertedNumber.setOnClickListener {
                val number = binding.addContactOrNumber.value
                val phoneNumber = PhoneNumber(number, 0, "", number)
                val contact = SimpleContact(
                    rawId = number.hashCode(),
                    contactId = number.hashCode(),
                    name = number,
                    photoUri = "",
                    phoneNumbers = arrayListOf(phoneNumber),
                    birthdays = ArrayList(),
                    anniversaries = ArrayList()
                )
                addSelectedContact(contact)
            }
        }
    }

    private fun scrollToBottom() {
        val position = getOrCreateThreadAdapter().currentList.lastIndex
        if (position >= 0) {
            binding.threadMessagesList.smoothScrollToPosition(position)
        }
    }

    private fun setupScrollListener() {
        binding.threadMessagesList.onScroll(
            onScrolled = { dx, dy ->
                tryLoadMoreMessages()
                val layoutManager = binding.threadMessagesList.layoutManager as LinearLayoutManager
                val lastVisibleItemPosition = layoutManager.findLastCompletelyVisibleItemPosition()
                val isCloseToBottom =
                    lastVisibleItemPosition >= getOrCreateThreadAdapter().itemCount - SCROLL_TO_BOTTOM_FAB_LIMIT
                val fab = binding.scrollToBottomFab
                if (isCloseToBottom) fab.hide() else fab.show()
            },
            onScrollStateChanged = { newState ->
                if (newState == RecyclerView.SCROLL_STATE_IDLE) tryLoadMoreMessages()
            }
        )
    }

    private fun handleItemClick(any: Any) {
        when {
            any is Message && any.isScheduled -> showScheduledMessageInfo(any)
            any is ThreadError -> {
                // Restore text and media so MMS/image retries don't become empty/text-only.
                val failed = messages.firstOrNull { it.id == any.messageId }
                getAttachmentsAdapter()?.clear(notifyRemoved = false)
                if (failed != null) {
                    restoreAttachmentsForRetry(failed)
                    binding.messageHolder.threadTypeMessage.setText(failed.body)
                } else {
                    binding.messageHolder.threadTypeMessage.setText(any.messageText)
                }
                messageToResend = any.messageId
                checkSendMessageAvailability()
            }
        }
    }

    private fun deleteMessages(
        messagesToRemove: List<Message>,
        toRecycleBin: Boolean,
        fromRecycleBin: Boolean,
    ) {
        val deletePosition = threadItems.indexOf(messagesToRemove.first())
        messages.removeAll(messagesToRemove.toSet())
        threadItems = getThreadItems()

        runOnUiThread {
            if (messages.isEmpty()) {
                finish()
            } else {
                getOrCreateThreadAdapter().apply {
                    updateMessages(threadItems, scrollPosition = deletePosition)
                    finishActMode()
                }
            }
        }

        messagesToRemove.forEach { message ->
            val messageId = message.id
            if (message.isScheduled) {
                deleteScheduledMessage(messageId)
                cancelScheduleSendPendingIntent(messageId)
            } else {
                if (toRecycleBin) {
                    moveMessageToRecycleBin(messageId)
                } else if (fromRecycleBin) {
                    restoreMessageFromRecycleBin(messageId)
                } else {
                    deleteMessage(messageId, message.isMMS)
                }
            }
        }
        updateLastConversationMessage(threadId)

        // move all scheduled messages to a temporary thread when there are no real messages left
        if (messages.isNotEmpty() && messages.all { it.isScheduled }) {
            val scheduledMessage = messages.last()
            val fakeThreadId = generateRandomId()
            createTemporaryThread(scheduledMessage, fakeThreadId, conversation)
            updateScheduledMessagesThreadId(messages, fakeThreadId)
            threadId = fakeThreadId
        }
    }

    private fun jumpToMessage(messageId: Long) {
        if (messages.any { it.id == messageId }) {
            val index = threadItems.indexOfFirst { (it as? Message)?.id == messageId }
            if (index != -1) binding.threadMessagesList.smoothScrollToPosition(index)
            return
        }

        ensureBackgroundThread {
            if (loadingOlderMessages) return@ensureBackgroundThread
            loadingOlderMessages = true
            isJumpingToMessage = true

            var cutoff = messages.firstOrNull()?.date ?: Int.MAX_VALUE
            var found = false
            var loops = 0

            // not the best solution, but this will do for now.
            while (!found && !allMessagesFetched) {
                if (fetchOlderMessages(cutoff).isEmpty() || loops >= 1000) break
                cutoff = messages.first().date
                found = messages.any { it.id == messageId }
                loops++
            }

            threadItems = getThreadItems()
            runOnUiThread {
                loadingOlderMessages = false
                val index = threadItems.indexOfFirst { (it as? Message)?.id == messageId }
                getOrCreateThreadAdapter().updateMessages(
                    newMessages = threadItems, scrollPosition = index, smoothScroll = true
                )
                isJumpingToMessage = false
            }
        }
    }

    private fun tryLoadMoreMessages() {
        if (isJumpingToMessage) return
        val layoutManager = binding.threadMessagesList.layoutManager as LinearLayoutManager
        if (layoutManager.findFirstVisibleItemPosition() <= PREFETCH_THRESHOLD) {
            loadMoreMessages()
        }
    }

    private fun loadMoreMessages() {
        if (messages.isEmpty() || allMessagesFetched || loadingOlderMessages) return
        loadingOlderMessages = true
        val cutoff = messages.first().date
        ensureBackgroundThread {
            fetchOlderMessages(cutoff)
            threadItems = getThreadItems()
            runOnUiThread {
                loadingOlderMessages = false
                getOrCreateThreadAdapter().updateMessages(threadItems)
            }
        }
    }

    private fun fetchOlderMessages(cutoff: Int): List<Message> {
        val older = getMessages(threadId, cutoff)
            .filterNotInByKey(messages) { it.getStableId() }

        if (older.isEmpty()) {
            allMessagesFetched = true
            return older
        }

        messages.addAll(0, older)
        return older
    }

    private fun loadConversation() {
        handlePermission(PERMISSION_READ_PHONE_STATE) { granted ->
            if (granted) {
                setupButtons()
                setupConversation()
                setupCachedMessages {
                    setupThread {
                        val searchedMessageId = intent.getLongExtra(SEARCHED_MESSAGE_ID, -1L)
                        intent.removeExtra(SEARCHED_MESSAGE_ID)
                        if (searchedMessageId != -1L) {
                            jumpToMessage(searchedMessageId)
                        }
                    }
                    setupScrollListener()
                }
            } else {
                finish()
            }
        }
    }

    private fun setupConversation() {
        ensureBackgroundThread {
            conversation = conversationsDB.getConversationWithThreadId(threadId)
        }
    }

    private fun setupButtons() = binding.apply {
        updateTextColors(threadHolder)
        val textColor = getProperTextColor()

        binding.messageHolder.apply {
            threadSendMessage.setTextColor(textColor)
            threadSendMessage.compoundDrawables.forEach {
                it?.applyColorFilter(textColor)
            }

            confirmManageContacts.applyColorFilter(textColor)
            threadAddAttachment.applyColorFilter(textColor)

            val properPrimaryColor = getProperPrimaryColor()
            threadMessagesFastscroller.updateColors(properPrimaryColor)

            threadCharacterCounter.beVisibleIf(config.showCharacterCounter)
            threadCharacterCounter.setTextSize(TypedValue.COMPLEX_UNIT_PX, getTextSize())

            threadTypeMessage.setTextSize(TypedValue.COMPLEX_UNIT_PX, getTextSize())
            threadSendMessage.setOnClickListener {
                sendMessage()
            }

            threadSendMessage.setOnLongClickListener {
                if (!isScheduledMessage) {
                    launchScheduleSendDialog()
                }
                true
            }

            threadSendMessage.isClickable = false
            threadTypeMessage.onTextChangeListener {
                messageToResend = null
                checkSendMessageAvailability()
                val messageString = if (config.useSimpleCharacters) {
                    it.normalizeString()
                } else {
                    it
                }
                val messageLength = SmsMessage.calculateLength(messageString, false)
                @SuppressLint("SetTextI18n")
                threadCharacterCounter.text = "${messageLength[2]}/${messageLength[0]}"
            }

            if (config.sendOnEnter) {
                threadTypeMessage.inputType = EditorInfo.TYPE_TEXT_FLAG_CAP_SENTENCES
                threadTypeMessage.imeOptions = EditorInfo.IME_ACTION_SEND
                threadTypeMessage.setOnEditorActionListener { _, action, _ ->
                    if (action == EditorInfo.IME_ACTION_SEND) {
                        dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
                        return@setOnEditorActionListener true
                    }
                    false
                }

                threadTypeMessage.setOnKeyListener { _, keyCode, event ->
                    if (keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_UP) {
                        sendMessage()
                        return@setOnKeyListener true
                    }
                    false
                }
            }

            confirmManageContacts.setOnClickListener {
                finishManagingRecipients()
            }

            recipientDoneText.setOnClickListener {
                finishManagingRecipients()
            }

            threadTypeMessage.setText(intent.getStringExtra(THREAD_TEXT))
            threadAddAttachment.setOnClickListener {
                if (attachmentPickerHolder.isVisible()) {
                    isAttachmentPickerVisible = false
                    hideAttachmentPicker()
                    window.insetsController(binding.messageHolder.threadTypeMessage)
                        .show(WindowInsetsCompat.Type.ime())
                } else {
                    isAttachmentPickerVisible = true
                    showAttachmentPicker()
                    window.insetsController(binding.messageHolder.threadTypeMessage)
                        .hide(WindowInsetsCompat.Type.ime())
                }
                binding.messageHolder.threadTypeMessage.requestApplyInsets()
            }

            if (intent.extras?.containsKey(THREAD_ATTACHMENT_URI) == true) {
                val uri = intent.getStringExtra(THREAD_ATTACHMENT_URI)!!.toUri()
                addAttachment(uri)
            } else if (intent.extras?.containsKey(THREAD_ATTACHMENT_URIS) == true) {
                (intent.getSerializableExtra(THREAD_ATTACHMENT_URIS) as? ArrayList<Uri>)?.forEach {
                    addAttachment(it)
                }
            }
            scrollToBottomFab.setOnClickListener {
                scrollToBottom()
            }
            scrollToBottomFab.backgroundTintList = ColorStateList.valueOf(getBottomBarColor())
            scrollToBottomFab.applyColorFilter(textColor)
        }

        setupComposeToolbar()
        setupScheduleSendUi()
        applyComposeBarTheme()
    }

    private fun setupComposeToolbar() = binding.messageHolder.apply {
        composeToolbar.beVisibleIf(config.composeToolbarEnabled && !isRecycleBin)
        composeToolSchedule.setOnClickListener { launchScheduleSendDialog() }
        composeToolAttach.setOnClickListener { threadAddAttachment.performClick() }
        composeToolSim.setOnClickListener { cycleSimSelection() }
        composeToolSim.setOnLongClickListener {
            toast(R.string.sim_picker_summary)
            true
        }
        binding.messageHolder.threadReadAloud.applyColorFilter(getProperTextColor())
        binding.messageHolder.threadReadAloud.setOnClickListener { readThreadAloud() }
        binding.messageHolder.threadReadAloud.setOnLongClickListener {
            showReadAloudMenu()
            true
        }
        composeToolVoice.beVisibleIf(config.voiceInputEnabled)
        composeToolVoice.setOnClickListener { launchVoiceCompose() }
        composeToolCamera.beVisibleIf(BuildConfig.DEBUG && !isRecycleBin)
        composeToolCamera.setOnClickListener { launchCapturePhotoIntent() }
        composeToolAi.beVisibleIf(org.quanta.messages.ai.QuantaAiEngine.isAvailable(this@ThreadActivity) && !isRecycleBin)
        composeToolAiIcon.applyColorFilter(getProperPrimaryColor())
        composeToolAi.setOnClickListener { showAiActionsDialog() }
        composeToolAi.setOnLongClickListener {
            startActivity(Intent(this@ThreadActivity, QuantaAiSettingsActivity::class.java))
            true
        }
        composeToolTemplate.setOnClickListener {
            val templates = org.quanta.messages.helpers.QuickTemplateStore.getTemplates(this@ThreadActivity)
            if (templates.isNotEmpty()) {
                val items = templates.mapIndexed { index, template ->
                    org.fossify.commons.models.RadioItem(index, template)
                }
                org.fossify.commons.dialogs.RadioGroupDialog(this@ThreadActivity, ArrayList(items)) { selected ->
                    threadTypeMessage.setText(selected as String)
                }
            }
        }
        if (config.composeKeyboardMode == org.quanta.messages.helpers.COMPOSE_MODE_COMPACT) {
            threadTypeMessage.maxLines = 1
        }
    }

    private fun launchInThreadSearch() {
        val items = messages.mapIndexed { index, message ->
            org.fossify.commons.models.RadioItem(index, message.body.take(80))
        }
        if (items.isEmpty()) return
        org.fossify.commons.dialogs.RadioGroupDialog(
            activity = this,
            items = ArrayList(items),
            titleId = R.string.search_in_thread,
        ) { selected ->
            val index = selected as Int
            binding.threadMessagesList.scrollToPosition(index.coerceAtMost(messages.lastIndex))
        }
    }

    private fun launchVoiceCompose() {
        if (!config.voiceInputEnabled) return
        if (!speechInputHelper.isAvailable()) {
            toast(R.string.voice_input_unavailable)
            return
        }
        speechInputHelper.startListening { text ->
            val current = binding.messageHolder.threadTypeMessage.text?.toString().orEmpty()
            val updated = if (current.isBlank()) text else "$current $text"
            binding.messageHolder.threadTypeMessage.setText(updated)
            binding.messageHolder.threadTypeMessage.setSelection(updated.length)
        }
    }

    private fun readThreadAloud() {
        val bodies = org.quanta.messages.helpers.ReadAloudHelper.speakBodies(this, messages)
        readAloudBodies(bodies)
    }

    private fun readAloudBodies(bodies: List<String>) {
        if (bodies.isEmpty()) return
        TtsManager.getInstance(this).speakSequence(bodies)
    }

    private fun showReadAloudMenu() {
        val scopeLabel = org.quanta.messages.helpers.ReadAloudHelper.scopeLabel(this)
        val items = arrayListOf(
            org.fossify.commons.models.RadioItem(
                READ_MENU_LAST,
                getString(R.string.read_aloud_scope_last_one),
            ),
            org.fossify.commons.models.RadioItem(
                READ_MENU_THREAD,
                getString(R.string.read_aloud_scope_thread),
            ),
            org.fossify.commons.models.RadioItem(
                READ_MENU_SCOPE,
                "${getString(R.string.read_aloud_scope)}: $scopeLabel",
            ),
            org.fossify.commons.models.RadioItem(
                READ_MENU_SETTINGS,
                getString(R.string.voice_and_speech),
            ),
        )
        org.fossify.commons.dialogs.RadioGroupDialog(this, items, titleId = R.string.read_aloud) { selected ->
            when (selected as Int) {
                READ_MENU_LAST -> readAloudBodies(
                    org.quanta.messages.helpers.ReadAloudHelper.speakLastMessage(this, messages),
                )
                READ_MENU_THREAD -> readAloudBodies(
                    org.quanta.messages.helpers.ReadAloudHelper.speakFullThread(this, messages),
                )
                READ_MENU_SCOPE -> readThreadAloud()
                READ_MENU_SETTINGS -> startActivity(Intent(this, VoiceSettingsActivity::class.java))
            }
        }
    }

    private fun showAiActionsDialog() {
        if (!org.quanta.messages.ai.QuantaAiEngine.isAvailable(this)) {
            startActivity(Intent(this, QuantaAiSettingsActivity::class.java))
            return
        }
        val hasDraft = binding.messageHolder.threadTypeMessage.text?.toString()?.isNotBlank() == true
        val hasThread = messages.isNotEmpty()
        val items = ArrayList<org.fossify.commons.models.RadioItem>()
        items.add(org.fossify.commons.models.RadioItem(AI_ACTION_SMART_REPLY, getString(R.string.ai_smart_reply)))
        if (hasDraft) {
            items.add(org.fossify.commons.models.RadioItem(AI_ACTION_REWRITE, getString(R.string.ai_rewrite)))
        }
        if (hasThread) {
            items.add(org.fossify.commons.models.RadioItem(AI_ACTION_SUMMARIZE, getString(R.string.ai_summarize_thread)))
        }
        org.fossify.commons.dialogs.RadioGroupDialog(this, items, titleId = R.string.quanta_ai_settings) { selected ->
            when (selected as Int) {
                AI_ACTION_SMART_REPLY -> launchAiSmartReply()
                AI_ACTION_REWRITE -> launchAiRewrite()
                AI_ACTION_SUMMARIZE -> launchAiSummarize()
            }
        }
    }

    private fun launchAiSmartReply() {
        toast(R.string.ai_working)
        val contextText = messages.takeLast(8).joinToString("\n") { msg ->
            val who = if (msg.isReceivedMessage()) msg.senderName.ifBlank { "Them" } else "Me"
            "$who: ${msg.body}"
        }
        org.quanta.messages.ai.QuantaAiEngine.smartReply(this, contextText) { result ->
            runOnUiThread {
                result.fold(
                    onSuccess = { reply ->
                        binding.messageHolder.threadTypeMessage.setText(reply)
                        binding.messageHolder.threadTypeMessage.setSelection(reply.length)
                    },
                    onFailure = { toast(getString(R.string.ai_error, it.message ?: "error")) },
                )
            }
        }
    }

    private fun launchAiRewrite() {
        val draft = binding.messageHolder.threadTypeMessage.text?.toString()?.trim().orEmpty()
        if (draft.isBlank()) {
            toast(R.string.type_a_message)
            return
        }
        val tones = listOf(
            getString(R.string.ai_tone_friendly) to "friendly and concise",
            getString(R.string.ai_tone_formal) to "formal and professional",
            getString(R.string.ai_tone_shorter) to "shorter and more direct, keeping the same meaning",
            getString(R.string.ai_tone_warmer) to "warmer and more empathetic",
            getString(R.string.ai_tone_grammar) to "corrected for spelling and grammar only, keeping the wording and tone",
        )
        val items = ArrayList(
            tones.mapIndexed { index, tone ->
                org.fossify.commons.models.RadioItem(index, tone.first)
            },
        )
        org.fossify.commons.dialogs.RadioGroupDialog(this, items, titleId = R.string.ai_rewrite) { selected ->
            performAiRewrite(draft, tones[selected as Int].second)
        }
    }

    private fun performAiRewrite(draft: String, tone: String) {
        toast(R.string.ai_working)
        org.quanta.messages.ai.QuantaAiEngine.rewriteMessage(this, draft, tone) { result ->
            runOnUiThread {
                result.fold(
                    onSuccess = { text ->
                        binding.messageHolder.threadTypeMessage.setText(text)
                        binding.messageHolder.threadTypeMessage.setSelection(text.length)
                    },
                    onFailure = { toast(getString(R.string.ai_error, it.message ?: "error")) },
                )
            }
        }
    }

    private fun launchAiSummarize() {
        toast(R.string.ai_working)
        val contextText = messages.takeLast(30).joinToString("\n") { msg ->
            val who = if (msg.isReceivedMessage()) msg.senderName.ifBlank { "Them" } else "Me"
            "$who: ${msg.body}"
        }
        org.quanta.messages.ai.QuantaAiEngine.summarizeThread(this, contextText) { result ->
            runOnUiThread {
                result.fold(
                    onSuccess = { summary ->
                        val text = summary.trim().ifBlank { getString(R.string.ai_error, "empty response") }
                        org.quanta.messages.dialogs.SelectTextDialog(this, text)
                    },
                    onFailure = { toast(getString(R.string.ai_error, it.message ?: "error")) },
                )
            }
        }
    }

    private fun maybeAutoReadIncoming(lastMaxId: Long) {
        if (!config.readAloudAuto || !isActivityVisible) return
        val newIncoming = messages
            .filter { it.isReceivedMessage() && it.id > lastMaxId && it.body.isNotBlank() }
        val bodies = org.quanta.messages.helpers.ReadAloudHelper.speakBodies(this, newIncoming)
        if (bodies.isEmpty()) return
        TtsManager.getInstance(this).speak(bodies.last())
    }

    private fun askForExactAlarmPermissionIfNeeded(callback: () -> Unit = {}) {
        if (isSPlus()) {
            val alarmManager: AlarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
            if (alarmManager.canScheduleExactAlarms()) {
                callback()
            } else {
                PermissionRequiredDialog(
                    activity = this,
                    textId = org.fossify.commons.R.string.allow_alarm_scheduled_messages,
                    positiveActionCallback = {
                        openRequestExactAlarmSettings(BuildConfig.APPLICATION_ID)
                    },
                )
            }
        } else {
            callback()
        }
    }

    private fun setupParticipants() {
        if (participants.isEmpty()) {
            participants = if (messages.isEmpty()) {
                val intentNumbers = getPhoneNumbersFromIntent()
                val participants = getThreadParticipants(threadId, null)
                fixParticipantNumbers(participants, intentNumbers)
            } else {
                messages.first().participants
            }
            runOnUiThread {
                maybeDisableShortCodeReply()
            }
        }
    }

    private fun isSpecialNumber(): Boolean {
        val addresses = participants.getAddresses()
        return addresses.any { isShortCodeWithLetters(it) }
    }

    private fun maybeDisableShortCodeReply() {
        if (isSpecialNumber() && !isRecycleBin) {
            currentFocus?.clearFocus()
            hideKeyboard()
            binding.messageHolder.threadTypeMessage.text?.clear()
            binding.messageHolder.root.beGone()
            binding.shortCodeHolder.root.beVisible()
            val textColor = getProperTextColor()
            binding.shortCodeHolder.replyDisabledText.setTextColor(textColor)
            binding.shortCodeHolder.replyDisabledInfo.apply {
                applyColorFilter(textColor)
                setOnClickListener {
                    InvalidNumberDialog(
                        activity = this@ThreadActivity,
                        text = getString(R.string.invalid_short_code_desc)
                    )
                }
                tooltipText = getString(org.fossify.commons.R.string.more_info)
            }
        }
    }

    private fun setupThreadTitle() {
        val title = conversation?.title
        binding.threadToolbar.title = when {
            !title.isNullOrEmpty() -> title
            participants.isNotEmpty() -> participants.getThreadTitle()
            isNewConversation -> getString(R.string.new_conversation)
            else -> participants.getThreadTitle()
        }
        if (isNewConversation && participants.isEmpty()) {
            binding.threadToolbar.subtitle = getString(R.string.new_conversation_recipient_hint)
        } else {
            updateEncryptionIndicator()
        }
    }

    private fun updateEncryptionIndicator() {
        val phone = participants.firstOrNull()?.phoneNumbers?.firstOrNull()?.value.orEmpty()
        val secured = participants.size == 1 &&
            org.quanta.messages.crypto.SmsE2EEncryption.isThreadSecured(this, threadId, phone)
        val needsKeys = participants.size == 1 && config.smsE2eEnabled &&
            config.isSmsEncryptedThread(threadId) &&
            phone.isNotBlank() &&
            !org.quanta.messages.crypto.SmsContactKeyStore.hasKey(this, phone)
        binding.threadToolbar.subtitle = when {
            secured -> getString(R.string.thread_encrypted_subtitle)
            needsKeys -> getString(R.string.sms_key_exchange_needed)
            else -> null
        }
        binding.messageHolder.threadEncryptionBanner.beVisibleIf(secured || needsKeys)
    }

    private fun needsKeyExchangePrompt(): Boolean {
        if (participants.size != 1 || !config.smsE2eEnabled) return false
        if (!config.isSmsEncryptedThread(threadId)) return false
        val phone = participants.firstOrNull()?.phoneNumbers?.firstOrNull()?.value.orEmpty()
        return phone.isNotBlank() &&
            !org.quanta.messages.crypto.SmsContactKeyStore.hasKey(this, phone)
    }

    @SuppressLint("MissingPermission")
    private fun setupSIMSelector() {
        availableSIMCards.clear()
        val availableSIMs = subscriptionManagerCompat().activeSubscriptionInfoList ?: return
        if (availableSIMs.size <= 1) {
            binding.messageHolder.composeToolSim.beGone()
            return
        }
        availableSIMs.forEachIndexed { index, subscriptionInfo ->
            val label = org.quanta.messages.helpers.SimSubscriptionHelper.label(subscriptionInfo)
            availableSIMCards.add(SIMCard(index + 1, subscriptionInfo.subscriptionId, label))
        }

        val numbers = ArrayList<String>()
        participants.forEach { contact ->
            contact.phoneNumbers.forEach { numbers.add(it.normalizedNumber) }
        }
        if (numbers.isEmpty()) return

        currentSIMCardIndex = getProperSimIndex(availableSIMs, numbers)
        binding.messageHolder.composeToolSim.beVisible()
        binding.messageHolder.threadSelectSimIcon.beGone()
        binding.messageHolder.threadSelectSimNumber.beGone()
        cycleSimSelection(showToast = false)
    }

    private fun cycleSimSelection(showToast: Boolean = true) {
        if (availableSIMCards.isEmpty()) return
        if (showToast) {
            currentSIMCardIndex = (currentSIMCardIndex + 1) % availableSIMCards.size
        }
        val currentSIMCard = availableSIMCards[currentSIMCardIndex]
        val numbers = participants.flatMap { contact ->
            contact.phoneNumbers.map { it.normalizedNumber }
        }
        numbers.forEach { config.saveUseSIMIdAtNumber(it, currentSIMCard.subscriptionId) }
        if (showToast) toast(currentSIMCard.label)
    }

    @SuppressLint("MissingPermission")
    private fun getProperSimIndex(
        availableSIMs: MutableList<SubscriptionInfo>,
        numbers: List<String>,
    ): Int {
        val userPreferredSimId = config.getUseSIMIdAtNumber(numbers.first())
        val userPreferredSimIdx =
            availableSIMs.indexOfFirstOrNull { it.subscriptionId == userPreferredSimId }

        val lastMessage = messages.lastOrNull()
        val senderPreferredSimIdx = if (lastMessage?.isReceivedMessage() == true) {
            availableSIMs.indexOfFirstOrNull { it.subscriptionId == lastMessage.subscriptionId }
        } else {
            null
        }

        val defaultSmsSubscriptionId = SmsManager.getDefaultSmsSubscriptionId()
        val systemPreferredSimIdx = if (defaultSmsSubscriptionId >= 0) {
            availableSIMs.indexOfFirstOrNull { it.subscriptionId == defaultSmsSubscriptionId }
        } else {
            null
        }

        return userPreferredSimIdx ?: senderPreferredSimIdx ?: systemPreferredSimIdx ?: 0
    }

    private fun tryBlocking() {
        blockNumber()
    }

    private fun blockNumber() {
        val numbers = participants.getAddresses()
        val numbersString = TextUtils.join(", ", numbers)
        val question = String.format(
            resources.getString(org.fossify.commons.R.string.block_confirmation),
            numbersString
        )

        ConfirmationDialog(this, question) {
            ensureBackgroundThread {
                numbers.forEach {
                    addBlockedNumber(it)
                }
                refreshConversations()
                finish()
            }
        }
    }

    private fun askConfirmDelete() {
        val confirmationMessage = R.string.delete_whole_conversation_confirmation
        ConfirmationDialog(this, getString(confirmationMessage)) {
            ensureBackgroundThread {
                if (isRecycleBin) {
                    emptyMessagesRecycleBinForConversation(threadId)
                } else {
                    deleteConversation(threadId)
                }
                runOnUiThread {
                    refreshConversations()
                    finish()
                }
            }
        }
    }

    private fun askConfirmRestoreAll() {
        ConfirmationDialog(this, getString(R.string.restore_confirmation)) {
            ensureBackgroundThread {
                restoreAllMessagesFromRecycleBinForConversation(threadId)
                runOnUiThread {
                    refreshConversations()
                    finish()
                }
            }
        }
    }

    private fun archiveConversation() {
        ensureBackgroundThread {
            updateConversationArchivedStatus(threadId, true)
            runOnUiThread {
                refreshConversations()
                finish()
            }
        }
    }

    private fun unarchiveConversation() {
        ensureBackgroundThread {
            updateConversationArchivedStatus(threadId, false)
            runOnUiThread {
                refreshConversations()
                finish()
            }
        }
    }

    private fun dialNumber() {
        val phoneNumber = participants.first().phoneNumbers.first().normalizedNumber
        dialNumber(phoneNumber)
    }

    private fun copyNumberToClipboard() {
        val phoneNumber = conversation?.phoneNumber
            ?.ifEmpty { participants.firstOrNull()?.phoneNumbers?.firstOrNull()?.value }
            ?: return
        copyToClipboard(phoneNumber)
    }

    private fun managePeople() {
        if (binding.threadAddContacts.isVisible()) {
            hideKeyboard()
            binding.threadAddContacts.beGone()
            if (isNewConversation && participants.isNotEmpty()) {
                isNewConversation = false
                setupThreadTitle()
            }
        } else {
            showNewConversationRecipients()
        }
    }

    private fun showNewConversationRecipients() {
        handlePermission(PERMISSION_READ_CONTACTS) {
            showSelectedContacts()
            binding.threadAddContacts.beVisible()
            binding.recipientBarHint.beVisibleIf(participants.isEmpty())
            binding.addContactOrNumber.requestFocus()
            showKeyboard(binding.addContactOrNumber)
        }
    }

    private fun showSelectedContacts() {
        val properPrimaryColor = getProperPrimaryColor()

        val views = ArrayList<View>()
        participants.forEach { contact ->
            ItemSelectedContactBinding.inflate(layoutInflater).apply {
                val selectedContactBg =
                    AppCompatResources.getDrawable(
                        this@ThreadActivity,
                        R.drawable.item_selected_contact_background
                    )
                (selectedContactBg as LayerDrawable).findDrawableByLayerId(R.id.selected_contact_bg)
                    .applyColorFilter(properPrimaryColor)
                selectedContactHolder.background = selectedContactBg

                selectedContactName.text = contact.name
                selectedContactName.setTextColor(properPrimaryColor.getContrastColor())
                selectedContactRemove.applyColorFilter(properPrimaryColor.getContrastColor())

                selectedContactRemove.setOnClickListener {
                    if (contact.rawId != participants.first().rawId) {
                        removeSelectedContact(contact.rawId)
                    }
                }
                views.add(root)
            }
        }
        showSelectedContact(views)
        binding.selectedContactsRow.beVisibleIf(participants.isNotEmpty())
        binding.recipientBarHint.beVisibleIf(participants.isEmpty())
        binding.recipientDoneText.beVisibleIf(participants.isEmpty())
    }

    private fun finishManagingRecipients() {
        hideKeyboard()
        val numbers = HashSet<String>()
        participants.forEach { contact ->
            contact.phoneNumbers.forEach {
                numbers.add(it.normalizedNumber)
            }
        }
        if (numbers.isEmpty()) {
            binding.threadAddContacts.beGone()
            binding.messageHolder.threadTypeMessage.requestFocus()
            showKeyboard(binding.messageHolder.threadTypeMessage)
            return
        }

        binding.threadAddContacts.beGone()
        isNewConversation = false

        val newThreadId = getThreadId(numbers)
        if (threadId != newThreadId) {
            hideKeyboard()
            Intent(this, ThreadActivity::class.java).apply {
                putExtra(THREAD_ID, newThreadId)
                putExtra(
                    THREAD_NUMBER,
                    if (numbers.size == 1) numbers.first() else Gson().toJson(numbers),
                )
                putExtra(THREAD_TITLE, participants.getThreadTitle())
                putExtra(THREAD_TEXT, binding.messageHolder.threadTypeMessage.value)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                startActivity(this)
            }
        } else {
            setupThreadTitle()
        }
    }

    private fun addSelectedContact(contact: SimpleContact) {
        binding.addContactOrNumber.setText("")
        if (participants.map { it.rawId }.contains(contact.rawId)) {
            return
        }

        participants.add(contact)
        showSelectedContacts()
        setupThreadTitle()
        updateMessageType()
    }

    private fun markAsUnread() {
        ensureBackgroundThread {
            conversationsDB.markUnread(threadId)
            markThreadMessagesUnread(threadId)
            runOnUiThread {
                finish()
                bus?.post(Events.RefreshConversations())
            }
        }
    }

    private fun addNumberToContact() {
        val phoneNumber =
            participants.firstOrNull()?.phoneNumbers?.firstOrNull()?.normalizedNumber ?: return
        Intent().apply {
            action = Intent.ACTION_INSERT_OR_EDIT
            type = "vnd.android.cursor.item/contact"
            putExtra(KEY_PHONE, phoneNumber)
            launchActivityIntent(this)
        }
    }

    private fun renameConversation() {
        RenameConversationDialog(this, conversation!!) { title ->
            ensureBackgroundThread {
                conversation = renameConversation(conversation!!, newTitle = title)
                runOnUiThread {
                    setupThreadTitle()
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun getThreadItems(): ArrayList<ThreadItem> {
        val items = ArrayList<ThreadItem>()
        if (isFinishing) {
            return items
        }

        messages.sortBy { it.date }

        val subscriptionIdToSimId = HashMap<Int, String>()
        subscriptionIdToSimId[-1] = "?"
        subscriptionManagerCompat().activeSubscriptionInfoList?.forEachIndexed { index, subscriptionInfo ->
            subscriptionIdToSimId[subscriptionInfo.subscriptionId] = "${index + 1}"
        }

        var prevDateTime = 0
        var prevSIMId = -2
        var hadUnreadItems = false
        val cnt = messages.size
        for (i in 0 until cnt) {
            val message = messages.getOrNull(i) ?: continue
            // do not show the date/time above every message, only if the difference between the 2 messages is at least MIN_DATE_TIME_DIFF_SECS,
            // or if the message is sent from a different SIM
            val isSentFromDifferentKnownSIM =
                prevSIMId != -1 && message.subscriptionId != -1 && prevSIMId != message.subscriptionId
            if (message.date - prevDateTime > MIN_DATE_TIME_DIFF_SECS || isSentFromDifferentKnownSIM) {
                val simCardID = subscriptionIdToSimId[message.subscriptionId] ?: "?"
                items.add(ThreadDateTime(message.date, simCardID))
                prevDateTime = message.date
            }
            items.add(message)

            // MESSAGE_TYPE_FAILED and MESSAGE_BOX_FAILED are both 5; keep both checks for clarity.
            if (message.type == Telephony.Sms.MESSAGE_TYPE_FAILED ||
                (message.isMMS && message.type == Telephony.Mms.MESSAGE_BOX_FAILED)
            ) {
                items.add(ThreadError(message.id, message.body))
            }

            if (message.type == Telephony.Sms.MESSAGE_TYPE_OUTBOX) {
                items.add(ThreadSending(message.id))
            }

            if (!message.read) {
                hadUnreadItems = true
                markMessageRead(message.id, message.isMMS)
                conversationsDB.markRead(threadId)
            }

            if (i == cnt - 1 && (message.type == Telephony.Sms.MESSAGE_TYPE_SENT)) {
                items.add(
                    ThreadSent(
                        messageId = message.id,
                        delivered = message.status == Telephony.Sms.STATUS_COMPLETE
                    )
                )
            }
            prevSIMId = message.subscriptionId
        }

        if (hadUnreadItems) {
            bus?.post(Events.RefreshConversations())
        }

        return items
    }

    private fun launchActivityForResult(
        intent: Intent,
        requestCode: Int,
        @StringRes error: Int = org.fossify.commons.R.string.no_app_found,
    ) {
        hideKeyboard()
        try {
            startActivityForResult(intent, requestCode)
        } catch (e: ActivityNotFoundException) {
            showErrorToast(getString(error))
        } catch (e: Exception) {
            showErrorToast(e)
        }
    }

    private fun getAttachmentsDir(): File {
        return File(cacheDir, "attachments").apply {
            if (!exists()) {
                mkdirs()
            }
        }
    }

    private fun launchCapturePhotoIntent() {
        val imageFile = File.createTempFile("attachment_", ".jpg", getAttachmentsDir())
        capturedImageUri = getMyFileUri(imageFile)
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_OUTPUT, capturedImageUri)
        }
        launchActivityForResult(intent, CAPTURE_PHOTO_INTENT)
    }

    private fun launchCaptureVideoIntent() {
        val intent = Intent(MediaStore.ACTION_VIDEO_CAPTURE)
        launchActivityForResult(intent, CAPTURE_VIDEO_INTENT)
    }

    private fun launchCaptureAudioIntent() {
        val intent = Intent(MediaStore.Audio.Media.RECORD_SOUND_ACTION)
        launchActivityForResult(intent, CAPTURE_AUDIO_INTENT)
    }

    private fun launchGetContentIntent(mimeTypes: Array<String>, requestCode: Int) {
        Intent(Intent.ACTION_GET_CONTENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes)
            launchActivityForResult(this, requestCode)
        }
    }

    private fun launchPickContactIntent() {
        Intent(Intent.ACTION_PICK).apply {
            type = ContactsContract.Contacts.CONTENT_TYPE
            launchActivityForResult(this, PICK_CONTACT_INTENT)
        }
    }

    private fun addContactAttachment(contactUri: Uri) {
        ensureBackgroundThread {
            val contact = ContactsHelper(this).getContactFromUri(contactUri)
            if (contact != null) {
                val outputFile = File(getAttachmentsDir(), "${contact.contactId}.vcf")
                val outputStream = outputFile.outputStream()

                VcfExporter().exportContacts(
                    activity = this,
                    outputStream = outputStream,
                    contacts = arrayListOf(contact),
                    showExportingToast = false,
                ) {
                    if (it == ExportResult.EXPORT_OK) {
                        val vCardUri = getMyFileUri(outputFile)
                        runOnUiThread {
                            addAttachment(vCardUri)
                        }
                    } else {
                        toast(org.fossify.commons.R.string.unknown_error_occurred)
                    }
                }
            } else {
                toast(org.fossify.commons.R.string.unknown_error_occurred)
            }
        }
    }

    private fun getAttachmentsAdapter(): AttachmentsAdapter? {
        val adapter = binding.messageHolder.threadAttachmentsRecyclerview.adapter
        return adapter as? AttachmentsAdapter
    }

    private fun getAttachmentSelections() = getAttachmentsAdapter()?.attachments ?: emptyList()

    private fun addAttachment(uri: Uri) {
        val id = uri.toString()
        if (getAttachmentSelections().any { it.id == id }) {
            toast(R.string.duplicate_item_warning)
            return
        }

        val mimeType = contentResolver.getType(uri)
        if (mimeType == null) {
            toast(org.fossify.commons.R.string.unknown_error_occurred)
            return
        }
        val isImage = mimeType.isImageMimeType()
        val isGif = mimeType.isGifMimeType()
        if (isGif || !isImage) {
            // is it assumed that images will always be compressed below the max MMS size limit
            val fileSize = getFileSizeFromUri(uri)
            val mmsFileSizeLimit = config.mmsFileSizeLimit
            if (mmsFileSizeLimit != FILE_SIZE_NONE && fileSize > mmsFileSizeLimit) {
                toast(R.string.attachment_sized_exceeds_max_limit, length = Toast.LENGTH_LONG)
                return
            }
        }

        var adapter = getAttachmentsAdapter()
        if (adapter == null) {
            adapter = AttachmentsAdapter(
                activity = this,
                recyclerView = binding.messageHolder.threadAttachmentsRecyclerview,
                onAttachmentsRemoved = {
                    binding.messageHolder.threadAttachmentsRecyclerview.beGone()
                    checkSendMessageAvailability()
                },
                onReady = { checkSendMessageAvailability() }
            )
            binding.messageHolder.threadAttachmentsRecyclerview.adapter = adapter
        }

        binding.messageHolder.threadAttachmentsRecyclerview.beVisible()
        val attachment = AttachmentSelection(
            id = id,
            uri = uri,
            mimetype = mimeType,
            filename = getFilenameFromUri(uri),
            isPending = isImage && !isGif
        )
        adapter.addAttachment(attachment)
        checkSendMessageAvailability()
    }

    private fun saveAttachments(resultData: Intent) {
        applicationContext.contentResolver.takePersistableUriPermission(
            resultData.data!!, FLAG_GRANT_READ_URI_PERMISSION or FLAG_GRANT_WRITE_URI_PERMISSION
        )
        val destinationUri = resultData.data ?: return
        ensureBackgroundThread {
            try {
                if (DocumentsContract.isTreeUri(destinationUri)) {
                    val outputDir = DocumentFile.fromTreeUri(this, destinationUri)
                        ?: return@ensureBackgroundThread
                    pendingAttachmentsToSave?.forEach { attachment ->
                        val documentFile = outputDir.createFile(
                            attachment.mimetype,
                            attachment.filename.takeIf { it.isNotBlank() }
                                ?: attachment.uriString.getFilenameFromPath()
                        ) ?: return@forEach
                        copyToUri(src = attachment.getUri(), dst = documentFile.uri)
                    }
                } else {
                    copyToUri(pendingAttachmentsToSave!!.first().getUri(), resultData.data!!)
                }

                toast(org.fossify.commons.R.string.file_saved)
            } catch (e: Exception) {
                showErrorToast(e)
            } finally {
                pendingAttachmentsToSave = null
            }
        }
    }

    private var sendButtonWasActive = false

    private fun checkSendMessageAvailability() {
        binding.messageHolder.apply {
            val active = threadTypeMessage.text!!.isNotEmpty() ||
                (getAttachmentSelections().isNotEmpty() && !getAttachmentSelections().any { it.isPending })
            if (active) {
                threadSendMessage.isEnabled = true
                threadSendMessage.isClickable = true
                threadSendMessage.alpha = 0.9f
                if (!sendButtonWasActive) {
                    org.quanta.messages.helpers.QuantumUiEffects.pulseSendButton(threadSendMessage)
                }
            } else {
                threadSendMessage.isEnabled = false
                threadSendMessage.isClickable = false
                threadSendMessage.alpha = 0.4f
            }
            sendButtonWasActive = active
        }

        updateMessageType()
    }

    private fun sendMessage() {
        if (participants.isEmpty()) {
            toast(R.string.add_recipient_before_send)
            showNewConversationRecipients()
            return
        }
        if (needsKeyExchangePrompt()) {
            ConfirmationDialog(this, getString(R.string.sms_key_exchange_prompt)) {
                val phone = participants.firstOrNull()?.phoneNumbers?.firstOrNull()?.value.orEmpty()
                startActivity(
                    Intent(this, SmsKeyExchangeActivity::class.java).apply {
                        putExtra(SmsKeyExchangeActivity.EXTRA_PHONE, phone)
                    },
                )
            }
            return
        }
        var text = binding.messageHolder.threadTypeMessage.value
        if (text.isEmpty() && getAttachmentSelections().isEmpty()) {
            showErrorToast(getString(org.fossify.commons.R.string.unknown_error_occurred))
            return
        }
        scrollToBottom()

        text = removeDiacriticsIfNeeded(text)

        val subscriptionId = availableSIMCards.getOrNull(currentSIMCardIndex)?.subscriptionId
            ?: SmsManager.getDefaultSmsSubscriptionId()

        if (isScheduledMessage) {
            sendScheduledMessage(text, subscriptionId)
        } else {
            sendNormalMessage(text, subscriptionId)
        }
    }

    private fun sendScheduledMessage(text: String, subscriptionId: Int) {
        if (scheduledDateTime.millis < System.currentTimeMillis() + 1000L) {
            toast(R.string.must_pick_time_in_the_future)
            launchScheduleSendDialog(scheduledDateTime)
            return
        }

        refreshedSinceSent = false
        try {
            ensureBackgroundThread {
                val messageId = scheduledMessage?.id ?: generateRandomId()
                val message = buildScheduledMessage(text, subscriptionId, messageId)
                if (messages.isEmpty()) {
                    // create a temporary thread until a real message is sent
                    threadId = message.threadId
                    createTemporaryThread(message, message.threadId, conversation)
                }
                val conversation = conversationsDB.getConversationWithThreadId(threadId)
                if (conversation != null) {
                    val nowSeconds = (System.currentTimeMillis() / 1000).toInt()
                    conversationsDB.insertOrUpdate(
                        conversation.copy(
                            date = nowSeconds,
                            snippet = message.body
                        )
                    )
                }
                scheduleMessage(message)
                insertOrUpdateMessage(message)

                runOnUiThread {
                    clearCurrentMessage()
                    hideScheduleSendUi()
                    scheduledMessage = null
                }
            }
        } catch (e: Exception) {
            showErrorToast(
                e.localizedMessage ?: getString(org.fossify.commons.R.string.unknown_error_occurred)
            )
        }
    }

    private fun sendNormalMessage(text: String, subscriptionId: Int) {
        val addresses = participants.getAddresses()
        val attachments = buildMessageAttachments()

        try {
            refreshedSinceSent = false
            sendMessageCompat(text, addresses, subscriptionId, attachments, messageToResend)
            ensureBackgroundThread {
                val messages = getMessages(threadId, limit = maxOf(1, attachments.size))
                    .filterNotInByKey(messages) { it.getStableId() }
                for (message in messages) {
                    insertOrUpdateMessage(message)
                }
            }
            clearCurrentMessage()

        } catch (e: Exception) {
            showErrorToast(e)
        } catch (e: Error) {
            showErrorToast(
                e.localizedMessage ?: getString(org.fossify.commons.R.string.unknown_error_occurred)
            )
        }
    }

    private fun clearCurrentMessage() {
        binding.messageHolder.threadTypeMessage.setText("")
        getAttachmentsAdapter()?.clear()
        checkSendMessageAvailability()
    }

    private fun insertOrUpdateMessage(message: Message) {
        if (messages.map { it.id }.contains(message.id)) {
            val messageToReplace = messages.find { it.id == message.id }
            messages[messages.indexOf(messageToReplace)] = message
        } else {
            messages.add(message)
        }

        val newItems = getThreadItems()
        runOnUiThread {
            getOrCreateThreadAdapter().updateMessages(newItems, newItems.lastIndex)
            if (!refreshedSinceSent) {
                refreshMessages()
            }
        }
        messagesDB.insertOrUpdate(message)
        if (shouldUnarchive()) {
            updateConversationArchivedStatus(message.threadId, false)
            refreshConversations()
        }
    }

    // show selected contacts, properly split to new lines when appropriate
    // based on https://stackoverflow.com/a/13505029/1967672
    private fun showSelectedContact(views: ArrayList<View>) {
        binding.selectedContacts.removeAllViews()
        var newLinearLayout = LinearLayout(this)
        newLinearLayout.layoutParams =
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        newLinearLayout.orientation = LinearLayout.HORIZONTAL

        val sideMargin = resources.getDimension(org.fossify.commons.R.dimen.activity_margin).toInt()
        val mediumMargin = resources.getDimension(org.fossify.commons.R.dimen.medium_margin).toInt()
        val parentWidth = realScreenSize.x - sideMargin * 2
        val firstRowWidth =
            parentWidth - resources.getDimension(org.fossify.commons.R.dimen.normal_icon_size)
                .toInt() - mediumMargin
        var widthSoFar = 0
        var isFirstRow = true

        for (i in views.indices) {
            val layout = LinearLayout(this)
            layout.orientation = LinearLayout.HORIZONTAL
            layout.gravity = Gravity.CENTER_HORIZONTAL or Gravity.BOTTOM
            layout.layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
            views[i].measure(0, 0)

            var params = LayoutParams(views[i].measuredWidth, LayoutParams.WRAP_CONTENT)
            params.setMargins(0, 0, mediumMargin, 0)
            layout.addView(views[i], params)
            layout.measure(0, 0)
            widthSoFar += views[i].measuredWidth + mediumMargin

            val checkWidth = if (isFirstRow) firstRowWidth else parentWidth
            if (widthSoFar >= checkWidth) {
                isFirstRow = false
                binding.selectedContacts.addView(newLinearLayout)
                newLinearLayout = LinearLayout(this)
                newLinearLayout.layoutParams =
                    LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
                newLinearLayout.orientation = LinearLayout.HORIZONTAL
                params = LayoutParams(layout.measuredWidth, layout.measuredHeight)
                params.topMargin = mediumMargin
                newLinearLayout.addView(layout, params)
                widthSoFar = layout.measuredWidth
            } else {
                if (!isFirstRow) {
                    (layout.layoutParams as LayoutParams).topMargin = mediumMargin
                }
                newLinearLayout.addView(layout)
            }
        }
        binding.selectedContacts.addView(newLinearLayout)
    }

    private fun removeSelectedContact(id: Int) {
        participants =
            participants.filter { it.rawId != id }.toMutableList() as ArrayList<SimpleContact>
        showSelectedContacts()
        updateMessageType()
    }

    private fun getPhoneNumbersFromIntent(): ArrayList<String> {
        val numberFromIntent = intent.getStringExtra(THREAD_NUMBER)
        val numbers = ArrayList<String>()

        if (numberFromIntent != null) {
            if (numberFromIntent.startsWith('[') && numberFromIntent.endsWith(']')) {
                val type = object : TypeToken<List<String>>() {}.type
                numbers.addAll(Gson().fromJson(numberFromIntent, type))
            } else {
                numbers.add(numberFromIntent)
            }
        }
        return numbers
    }

    private fun fixParticipantNumbers(
        participants: ArrayList<SimpleContact>,
        properNumbers: ArrayList<String>,
    ): ArrayList<SimpleContact> {
        for (number in properNumbers) {
            for (participant in participants) {
                participant.phoneNumbers = participant.phoneNumbers.map {
                    val numberWithoutPlus = number.replace("+", "")
                    if (numberWithoutPlus == it.normalizedNumber.trim()) {
                        if (participant.name == it.normalizedNumber) {
                            participant.name = number
                        }
                        PhoneNumber(number, 0, "", number)
                    } else {
                        PhoneNumber(it.normalizedNumber, 0, "", it.normalizedNumber)
                    }
                } as ArrayList<PhoneNumber>
            }
        }

        return participants
    }

    fun saveMMS(attachments: List<Attachment>) {
        pendingAttachmentsToSave = attachments
        if (attachments.size == 1) {
            val attachment = attachments.first()
            Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                type = attachment.mimetype
                addCategory(Intent.CATEGORY_OPENABLE)
                putExtra(Intent.EXTRA_TITLE, attachment.uriString.split("/").last())
                launchActivityForResult(
                    intent = this,
                    requestCode = PICK_SAVE_FILE_INTENT,
                    error = org.fossify.commons.R.string.system_service_disabled
                )
            }
        } else {
            Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
                addCategory(Intent.CATEGORY_DEFAULT)
                launchActivityForResult(
                    intent = this,
                    requestCode = PICK_SAVE_DIR_INTENT,
                    error = org.fossify.commons.R.string.system_service_disabled
                )
            }
        }
    }

    @Subscribe(threadMode = ThreadMode.ASYNC)
    fun refreshMessages(@Suppress("unused") event: Events.RefreshMessages) {
        if (isRecycleBin) {
            return
        }

        refreshedSinceSent = true
        allMessagesFetched = false

        if (isActivityVisible) {
            notificationManager.cancel(threadId.hashCode())
        }

        val lastMaxId = messages.filterNot { it.isScheduled }.maxByOrNull { it.id }?.id ?: 0L
        val newThreadId = getThreadId(participants.getAddresses().toSet())
        val newMessages = getMessages(newThreadId, includeScheduledMessages = false)
        if (messages.isNotEmpty() && messages.all { it.isScheduled } && newMessages.isNotEmpty()) {
            // update scheduled messages with real thread id
            threadId = newThreadId
            updateScheduledMessagesThreadId(
                messages = messages.filter { it.threadId != threadId },
                newThreadId = threadId
            )
        }

        messages = newMessages.apply {
            val scheduledMessages = messagesDB.getScheduledThreadMessages(threadId)
                .filterNot { it.isScheduled && it.millis() < System.currentTimeMillis() }
            addAll(scheduledMessages)
            if (config.useRecycleBin) {
                val recycledMessages = messagesDB.getThreadMessagesFromRecycleBin(threadId).toSet()
                removeAll(recycledMessages)
            }
        }

        messages.filter { !it.isScheduled && !it.isReceivedMessage() && it.id > lastMaxId }
            .forEach { latestMessage ->
                messagesDB.insertOrIgnore(latestMessage)
            }

        setupAdapter()
        runOnUiThread {
            setupSIMSelector()
            maybeAutoReadIncoming(lastMaxId)
        }
    }

    private fun isMmsMessage(text: String): Boolean {
        val isGroupMms = participants.size > 1 && config.sendGroupMessageMMS
        val isLongMmsMessage = isLongMmsMessage(text)
        return getAttachmentSelections().isNotEmpty() || isGroupMms || isLongMmsMessage
    }

    private fun updateMessageType() {
        val text = binding.messageHolder.threadTypeMessage.text.toString()
        val stringId = if (isMmsMessage(text)) {
            R.string.mms
        } else {
            R.string.sms
        }
        binding.messageHolder.threadSendMessage.setText(stringId)
    }

    private fun showScheduledMessageInfo(message: Message) {
        val items = arrayListOf(
            RadioItem(TYPE_EDIT, getString(R.string.update_message)),
            RadioItem(TYPE_SEND, getString(R.string.send_now)),
            RadioItem(TYPE_DELETE, getString(org.fossify.commons.R.string.delete))
        )
        RadioGroupDialog(
            activity = this,
            items = items,
            titleId = R.string.scheduled_message
        ) { any ->
            when (any as Int) {
                TYPE_DELETE -> cancelScheduledMessageAndRefresh(message.id)
                TYPE_EDIT -> editScheduledMessage(message)
                TYPE_SEND -> {
                    messages.removeAll { message.id == it.id }
                    extractAttachments(message)
                    sendNormalMessage(message.body, message.subscriptionId)
                    cancelScheduledMessageAndRefresh(message.id)
                }
            }
        }
    }

    private fun extractAttachments(message: Message) {
        val messageAttachment = message.attachment
        if (messageAttachment != null) {
            for (attachment in messageAttachment.attachments) {
                addAttachment(attachment.getUri())
            }
        }
    }

    /** Re-attach failed MMS parts without size-reject or recompression (retry path). */
    private fun restoreAttachmentsForRetry(message: Message) {
        val parts = message.attachment?.attachments.orEmpty()
        if (parts.isEmpty()) return

        var adapter = getAttachmentsAdapter()
        if (adapter == null) {
            adapter = AttachmentsAdapter(
                activity = this,
                recyclerView = binding.messageHolder.threadAttachmentsRecyclerview,
                onAttachmentsRemoved = {
                    binding.messageHolder.threadAttachmentsRecyclerview.beGone()
                    checkSendMessageAvailability()
                },
                onReady = { checkSendMessageAvailability() }
            )
            binding.messageHolder.threadAttachmentsRecyclerview.adapter = adapter
        }

        binding.messageHolder.threadAttachmentsRecyclerview.beVisible()
        for (part in parts) {
            val uri = part.getUri()
            val mimeType = part.mimetype.ifBlank {
                contentResolver.getType(uri).orEmpty()
            }
            if (mimeType.isBlank()) continue
            adapter.addAttachment(
                AttachmentSelection(
                    id = uri.toString(),
                    uri = uri,
                    mimetype = mimeType,
                    filename = part.filename.ifBlank { getFilenameFromUri(uri) },
                    isPending = false
                )
            )
        }
        checkSendMessageAvailability()
    }

    private fun editScheduledMessage(message: Message) {
        scheduledMessage = message
        clearCurrentMessage()
        binding.messageHolder.threadTypeMessage.setText(message.body)
        extractAttachments(message)
        scheduledDateTime = DateTime(message.millis())
        showScheduleMessageDialog()
    }

    private fun cancelScheduledMessageAndRefresh(messageId: Long) {
        ensureBackgroundThread {
            deleteScheduledMessage(messageId)
            cancelScheduleSendPendingIntent(messageId)
            refreshMessages()
        }
    }

    private fun launchScheduleSendDialog(originalDateTime: DateTime? = null) {
        askForExactAlarmPermissionIfNeeded {
            ScheduleMessageDialog(this, originalDateTime) { newDateTime ->
                if (newDateTime != null) {
                    scheduledDateTime = newDateTime
                    showScheduleMessageDialog()
                }
            }
        }
    }

    private fun setupScheduleSendUi() = binding.messageHolder.apply {
        val textColor = getProperTextColor()
        scheduledMessageHolder.background.applyColorFilter(getProperPrimaryColor().darkenColor())
        scheduledMessageIcon.applyColorFilter(textColor)
        scheduledMessageButton.apply {
            setTextColor(textColor)
            setOnClickListener {
                launchScheduleSendDialog(scheduledDateTime)
            }
        }

        discardScheduledMessage.apply {
            applyColorFilter(textColor)
            setOnClickListener {
                hideScheduleSendUi()
                if (scheduledMessage != null) {
                    cancelScheduledMessageAndRefresh(scheduledMessage!!.id)
                    scheduledMessage = null
                }
            }
        }
    }

    private fun showScheduleMessageDialog() {
        isScheduledMessage = true
        updateSendButtonDrawable()
        binding.messageHolder.scheduledMessageHolder.beVisible()

        val dateTime = scheduledDateTime
        val millis = dateTime.millis
        binding.messageHolder.scheduledMessageButton.text =
            if (dateTime.yearOfCentury().get() > DateTime.now().yearOfCentury().get()) {
                millis.formatDate(this)
            } else {
                val flags = FORMAT_SHOW_TIME or FORMAT_SHOW_DATE or FORMAT_NO_YEAR
                DateUtils.formatDateTime(this, millis, flags)
            }
    }

    private fun hideScheduleSendUi() {
        isScheduledMessage = false
        binding.messageHolder.scheduledMessageHolder.beGone()
        updateSendButtonDrawable()
    }

    private fun updateSendButtonDrawable() {
        val drawableResId = if (isScheduledMessage) {
            R.drawable.ic_schedule_send_vector
        } else {
            R.drawable.ic_send_vector
        }
        ResourcesCompat.getDrawable(resources, drawableResId, theme)?.apply {
            applyColorFilter(getProperTextColor())
            binding.messageHolder.threadSendMessage.setCompoundDrawablesWithIntrinsicBounds(
                null, this, null, null
            )
        }
    }

    private fun buildScheduledMessage(text: String, subscriptionId: Int, messageId: Long): Message {
        val threadId = if (messages.isEmpty()) messageId else threadId
        return Message(
            id = messageId,
            body = text,
            type = MESSAGE_TYPE_QUEUED,
            status = STATUS_NONE,
            participants = participants,
            date = (scheduledDateTime.millis / 1000).toInt(),
            read = false,
            threadId = threadId,
            isMMS = isMmsMessage(text),
            attachment = MessageAttachment(messageId, text, buildMessageAttachments(messageId)),
            senderPhoneNumber = "",
            senderName = "",
            senderPhotoUri = "",
            subscriptionId = subscriptionId,
            isScheduled = true
        )
    }

    private fun buildMessageAttachments(messageId: Long = -1L) = getAttachmentSelections()
        .map { Attachment(null, messageId, it.uri.toString(), it.mimetype, 0, 0, it.filename) }
        .toArrayList()

    private fun setupAttachmentPickerView() = binding.messageHolder.attachmentPicker.apply {
        val buttonColors = arrayOf(
            org.fossify.commons.R.color.md_red_500,
            org.fossify.commons.R.color.md_brown_500,
            org.fossify.commons.R.color.md_pink_500,
            org.fossify.commons.R.color.md_purple_500,
            org.fossify.commons.R.color.md_teal_500,
            org.fossify.commons.R.color.md_green_500,
            org.fossify.commons.R.color.md_indigo_500,
            org.fossify.commons.R.color.md_blue_500
        ).map { ResourcesCompat.getColor(resources, it, theme) }
        arrayOf(
            choosePhotoIcon,
            chooseVideoIcon,
            takePhotoIcon,
            recordVideoIcon,
            recordAudioIcon,
            pickFileIcon,
            pickContactIcon,
            scheduleMessageIcon
        ).forEachIndexed { index, icon ->
            val iconColor = buttonColors[index]
            icon.background.applyColorFilter(iconColor)
            icon.applyColorFilter(iconColor.getContrastColor())
        }

        val textColor = getProperTextColor()
        arrayOf(
            choosePhotoText,
            chooseVideoText,
            takePhotoText,
            recordVideoText,
            recordAudioText,
            pickFileText,
            pickContactText,
            scheduleMessageText
        ).forEach { it.setTextColor(textColor) }

        choosePhoto.setOnClickListener {
            launchGetContentIntent(arrayOf("image/*"), PICK_PHOTO_INTENT)
        }
        chooseVideo.setOnClickListener {
            launchGetContentIntent(arrayOf("video/*"), PICK_VIDEO_INTENT)
        }
        takePhoto.setOnClickListener {
            launchCapturePhotoIntent()
        }
        recordVideo.setOnClickListener {
            launchCaptureVideoIntent()
        }
        recordAudio.setOnClickListener {
            launchCaptureAudioIntent()
        }
        pickFile.setOnClickListener {
            launchGetContentIntent(arrayOf("*/*"), PICK_DOCUMENT_INTENT)
        }
        pickContact.setOnClickListener {
            launchPickContactIntent()
        }
        scheduleMessage.setOnClickListener {
            if (isScheduledMessage) {
                launchScheduleSendDialog(scheduledDateTime)
            } else {
                launchScheduleSendDialog()
            }
        }
    }

    private fun showAttachmentPicker() {
        binding.messageHolder.attachmentPickerDivider.showWithAnimation()
        binding.messageHolder.attachmentPickerHolder.showWithAnimation()
        animateAttachmentButton(rotation = -135f)
    }

    private fun maybeSetupRecycleBinView() {
        if (isRecycleBin) {
            binding.messageHolder.root.beGone()
        }
    }

    private fun hideAttachmentPicker() {
        binding.messageHolder.attachmentPickerDivider.beGone()
        binding.messageHolder.attachmentPickerHolder.apply {
            beGone()
            updateLayoutParams<ConstraintLayout.LayoutParams> {
                height = config.keyboardHeight
            }
        }
        animateAttachmentButton(rotation = 0f)
    }

    private fun animateAttachmentButton(rotation: Float) {
        binding.messageHolder.threadAddAttachment.animate()
            .rotation(rotation)
            .setDuration(500L)
            .setInterpolator(OvershootInterpolator())
            .start()
    }

    private fun getBottomBarColor() = when {
        BuildConfig.DEBUG -> org.quanta.messages.ui.theme.QuantaThemeBridge.bottomBarColor(this)
        isDynamicTheme() -> resources.getColor(org.fossify.commons.R.color.you_bottom_bar_color)
        else -> getBottomNavigationBackgroundColor()
    }

    private fun applyComposeBarTheme() {
        if (!BuildConfig.DEBUG) {
            return
        }
        val barColor = getBottomBarColor()
        val contrast = barColor.getContrastColor()
        binding.messageHolder.apply {
            org.quanta.messages.ui.theme.QuantaThemeBridge.applyComposeField(
                context = this@ThreadActivity,
                field = composeInputCard,
                editText = threadTypeMessage,
                icons = listOf(threadAddAttachment, threadReadAloud),
                labeledButtons = listOf(threadSendMessage),
            )
            composeToolbar.setBackgroundColor(barColor)
            attachmentPickerDivider.setBackgroundColor(
                ColorUtils.setAlphaComponent(contrast, 40)
            )
            attachmentPickerHolder.setBackgroundColor(barColor)
            listOf(
                composeToolAiIcon,
                composeToolScheduleIcon,
                composeToolTemplateIcon,
                composeToolAttachIcon,
                composeToolCameraIcon,
                composeToolSimIcon,
                composeToolVoiceIcon,
            ).forEach { it.applyColorFilter(contrast) }
            listOf(
                composeToolAiLabel,
                composeToolScheduleLabel,
                composeToolTemplateLabel,
                composeToolAttachLabel,
                composeToolCameraLabel,
                composeToolSimLabel,
                composeToolVoiceLabel,
            ).forEach { it.setTextColor(contrast) }
        }
    }

    fun setupMessagingEdgeToEdge() {
        ViewCompat.setOnApplyWindowInsetsListener(
            binding.messageHolder.threadTypeMessage
        ) { view, insets ->
            val type = WindowInsetsCompat.Type.ime()
            val isKeyboardVisible = insets.isVisible(type)
            if (isKeyboardVisible) {
                val keyboardHeight = insets.getInsets(type).bottom
                val bottomBarHeight = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom

                // check keyboard height just to be sure, 150 seems like a good middle ground between ime and navigation bar
                config.keyboardHeight = if (keyboardHeight > 150) {
                    keyboardHeight - bottomBarHeight
                } else {
                    getDefaultKeyboardHeight()
                }
                hideAttachmentPicker()
            } else if (isAttachmentPickerVisible) {
                showAttachmentPicker()
            }

            insets
        }
    }

    companion object {
        private const val TYPE_EDIT = 14
        private const val TYPE_SEND = 15
        private const val TYPE_DELETE = 16
        private const val MIN_DATE_TIME_DIFF_SECS = 300
        private const val SCROLL_TO_BOTTOM_FAB_LIMIT = 20
        private const val PREFETCH_THRESHOLD = 45
        private const val AI_ACTION_SMART_REPLY = 0
        private const val AI_ACTION_REWRITE = 1
        private const val AI_ACTION_SUMMARIZE = 2
        private const val READ_MENU_LAST = 10
        private const val READ_MENU_THREAD = 11
        private const val READ_MENU_SCOPE = 12
        private const val READ_MENU_SETTINGS = 13
    }
}

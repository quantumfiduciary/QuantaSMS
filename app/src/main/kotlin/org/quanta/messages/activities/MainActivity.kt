package org.quanta.messages.activities

import android.annotation.SuppressLint
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.provider.Telephony
import android.text.TextUtils
import androidx.appcompat.content.res.AppCompatResources
import com.google.android.material.bottomsheet.BottomSheetDialog
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.dialogs.PermissionRequiredDialog
import org.fossify.commons.extensions.adjustAlpha
import org.fossify.commons.extensions.appLockManager
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.areSystemAnimationsEnabled
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beGoneIf
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.beVisibleIf
import org.quanta.messages.helpers.AppUpdateChecker
import org.fossify.commons.extensions.convertToBitmap
import org.fossify.commons.extensions.fadeIn
import org.fossify.commons.extensions.formatDateOrTime
import org.fossify.commons.extensions.getMyContactsCursor
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.extensions.openNotificationSettings
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.underlineText
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.LICENSE_EVENT_BUS
import org.fossify.commons.helpers.LICENSE_INDICATOR_FAST_SCROLL
import org.fossify.commons.helpers.LICENSE_SMS_MMS
import org.fossify.commons.helpers.LOWER_ALPHA
import org.fossify.commons.helpers.MyContactsContentProvider
import org.fossify.commons.helpers.PERMISSION_READ_CONTACTS
import org.fossify.commons.helpers.PERMISSION_READ_SMS
import org.fossify.commons.helpers.PERMISSION_SEND_SMS
import org.fossify.commons.helpers.SHORT_ANIMATION_DURATION
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.helpers.isQPlus
import org.fossify.commons.models.FAQItem
import org.fossify.commons.models.SimpleContact
import org.quanta.messages.BuildConfig
import org.quanta.messages.R
import org.quanta.messages.adapters.ConversationsAdapter
import org.quanta.messages.adapters.NearbyInboxAdapter
import org.quanta.messages.adapters.SearchResultsAdapter
import org.quanta.messages.databinding.ActivityMainBinding
import org.quanta.messages.extensions.checkAndDeleteOldRecycleBinMessages
import org.quanta.messages.extensions.clearAllMessagesIfNeeded
import org.quanta.messages.extensions.clearExpiredScheduledMessages
import org.quanta.messages.extensions.config
import org.quanta.messages.extensions.conversationsDB
import org.quanta.messages.extensions.getConversations
import org.quanta.messages.extensions.getMessages
import org.quanta.messages.extensions.insertOrUpdateConversation
import org.quanta.messages.extensions.messagesDB
import org.quanta.messages.extensions.searchMessagesWithText
import org.quanta.messages.helpers.OnboardingHelper
import org.quanta.messages.helpers.PersonalNotesHelper
import org.quanta.messages.helpers.contactSearchResults
import org.quanta.messages.helpers.likeSearchPattern
import org.quanta.messages.helpers.loadContactsForSearch
import org.quanta.messages.helpers.openSearchResult
import org.quanta.messages.helpers.THREAD_ID
import org.quanta.messages.helpers.THREAD_TITLE
import org.quanta.messages.helpers.NEW_CONVERSATION
import org.quanta.messages.helpers.generateRandomId
import org.quanta.messages.helpers.UiSoundHelper
import org.quanta.messages.models.Conversation
import org.quanta.messages.models.Events
import org.quanta.messages.models.Message
import org.quanta.messages.models.SearchResult
import org.quanta.messages.nearby.NearbyPeerRegistry
import org.quanta.messages.nearby.NearbyRepository
import org.quanta.messages.voice.SpeechInputHelper
import androidx.recyclerview.widget.LinearLayoutManager
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode

class MainActivity : SimpleActivity() {
    override var isSearchBarEnabled = false
    
    private val MAKE_DEFAULT_APP_REQUEST = 1

    private var storedTextColor = 0
    private var storedFontSize = 0
    private var lastSearchedText = ""
    private var bus: EventBus? = null
    private var messengerInitialized = false
    private lateinit var speechInputHelper: SpeechInputHelper
    private var shakeDetector: org.quanta.messages.helpers.ShakeDetector? = null
    private var inboxGestureDetector: org.quanta.messages.helpers.InboxGestureDetector? = null
    private var bottomNavReady = false

    private val binding by viewBinding(ActivityMainBinding::inflate)

    @SuppressLint("InlinedApi")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        speechInputHelper = SpeechInputHelper(this)
        setupOptionsMenu()
        setupBottomNav()
        binding.mainBottomNav.post { bottomNavReady = true }
        setupNearbyInboxStrip()
        setupGestureShortcuts()
        showGroupOnboardingIfNeeded()
        refreshMenuItems()

        setupEdgeToEdge(padBottomImeAndSystem = listOf(binding.conversationsList))

        checkAndDeleteOldRecycleBinMessages()
        clearAllMessagesIfNeeded {
            loadMessages()
        }
    }

    override fun onResume() {
        super.onResume()
        updateMenuColors()
        refreshMenuItems()
        org.quanta.messages.ui.theme.QuantaThemeBridge.applyBackground(this, binding.mainCoordinator, chat = false)
        org.quanta.messages.ui.theme.QuantaThemeBridge.applyBottomNav(this, binding.mainBottomNav)
        org.quanta.messages.ui.theme.QuantaThemeBridge.applyMainSearchMenu(this, binding.mainMenu)
        val toolbarColor = org.quanta.messages.ui.theme.QuantaThemeBridge.toolbarColor(this)

        getOrCreateConversationsAdapter().apply {
            if (storedTextColor != getProperTextColor()) {
                updateTextColor(getProperTextColor())
            }

            if (storedFontSize != config.fontSize) {
                updateFontSize()
            }

            updateDrafts()
        }

        updateTextColors(binding.mainCoordinator)
        binding.searchHolder.setBackgroundColor(toolbarColor)

        val properPrimaryColor = getProperPrimaryColor()
        binding.noConversationsPlaceholder2.setTextColor(properPrimaryColor)
        binding.noConversationsPlaceholder2.underlineText()
        binding.conversationsFastscroller.updateColors(properPrimaryColor)
        binding.conversationsProgressBar.setIndicatorColor(properPrimaryColor)
        binding.conversationsProgressBar.trackColor = properPrimaryColor.adjustAlpha(LOWER_ALPHA)
        refreshNearbyInbox()
        checkShortcut()
        if (config.gestureShakeCompose) {
            shakeDetector?.stop()
            shakeDetector = org.quanta.messages.helpers.ShakeDetector(this) {
                UiSoundHelper.playClick(this)
                runShakeAction()
            }.also { it.start() }
        } else {
            shakeDetector?.stop()
            shakeDetector = null
        }
        setupGestureShortcuts()
    }

    private fun runShakeAction() {
        when (config.gestureShakeAction) {
            org.quanta.messages.helpers.GESTURE_SHAKE_ACTION_SEARCH ->
                startActivity(Intent(this, SearchActivity::class.java))
            org.quanta.messages.helpers.GESTURE_SHAKE_ACTION_SCROLL_TOP ->
                binding.conversationsList.smoothScrollToPosition(0)
            else -> launchNewConversation()
        }
    }

    override fun onPause() {
        shakeDetector?.stop()
        shakeDetector = null
        super.onPause()
        storeStateVariables()
    }

    override fun onDestroy() {
        super.onDestroy()
        bus?.unregister(this)
    }

    override fun onBackPressedCompat(): Boolean {
        return if (binding.mainMenu.isSearchOpen) {
            binding.mainMenu.closeSearch()
            true
        } else {
            appLockManager.lock()
            false
        }
    }

    private fun setupOptionsMenu() {
        binding.mainMenu.requireToolbar().inflateMenu(R.menu.menu_main)
        binding.mainMenu.toggleHideOnScroll(true)
        binding.mainMenu.setupMenu()

        binding.mainMenu.onSearchClosedListener = {
            fadeOutSearch()
        }

        binding.mainMenu.onSearchTextChangedListener = { text ->
            if (text.isNotEmpty()) {
                if (binding.searchHolder.alpha < 1f) {
                    binding.searchHolder.fadeIn()
                }
            } else {
                fadeOutSearch()
            }
            searchTextChanged(text)
        }

        binding.mainMenu.requireToolbar().setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.show_recycle_bin -> launchRecycleBin()
                R.id.show_archived -> launchArchivedConversations()
                R.id.help_guide -> startActivity(Intent(this, HelpGuideActivity::class.java))
                R.id.settings -> launchSettings()
                R.id.about -> launchAbout()
                else -> return@setOnMenuItemClickListener false
            }
            return@setOnMenuItemClickListener true
        }
    }

    private fun refreshMenuItems() {
        binding.mainMenu.requireToolbar().menu.apply {
            findItem(R.id.show_recycle_bin).isVisible = config.useRecycleBin
            findItem(R.id.show_archived).isVisible = config.isArchiveAvailable
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, resultData: Intent?) {
        super.onActivityResult(requestCode, resultCode, resultData)
        if (requestCode == MAKE_DEFAULT_APP_REQUEST) {
            if (isDefaultSmsApp()) {
                askPermissions()
            } else {
                finish()
            }
        }
    }

    private fun isDefaultSmsApp(): Boolean {
        return if (isQPlus()) {
            val roleManager = getSystemService(RoleManager::class.java)
            roleManager?.isRoleHeld(RoleManager.ROLE_SMS) == true
        } else {
            Telephony.Sms.getDefaultSmsPackage(this) == packageName
        }
    }

    private fun storeStateVariables() {
        storedTextColor = getProperTextColor()
        storedFontSize = config.fontSize
    }

    private fun updateMenuColors() {
        org.quanta.messages.ui.theme.QuantaThemeBridge.applyMainSearchMenu(this, binding.mainMenu)
    }

    private fun loadMessages() {
        if (isQPlus()) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager!!.isRoleAvailable(RoleManager.ROLE_SMS)) {
                if (roleManager.isRoleHeld(RoleManager.ROLE_SMS)) {
                    askPermissions()
                } else {
                    val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_SMS)
                    startActivityForResult(intent, MAKE_DEFAULT_APP_REQUEST)
                }
            } else {
                toast(org.fossify.commons.R.string.unknown_error_occurred)
                finish()
            }
        } else {
            if (Telephony.Sms.getDefaultSmsPackage(this) == packageName) {
                askPermissions()
            } else {
                val intent = Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT)
                intent.putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, packageName)
                startActivityForResult(intent, MAKE_DEFAULT_APP_REQUEST)
            }
        }
    }

    // while SEND_SMS and READ_SMS permissions are mandatory, READ_CONTACTS is optional.
    // If we don't have it, we just won't be able to show the contact name in some cases
    private fun askPermissions() {
        handlePermission(PERMISSION_READ_SMS) {
            if (it) {
                handlePermission(PERMISSION_SEND_SMS) {
                    if (it) {
                        handlePermission(PERMISSION_READ_CONTACTS) {
                            handleNotificationPermission { granted ->
                                if (!granted) {
                                    PermissionRequiredDialog(
                                        activity = this,
                                        textId = org.fossify.commons.R.string.allow_notifications_incoming_messages,
                                        positiveActionCallback = { openNotificationSettings() })
                                }
                            }

                            initMessenger()
                            bus = EventBus.getDefault()
                            try {
                                bus!!.register(this)
                            } catch (_: Exception) {
                            }
                        }
                    } else {
                        finish()
                    }
                }
            } else {
                finish()
            }
        }
    }

    private fun initMessenger() {
        checkWhatsNewDialog()
        storeStateVariables()
        getCachedConversations()

        if (!messengerInitialized) {
            messengerInitialized = true
            binding.noConversationsPlaceholder2.setOnClickListener {
                UiSoundHelper.playClick(this)
                launchNewConversation()
            }

            binding.conversationsFab.setOnClickListener {
                UiSoundHelper.playClick(this)
                launchNewConversation()
            }

            binding.searchHolder.beGone()
            OnboardingHelper.launchIfNeeded(this)
        }
    }

    private fun getCachedConversations() {
        ensureBackgroundThread {
            val conversations = try {
                conversationsDB.getNonArchived().toMutableList() as ArrayList<Conversation>
            } catch (_: Exception) {
                ArrayList()
            }

            val archived = try {
                conversationsDB.getAllArchived()
            } catch (_: Exception) {
                listOf()
            }

            runOnUiThread {
                setupConversations(conversations, cached = true)
                getNewConversations(
                    (conversations + archived).toMutableList() as ArrayList<Conversation>
                )
            }
            conversations.forEach {
                clearExpiredScheduledMessages(it.threadId)
            }
        }
    }

    private fun getNewConversations(cachedConversations: ArrayList<Conversation>) {
        val privateCursor = getMyContactsCursor(favoritesOnly = false, withPhoneNumbersOnly = true)
        ensureBackgroundThread {
            val privateContacts = MyContactsContentProvider.getSimpleContacts(this, privateCursor)
            val conversations = getConversations(privateContacts = privateContacts)

            conversations.forEach { clonedConversation ->
                val threadIds = cachedConversations.map { it.threadId }
                if (!threadIds.contains(clonedConversation.threadId)) {
                    conversationsDB.insertOrUpdate(clonedConversation)
                    cachedConversations.add(clonedConversation)
                }
            }

            cachedConversations.forEach { cachedConversation ->
                val threadId = cachedConversation.threadId

                val isTemporaryThread = cachedConversation.isScheduled
                val isConversationDeleted = !conversations.map { it.threadId }.contains(threadId)
                if (isConversationDeleted && !isTemporaryThread) {
                    conversationsDB.deleteThreadId(threadId)
                }

                val newConversation =
                    conversations.find { it.phoneNumber == cachedConversation.phoneNumber }
                if (isTemporaryThread && newConversation != null) {
                    // delete the original temporary thread and move any scheduled messages
                    // to the new thread
                    conversationsDB.deleteThreadId(threadId)
                    messagesDB.getScheduledThreadMessages(threadId)
                        .forEach { message ->
                            messagesDB.insertOrUpdate(
                                message.copy(threadId = newConversation.threadId)
                            )
                        }
                    insertOrUpdateConversation(newConversation, cachedConversation)
                }
            }

            cachedConversations.forEach { cachedConv ->
                val conv = conversations.find {
                    it.threadId == cachedConv.threadId && !Conversation.areContentsTheSame(
                        old = cachedConv, new = it
                    )
                }
                if (conv != null) {
                    // FIXME: Scheduled message date is being reset here. Conversations with
                    //  scheduled messages will have their original date.
                    insertOrUpdateConversation(conv)
                }
            }

            val allConversations = conversationsDB.getNonArchived() as ArrayList<Conversation>
            runOnUiThread {
                setupConversations(allConversations)
            }

            if (config.appRunCount == 1) {
                conversations.map { it.threadId }.forEach { threadId ->
                    val messages = getMessages(threadId, includeScheduledMessages = false)
                    messages.chunked(30).forEach { currentMessages ->
                        messagesDB.insertMessages(*currentMessages.toTypedArray())
                    }
                }
            }
        }
    }

    private fun getOrCreateConversationsAdapter(): ConversationsAdapter {
        var currAdapter = binding.conversationsList.adapter
        if (currAdapter == null) {
            hideKeyboard()
            currAdapter = ConversationsAdapter(
                activity = this,
                recyclerView = binding.conversationsList,
                onRefresh = { notifyDatasetChanged() },
                itemClick = { handleConversationClick(it) }
            )

            binding.conversationsList.adapter = currAdapter
            if (areSystemAnimationsEnabled) {
                binding.conversationsList.scheduleLayoutAnimation()
            }
        }
        return currAdapter as ConversationsAdapter
    }

    private fun setupConversations(
        conversations: ArrayList<Conversation>,
        cached: Boolean = false,
    ) {
        PersonalNotesHelper.ensurePinned(this)
        val sortedConversations = conversations
            .filterNot { PersonalNotesHelper.isPersonalNotesThread(it.threadId) }
            .sortedWith(
                compareByDescending<Conversation> {
                    config.pinnedConversations.contains(it.threadId.toString())
                }.thenByDescending { it.date }
            ).toMutableList() as ArrayList<Conversation>

        if (cached && config.appRunCount == 1) {
            showOrHideProgress(conversations.isEmpty())
        } else {
            showOrHideProgress(false)
            showOrHidePlaceholder(conversations.isEmpty())
        }

        ensureBackgroundThread {
            val notesConversation = PersonalNotesHelper.buildInboxConversation(applicationContext)
            runOnUiThread {
                if (sortedConversations.none { PersonalNotesHelper.isPersonalNotesThread(it.threadId) }) {
                    sortedConversations.add(0, notesConversation)
                }
                val finalList = sortedConversations
                    .sortedWith(
                        compareByDescending<Conversation> {
                            config.pinnedConversations.contains(it.threadId.toString())
                        }.thenByDescending { it.date }
                    ).toMutableList() as ArrayList<Conversation>

                try {
                    getOrCreateConversationsAdapter().apply {
                        updateConversations(finalList) {
                            if (!cached) {
                                showOrHidePlaceholder(currentList.isEmpty())
                            }
                        }
                    }
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun showOrHideProgress(show: Boolean) {
        if (show) {
            binding.conversationsProgressBar.show()
            binding.noConversationsPlaceholder.beVisible()
            binding.noConversationsPlaceholder.text = getString(R.string.loading_messages)
        } else {
            binding.conversationsProgressBar.hide()
            binding.noConversationsPlaceholder.beGone()
        }
    }

    private fun showOrHidePlaceholder(show: Boolean) {
        binding.conversationsFastscroller.beGoneIf(show)
        binding.noConversationsPlaceholder.beVisibleIf(show)
        binding.noConversationsPlaceholder.text = getString(R.string.no_conversations_found)
        binding.noConversationsPlaceholder2.beVisibleIf(show)
    }

    private fun fadeOutSearch() {
        binding.searchHolder.animate()
            .alpha(0f)
            .setDuration(SHORT_ANIMATION_DURATION)
            .withEndAction {
                binding.searchHolder.beGone()
                searchTextChanged("", true)
            }.start()
    }

    @SuppressLint("NotifyDataSetChanged")
    private fun notifyDatasetChanged() {
        getOrCreateConversationsAdapter().notifyDataSetChanged()
    }

    private fun handleConversationClick(any: Any) {
        val conversation = any as Conversation
        if (PersonalNotesHelper.isPersonalNotesThread(conversation.threadId)) {
            startActivity(Intent(this, PersonalNotesActivity::class.java))
            return
        }
        Intent(this, ThreadActivity::class.java).apply {
            putExtra(THREAD_ID, conversation.threadId)
            putExtra(THREAD_TITLE, conversation.title)
            startActivity(this)
        }
    }

    private fun launchNewConversation() {
        hideKeyboard()
        Intent(this, ThreadActivity::class.java).apply {
            putExtra(THREAD_ID, generateRandomId())
            putExtra(THREAD_TITLE, getString(R.string.new_conversation))
            putExtra(NEW_CONVERSATION, true)
            startActivity(this)
        }
    }

    @SuppressLint("NewApi")
    private fun checkShortcut() {
        val appIconColor = config.appIconColor
        if (config.lastHandledShortcutColor != appIconColor) {
            val newConversation = getCreateNewContactShortcut(appIconColor)

            val manager = getSystemService(ShortcutManager::class.java)
            try {
                manager.dynamicShortcuts = listOf(newConversation)
                config.lastHandledShortcutColor = appIconColor
            } catch (_: Exception) {
            }
        }
    }

    @SuppressLint("NewApi")
    private fun getCreateNewContactShortcut(appIconColor: Int): ShortcutInfo {
        val newEvent = getString(R.string.new_conversation)
        val drawable =
            AppCompatResources.getDrawable(this, org.fossify.commons.R.drawable.shortcut_plus)

        (drawable as LayerDrawable).findDrawableByLayerId(
            org.fossify.commons.R.id.shortcut_plus_background
        ).applyColorFilter(appIconColor)

        val bmp = drawable.convertToBitmap()

        val intent = Intent(this, ThreadActivity::class.java).apply {
            putExtra(THREAD_ID, generateRandomId())
            putExtra(THREAD_TITLE, newEvent)
            putExtra(NEW_CONVERSATION, true)
            action = Intent.ACTION_VIEW
        }
        return ShortcutInfo.Builder(this, "new_conversation")
            .setShortLabel(newEvent)
            .setLongLabel(newEvent)
            .setIcon(Icon.createWithBitmap(bmp))
            .setIntent(intent)
            .setRank(0)
            .build()
    }

    private fun searchTextChanged(text: String, forceUpdate: Boolean = false) {
        if (!binding.mainMenu.isSearchOpen && !forceUpdate) {
            return
        }

        lastSearchedText = text
        binding.searchPlaceholder2.beGoneIf(text.length >= 2)
        if (text.length >= 2) {
            ensureBackgroundThread {
                val searchQuery = likeSearchPattern(text)
                val messages = searchMessagesWithText(text)
                val conversations = conversationsMatching(text, searchQuery)
                loadContactsForSearch { contacts ->
                    ensureBackgroundThread {
                        if (text == lastSearchedText) {
                            showSearchResults(messages, conversations, contacts, text)
                        }
                    }
                }
            }
        } else {
            binding.searchPlaceholder.beVisible()
            binding.searchResultsList.beGone()
        }
    }

    private fun conversationsMatching(text: String, searchQuery: String): List<Conversation> {
        val conversations = conversationsDB.getConversationsWithText(searchQuery).toMutableList()
        val digits = text.filter { it.isDigit() }
        if (digits.length >= 2 && digits != text) {
            conversationsDB.getConversationsWithText(likeSearchPattern(digits)).forEach { conversation ->
                if (conversations.none { it.threadId == conversation.threadId }) {
                    conversations.add(conversation)
                }
            }
        }
        return conversations
    }

    private fun showSearchResults(
        messages: List<Message>,
        conversations: List<Conversation>,
        contacts: List<SimpleContact>,
        searchedText: String,
    ) {
        val searchResults = ArrayList<SearchResult>()
        conversations.forEach { conversation ->
            val date = (conversation.date * 1000L).formatDateOrTime(
                context = this,
                hideTimeOnOtherDays = true,
                showCurrentYear = true
            )

            val searchResult = SearchResult(
                messageId = -1,
                title = conversation.title,
                snippet = conversation.phoneNumber,
                date = date,
                threadId = conversation.threadId,
                photoUri = conversation.photoUri
            )
            searchResults.add(searchResult)
        }

        searchResults.addAll(
            contactSearchResults(
                contacts = contacts,
                query = searchedText,
                listedThreadIds = searchResults.map { it.threadId }.toSet(),
            )
        )

        messages.sortedByDescending { it.id }.forEach { message ->
            var recipient = message.senderName
            if (recipient.isEmpty() && message.participants.isNotEmpty()) {
                val participantNames = message.participants.map { it.name }
                recipient = TextUtils.join(", ", participantNames)
            }

            val date = (message.date * 1000L).formatDateOrTime(
                context = this,
                hideTimeOnOtherDays = true,
                showCurrentYear = true
            )

            val searchResult = SearchResult(
                messageId = message.id,
                title = recipient,
                snippet = message.body,
                date = date,
                threadId = message.threadId,
                photoUri = message.senderPhotoUri
            )
            searchResults.add(searchResult)
        }

        runOnUiThread {
            binding.searchResultsList.beVisibleIf(searchResults.isNotEmpty())
            binding.searchPlaceholder.beVisibleIf(searchResults.isEmpty())

            val currAdapter = binding.searchResultsList.adapter
            if (currAdapter == null) {
                SearchResultsAdapter(this, searchResults, binding.searchResultsList, searchedText) {
                    hideKeyboard()
                    openSearchResult(it as SearchResult)
                }.apply {
                    binding.searchResultsList.adapter = this
                }
            } else {
                (currAdapter as SearchResultsAdapter).updateItems(searchResults, searchedText)
            }
        }
    }

    private fun launchRecycleBin() {
        hideKeyboard()
        startActivity(Intent(applicationContext, RecycleBinConversationsActivity::class.java))
    }

    private fun launchArchivedConversations() {
        hideKeyboard()
        startActivity(Intent(applicationContext, ArchivedConversationsActivity::class.java))
    }

    private fun launchSettings() {
        hideKeyboard()
        startActivity(Intent(applicationContext, SettingsActivity::class.java))
    }

    private fun launchAbout() {
        startActivity(Intent(this, QuantaAboutActivity::class.java))
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun refreshConversations(@Suppress("unused") event: Events.RefreshConversations) {
        initMessenger()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onNearbyInboxUpdated(@Suppress("unused") event: Events.NearbyInboxUpdated) {
        refreshNearbyInbox()
    }

    private fun setupGestureShortcuts() {
        val swipeUp = config.gestureSwipeUpSearch
        val swipeDown = config.gestureSwipeDownCompose
        val doubleTap = config.gestureDoubleTapScrollTop
        if (!swipeUp && !swipeDown && !doubleTap) {
            binding.conversationsList.setOnTouchListener(null)
            inboxGestureDetector = null
            return
        }
        inboxGestureDetector = org.quanta.messages.helpers.InboxGestureDetector(
            context = this,
            onSwipeUp = if (swipeUp) {
                {
                    UiSoundHelper.playClick(this)
                    startActivity(Intent(this, SearchActivity::class.java))
                }
            } else {
                null
            },
            onSwipeDown = if (swipeDown) {
                {
                    UiSoundHelper.playClick(this)
                    launchNewConversation()
                }
            } else {
                null
            },
            onDoubleTap = if (doubleTap) {
                {
                    binding.conversationsList.smoothScrollToPosition(0)
                }
            } else {
                null
            },
        )
        binding.conversationsList.setOnTouchListener { view, event ->
            inboxGestureDetector?.onTouchEvent(event)
            view.onTouchEvent(event)
        }
    }

    private fun setupNearbyInboxStrip() {
        binding.nearbyInboxList.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.nearbyInboxList.adapter = NearbyInboxAdapter(this) { peer ->
            val live = NearbyPeerRegistry.getPeer(peer.fingerprint)
            startActivity(
                Intent(this, NearbyThreadActivity::class.java).apply {
                    putExtra(NearbyThreadActivity.EXTRA_FINGERPRINT, peer.fingerprint)
                    putExtra(NearbyThreadActivity.EXTRA_ALIAS, peer.alias)
                    putExtra(NearbyThreadActivity.EXTRA_IP, live?.ipAddress.orEmpty())
                    putExtra(NearbyThreadActivity.EXTRA_PORT, live?.port ?: config.nearbyPort)
                },
            )
        }
        binding.nearbyInboxSeeAll.setOnClickListener {
            startActivity(Intent(this, NearbyActivity::class.java))
        }
    }

    private fun refreshNearbyInbox() {
        if (!config.nearbyEnabled) {
            binding.nearbyInboxStrip.beGone()
            return
        }
        ensureBackgroundThread {
            val peers = try {
                NearbyRepository.getInboxPeers(this)
            } catch (_: Exception) {
                emptyList()
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                binding.nearbyInboxStrip.beVisibleIf(peers.isNotEmpty())
                (binding.nearbyInboxList.adapter as? NearbyInboxAdapter)?.updateItems(peers)
            }
        }
    }

    private fun checkWhatsNewDialog() {
        AppUpdateChecker.maybeCheckOnLaunch(this)
    }

    private fun setupBottomNav() {
        binding.mainBottomNav.menu.setGroupCheckable(0, false, true)
        binding.mainBottomNav.setOnItemSelectedListener { item ->
            if (!bottomNavReady) {
                return@setOnItemSelectedListener false
            }
            UiSoundHelper.playClick(this)
            when (item.itemId) {
                R.id.nav_notes -> {
                    startActivity(Intent(this, PersonalNotesActivity::class.java))
                }
                R.id.nav_search -> {
                    startActivity(Intent(this, SearchActivity::class.java))
                }
                R.id.nav_nearby -> {
                    startActivity(Intent(this, NearbyActivity::class.java))
                }
                R.id.nav_settings -> {
                    launchSettings()
                }
            }
            false
        }
        binding.mainBottomNav.setOnItemReselectedListener { item ->
            if (!bottomNavReady) {
                return@setOnItemReselectedListener
            }
            when (item.itemId) {
                R.id.nav_notes -> startActivity(Intent(this, PersonalNotesActivity::class.java))
                R.id.nav_search -> startActivity(Intent(this, SearchActivity::class.java))
                R.id.nav_nearby -> startActivity(Intent(this, NearbyActivity::class.java))
                R.id.nav_settings -> launchSettings()
            }
        }
        binding.mainBottomNav.findViewById<android.view.View>(R.id.nav_search)?.setOnLongClickListener {
            if (config.voiceInputEnabled) {
                launchVoiceSearch()
            }
            true
        }
        binding.mainBottomNav.findViewById<android.view.View>(R.id.nav_settings)?.setOnLongClickListener {
            showMoreBottomSheet()
            true
        }
    }

    private fun showMoreBottomSheet() {
        val sheet = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.bottom_sheet_main_more, null)
        org.quanta.messages.ui.theme.QuantaThemeBridge.applyPopupSurface(
            this,
            view as android.view.ViewGroup,
        )
        sheet.setContentView(view)

        view.findViewById<android.view.View>(R.id.more_settings).setOnClickListener {
            UiSoundHelper.playClick(this)
            sheet.dismiss()
            launchSettings()
        }
        view.findViewById<android.view.View>(R.id.more_appearance).setOnClickListener {
            UiSoundHelper.playClick(this)
            sheet.dismiss()
            startActivity(Intent(this, AppearanceActivity::class.java))
        }
        view.findViewById<android.view.View>(R.id.more_archive).setOnClickListener {
            UiSoundHelper.playClick(this)
            sheet.dismiss()
            launchArchivedConversations()
        }
        view.findViewById<android.view.View>(R.id.more_help).setOnClickListener {
            UiSoundHelper.playClick(this)
            sheet.dismiss()
            startActivity(Intent(this, HelpGuideActivity::class.java))
        }
        view.findViewById<android.view.View>(R.id.more_recycle_bin).apply {
            beVisibleIf(config.useRecycleBin)
            setOnClickListener {
                UiSoundHelper.playClick(this@MainActivity)
                sheet.dismiss()
                launchRecycleBin()
            }
        }
        sheet.show()
    }

    private fun launchVoiceSearch() {
        if (!speechInputHelper.isAvailable()) {
            toast(R.string.voice_input_unavailable)
            return
        }
        speechInputHelper.startListening { text ->
            startActivity(Intent(this, SearchActivity::class.java).apply {
                putExtra(SearchActivity.EXTRA_VOICE_QUERY, text)
            })
        }
    }

    private fun showGroupOnboardingIfNeeded() {
        if (!config.groupOnboardingShown) {
            config.groupOnboardingShown = true
            ConfirmationDialog(
                activity = this,
                message = "",
                messageId = R.string.group_onboarding_message,
            ) { }
        }
    }
}

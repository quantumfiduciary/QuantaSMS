package org.quanta.messages.activities

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import com.google.android.material.chip.Chip
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.models.SimpleContact
import org.quanta.messages.R
import org.quanta.messages.adapters.SearchResultsAdapter
import org.quanta.messages.databinding.ActivitySearchBinding
import org.quanta.messages.extensions.config
import org.quanta.messages.extensions.conversationsDB
import org.quanta.messages.extensions.searchMessagesWithText
import org.quanta.messages.helpers.contactSearchResults
import org.quanta.messages.helpers.likeSearchPattern
import org.quanta.messages.helpers.loadContactsForSearch
import org.quanta.messages.helpers.openSearchResult
import org.quanta.messages.models.Conversation
import org.quanta.messages.models.Message
import org.quanta.messages.models.SearchResult
import org.quanta.messages.voice.SpeechInputHelper
import org.fossify.commons.extensions.formatDateOrTime
import org.fossify.commons.extensions.toast

class SearchActivity : SimpleActivity() {

    companion object {
        const val EXTRA_VOICE_QUERY = "voice_query"
    }

    private val binding by viewBinding(ActivitySearchBinding::inflate)
    private lateinit var speechInputHelper: SpeechInputHelper
    private var lastQuery = ""
    private var filterUnread = false
    private var filterGroup = false
    private var filterAttachment = false
    private var filterScheduled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        speechInputHelper = SpeechInputHelper(this)
        setupEdgeToEdge(padBottomSystem = listOf(binding.searchResultsList))
        setupMaterialScrollListener(
            scrollingView = binding.searchResultsList,
            topAppBar = binding.searchAppbar
        )
        setupFilters()
        setupSearchField()
        binding.searchVoice.beVisibleIf(config.voiceInputEnabled)
        binding.searchVoice.setOnClickListener { launchVoiceSearch() }
    }

    private fun launchVoiceSearch() {
        if (!config.voiceInputEnabled) return
        if (!speechInputHelper.isAvailable()) {
            toast(R.string.voice_input_unavailable)
            return
        }
        speechInputHelper.startListening { text ->
            binding.searchQuery.setText(text)
            binding.searchQuery.setSelection(text.length)
            searchTextChanged(text)
        }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.searchAppbar, NavigationIcon.Arrow)
        binding.root.setBackgroundColor(getProperBackgroundColor())
        updateTextColors(binding.root)
        binding.searchVoice.beVisibleIf(config.voiceInputEnabled)
        val voiceQuery = intent.getStringExtra(EXTRA_VOICE_QUERY)
        if (!voiceQuery.isNullOrBlank()) {
            intent.removeExtra(EXTRA_VOICE_QUERY)
            binding.searchQuery.setText(voiceQuery)
            binding.searchQuery.setSelection(voiceQuery.length)
            searchTextChanged(voiceQuery)
        }
    }

    private fun setupFilters() {
        val filters = listOf(
            R.string.search_filter_unread to { filterUnread = !filterUnread },
            R.string.search_filter_group to { filterGroup = !filterGroup },
            R.string.search_filter_attachment to { filterAttachment = !filterAttachment },
            R.string.search_filter_scheduled to { filterScheduled = !filterScheduled },
        )
        filters.forEach { (labelRes, toggle) ->
            val chip = Chip(this).apply {
                text = getString(labelRes)
                isCheckable = true
                setOnCheckedChangeListener { _, _ ->
                    toggle()
                    searchTextChanged(binding.searchQuery.text.toString())
                }
            }
            binding.searchFilterChips.addView(chip)
        }
    }

    private fun setupSearchField() {
        binding.searchQuery.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                searchTextChanged(s?.toString().orEmpty())
            }
        })
    }

    private fun searchTextChanged(text: String) {
        lastQuery = text
        if (text.length < 2) {
            binding.searchPlaceholder.beVisible()
            binding.searchResultsList.beGone()
            return
        }
        config.addRecentSearch(text)
        binding.searchPlaceholder.beGone()
        ensureBackgroundThread {
            val searchQuery = likeSearchPattern(text)
            var messages = searchMessagesWithText(text)
            var conversations = conversationsMatching(text, searchQuery)

            if (filterUnread) {
                conversations = conversations.filter { it.unreadCount > 0 }
            }
            if (filterGroup) {
                conversations = conversations.filter { it.isGroupConversation }
            }
            if (filterScheduled) {
                messages = messages.filter { it.isScheduled }
            }
            if (filterAttachment) {
                messages = messages.filter { it.attachment != null }
            }

            loadContactsForSearch { contacts ->
                ensureBackgroundThread {
                    if (text == lastQuery) {
                        showSearchResults(messages, conversations, contacts, text)
                    }
                }
            }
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
                showCurrentYear = false
            )
            searchResults.add(
                SearchResult(
                    messageId = -1,
                    title = conversation.title,
                    snippet = conversation.phoneNumber,
                    date = date,
                    threadId = conversation.threadId,
                    photoUri = conversation.photoUri
                )
            )
        }

        if (!filterUnread && !filterGroup) {
            searchResults.addAll(
                contactSearchResults(
                    contacts = contacts,
                    query = searchedText,
                    listedThreadIds = searchResults.map { it.threadId }.toSet(),
                )
            )
        }

        messages.sortedByDescending { it.id }.forEach { message ->
            val recipient = message.participants.firstOrNull()?.name
                ?: message.participants.firstOrNull()?.phoneNumbers?.firstOrNull()?.normalizedNumber
                ?: ""
            val date = (message.date * 1000L).formatDateOrTime(
                context = this,
                hideTimeOnOtherDays = true,
                showCurrentYear = false
            )
            searchResults.add(
                SearchResult(
                    messageId = message.id,
                    title = recipient,
                    snippet = message.body,
                    date = date,
                    threadId = message.threadId,
                    photoUri = message.senderPhotoUri
                )
            )
        }

        runOnUiThread {
            binding.searchResultsList.beVisibleIf(searchResults.isNotEmpty())
            binding.searchPlaceholder.beVisibleIf(searchResults.isEmpty())
            binding.searchPlaceholder.text = if (searchResults.isEmpty()) {
                getString(R.string.search_no_results)
            } else {
                getString(R.string.search_min_chars)
            }

            val adapter = binding.searchResultsList.adapter as? SearchResultsAdapter
            if (adapter == null) {
                SearchResultsAdapter(this, searchResults, binding.searchResultsList, searchedText) {
                    hideKeyboard()
                    openSearchResult(it as SearchResult)
                }.also { binding.searchResultsList.adapter = it }
            } else {
                adapter.updateItems(searchResults, searchedText)
            }
        }
    }
}

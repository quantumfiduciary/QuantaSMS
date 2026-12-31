package org.quanta.messages.helpers

import android.app.Activity
import android.content.Context
import android.content.Intent
import org.fossify.commons.extensions.getMyContactsCursor
import org.fossify.commons.extensions.hasPermission
import org.fossify.commons.extensions.normalizeString
import org.fossify.commons.helpers.MyContactsContentProvider
import org.fossify.commons.helpers.PERMISSION_READ_CONTACTS
import org.fossify.commons.helpers.SimpleContactsHelper
import org.fossify.commons.models.PhoneNumber
import org.fossify.commons.models.SimpleContact
import org.quanta.messages.activities.ThreadActivity
import org.quanta.messages.extensions.conversationsDB
import org.quanta.messages.extensions.getThreadId
import org.quanta.messages.models.SearchResult

fun likeSearchPattern(text: String): String {
    val escaped = text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
    return "%$escaped%"
}

fun Context.loadContactsForSearch(callback: (List<SimpleContact>) -> Unit) {
    val privateContacts = try {
        MyContactsContentProvider.getSimpleContacts(this, getMyContactsCursor(false, true))
    } catch (_: Exception) {
        emptyList()
    }

    if (!hasPermission(PERMISSION_READ_CONTACTS)) {
        callback(privateContacts)
        return
    }

    SimpleContactsHelper(this).getAvailableContacts(false) { contacts ->
        val allContacts = ArrayList(contacts)
        privateContacts.forEach { privateContact ->
            if (allContacts.none { it.contactId == privateContact.contactId && it.rawId == privateContact.rawId }) {
                allContacts.add(privateContact)
            }
        }
        callback(allContacts)
    }
}

fun Context.contactSearchResults(
    contacts: List<SimpleContact>,
    query: String,
    listedThreadIds: Set<Long>,
): List<SearchResult> {
    val results = ArrayList<SearchResult>()
    val addedThreadIds = listedThreadIds.toMutableSet()

    contacts.forEach { contact ->
        if (!contact.matchesSearch(query)) {
            return@forEach
        }

        val numbersToShow = contact.phoneNumbers.filter { phone ->
            phone.matchesSearch(query) || contact.nameMatches(query)
        }.ifEmpty { contact.phoneNumbers }

        numbersToShow.forEach { phone ->
            val number = phone.normalizedNumber.ifBlank { phone.value }.trim()
            if (number.isEmpty()) {
                return@forEach
            }

            val threadId = getThreadId(number)
            if (threadId == 0L || !addedThreadIds.add(threadId)) {
                return@forEach
            }

            val conversation = conversationsDB.getConversationWithThreadId(threadId)
            results.add(
                SearchResult(
                    messageId = -1,
                    title = contact.name.ifBlank { number },
                    snippet = number,
                    date = "",
                    threadId = threadId,
                    photoUri = conversation?.photoUri?.ifBlank { contact.photoUri } ?: contact.photoUri,
                    phoneNumber = number,
                )
            )
        }
    }

    return results
}

fun Activity.openSearchResult(result: SearchResult) {
    Intent(this, ThreadActivity::class.java).apply {
        putExtra(THREAD_ID, result.threadId)
        putExtra(THREAD_TITLE, result.title)
        putExtra(SEARCHED_MESSAGE_ID, result.messageId)
        if (result.phoneNumber.isNotBlank()) {
            putExtra(THREAD_NUMBER, result.phoneNumber)
        }
        startActivity(this)
    }
}

private fun SimpleContact.matchesSearch(query: String): Boolean {
    return nameMatches(query) || phoneNumbers.any { it.matchesSearch(query) }
}

private fun SimpleContact.nameMatches(query: String): Boolean {
    val normalizedQuery = query.normalizeString()
    return name.contains(query, true) ||
        name.contains(normalizedQuery, true) ||
        name.normalizeString().contains(query, true) ||
        name.normalizeString().contains(normalizedQuery, true)
}

private fun PhoneNumber.matchesSearch(query: String): Boolean {
    val digits = query.filter { it.isDigit() }
    val normalizedDigits = normalizedNumber.filter { it.isDigit() }
    val valueDigits = value.filter { it.isDigit() }
    return normalizedNumber.contains(query, true) ||
        value.contains(query, true) ||
        (digits.length >= 2 && (normalizedDigits.contains(digits) || valueDigits.contains(digits)))
}

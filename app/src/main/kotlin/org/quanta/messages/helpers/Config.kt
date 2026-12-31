package org.quanta.messages.helpers

import android.content.Context
import org.fossify.commons.helpers.BaseConfig
import org.quanta.messages.extensions.getDefaultKeyboardHeight
import org.quanta.messages.models.Conversation
import org.quanta.messages.ui.theme.ToolbarStyle

class Config(context: Context) : BaseConfig(context) {
    companion object {
        fun newInstance(context: Context) = Config(context)
    }

    fun saveUseSIMIdAtNumber(number: String, SIMId: Int) {
        prefs.edit().putInt(USE_SIM_ID_PREFIX + number, SIMId).apply()
    }

    fun getUseSIMIdAtNumber(number: String) = prefs.getInt(USE_SIM_ID_PREFIX + number, 0)

    var showCharacterCounter: Boolean
        get() = prefs.getBoolean(SHOW_CHARACTER_COUNTER, false)
        set(showCharacterCounter) = prefs.edit()
            .putBoolean(SHOW_CHARACTER_COUNTER, showCharacterCounter).apply()

    var useSimpleCharacters: Boolean
        get() = prefs.getBoolean(USE_SIMPLE_CHARACTERS, false)
        set(useSimpleCharacters) = prefs.edit()
            .putBoolean(USE_SIMPLE_CHARACTERS, useSimpleCharacters).apply()

    var sendOnEnter: Boolean
        get() = prefs.getBoolean(SEND_ON_ENTER, false)
        set(sendOnEnter) = prefs.edit().putBoolean(SEND_ON_ENTER, sendOnEnter).apply()

    var enableDeliveryReports: Boolean
        get() = prefs.getBoolean(ENABLE_DELIVERY_REPORTS, false)
        set(enableDeliveryReports) = prefs.edit()
            .putBoolean(ENABLE_DELIVERY_REPORTS, enableDeliveryReports).apply()

    var sendLongMessageMMS: Boolean
        get() = prefs.getBoolean(SEND_LONG_MESSAGE_MMS, false)
        set(sendLongMessageMMS) = prefs.edit().putBoolean(SEND_LONG_MESSAGE_MMS, sendLongMessageMMS)
            .apply()

    var sendGroupMessageMMS: Boolean
        get() = prefs.getBoolean(SEND_GROUP_MESSAGE_MMS, true)
        set(sendGroupMessageMMS) = prefs.edit()
            .putBoolean(SEND_GROUP_MESSAGE_MMS, sendGroupMessageMMS).apply()

    var lockScreenVisibilitySetting: Int
        get() = prefs.getInt(LOCK_SCREEN_VISIBILITY, LOCK_SCREEN_SENDER_MESSAGE)
        set(lockScreenVisibilitySetting) = prefs.edit()
            .putInt(LOCK_SCREEN_VISIBILITY, lockScreenVisibilitySetting).apply()

    var mmsFileSizeLimit: Long
        get() = prefs.getLong(MMS_FILE_SIZE_LIMIT, FILE_SIZE_600_KB)
        set(mmsFileSizeLimit) = prefs.edit().putLong(MMS_FILE_SIZE_LIMIT, mmsFileSizeLimit).apply()

    var pinnedConversations: Set<String>
        get() = prefs.getStringSet(PINNED_CONVERSATIONS, HashSet<String>())!!
        set(pinnedConversations) = prefs.edit()
            .putStringSet(PINNED_CONVERSATIONS, pinnedConversations).apply()

    fun addPinnedConversationByThreadId(threadId: Long) {
        pinnedConversations = pinnedConversations.plus(threadId.toString())
    }

    fun addPinnedConversations(conversations: List<Conversation>) {
        pinnedConversations = pinnedConversations.plus(conversations.map { it.threadId.toString() })
    }

    fun removePinnedConversationByThreadId(threadId: Long) {
        pinnedConversations = pinnedConversations.minus(threadId.toString())
    }

    fun removePinnedConversations(conversations: List<Conversation>) {
        pinnedConversations =
            pinnedConversations.minus(conversations.map { it.threadId.toString() })
    }

    var blockedKeywords: Set<String>
        get() = prefs.getStringSet(BLOCKED_KEYWORDS, HashSet<String>())!!
        set(blockedKeywords) = prefs.edit().putStringSet(BLOCKED_KEYWORDS, blockedKeywords).apply()

    fun addBlockedKeyword(keyword: String) {
        blockedKeywords = blockedKeywords.plus(keyword)
    }

    fun removeBlockedKeyword(keyword: String) {
        blockedKeywords = blockedKeywords.minus(keyword)
    }

    var exportSms: Boolean
        get() = prefs.getBoolean(EXPORT_SMS, true)
        set(exportSms) = prefs.edit().putBoolean(EXPORT_SMS, exportSms).apply()

    var exportMms: Boolean
        get() = prefs.getBoolean(EXPORT_MMS, true)
        set(exportMms) = prefs.edit().putBoolean(EXPORT_MMS, exportMms).apply()

    var importSms: Boolean
        get() = prefs.getBoolean(IMPORT_SMS, true)
        set(importSms) = prefs.edit().putBoolean(IMPORT_SMS, importSms).apply()

    var importMms: Boolean
        get() = prefs.getBoolean(IMPORT_MMS, true)
        set(importMms) = prefs.edit().putBoolean(IMPORT_MMS, importMms).apply()

    var wasDbCleared: Boolean
        get() = prefs.getBoolean(WAS_DB_CLEARED, false)
        set(wasDbCleared) = prefs.edit().putBoolean(WAS_DB_CLEARED, wasDbCleared).apply()

    var keyboardHeight: Int
        get() = prefs.getInt(SOFT_KEYBOARD_HEIGHT, context.getDefaultKeyboardHeight())
        set(keyboardHeight) = prefs.edit().putInt(SOFT_KEYBOARD_HEIGHT, keyboardHeight).apply()

    var useRecycleBin: Boolean
        get() = prefs.getBoolean(USE_RECYCLE_BIN, false)
        set(useRecycleBin) = prefs.edit().putBoolean(USE_RECYCLE_BIN, useRecycleBin).apply()

    var lastRecycleBinCheck: Long
        get() = prefs.getLong(LAST_RECYCLE_BIN_CHECK, 0L)
        set(lastRecycleBinCheck) = prefs.edit().putLong(LAST_RECYCLE_BIN_CHECK, lastRecycleBinCheck)
            .apply()

    var isArchiveAvailable: Boolean
        get() = prefs.getBoolean(IS_ARCHIVE_AVAILABLE, true)
        set(isArchiveAvailable) = prefs.edit().putBoolean(IS_ARCHIVE_AVAILABLE, isArchiveAvailable)
            .apply()

    var customNotifications: Set<String>
        get() = prefs.getStringSet(CUSTOM_NOTIFICATIONS, HashSet<String>())!!
        set(customNotifications) = prefs.edit()
            .putStringSet(CUSTOM_NOTIFICATIONS, customNotifications).apply()

    fun addCustomNotificationsByThreadId(threadId: Long) {
        customNotifications = customNotifications.plus(threadId.toString())
    }

    fun removeCustomNotificationsByThreadId(threadId: Long) {
        customNotifications = customNotifications.minus(threadId.toString())
    }

    var lastBlockedKeywordExportPath: String
        get() = prefs.getString(LAST_BLOCKED_KEYWORD_EXPORT_PATH, "")!!
        set(lastBlockedNumbersExportPath) = prefs.edit()
            .putString(LAST_BLOCKED_KEYWORD_EXPORT_PATH, lastBlockedNumbersExportPath).apply()

    var keepConversationsArchived: Boolean
        get() = prefs.getBoolean(KEEP_CONVERSATIONS_ARCHIVED, false)
        set(keepConversationsArchived) = prefs.edit()
            .putBoolean(KEEP_CONVERSATIONS_ARCHIVED, keepConversationsArchived).apply()

    var themePreset: String
        get() = prefs.getString(THEME_PRESET, "void")!!
        set(value) = prefs.edit().putString(THEME_PRESET, value).apply()

    var bubbleStyle: String
        get() = prefs.getString(BUBBLE_STYLE, "rounded")!!
        set(value) = prefs.edit().putString(BUBBLE_STYLE, value).apply()

    var useAmoledBlack: Boolean
        get() = prefs.getBoolean(USE_AMOLED_BLACK, false)
        set(value) = prefs.edit().putBoolean(USE_AMOLED_BLACK, value).apply()

    var quantaCustomPrimaryColor: Int?
        get() = prefs.getInt(CUSTOM_PRIMARY_COLOR, -1).takeIf { it != -1 }
        set(value) = prefs.edit().putInt(CUSTOM_PRIMARY_COLOR, value ?: -1).apply()

    var quantaCustomBackgroundColor: Int?
        get() = prefs.getInt(CUSTOM_BACKGROUND_COLOR, -1).takeIf { it != -1 }
        set(value) = prefs.edit().putInt(CUSTOM_BACKGROUND_COLOR, value ?: -1).apply()

    var customSentBubbleColor: Int?
        get() = prefs.getInt(CUSTOM_SENT_BUBBLE_COLOR, -1).takeIf { it != -1 }
        set(value) = prefs.edit().putInt(CUSTOM_SENT_BUBBLE_COLOR, value ?: -1).apply()

    var customReceivedBubbleColor: Int?
        get() = prefs.getInt(CUSTOM_RECEIVED_BUBBLE_COLOR, -1).takeIf { it != -1 }
        set(value) = prefs.edit().putInt(CUSTOM_RECEIVED_BUBBLE_COLOR, value ?: -1).apply()

    var groupOnboardingShown: Boolean
        get() = prefs.getBoolean(GROUP_ONBOARDING_SHOWN, false)
        set(value) = prefs.edit().putBoolean(GROUP_ONBOARDING_SHOWN, value).apply()

    var composeKeyboardMode: String
        get() = prefs.getString(COMPOSE_KEYBOARD_MODE, COMPOSE_MODE_EXPANDED)!!
        set(value) = prefs.edit().putString(COMPOSE_KEYBOARD_MODE, value).apply()

    var composeToolbarEnabled: Boolean
        get() = prefs.getBoolean(COMPOSE_TOOLBAR_ENABLED, true)
        set(value) = prefs.edit().putBoolean(COMPOSE_TOOLBAR_ENABLED, value).apply()

    var keyboardHeightOverride: Int
        get() = prefs.getInt(KEYBOARD_HEIGHT_OVERRIDE, -1)
        set(value) = prefs.edit().putInt(KEYBOARD_HEIGHT_OVERRIDE, value).apply()

    var autoLockTimeout: Int
        get() = prefs.getInt(AUTO_LOCK_TIMEOUT, AUTO_LOCK_1M)
        set(value) = prefs.edit().putInt(AUTO_LOCK_TIMEOUT, value).apply()

    var screenshotBlock: Boolean
        get() = prefs.getBoolean(SCREENSHOT_BLOCK, false)
        set(value) = prefs.edit().putBoolean(SCREENSHOT_BLOCK, value).apply()

    var hideRecentsPreview: Boolean
        get() = prefs.getBoolean(HIDE_RECENTS_PREVIEW, false)
        set(value) = prefs.edit().putBoolean(HIDE_RECENTS_PREVIEW, value).apply()

    var incognitoThreads: Set<String>
        get() = prefs.getStringSet(INCOGNITO_THREADS, HashSet())!!
        set(value) = prefs.edit().putStringSet(INCOGNITO_THREADS, value).apply()

    fun isIncognitoThread(threadId: Long) = incognitoThreads.contains(threadId.toString())

    fun setIncognitoThread(threadId: Long, incognito: Boolean) {
        incognitoThreads = if (incognito) {
            incognitoThreads.plus(threadId.toString())
        } else {
            incognitoThreads.minus(threadId.toString())
        }
    }

    var clipboardClearSeconds: Int
        get() = prefs.getInt(CLIPBOARD_CLEAR_SECONDS, 0)
        set(value) = prefs.edit().putInt(CLIPBOARD_CLEAR_SECONDS, value).apply()

    var confirmBeforeSend: Boolean
        get() = prefs.getBoolean(CONFIRM_BEFORE_SEND, false)
        set(value) = prefs.edit().putBoolean(CONFIRM_BEFORE_SEND, value).apply()

    var confirmBeforeSendGroups: Boolean
        get() = prefs.getBoolean(CONFIRM_BEFORE_SEND_GROUPS, false)
        set(value) = prefs.edit().putBoolean(CONFIRM_BEFORE_SEND_GROUPS, value).apply()

    var blockUnknownSenders: Boolean
        get() = prefs.getBoolean(BLOCK_UNKNOWN_SENDERS, false)
        set(value) = prefs.edit().putBoolean(BLOCK_UNKNOWN_SENDERS, value).apply()

    var blockKeywordsRegex: Boolean
        get() = prefs.getBoolean(BLOCK_KEYWORDS_REGEX, false)
        set(value) = prefs.edit().putBoolean(BLOCK_KEYWORDS_REGEX, value).apply()

    var localOnlyMode: Boolean
        get() = prefs.getBoolean(LOCAL_ONLY_MODE, false)
        set(value) = prefs.edit().putBoolean(LOCAL_ONLY_MODE, value).apply()

    var auditLogEnabled: Boolean
        get() = prefs.getBoolean(AUDIT_LOG_ENABLED, false)
        set(value) = prefs.edit().putBoolean(AUDIT_LOG_ENABLED, value).apply()

    var gatewayEnabled: Boolean
        get() = prefs.getBoolean(GATEWAY_ENABLED, false)
        set(value) = prefs.edit().putBoolean(GATEWAY_ENABLED, value).apply()

    var gatewayPort: Int
        get() = prefs.getInt(GATEWAY_PORT, 8080)
        set(value) = prefs.edit().putInt(GATEWAY_PORT, value).apply()

    var gatewayUsername: String
        get() = prefs.getString(GATEWAY_USERNAME, "quanta")!!
        set(value) = prefs.edit().putString(GATEWAY_USERNAME, value).apply()

    var gatewayPassword: String
        get() = prefs.getString(GATEWAY_PASSWORD, "")!!
        set(value) = prefs.edit().putString(GATEWAY_PASSWORD, value).apply()

    var gatewayWebhookUrl: String
        get() = prefs.getString(GATEWAY_WEBHOOK_URL, "")!!
        set(value) = prefs.edit().putString(GATEWAY_WEBHOOK_URL, value).apply()

    /** When false (default), the SMS API gateway binds to 127.0.0.1 only. */
    var gatewayAllowLan: Boolean
        get() = prefs.getBoolean(GATEWAY_ALLOW_LAN, false)
        set(value) = prefs.edit().putBoolean(GATEWAY_ALLOW_LAN, value).apply()

    var notificationDebug: Boolean
        get() = prefs.getBoolean(NOTIFICATION_DEBUG, false)
        set(value) = prefs.edit().putBoolean(NOTIFICATION_DEBUG, value).apply()

    var recentSearches: Set<String>
        get() = prefs.getStringSet(RECENT_SEARCHES, HashSet())!!
        set(value) = prefs.edit().putStringSet(RECENT_SEARCHES, value).apply()

    fun addRecentSearch(query: String) {
        if (query.isBlank()) return
        val updated = listOf(query) + recentSearches.filter { it != query }
        recentSearches = updated.take(10).toSet()
    }

    var quickTemplates: Set<String>
        get() = prefs.getStringSet(QUICK_TEMPLATES, setOf("On my way", "Call me", "Thanks!"))!!
        set(value) = prefs.edit().putStringSet(QUICK_TEMPLATES, value).apply()

    fun isUsingSystemDarkTheme(): Boolean {
        val nightMode = context.resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK
        return nightMode == android.content.res.Configuration.UI_MODE_NIGHT_YES
    }

    var ttsEngine: String
        get() = prefs.getString(TTS_ENGINE, TTS_ENGINE_SYSTEM)!!
        set(value) = prefs.edit().putString(TTS_ENGINE, value).apply()

    var edgeTtsVoice: String
        get() = prefs.getString(EDGE_TTS_VOICE, DEFAULT_EDGE_VOICE)!!
        set(value) = prefs.edit().putString(EDGE_TTS_VOICE, value).apply()

    var ttsSpeechRate: Float
        get() = prefs.getFloat(TTS_SPEECH_RATE, 1.0f)
        set(value) = prefs.edit().putFloat(TTS_SPEECH_RATE, value).apply()

    var ttsSpeechPitch: Float
        get() = prefs.getFloat(TTS_SPEECH_PITCH, 1.0f)
        set(value) = prefs.edit().putFloat(TTS_SPEECH_PITCH, value).apply()

    var voiceInputEnabled: Boolean
        get() = prefs.getBoolean(VOICE_INPUT_ENABLED, true)
        set(value) = prefs.edit().putBoolean(VOICE_INPUT_ENABLED, value).apply()

    var readAloudAuto: Boolean
        get() = prefs.getBoolean(READ_ALOUD_AUTO, false)
        set(value) = prefs.edit().putBoolean(READ_ALOUD_AUTO, value).apply()

    var readAloudScope: String
        get() = prefs.getString(READ_ALOUD_SCOPE, READ_ALOUD_LAST_ONE)!!
        set(value) = prefs.edit().putString(READ_ALOUD_SCOPE, value).apply()

    var readAloudMessageCount: Int
        get() = prefs.getInt(READ_ALOUD_COUNT, 3)
        set(value) = prefs.edit().putInt(READ_ALOUD_COUNT, value.coerceIn(1, 50)).apply()

    var readAloudLongPress: Boolean
        get() = prefs.getBoolean(READ_ALOUD_LONG_PRESS, false)
        set(value) = prefs.edit().putBoolean(READ_ALOUD_LONG_PRESS, value).apply()

    var appUpdateMode: String
        get() = prefs.getString(APP_UPDATE_MODE, APP_UPDATE_MODE_NOTIFY)!!
        set(value) = prefs.edit().putString(APP_UPDATE_MODE, value).apply()

    var appUpdateLastCheckMs: Long
        get() = prefs.getLong(APP_UPDATE_LAST_CHECK_MS, 0L)
        set(value) = prefs.edit().putLong(APP_UPDATE_LAST_CHECK_MS, value).apply()

    var appUpdateDismissedVersion: String
        get() = prefs.getString(APP_UPDATE_DISMISSED_VERSION, "")!!
        set(value) = prefs.edit().putString(APP_UPDATE_DISMISSED_VERSION, value).apply()

    var myNotesSmsMirrorEnabled: Boolean
        get() = prefs.getBoolean(MY_NOTES_SMS_MIRROR, false)
        set(value) = prefs.edit().putBoolean(MY_NOTES_SMS_MIRROR, value).apply()

    var myNotesSmsMirrorNumber: String
        get() = prefs.getString(MY_NOTES_SMS_MIRROR_NUMBER, "")!!
        set(value) = prefs.edit().putString(MY_NOTES_SMS_MIRROR_NUMBER, value).apply()

    var chatBackgroundUri: String
        get() = prefs.getString(CHAT_BACKGROUND_URI, "")!!
        set(value) = prefs.edit().putString(CHAT_BACKGROUND_URI, value).apply()

    var appBackgroundUri: String
        get() = prefs.getString(APP_BACKGROUND_URI, "")!!
        set(value) = prefs.edit().putString(APP_BACKGROUND_URI, value).apply()

    var backgroundDim: Float
        get() = prefs.getFloat(BACKGROUND_DIM, 0.35f)
        set(value) = prefs.edit().putFloat(BACKGROUND_DIM, value.coerceIn(0f, 0.85f)).apply()

    var toolbarStyle: String
        get() = prefs.getString(TOOLBAR_STYLE, ToolbarStyle.MATCH_THEME.id)!!
        set(value) = prefs.edit().putString(TOOLBAR_STYLE, value).apply()

    fun canUseEdgeTts(): Boolean = !localOnlyMode

    var nearbyEnabled: Boolean
        get() = prefs.getBoolean(NEARBY_ENABLED, false)
        set(value) = prefs.edit().putBoolean(NEARBY_ENABLED, value).apply()

    var nearbyAlias: String
        get() = prefs.getString(NEARBY_ALIAS, android.os.Build.MODEL)!!
        set(value) = prefs.edit().putString(NEARBY_ALIAS, value).apply()

    var nearbyPort: Int
        get() = prefs.getInt(NEARBY_PORT, NEARBY_DEFAULT_PORT)
        set(value) = prefs.edit().putInt(NEARBY_PORT, value).apply()

    var nearbyPin: String
        get() = prefs.getString(NEARBY_PIN, "")!!
        set(value) = prefs.edit().putString(NEARBY_PIN, value).apply()

    var nearbyAutoAccept: Boolean
        get() = prefs.getBoolean(NEARBY_AUTO_ACCEPT, true)
        set(value) = prefs.edit().putBoolean(NEARBY_AUTO_ACCEPT, value).apply()

    var nearbyStealthMode: Boolean
        get() = prefs.getBoolean(NEARBY_STEALTH_MODE, false)
        set(value) = prefs.edit().putBoolean(NEARBY_STEALTH_MODE, value).apply()

    var nearbyEncryptAtRest: Boolean
        get() = prefs.getBoolean(NEARBY_ENCRYPT_AT_REST, false)
        set(value) = prefs.edit().putBoolean(NEARBY_ENCRYPT_AT_REST, value).apply()

    var nearbyE2eEnabled: Boolean
        get() = prefs.getBoolean(NEARBY_E2E_ENABLED, true)
        set(value) = prefs.edit().putBoolean(NEARBY_E2E_ENABLED, value).apply()

    var nearbyCertPinning: Boolean
        get() = prefs.getBoolean(NEARBY_CERT_PINNING, true)
        set(value) = prefs.edit().putBoolean(NEARBY_CERT_PINNING, value).apply()

    var nearbyEncryptDb: Boolean
        get() = prefs.getBoolean(NEARBY_ENCRYPT_DB, false)
        set(value) = prefs.edit().putBoolean(NEARBY_ENCRYPT_DB, value).apply()

    var nearbyDbEncryptedMigrated: Boolean
        get() = prefs.getBoolean(NEARBY_DB_ENCRYPTED_MIGRATED, false)
        set(value) = prefs.edit().putBoolean(NEARBY_DB_ENCRYPTED_MIGRATED, value).apply()

    // Watchdog flag for the Nearby startup. It is written with commit() (synchronous, flushed to
    // disk) right before the risky server/networking start, and cleared once startup succeeds. If a
    // launch finds it still set, the previous start crashed the process (including native crashes
    // that the JVM crash handler can't see), so Nearby is auto-disabled to break the crash loop.
    var nearbyStartPending: Boolean
        get() = prefs.getBoolean(NEARBY_START_PENDING, false)
        set(value) {
            prefs.edit().putBoolean(NEARBY_START_PENDING, value).commit()
        }

    var nearbyCrashCount: Int
        get() = prefs.getInt(NEARBY_CRASH_COUNT, 0)
        set(value) {
            prefs.edit().putInt(NEARBY_CRASH_COUNT, value).commit()
        }

    var nearbyLastDisableReason: String
        get() = prefs.getString(NEARBY_LAST_DISABLE_REASON, "")!!
        set(value) {
            prefs.edit().putString(NEARBY_LAST_DISABLE_REASON, value).commit()
        }

    fun setNearbyEnabledCommit(enabled: Boolean) {
        prefs.edit().putBoolean(NEARBY_ENABLED, enabled).commit()
    }

    /** Atomically enable Nearby for a user toggle and clear stale crash-loop state. */
    fun commitNearbyManualEnable(): Boolean {
        return prefs.edit()
            .putBoolean(NEARBY_ENABLED, true)
            .putBoolean(NEARBY_START_PENDING, false)
            .putString(NEARBY_LAST_DISABLE_REASON, "")
            .putInt(NEARBY_CRASH_COUNT, 0)
            .commit()
    }

    fun resetNearbyCrashCount() {
        nearbyCrashCount = 0
        nearbyLastDisableReason = ""
        nearbyStartPending = false
    }

    var secureModeEnabled: Boolean
        get() = prefs.getBoolean(SECURE_MODE_ENABLED, false)
        set(value) = prefs.edit().putBoolean(SECURE_MODE_ENABLED, value).apply()

    var smsE2eEnabled: Boolean
        get() = prefs.getBoolean(SMS_E2E_ENABLED, false)
        set(value) = prefs.edit().putBoolean(SMS_E2E_ENABLED, value).apply()

    var smsEncryptDrafts: Boolean
        get() = prefs.getBoolean(SMS_ENCRYPT_DRAFTS, false)
        set(value) = prefs.edit().putBoolean(SMS_ENCRYPT_DRAFTS, value).apply()

    var encryptedBackupEnabled: Boolean
        get() = prefs.getBoolean(ENCRYPTED_BACKUP_ENABLED, false)
        set(value) = prefs.edit().putBoolean(ENCRYPTED_BACKUP_ENABLED, value).apply()

    var encryptedBackupPassword: String
        get() = prefs.getString(ENCRYPTED_BACKUP_PASSWORD, "")!!
        set(value) = prefs.edit().putString(ENCRYPTED_BACKUP_PASSWORD, value).apply()

    private var smsEncryptedThreads: Set<String>
        get() = prefs.getStringSet(SMS_ENCRYPTED_THREADS, emptySet())!!
        set(value) = prefs.edit().putStringSet(SMS_ENCRYPTED_THREADS, value).apply()

    fun isSmsEncryptedThread(threadId: Long): Boolean =
        smsEncryptedThreads.contains(threadId.toString())

    fun setSmsEncryptedThread(threadId: Long, enabled: Boolean) {
        smsEncryptedThreads = if (enabled) {
            smsEncryptedThreads + threadId.toString()
        } else {
            smsEncryptedThreads - threadId.toString()
        }
    }

    var nearbyTrustedDevices: Set<String>
        get() = prefs.getStringSet(NEARBY_TRUSTED_DEVICES, emptySet())!!
        set(value) = prefs.edit().putStringSet(NEARBY_TRUSTED_DEVICES, value).apply()

    var nearbyBlockedDevices: Set<String>
        get() = prefs.getStringSet(NEARBY_BLOCKED_DEVICES, emptySet())!!
        set(value) = prefs.edit().putStringSet(NEARBY_BLOCKED_DEVICES, value).apply()

    fun isNearbyIncognito(fingerprint: String): Boolean =
        nearbyIncognitoThreads.contains(fingerprint)

    fun setNearbyIncognito(fingerprint: String, enabled: Boolean) {
        nearbyIncognitoThreads = if (enabled) {
            nearbyIncognitoThreads + fingerprint
        } else {
            nearbyIncognitoThreads - fingerprint
        }
    }

    private var nearbyIncognitoThreads: Set<String>
        get() = prefs.getStringSet(NEARBY_INCOGNITO_THREADS, emptySet())!!
        set(value) = prefs.edit().putStringSet(NEARBY_INCOGNITO_THREADS, value).apply()

    fun isNearbyTrusted(fingerprint: String): Boolean =
        nearbyTrustedDevices.contains(fingerprint)

    fun isNearbyBlocked(fingerprint: String): Boolean =
        nearbyBlockedDevices.contains(fingerprint)

    fun setNearbyTrusted(fingerprint: String, trusted: Boolean) {
        nearbyTrustedDevices = if (trusted) {
            nearbyTrustedDevices + fingerprint
        } else {
            nearbyTrustedDevices - fingerprint
        }
    }

    fun setNearbyBlocked(fingerprint: String, blocked: Boolean) {
        nearbyBlockedDevices = if (blocked) {
            nearbyBlockedDevices + fingerprint
        } else {
            nearbyBlockedDevices - fingerprint
        }
    }

    var companionWebEnabled: Boolean
        get() = prefs.getBoolean(COMPANION_WEB_ENABLED, true)
        set(value) = prefs.edit().putBoolean(COMPANION_WEB_ENABLED, value).apply()

    var companionSmsSync: Boolean
        get() = prefs.getBoolean(COMPANION_SMS_SYNC, true)
        set(value) = prefs.edit().putBoolean(COMPANION_SMS_SYNC, value).apply()

    var companionTelephony: Boolean
        get() = prefs.getBoolean(COMPANION_TELEPHONY, true)
        set(value) = prefs.edit().putBoolean(COMPANION_TELEPHONY, value).apply()

    var companionNotificationRelay: Boolean
        get() = prefs.getBoolean(COMPANION_NOTIFICATION_RELAY, true)
        set(value) = prefs.edit().putBoolean(COMPANION_NOTIFICATION_RELAY, value).apply()

    var companionClipboard: Boolean
        get() = prefs.getBoolean(COMPANION_CLIPBOARD, false)
        set(value) = prefs.edit().putBoolean(COMPANION_CLIPBOARD, value).apply()

    var companionClipboardPasswords: Boolean
        get() = prefs.getBoolean(COMPANION_CLIPBOARD_PASSWORDS, false)
        set(value) = prefs.edit().putBoolean(COMPANION_CLIPBOARD_PASSWORDS, value).apply()

    var companionFindPhone: Boolean
        get() = prefs.getBoolean(COMPANION_FIND_PHONE, true)
        set(value) = prefs.edit().putBoolean(COMPANION_FIND_PHONE, value).apply()

    var companionMdns: Boolean
        get() = prefs.getBoolean(COMPANION_MDNS, false)
        set(value) = prefs.edit().putBoolean(COMPANION_MDNS, value).apply()

    var uiClickSoundEnabled: Boolean
        get() = prefs.getBoolean(UI_CLICK_SOUND, false)
        set(value) = prefs.edit().putBoolean(UI_CLICK_SOUND, value).apply()

    var onboardingComplete: Boolean
        get() = prefs.getBoolean(ONBOARDING_COMPLETE, false)
        set(value) = prefs.edit().putBoolean(ONBOARDING_COMPLETE, value).apply()

    var gestureShakeCompose: Boolean
        get() = prefs.getBoolean(GESTURE_SHAKE_COMPOSE, false)
        set(value) = prefs.edit().putBoolean(GESTURE_SHAKE_COMPOSE, value).apply()

    var gestureSwipeUpSearch: Boolean
        get() = prefs.getBoolean(GESTURE_SWIPE_UP_SEARCH, false)
        set(value) = prefs.edit().putBoolean(GESTURE_SWIPE_UP_SEARCH, value).apply()

    var gestureSwipeDownCompose: Boolean
        get() = prefs.getBoolean(GESTURE_SWIPE_DOWN_COMPOSE, false)
        set(value) = prefs.edit().putBoolean(GESTURE_SWIPE_DOWN_COMPOSE, value).apply()

    var gestureDoubleTapScrollTop: Boolean
        get() = prefs.getBoolean(GESTURE_DOUBLE_TAP_SCROLL_TOP, false)
        set(value) = prefs.edit().putBoolean(GESTURE_DOUBLE_TAP_SCROLL_TOP, value).apply()

    var gestureShakeAction: String
        get() = prefs.getString(GESTURE_SHAKE_ACTION, GESTURE_SHAKE_ACTION_COMPOSE)!!
        set(value) = prefs.edit().putString(GESTURE_SHAKE_ACTION, value).apply()

    var quantaFeaturesUnlocked: Boolean
        get() = prefs.getBoolean(QUANTA_FEATURES_UNLOCKED, false)
        set(value) = prefs.edit().putBoolean(QUANTA_FEATURES_UNLOCKED, value).apply()

    var supporterKeyHash: String
        get() = prefs.getString(SUPPORTER_KEY_HASH, "")!!
        set(value) = prefs.edit().putString(SUPPORTER_KEY_HASH, value).apply()

    var aiMode: String
        get() = prefs.getString(AI_MODE, "off")!!
        set(value) = prefs.edit().putString(AI_MODE, value).apply()

    var aiModelPreset: String
        get() = prefs.getString(AI_MODEL_PRESET, "vibethinker-3b-q4")!!
        set(value) = prefs.edit().putString(AI_MODEL_PRESET, value).apply()

    var aiCustomModelName: String
        get() = prefs.getString(AI_CUSTOM_MODEL_NAME, "")!!
        set(value) = prefs.edit().putString(AI_CUSTOM_MODEL_NAME, value).apply()

    var aiEndpoint: String
        get() = prefs.getString(AI_ENDPOINT, "https://api.openai.com/v1")!!
        set(value) = prefs.edit().putString(AI_ENDPOINT, value).apply()

    var aiLocalEndpoint: String
        get() = prefs.getString(AI_LOCAL_ENDPOINT, "http://127.0.0.1:8080/v1")!!
        set(value) = prefs.edit().putString(AI_LOCAL_ENDPOINT, value).apply()

    var aiApiKey: String
        get() = prefs.getString(AI_API_KEY, "")!!
        set(value) = prefs.edit().putString(AI_API_KEY, value).apply()

    var aiDownloadedModelId: String
        get() = prefs.getString(AI_DOWNLOADED_MODEL_ID, "")!!
        set(value) = prefs.edit().putString(AI_DOWNLOADED_MODEL_ID, value).apply()
}

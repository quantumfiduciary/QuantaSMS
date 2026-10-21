package org.quanta.messages.helpers

import org.quanta.messages.models.Events
import org.greenrobot.eventbus.EventBus
import org.joda.time.DateTime
import org.joda.time.DateTimeZone
import kotlin.math.abs
import kotlin.random.Random

const val THREAD_ID = "thread_id"
const val THREAD_TITLE = "thread_title"
const val THREAD_TEXT = "thread_text"
const val THREAD_NUMBER = "thread_number"
const val NEW_CONVERSATION = "new_conversation"
const val THREAD_ATTACHMENT_URI = "thread_attachment_uri"
const val THREAD_ATTACHMENT_URIS = "thread_attachment_uris"
const val SEARCHED_MESSAGE_ID = "searched_message_id"
const val USE_SIM_ID_PREFIX = "use_sim_id_"
const val NOTIFICATION_CHANNEL_ID = "quanta_messages"
const val SHOW_CHARACTER_COUNTER = "show_character_counter"
const val USE_SIMPLE_CHARACTERS = "use_simple_characters"
const val SEND_ON_ENTER = "send_on_enter"
const val LOCK_SCREEN_VISIBILITY = "lock_screen_visibility"
const val ENABLE_DELIVERY_REPORTS = "enable_delivery_reports"
const val SEND_LONG_MESSAGE_MMS = "send_long_message_mms"
const val SEND_GROUP_MESSAGE_MMS = "send_group_message_mms"
const val MMS_FILE_SIZE_LIMIT = "mms_file_size_limit"
const val PINNED_CONVERSATIONS = "pinned_conversations"
const val BLOCKED_KEYWORDS = "blocked_keywords"
const val LAST_BLOCKED_KEYWORD_EXPORT_PATH = "last_blocked_keyword_export_path"
const val EXPORT_SMS = "export_sms"
const val EXPORT_MMS = "export_mms"
const val JSON_FILE_EXTENSION = ".json"
const val JSON_MIME_TYPE = "application/json"
const val XML_MIME_TYPE = "text/xml"
const val TXT_MIME_TYPE = "text/plain"
const val IMPORT_SMS = "import_sms"
const val IMPORT_MMS = "import_mms"
const val WAS_DB_CLEARED = "was_db_cleared_4"
const val EXTRA_VCARD_URI = "vcard"
const val SCHEDULED_MESSAGE_ID = "scheduled_message_id"
const val SOFT_KEYBOARD_HEIGHT = "soft_keyboard_height"
const val IS_MMS = "is_mms"
const val MESSAGE_ID = "message_id"
const val USE_RECYCLE_BIN = "use_recycle_bin"
const val LAST_RECYCLE_BIN_CHECK = "last_recycle_bin_check"
const val IS_RECYCLE_BIN = "is_recycle_bin"
const val IS_ARCHIVE_AVAILABLE = "is_archive_available"
const val CUSTOM_NOTIFICATIONS = "custom_notifications"
const val IS_LAUNCHED_FROM_SHORTCUT = "is_launched_from_shortcut"
const val KEEP_CONVERSATIONS_ARCHIVED = "keep_conversations_archived"

// Quanta theme
const val THEME_PRESET = "theme_preset"
const val BUBBLE_STYLE = "bubble_style"
const val USE_AMOLED_BLACK = "use_amoled_black"
const val CUSTOM_PRIMARY_COLOR = "custom_primary_color"
const val CUSTOM_BACKGROUND_COLOR = "custom_background_color"
const val CUSTOM_SENT_BUBBLE_COLOR = "custom_sent_bubble_color"
const val CUSTOM_RECEIVED_BUBBLE_COLOR = "custom_received_bubble_color"
const val GROUP_ONBOARDING_SHOWN = "group_onboarding_shown"

// Compose & keyboard
const val COMPOSE_KEYBOARD_MODE = "compose_keyboard_mode"
const val COMPOSE_TOOLBAR_ENABLED = "compose_toolbar_enabled"
const val KEYBOARD_HEIGHT_OVERRIDE = "keyboard_height_override"

// Privacy & security
const val AUTO_LOCK_TIMEOUT = "auto_lock_timeout"
const val SCREENSHOT_BLOCK = "screenshot_block"
const val HIDE_RECENTS_PREVIEW = "hide_recents_preview"
const val INCOGNITO_THREADS = "incognito_threads"
const val CLIPBOARD_CLEAR_SECONDS = "clipboard_clear_seconds"
const val CONFIRM_BEFORE_SEND = "confirm_before_send"
const val CONFIRM_BEFORE_SEND_GROUPS = "confirm_before_send_groups"
const val BLOCK_UNKNOWN_SENDERS = "block_unknown_senders"
const val BLOCK_KEYWORDS_REGEX = "block_keywords_regex"
const val LOCAL_ONLY_MODE = "local_only_mode"
const val AUDIT_LOG_ENABLED = "audit_log_enabled"
const val ENCRYPTED_BACKUP_ENABLED = "encrypted_backup_enabled"

// Developer / gateway
const val GATEWAY_ENABLED = "gateway_enabled"
const val GATEWAY_PORT = "gateway_port"
const val GATEWAY_USERNAME = "gateway_username"
const val GATEWAY_PASSWORD = "gateway_password"
const val GATEWAY_WEBHOOK_URL = "gateway_webhook_url"
const val GATEWAY_ALLOW_LAN = "gateway_allow_lan"
const val GATEWAY_MIN_PASSWORD_LENGTH = 12
const val NOTIFICATION_DEBUG = "notification_debug"

// Search
const val RECENT_SEARCHES = "recent_searches"
const val QUICK_TEMPLATES = "quick_templates"

// Voice / TTS / STT
const val TTS_ENGINE = "tts_engine"
const val TTS_ENGINE_SYSTEM = "system"
const val TTS_ENGINE_EDGE = "edge"
const val EDGE_TTS_VOICE = "edge_tts_voice"
const val TTS_SPEECH_RATE = "tts_speech_rate"
const val TTS_SPEECH_PITCH = "tts_speech_pitch"
const val VOICE_INPUT_ENABLED = "voice_input_enabled"
const val READ_ALOUD_AUTO = "read_aloud_auto"
const val READ_ALOUD_SCOPE = "read_aloud_scope"
const val READ_ALOUD_COUNT = "read_aloud_count"
const val READ_ALOUD_LONG_PRESS = "read_aloud_long_press"

// Personal notes (local-only thread)
const val PERSONAL_NOTES_THREAD_ID = -1L
const val PERSONAL_NOTES_PHONE = "__quanta_my_notes__"
const val PERSONAL_NOTE_TYPE_TEXT = 0
const val PERSONAL_NOTE_TYPE_VOICE = 1
const val MY_NOTES_SMS_MIRROR = "my_notes_sms_mirror"
const val MY_NOTES_SMS_MIRROR_NUMBER = "my_notes_sms_mirror_number"

const val CHAT_BACKGROUND_URI = "chat_background_uri"
const val APP_BACKGROUND_URI = "app_background_uri"
const val BACKGROUND_DIM = "background_dim"
const val TOOLBAR_STYLE = "toolbar_style"

const val READ_ALOUD_LAST_ONE = "last_one"
const val READ_ALOUD_LAST_N = "last_n"
const val READ_ALOUD_INCOMING_ONLY = "incoming_only"
const val READ_ALOUD_THREAD = "thread_all"

// App updates (GitHub Releases)
const val APP_UPDATE_MODE = "app_update_mode"
const val APP_UPDATE_MODE_OFF = "off"
const val APP_UPDATE_MODE_NOTIFY = "notify"
const val APP_UPDATE_MODE_AUTO = "auto"
const val APP_UPDATE_LAST_CHECK_MS = "app_update_last_check_ms"
const val APP_UPDATE_DISMISSED_VERSION = "app_update_dismissed_version"
const val DEFAULT_EDGE_VOICE = "en-US-JennyNeural"

// Quanta Nearby (LocalSend-compatible LAN P2P)
const val NEARBY_ENABLED = "nearby_enabled"
const val NEARBY_ALIAS = "nearby_alias"
const val NEARBY_PORT = "nearby_port"
const val NEARBY_PIN = "nearby_pin"
const val NEARBY_AUTO_ACCEPT = "nearby_auto_accept"
const val NEARBY_STEALTH_MODE = "nearby_stealth_mode"
const val NEARBY_ENCRYPT_AT_REST = "nearby_encrypt_at_rest"
const val NEARBY_TRUSTED_DEVICES = "nearby_trusted_devices"
const val NEARBY_BLOCKED_DEVICES = "nearby_blocked_devices"
const val NEARBY_INCOGNITO_THREADS = "nearby_incognito_threads"
const val NEARBY_E2E_ENABLED = "nearby_e2e_enabled"
const val NEARBY_CERT_PINNING = "nearby_cert_pinning"
const val NEARBY_ENCRYPT_DB = "nearby_encrypt_db"
const val NEARBY_DB_ENCRYPTED_MIGRATED = "nearby_db_encrypted_migrated"
const val NEARBY_START_PENDING = "nearby_start_pending"
const val NEARBY_CRASH_COUNT = "nearby_crash_count"
const val NEARBY_LAST_DISABLE_REASON = "nearby_last_disable_reason"
const val SECURE_MODE_ENABLED = "secure_mode_enabled"
const val SMS_E2E_ENABLED = "sms_e2e_enabled"
const val SMS_ENCRYPT_DRAFTS = "sms_encrypt_drafts"
const val SMS_ENCRYPTED_THREADS = "sms_encrypted_threads"
const val ENCRYPTED_BACKUP_PASSWORD = "encrypted_backup_password"
const val NEARBY_MULTICAST_ADDRESS = "224.0.0.167"
const val NEARBY_DEFAULT_PORT = 53317
const val NEARBY_PROTOCOL_VERSION = "2.1"
const val NEARBY_TEXT_FILE_NAME = "quanta-message.txt"
const val NEARBY_TEXT_MIME = "text/plain"

// Quanta Link / companion integrations (KDE Connect–inspired)
const val COMPANION_WEB_ENABLED = "companion_web_enabled"
const val COMPANION_SMS_SYNC = "companion_sms_sync"
const val COMPANION_TELEPHONY = "companion_telephony"
const val COMPANION_NOTIFICATION_RELAY = "companion_notification_relay"
const val COMPANION_CLIPBOARD = "companion_clipboard"
const val COMPANION_CLIPBOARD_PASSWORDS = "companion_clipboard_passwords"
const val COMPANION_FIND_PHONE = "companion_find_phone"
const val COMPANION_MDNS = "companion_mdns"
const val UI_CLICK_SOUND = "ui_click_sound"
const val ONBOARDING_COMPLETE = "quanta_onboarding_complete"
const val GESTURE_SHAKE_COMPOSE = "gesture_shake_compose"
const val GESTURE_SWIPE_UP_SEARCH = "gesture_swipe_up_search"
const val GESTURE_SWIPE_DOWN_COMPOSE = "gesture_swipe_down_compose"
const val GESTURE_DOUBLE_TAP_SCROLL_TOP = "gesture_double_tap_scroll_top"
const val GESTURE_SHAKE_ACTION = "gesture_shake_action"
const val GESTURE_SHAKE_ACTION_COMPOSE = "compose"
const val GESTURE_SHAKE_ACTION_SEARCH = "search"
const val GESTURE_SHAKE_ACTION_SCROLL_TOP = "scroll_top"
const val QUANTA_FEATURES_UNLOCKED = "quanta_features_unlocked"
const val SUPPORTER_KEY_HASH = "supporter_key_hash"
const val AI_MODE = "ai_mode"
const val AI_MODEL_PRESET = "ai_model_preset"
const val AI_CUSTOM_MODEL_NAME = "ai_custom_model_name"
const val AI_ENDPOINT = "ai_endpoint"
const val AI_LOCAL_ENDPOINT = "ai_local_endpoint"
const val AI_API_KEY = "ai_api_key"
const val AI_DOWNLOADED_MODEL_ID = "ai_downloaded_model_id"

const val COMPOSE_MODE_COMPACT = "compact"
const val COMPOSE_MODE_EXPANDED = "expanded"

const val AUTO_LOCK_IMMEDIATE = 0
const val AUTO_LOCK_30S = 30
const val AUTO_LOCK_1M = 60
const val AUTO_LOCK_5M = 300

const val THREAD_PARTICIPANT_ADDRESSES = "thread_participant_addresses"

private const val PATH = "org.quanta.messages.action."
const val MARK_AS_READ = PATH + "mark_as_read"
const val REPLY = PATH + "reply"

// view types for the thread list view
const val THREAD_DATE_TIME = 1
const val THREAD_RECEIVED_MESSAGE = 2
const val THREAD_SENT_MESSAGE = 3
const val THREAD_SENT_MESSAGE_ERROR = 4
const val THREAD_SENT_MESSAGE_SENT = 5
const val THREAD_SENT_MESSAGE_SENDING = 6
const val THREAD_TYPE_BITS = 3
const val THREAD_KEY_BITS = Long.SIZE_BITS - THREAD_TYPE_BITS
const val THREAD_TYPE_SHIFT = THREAD_KEY_BITS
const val THREAD_KEY_MASK = (1L shl THREAD_KEY_BITS) - 1

// view types for attachment list
const val ATTACHMENT_DOCUMENT = 7
const val ATTACHMENT_MEDIA = 8
const val ATTACHMENT_VCARD = 9

// lock screen visibility constants
const val LOCK_SCREEN_SENDER_MESSAGE = 1
const val LOCK_SCREEN_SENDER = 2
const val LOCK_SCREEN_NOTHING = 3

const val FILE_SIZE_NONE = -1L
const val FILE_SIZE_100_KB = 102_400L
const val FILE_SIZE_200_KB = 204_800L
const val FILE_SIZE_300_KB = 307_200L
const val FILE_SIZE_600_KB = 614_400L
const val FILE_SIZE_1_MB = 1_048_576L
const val FILE_SIZE_2_MB = 2_097_152L

const val MESSAGES_LIMIT = 50
const val MAX_MESSAGE_LENGTH = 5000

// intent launch request codes
const val PICK_PHOTO_INTENT = 42
const val PICK_VIDEO_INTENT = 49
const val PICK_SAVE_FILE_INTENT = 43
const val CAPTURE_PHOTO_INTENT = 44
const val CAPTURE_VIDEO_INTENT = 45
const val CAPTURE_AUDIO_INTENT = 46
const val PICK_DOCUMENT_INTENT = 47
const val PICK_CONTACT_INTENT = 48
const val PICK_SAVE_DIR_INTENT = 50

const val BLOCKED_KEYWORDS_EXPORT_DELIMITER = ","
const val BLOCKED_KEYWORDS_EXPORT_EXTENSION = ".txt"

fun refreshMessages() {
    EventBus.getDefault().post(Events.RefreshMessages())
}

fun refreshConversations() {
    EventBus.getDefault().post(Events.RefreshConversations())
}

/** Not to be used with real messages persisted in the telephony db. This is for internal use only (e.g. scheduled messages, notification ids etc). */
fun generateRandomId(length: Int = 9): Long {
    val millis = DateTime.now(DateTimeZone.UTC).millis
    val random = abs(Random(millis).nextLong())
    return random.toString().takeLast(length).toLong()
}

fun generateStableId(type: Int, key: Long): Long {
    require(type in 0 until (1 shl THREAD_TYPE_BITS))
    return (type.toLong() shl THREAD_TYPE_SHIFT) or (key and THREAD_KEY_MASK)
}

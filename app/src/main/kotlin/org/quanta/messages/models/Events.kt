package org.quanta.messages.models

class Events {
    class RefreshMessages
    class RefreshConversations
    class NearbyPeersUpdated
    class NearbyMessagesUpdated
    class NearbyInboxUpdated
    class NearbyAutoDisabled(val reason: String)
}

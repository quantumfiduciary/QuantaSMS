package org.quanta.messages.nearby

import org.quanta.messages.nearby.protocol.FileMetadataDto

data class PendingTransferRequest(
    val senderFingerprint: String,
    val senderAlias: String,
    val files: Map<String, FileMetadataDto>,
)
